"""Configure one analysis over the original files and check its published inventory."""

from collections import defaultdict
import json
import os
from pathlib import Path
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from urllib.parse import urlencode
from urllib.request import urlopen

PROJECT = "Hiveko75_modpack-patches"
OUTPUT = Path("build/sonar")
TARGETS = ("1.21.1", "1.21.11", "26.1.2", "26.2", "26.3", "26.4")
TEST_TARGETS = tuple(v for v in TARGETS if v.startswith("26."))
JAVA_ROOTS = json.loads((Path(__file__).resolve().parents[2] / "platform/java-roots.json").read_text())
LANGUAGES = {"java": "Java", "py": "Python"}


def tracked_files():
    return subprocess.check_output(
        ["git", "ls-tree", "-r", "--name-only", "-z", os.environ["GITHUB_SHA"]],
        text=True,
    ).split("\0")[:-1]


def is_test(path):
    return path.startswith(("experiments/", "tests/")) and path.endswith((".java", ".py"))


def api(endpoint, **params):
    url = f"https://sonarcloud.io/api/{endpoint}?{urlencode(params)}"
    with urlopen(url, timeout=30) as response:
        return json.load(response)


def latest():
    return next(iter(api("project_analyses/search", project=PROJECT, ps=1)["analyses"]), {"key": ""})


def verify_outputs(version, folders, output):
    """Check that the isolated analysis classpath actually contains this target's sources."""
    expected = set()
    for folder in folders:
        root = Path(folder) / "java"
        sources = list(root.rglob("*.java"))
        if not sources:
            raise SystemExit(f"{version}: empty source root {root}")
        for source in sources:
            name = source.relative_to(root).with_suffix(".class")
            if name in expected:
                raise SystemExit(f"{version}: duplicate source for {name}")
            expected.add(name)
    actual = {file.relative_to(output) for file in output.rglob("*.class") if "$" not in file.name}
    if not expected.issubset(actual):
        missing = sorted(file.as_posix() for file in expected - actual)
        raise SystemExit(f"{version}: missing analysis classes {missing}")


def shared_binaries(folder, versions):
    """Group identical class files only within the same source root, including nested classes."""
    root = Path(folder) / "java"
    groups = defaultdict(list)
    for source in sorted(root.rglob("*.java")):
        relative = source.relative_to(root).with_suffix(".class")
        variants = defaultdict(list)
        for version in versions:
            main = OUTPUT / version / "main"
            outer = main / relative
            for binary in [outer, *sorted(outer.parent.glob(outer.stem + "$*.class"))]:
                variants[(binary.relative_to(main), binary.read_bytes())].append(version)
        for (path, _), consumers in variants.items():
            if len(consumers) > 1:
                groups[tuple(consumers)].append(OUTPUT / consumers[0] / "main" / path)
    return groups


def probe_reports(folder, versions, destination):
    # Let JaCoCo union complementary probes. Never feed an unrelated target's execution data
    # to a same-name class, even if its bytecode happens to be identical.
    for index, (consumers, binaries) in enumerate(shared_binaries(folder, versions).items()):
        report = destination.with_suffix(f".{index}.xml")
        command = ["java", "-jar", OUTPUT / "cli.jar", "report"]
        command.extend(OUTPUT / version / "tests.exec" for version in consumers)
        for binary in binaries:
            command.extend(["--classfiles", binary])
        subprocess.run([*command, "--xml", report], check=True)
        yield report


def merge_line(target, line):
    # Different inlined constants can give one source several JaCoCo class IDs.
    # XML has no branch identities, so retain the strongest observed count, never sum hits.
    for missed, covered in (("mi", "ci"), ("mb", "cb")):
        hits = max(int(target.get(covered, 0)), int(line[covered]))
        total = max(int(target.get(missed, 0)) + int(target.get(covered, 0)),
                    int(line[missed]) + int(line[covered]))
        target[missed] = str(total - hits)
        target[covered] = str(hits)


def collect_lines(report, sources, lines):
    root = ET.parse(report).getroot()
    if root.tag != "report" or root.find("package") is None:
        raise SystemExit(f"Empty or invalid JaCoCo report: {report}")
    matched = False
    for package in root.findall("package"):
        for source in package.findall("sourcefile"):
            key = (package.attrib["name"], source.attrib["name"])
            if key not in sources:
                continue
            matched = True
            for line in source.findall("line"):
                merge_line(lines[key][int(line.attrib["nr"])], line.attrib)
    if not matched:
        raise SystemExit(f"No matching source files in JaCoCo report: {report}")


