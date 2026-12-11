#!/usr/bin/env python3
"""Copy the pinned HTML parser runtime sources into test-only Android/JVM source sets."""

from __future__ import annotations

import hashlib
import re
import shutil
import subprocess
import sys
from pathlib import Path

EXPECTED_REVISION = "67d4c9b2e1e149a24d7fdd561a9072cb418c6377"
EXPECTED_LICENSE_COUNTS = {"MIT": 48, "WHATWG": 2, "BSD-3-Clause": 2}

ROOT = Path(__file__).resolve().parents[3]
SOURCE_ROOT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else ROOT / ".native" / "htmlparser"
SOURCE_LIST = ROOT / "tools" / "native" / "htmlparser" / "source-files.txt"
NOTICE_FILE = ROOT / "tools" / "native" / "htmlparser" / "NOTICE.md"
ADAPTER_ROOT = ROOT / "tools" / "native" / "htmlparser" / "adapter"

JAVA_DESTINATIONS = [
    ROOT / "app" / "src" / "test" / "java",
    ROOT / "app" / "src" / "androidTest" / "java",
]
KOTLIN_DESTINATIONS = [
    ROOT / "app" / "src" / "test" / "kotlin" / "com" / "rain" / "browser" / "browser" / "engine" / "html",
    ROOT / "app" / "src" / "androidTest" / "kotlin" / "com" / "rain" / "browser" / "browser" / "engine" / "html",
]


PACKAGE_PATTERN = re.compile(r"^\s*package\s+([A-Za-z_$][\w.$]*)\s*;", re.MULTILINE)
IMPORT_PATTERN = re.compile(
    r"^\s*import\s+(?:static\s+)?([A-Za-z_$][\w.$]*)(?:\.\*)?\s*;",
    re.MULTILINE,
)
JDK_IMPORT_PREFIXES = (
    "java.",
    "javax.xml.",
    "org.xml.sax.",
    "org.w3c.dom.",
)

def fail(message: str) -> None:
    raise SystemExit(message)


def classify_license(relative_path: str, source: str) -> str:
    normalized = relative_path.replace("\\", "/")
    header = source[:12000].lower()
    if normalized.endswith("/NamedCharacters.java") or normalized.endswith("/NamedCharactersAccel.java"):
        if "license to use, reproduce and create derivative works" not in header:
            fail(f"Missing WHATWG notice in {relative_path}")
        return "WHATWG"
    if normalized.endswith("/Rewindable.java") or normalized.endswith("/RewindableInputStream.java"):
        if "redistribution and use in source and binary forms" not in header:
            fail(f"Missing BSD notice in {relative_path}")
        return "BSD-3-Clause"
    if "permission is hereby granted, free of charge" not in header:
        fail(f"Missing MIT notice in {relative_path}")
    return "MIT"



def audit_dependencies(relative_paths: list[str]) -> tuple[list[str], dict[str, int]]:
    package_names: set[str] = set()
    class_names: set[str] = set()
    sources: dict[str, str] = {}

    for relative_path in relative_paths:
        source = (SOURCE_ROOT / relative_path).read_text(encoding="utf-8")
        package_match = PACKAGE_PATTERN.search(source)
        if package_match is None:
            fail(f"Missing Java package declaration in {relative_path}")
        package_name = package_match.group(1)
        package_names.add(package_name)
        class_names.add(f"{package_name}.{Path(relative_path).stem}")
        sources[relative_path] = source

    rows: list[str] = []
    imported_names: set[str] = set()
    counts = {"internal": 0, "jdk": 0, "external": 0}
    for relative_path, source in sources.items():
        for imported in sorted(set(IMPORT_PATTERN.findall(source))):
            imported_names.add(imported)
            if imported.startswith("nu.validator.htmlparser."):
                parts = imported.split(".")
                resolved = None
                for end in range(len(parts), 2, -1):
                    candidate = ".".join(parts[:end])
                    if candidate in class_names or candidate in package_names:
                        resolved = candidate
                        break
                if resolved is None:
                    fail(f"Unresolved parser-internal import {imported} in {relative_path}")
                category = "internal"
            elif imported.startswith(JDK_IMPORT_PREFIXES):
                resolved = next(prefix for prefix in JDK_IMPORT_PREFIXES if imported.startswith(prefix))
                category = "jdk"
            else:
                counts["external"] += 1
                rows.append(f"{relative_path}\t{imported}\texternal\tUNREVIEWED")
                continue
            counts[category] += 1
            rows.append(f"{relative_path}\t{imported}\t{category}\t{resolved}")

    if counts["external"]:
        fail(f"HTML parser source subset contains {counts['external']} unreviewed external imports")

    gradle_text = (ROOT / "app" / "build.gradle.kts").read_text(encoding="utf-8")
    if re.search(r"validator\s*:\s*htmlparser|validator-htmlparser", gradle_text, re.IGNORECASE):
        fail("A separate validator/htmlparser Gradle runtime artifact was added.")

    counts["source_files"] = len(relative_paths)
    counts["import_edges"] = len(rows)
    counts["unique_imports"] = len(imported_names)
    return rows, counts


