"""Exercise scanner configuration and inventory verification without contacting SonarCloud."""

import importlib.util
import io
import os
from pathlib import Path
import tempfile
import unittest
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
        for version in ("1.21.1", "1.21.11", "26.1.2", "26.2", "26.3", "26.4"):
            out = analysis.OUTPUT / version
            out.mkdir(parents=True)
            (out / "libraries").write_text(version)
        self.enterContext(patch.object(analysis.time, "sleep"))
        self.enterContext(patch.object(analysis.subprocess, "check_output",
                                       return_value="A.java\0tests/a.py\0experiments/B.java\0docs.md\0"))
        self.latest = {"key": "new", "revision": "head"}
        self.real_api = analysis.api
        self.api = self.enterContext(patch.object(analysis, "api", return_value={"analyses": []}))
        analysis.configure()
        self.rows = [("java", "A.java", "FIL"), ("py", "tests/a.py", "UTS"),
                     ("java", "experiments/B.java", "UTS")]

    def test_endpoint(self):
        with patch.object(analysis, "urlopen", return_value=io.BytesIO(b'{"analyses": []}')) as request:
            self.assertEqual(self.real_api("project_analyses/search", project="a b"), {"analyses": []})
            request.assert_called_once_with("https://sonarcloud.io/api/project_analyses/search?project=a+b", timeout=30)

    def test_mapping(self):
        self.assertEqual((analysis.OUTPUT / "previous").read_text(), "")
        props = dict(line.split("=", 1) for line in Path("sonar-project.properties").read_text().splitlines())
        self.assertEqual(len(set(props["sonar.modules"].split(","))), 12)
        for root, version in (("mc1_21_1", "1.21.1"), ("main", "26.4"), ("mc26_3", "26.3")):
            self.assertEqual(props[root + ".sonar.java.libraries"], version)
            self.assertEqual(props[root + ".sonar.java.jdkHome"], "jdk21" if version.startswith("1.") else "jdk25")
        self.assertEqual(Path(props["mc26_3.sonar.coverage.jacoco.xmlReportPaths"]).parent.name, "26.3")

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
