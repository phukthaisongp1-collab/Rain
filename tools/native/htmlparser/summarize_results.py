#!/usr/bin/env python3
"""Extract html5lib differential counters from Gradle's JUnit XML reports."""
from __future__ import annotations
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
RESULTS = ROOT / "app" / "build" / "outputs" / "htmlparser" / "html5lib-results.txt"
REPORTS = ROOT / "app" / "build" / "test-results" / "testDebugUnitTest"
TESTS = {
    "tree-construction": "TEST-com.rain.browser.browser.engine.html.Html5libTreeConstructionTest.xml",
    "tokenizer": "TEST-com.rain.browser.browser.engine.html.Html5libTokenizerTest.xml",
    "encoding": "TEST-com.rain.browser.browser.engine.html.Html5libEncodingTest.xml",
}
SUMMARY_PATTERN = re.compile(
    r"html5lib (tree-construction|tokenizer|encoding): passed=(\d+) failed=(\d+) skipped=(\d+)(?: files=(\d+))?"
)


def main() -> None:
    output = []
    failures = []
    for name, filename in TESTS.items():
        path = REPORTS / filename
        if not path.is_file():
            failures.append(f"Missing JUnit report: {path}")
            continue
        root = ET.parse(path).getroot()
        junit_failures = int(root.attrib.get("failures", "0")) + int(root.attrib.get("errors", "0"))
        system_out = "\n".join(
            element.text or ""
            for element in root.iter()
            if element.tag.endswith("system-out")
        )
        matches = [match for match in SUMMARY_PATTERN.finditer(system_out) if match.group(1) == name]
        if not matches:
            failures.append(f"Missing html5lib {name} counters in {filename}")
            continue
        _, passed, failed, skipped, files = matches[-1].groups()
        record = (
            f"{name}: passed={passed} failed={failed} skipped={skipped} "
            f"files={files or 'not-reported'} junit_failures={junit_failures}"
        )
        output.append(record)
        if int(failed) != 0 or junit_failures != 0 or int(passed) == 0:
            failures.append(record)

    RESULTS.parent.mkdir(parents=True, exist_ok=True)
    RESULTS.write_text("\n".join(output + failures) + "\n", encoding="utf-8")
    if failures:
        raise SystemExit("html5lib differential result verification failed: " + "; ".join(failures))
    if len(output) != len(TESTS):
        raise SystemExit("Expected counters for all three html5lib differential suites.")
    print("\n".join(output))


if __name__ == "__main__":
    main()
