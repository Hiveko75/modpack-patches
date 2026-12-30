"""Check every source set without launching Minecraft or Gradle."""

import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
ROOTS = json.loads((ROOT / "platform/java-roots.json").read_text())
TARGETS = ("1.21.1", "1.21.11", "26.1.2", "26.2", "26.3", "26.4")


class JavaRootsTest(unittest.TestCase):
    def test_all_roots_have_consumers(self):
        self.assertEqual(set(ROOTS), set(TARGETS))
        actual = {path.parent.relative_to(ROOT).as_posix()
                  for pattern in ("src/main/java", "modules/*/java", "platform/*/java")
                  for path in ROOT.glob(pattern) if any(path.rglob("*.java"))}
        self.assertEqual({folder for roots in ROOTS.values() for folder in roots}, actual)

    def test_source_sets(self):
        for target in TARGETS:
            with self.subTest(target=target):
                roots = ROOTS[target]
                self.assertEqual(len(roots), len(set(roots)))
                self.assertIn("src/main", roots)
                self.assertIn("platform/mc" + target, roots)
                classes = {}
                for folder in roots:
                    base = ROOT / folder / "java"
                    for source in base.rglob("*.java"):
                        name = ".".join(source.relative_to(base).with_suffix("").parts)
                        self.assertNotIn(name, classes, f"{source} duplicates {classes.get(name)}")
                        classes[name] = source
                self.check_mixins(target, classes)
                prefix = "io.github.hiveko.vanillafinest.fixes.performance."
                self.assertIn(prefix + "LoopGuards", classes)
                self.assertEqual(prefix + "Performance26" in classes, target in TARGETS[2:])
                self.assertEqual(prefix + "PerformancePins" in classes, target in TARGETS[2:])
                self.assertEqual(prefix + "PerformanceFingerprints" in classes, target in TARGETS[2:])
                self.assertEqual(prefix + "SlotSelection" in classes, target in TARGETS[3:])
                self.assertEqual(prefix + "ArenaSelection" in classes, target in TARGETS[4:])
                self.assertEqual(prefix + "VoxyLoopGuard" in classes, target == "26.3")
                self.assertEqual(prefix + "FlightHooks" in classes, target in TARGETS[3:])
                self.assertEqual(prefix + "IrisHooks" in classes, target in TARGETS[4:])

    def check_mixins(self, target, classes):
        configs = list((ROOT / f"platform/mc{target}/resources").glob("*.mixins.json"))
        self.assertTrue(configs)
        for config in configs:
            data = json.loads(config.read_text())
            self.assertIn(data["plugin"], classes)
            for side in ("client", "mixins", "server"):
                for mixin in data.get(side, []):
                    self.assertIn(data["package"] + "." + mixin, classes)
