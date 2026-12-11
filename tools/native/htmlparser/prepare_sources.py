#!/usr/bin/env python3
"""Copy the pinned HTML parser runtime sources into test-only Android/JVM source sets."""

from __future__ import annotations

import hashlib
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
    (output / "source-manifest.tsv").write_text(
        "path\tsha256\tlicense\n" + "\n".join(manifest_rows) + "\n",
        encoding="utf-8",
    )
    (output / "summary.txt").write_text(
        f"repository=validator/htmlparser\nrevision={revision}\n"
        f"java_files={len(relative_paths)}\nlicense_counts={counts}\n"
        "destination=app test and androidTest source sets only\n",
        encoding="utf-8",
    )

    print(f"Prepared {len(relative_paths)} pinned parser sources: {counts}")


if __name__ == "__main__":
    main()