def coverage_report(folder, name, versions):
    if len(versions) == 1:
        return OUTPUT / versions[0] / "jacoco.xml"
    destination = OUTPUT / "shared" / f"{name}.xml"
    destination.parent.mkdir(exist_ok=True)
    root = Path(folder) / "java"
    sources = {("/".join(p.parent.relative_to(root).parts), p.name) for p in root.rglob("*.java")}
    lines = defaultdict(lambda: defaultdict(dict))
    for version in versions:
        collect_lines(OUTPUT / version / "jacoco.xml", sources, lines)
    for report in probe_reports(folder, versions, destination):
        collect_lines(report, sources, lines)
    if not lines:
        raise SystemExit(f"No JaCoCo source lines for {folder}")

    # Sonar imports source-file lines. Keep the original class and method reports intact.
    result = ET.Element("report", name=name)
    packages = {}
    for (package, filename), counters in sorted(lines.items()):
        if package not in packages:
            packages[package] = ET.SubElement(result, "package", name=package)
        source = ET.SubElement(packages[package], "sourcefile", name=filename)
        for number, counts in sorted(counters.items()):
            ET.SubElement(source, "line", nr=str(number), **counts)
    ET.ElementTree(result).write(destination, encoding="utf-8", xml_declaration=True)
    return destination


def configure():
    # Each shared root is indexed once, using its newest consuming target.
    roots = {}
    for version in TARGETS:
        verify_outputs(version, JAVA_ROOTS[version], OUTPUT / version / "main")
        for folder in JAVA_ROOTS[version]:
            roots[folder] = version

    tests = (OUTPUT / "26.3").resolve()
    settings = {
        "sonar.projectKey": PROJECT,
        "sonar.organization": "hiveko75",
        "sonar.sourceEncoding": "UTF-8",
        "sonar.sources": ".github",
        "sonar.tests": "experiments,tests",
        "sonar.test.inclusions": "experiments/**/*.java,tests/**/*.java,tests/**/*.py",
        "sonar.python.coverage.reportPaths": "build/sonar/python.xml",
        "sonar.java.test.binaries": ",".join(str((OUTPUT / v / suite).resolve())
                                             for v in TEST_TARGETS for suite in ("tests", "threads")),
        "sonar.java.source": "25",
        "sonar.java.binaries": str(tests / "main"),
        "sonar.java.test.libraries": ",".join([
            str(OUTPUT / "junit.jar"), str(OUTPUT / "mock/*.jar"),
            *(str(OUTPUT / v / "main") for v in TEST_TARGETS), (tests / "libraries").read_text()]),
        "sonar.python.version": "3.12",
    }
    names = []
    for folder, version in roots.items():
        name = Path(folder).name.replace(".", "_")
        names.append(name)
        out = (OUTPUT / version).resolve()
        java = "21" if version.startswith("1.") else "25"
        prefix = name + ".sonar."
        settings[prefix + "projectBaseDir"] = folder
        settings[prefix + "sources"] = "."
        settings[prefix + "java.source"] = java
        settings[prefix + "java.jdkHome"] = os.environ[f"JAVA_HOME_{java}_X64"]
        settings[prefix + "java.binaries"] = str(out / "main")
        settings[prefix + "java.libraries"] = (out / "libraries").read_text()
        consumers = [v for v in TEST_TARGETS if folder in JAVA_ROOTS[v]]
        if consumers:
            report = coverage_report(folder, name, consumers)
            settings[prefix + "coverage.jacoco.xmlReportPaths"] = str(report.resolve())
    settings["sonar.modules"] = ",".join(names)
    Path("sonar-project.properties").write_text("".join(f"{k}={v}\n" for k, v in settings.items()))
    (OUTPUT / "previous").write_text(latest()["key"])


def inventory():
    page = 1
    result = []
    while True:
        data = api("components/tree", component=PROJECT, qualifiers="FIL,UTS", ps=500, p=page)
        result.extend((c["language"], c["path"], c["qualifier"]) for c in data["components"]
                      if c.get("language") in LANGUAGES)
        if page * 500 >= data["paging"]["total"]:
            return sorted(result)
        page += 1


def verify():
    revision = os.environ["GITHUB_SHA"]
    previous = (OUTPUT / "previous").read_text()
    expected = sorted((lang, path, "UTS" if is_test(path) else "FIL")
                      for path in tracked_files() for lang in LANGUAGES if path.endswith("." + lang))
    for _ in range(60):
        analysis = latest()
        if analysis["key"] != previous and analysis.get("revision") == revision:
            actual = inventory()
            if latest()["key"] != analysis["key"]:
                raise SystemExit("Analysis changed during verification")
            if actual != expected or not expected:
                print("Missing:", sorted(set(expected) - set(actual)))
                print("Unexpected:", sorted(set(actual) - set(expected)))
                raise SystemExit(f"Inventory mismatch: {len(actual)} reported, {len(expected)} tracked")
            counts = []
            for lang, name in LANGUAGES.items():
                kinds = [kind for language, _, kind in actual if language == lang]
                counts.append(f"{len(kinds)} {name} files ({kinds.count('FIL')} source, {kinds.count('UTS')} test)")
            message = f"SonarQube analysis {analysis['key']} verified {' and '.join(counts)} at {revision}."
            print(message)
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as summary:
                print(message, file=summary)
            return
        time.sleep(10)
    raise SystemExit(f"No new SonarQube analysis for {revision} within ten minutes")


if __name__ == "__main__":
    {"configure": configure, "verify": verify}[sys.argv[1]]()