def main() -> None:
    if not SOURCE_ROOT.is_dir():
        fail(f"HTML parser checkout not found: {SOURCE_ROOT}")

    revision = subprocess.check_output(
        ["git", "rev-parse", "HEAD"], cwd=SOURCE_ROOT, text=True
    ).strip()
    if revision != EXPECTED_REVISION:
        fail(f"Unexpected HTML parser revision: {revision}")

    relative_paths = [
        line.strip()
        for line in SOURCE_LIST.read_text(encoding="utf-8").splitlines()
        if line.strip() and not line.lstrip().startswith("#")
    ]
    if len(relative_paths) != 52:
        fail(f"Expected exactly 52 parser core and encoding Java files, found {len(relative_paths)}")

    counts = {key: 0 for key in EXPECTED_LICENSE_COUNTS}
    manifest_rows = []

    # Remove stale upstream files from older source inventories before staging
    # the reviewed subset into the test-only source sets.
    for destination_root in JAVA_DESTINATIONS:
        parser_root = destination_root / "nu" / "validator" / "htmlparser"
        if parser_root.exists():
            shutil.rmtree(parser_root)

    for relative_path in relative_paths:
        source_path = SOURCE_ROOT / relative_path
        if not source_path.is_file():
            fail(f"Missing pinned source file: {relative_path}")

        source_text = source_path.read_text(encoding="utf-8")
        license_name = classify_license(relative_path, source_text)
        counts[license_name] += 1
        digest = hashlib.sha256(source_path.read_bytes()).hexdigest()
        manifest_rows.append(f"{relative_path}\t{digest}\t{license_name}")

        for destination_root in JAVA_DESTINATIONS:
            destination = destination_root / relative_path.removeprefix("src/")
            destination.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(source_path, destination)

    if counts != EXPECTED_LICENSE_COUNTS:
        fail(f"Per-file license counts differ from reviewed inventory: {counts}")

    adapter_files = [
        "RainHtmlTreeBuilder.kt",
        "RainHtmlParser.kt",
    ]
    for destination_root in KOTLIN_DESTINATIONS:
        destination_root.mkdir(parents=True, exist_ok=True)
        for filename in adapter_files:
            shutil.copy2(ADAPTER_ROOT / filename, destination_root / filename)

    test_files = [
        "RainHtmlParserTest.kt",
        "Html5libTreeConstructionTest.kt",
        "Html5libEncodingTest.kt",
        "Html5libTokenizerTest.kt",
    ]
    for filename in test_files:
        shutil.copy2(ADAPTER_ROOT / filename, KOTLIN_DESTINATIONS[0] / filename)

    test_resources = ROOT / "app" / "src" / "test" / "resources" / "third-party" / "htmlparser"
    android_assets = ROOT / "app" / "src" / "androidTest" / "assets" / "third-party" / "htmlparser"
    for destination in (test_resources, android_assets):
        destination.mkdir(parents=True, exist_ok=True)
        shutil.copy2(SOURCE_ROOT / "LICENSE.txt", destination / "LICENSE.txt")
        shutil.copy2(NOTICE_FILE, destination / "NOTICE.md")

    output = ROOT / "app" / "build" / "outputs" / "htmlparser"
    output.mkdir(parents=True, exist_ok=True)
    dependency_rows, dependency_counts = audit_dependencies(relative_paths)
    license_hash = hashlib.sha256((SOURCE_ROOT / "LICENSE.txt").read_bytes()).hexdigest()
    notice_hash = hashlib.sha256(NOTICE_FILE.read_bytes()).hexdigest()
    (output / "dependency-manifest.tsv").write_text(
        "source\timport\tcategory\tresolved_to\n" + "\n".join(dependency_rows) + "\n",
        encoding="utf-8",
    )
    (output / "dependency-summary.txt").write_text(
        f"source_files={dependency_counts['source_files']}\n"
        f"import_edges={dependency_counts['import_edges']}\n"
        f"unique_imports={dependency_counts['unique_imports']}\n"
        f"internal_parser_imports={dependency_counts['internal']}\n"
        f"jdk_platform_imports={dependency_counts['jdk']}\n"
        f"unreviewed_external_imports={dependency_counts['external']}\n"
        "external_gradle_htmlparser_artifact=none\n"
        f"upstream_license_sha256={license_hash}\n"
        f"notice_sha256={notice_hash}\n",
        encoding="utf-8",
    )
    (output / "source-manifest.tsv").write_text(
        "path\tsha256\tlicense\n" + "\n".join(manifest_rows) + "\n",
        encoding="utf-8",
    )
    (output / "summary.txt").write_text(
        f"repository=validator/htmlparser\nrevision={revision}\n"
        f"java_files={len(relative_paths)}\nlicense_counts={counts}\n"
        "destination=app test and androidTest source sets only\n"
        "runtime_source_imports=JDK/SAX plus reviewed parser-internal packages only\n",
        encoding="utf-8",
    )

    print(f"Prepared {len(relative_paths)} pinned parser sources: {counts}")


if __name__ == "__main__":
    main()
