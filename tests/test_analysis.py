"""Exercise scanner configuration and inventory verification without contacting SonarCloud."""

import importlib.util
import io
import os
from pathlib import Path
import tempfile
import unittest
import xml.etree.ElementTree as ET
from unittest.mock import patch

SPEC = importlib.util.spec_from_file_location("analysis", ".github/sonar/analysis.py")
analysis = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(analysis)


class ScannerTest(unittest.TestCase):
    def setUp(self):
        scratch = tempfile.TemporaryDirectory()
        self.addCleanup(scratch.cleanup)
        self.enterContext(patch.dict(os.environ, GITHUB_SHA="head", GITHUB_STEP_SUMMARY="summary",
                                     JAVA_HOME_21_X64="jdk21", JAVA_HOME_25_X64="jdk25"))
        self.addCleanup(os.chdir, Path.cwd())
        os.chdir(scratch.name)
        for version, folders in analysis.JAVA_ROOTS.items():
            out = analysis.OUTPUT / version
            out.mkdir(parents=True)
            (out / "libraries").write_text(version)
            (out / "main").mkdir()
            report = ET.Element("report", name=version)
            package = ET.SubElement(report, "package", name="fixture")
            (out / "main/fixture").mkdir()
            for folder in folders:
                root = Path(folder) / "java/fixture"
                root.mkdir(parents=True, exist_ok=True)
                name = Path(folder).name.replace(".", "_")
                (root / f"{name}.java").touch()
                (out / "main/fixture" / f"{name}.class").write_text(version)
                source = ET.SubElement(package, "sourcefile", name=f"{name}.java")
                ET.SubElement(source, "line", nr="1", mi="1", ci="0", mb="2", cb="0")
            ET.ElementTree(report).write(out / "jacoco.xml")
        self.enterContext(patch.object(analysis.time, "sleep"))
        self.enterContext(patch.object(analysis.subprocess, "check_output",
                                       return_value="A.java\0tests/a.py\0experiments/B.java\0docs.md\0"))
        self.latest = {"key": "new", "revision": "head"}
        self.real_api = analysis.api
        self.api = self.enterContext(patch.object(analysis, "api", return_value={"analyses": []}))
        analysis.configure()
        self.rows = [("java", "A.java", "FIL"), ("py", "tests/a.py", "UTS"),
                     ("java", "experiments/B.java", "UTS")]

    def test_classpath_isolation(self):
        folders = analysis.JAVA_ROOTS["26.3"]
        with self.assertRaisesRegex(SystemExit, "missing analysis classes"):
            analysis.verify_outputs("26.3", folders, analysis.OUTPUT / "26.4" / "main")
        with self.assertRaisesRegex(SystemExit, "duplicate source"):
            analysis.verify_outputs("26.3", folders + folders, analysis.OUTPUT / "26.3" / "main")
        with self.assertRaisesRegex(SystemExit, "empty source root"):
            analysis.verify_outputs("26.3", ["absent"], analysis.OUTPUT / "26.3" / "main")

    def test_endpoint(self):
        with patch.object(analysis, "urlopen", return_value=io.BytesIO(b'{"analyses": []}')) as request:
            self.assertEqual(self.real_api("project_analyses/search", project="a b"), {"analyses": []})
            request.assert_called_once_with("https://sonarcloud.io/api/project_analyses/search?project=a+b", timeout=30)

    def test_mapping(self):
        self.assertEqual((analysis.OUTPUT / "previous").read_text(), "")
        props = dict(line.split("=", 1) for line in Path("sonar-project.properties").read_text().splitlines())
        modules = props["sonar.modules"].split(",")
        self.assertEqual(len(modules), len(set(modules)))
        self.assertEqual({props[name + ".sonar.projectBaseDir"] for name in modules},
                         {root for roots in analysis.JAVA_ROOTS.values() for root in roots})
        for root, version in (("mc1_21_1", "1.21.1"), ("main", "26.4"), ("mc26_3", "26.3"),
                              ("mc1_21_1-26_1_2", "26.1.2"), ("mc26_3plus", "26.4"),
                              ("mc26_2-26_3", "26.3"), ("mc26_1_2-26_2", "26.2")):
            self.assertEqual(props[root + ".sonar.java.libraries"], version)
            self.assertEqual(props[root + ".sonar.java.jdkHome"], "jdk21" if version.startswith("1.") else "jdk25")
        versions = {"26.1.2", "26.2", "26.3", "26.4"}
        binaries = {Path(p) for p in props["sonar.java.test.binaries"].split(",")}
        self.assertEqual(binaries, {(analysis.OUTPUT / v / suite).resolve()
                                    for v in versions for suite in ("tests", "threads")})
        for version in versions:
            module = "mc" + version.replace(".", "_")
            report = Path(props[module + ".sonar.coverage.jacoco.xmlReportPaths"])
            self.assertEqual(report, (analysis.OUTPUT / version / "jacoco.xml").resolve())
        self.assertNotIn("mc1_21_1.sonar.coverage.jacoco.xmlReportPaths", props)
        self.assertIn("mock/*.jar", props["sonar.java.test.libraries"].replace("\\", "/"))
        for module in ("main", "mc26", "mc26_2plus", "mc26_3plus"):
            report = Path(props[module + ".sonar.coverage.jacoco.xmlReportPaths"])
            self.assertEqual(report, (analysis.OUTPUT / "shared" / f"{module}.xml").resolve())
            self.assertEqual([s.get("name") for s in ET.parse(report).iter("sourcefile")], [module + ".java"])

    def test_shared_source_keeps_older_hits_without_adding_overlapping_branches(self):
        for version in ("26.1.2", "26.2"):
            path = analysis.OUTPUT / version / "jacoco.xml"
            tree = ET.parse(path)
            source = tree.find(".//sourcefile[@name='mc26.java']")
            source.find("line").attrib.update(mi="0", ci="1", mb="1", cb="1")
            ET.SubElement(source, "line", nr="2", mi="0", ci="2", mb="0", cb="0")
            tree.write(path)
        path = analysis.coverage_report("platform/mc26", "mc26", analysis.TEST_TARGETS)
        lines = [line.attrib for line in ET.parse(path).iter("line")]
        self.assertEqual(lines, [
            dict(nr="1", mi="0", ci="1", mb="1", cb="1"),
            dict(nr="2", mi="0", ci="2", mb="0", cb="0"),
        ])

    def test_matching_bytecode_unions_probes_only_for_its_consumers(self):
        for version in analysis.TEST_TARGETS:
            root = analysis.OUTPUT / version / "main/fixture"
            (root / "mc26_2plus$Nested.class").write_text("identical")
        versions = ["26.2", "26.3", "26.4"]

        def fake_jacoco(command, *, check):
            self.assertTrue(check)
            self.assertEqual([p for p in command if str(p).endswith(".exec")],
                             [analysis.OUTPUT / v / "tests.exec" for v in versions])
            self.assertEqual([p.name for p in command if str(p).endswith(".class")],
                             ["mc26_2plus$Nested.class"])
            command[-1].write_text('<report name="combined"><package name="fixture">'
                                   '<sourcefile name="mc26_2plus.java">'
                                   '<line nr="1" mi="0" ci="1" mb="0" cb="2"/>'
                                   '</sourcefile></package></report>')

        with patch.object(analysis.subprocess, "run", side_effect=fake_jacoco) as run:
            analysis.configure()
        run.assert_called_once()
        line = ET.parse(analysis.OUTPUT / "shared/mc26_2plus.xml").find(".//line")
        self.assertEqual(line.get("cb"), "2")
        self.assertEqual(line.get("mb"), "0")

    def test_same_name_in_another_root_does_not_contribute(self):
        # A separate variant exists on 26.4 but this root belongs only to 26.2 and 26.3.
        path = analysis.OUTPUT / "26.4/jacoco.xml"
        tree = ET.parse(path)
        variant = ET.SubElement(tree.find("package"), "sourcefile", name="mc26_2-26_3.java")
        ET.SubElement(variant, "line", nr="1", mi="0", ci="1", mb="0", cb="2")
        tree.write(path)
        analysis.configure()
        line = ET.parse(analysis.OUTPUT / "shared/mc26_2-26_3.xml").find(".//line")
        self.assertEqual((line.get("ci"), line.get("cb")), ("0", "0"))

    def test_empty_coverage_fails_closed(self):
        path = analysis.OUTPUT / "26.2/jacoco.xml"
        path.write_text('<report name="empty"/>')
        with self.assertRaisesRegex(SystemExit, "invalid JaCoCo"):
            analysis.configure()

    def test_unrelated_report_cannot_replace_an_older_consumer(self):
        path = analysis.OUTPUT / "26.2/jacoco.xml"
        path.write_text('<report name="wrong"><package name="other">'
                        '<sourcefile name="main.java"/></package></report>')
        with self.assertRaisesRegex(SystemExit, "No matching source files"):
            analysis.configure()

    def test_pages(self):
        def page(rows):
            return {"paging": {"total": 501}, "components": [
                {"language": lang, "path": path, "qualifier": kind} for lang, path, kind in rows]}
        result = {"analyses": [self.latest]}
        self.api.side_effect = [result, page(self.rows[:1] + [("yaml", "other", "FIL")] * 498),
                                page(self.rows[1:]), result]
        analysis.verify()
        self.assertIn("new", Path("summary").read_text())
        self.assertEqual(self.api.call_args_list[-2].kwargs["p"], 2)

    def test_bad_inventory(self):
        self.api.return_value = {"analyses": [self.latest]}
        for rows in (self.rows[:-1], self.rows + self.rows[:1], self.rows[:-1] + [("java", "experiments/B.java", "FIL")]):
            with patch.object(analysis, "inventory", return_value=sorted(rows)), self.assertRaisesRegex(SystemExit, "mismatch"):
                analysis.verify()

    def test_changed_analysis(self):
        self.api.side_effect = [{"analyses": [self.latest]}, {"paging": {"total": 0}, "components": []},
                                {"analyses": [{"key": "changed"}]}]
        with self.assertRaisesRegex(SystemExit, "changed"):
            analysis.verify()

    def test_timeout(self):
        self.api.return_value = {"analyses": [{"key": "new", "revision": "old"}]}
        with self.assertRaisesRegex(SystemExit, "ten minutes"):
            analysis.verify()
