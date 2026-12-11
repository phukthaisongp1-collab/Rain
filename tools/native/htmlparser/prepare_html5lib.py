#!/usr/bin/env python3
"""Copy the pinned html5lib tokenizer/tree-construction/encoding corpus to JVM test resources."""

from __future__ import annotations

import hashlib
import shutil
import subprocess
import sys
from pathlib import Path

EXPECTED_REVISION = "e4463205ac3c4500e1379103daadfdcfe5e33af5"
ROOT = Path(__file__).resolve().parents[3]
CORPUS_ROOT = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else ROOT / ".native" / "html5lib-tests"
DESTINATION = ROOT / "app" / "src" / "test" / "resources" / "html5lib-tests"

def fail(message: str) -> None:
    raise SystemExit(message)

def main() -> None:
    if not CORPUS_ROOT.is_dir():
        fail(f"html5lib-tests checkout not found: {CORPUS_ROOT}")
    revision = subprocess.check_output(
        ["git", "rev-parse", "HEAD"], cwd=CORPUS_ROOT, text=True
    ).strip()
    if revision != EXPECTED_REVISION:
        fail(f"Unexpected html5lib-tests revision: {revision}")

    selected: list[str] = []
    for folder, suffix in (
        ("tree-construction", ".dat"),
        ("tokenizer", ".test"),
        ("encoding", ".dat"),
    ):
        for source in sorted((CORPUS_ROOT / folder).rglob(f"*{suffix}")):
            relative = source.relative_to(CORPUS_ROOT)
            if "scripted" in relative.parts:
                continue
            selected.append(relative.as_posix())

    counts = {
        "tree-construction": sum(x.startswith("tree-construction/") for x in selected),
        "tokenizer": sum(x.startswith("tokenizer/") for x in selected),
        "encoding": sum(x.startswith("encoding/") for x in selected),
    }
    expected = {"tree-construction": 56, "tokenizer": 14, "encoding": 4}
    if counts != expected:
        fail(f"Unexpected html5lib corpus inventory: {counts}")

    if DESTINATION.exists():
        shutil.rmtree(DESTINATION)
    DESTINATION.mkdir(parents=True)

    rows = []
    for relative in selected:
        source = CORPUS_ROOT / relative
        destination = DESTINATION / relative
        destination.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(source, destination)
        digest = hashlib.sha256(source.read_bytes()).hexdigest()
        rows.append(f"{relative}\t{digest}")

    license_destination = ROOT / "app" / "src" / "test" / "resources" / "third-party" / "html5lib-tests"
    license_destination.mkdir(parents=True, exist_ok=True)
    shutil.copy2(CORPUS_ROOT / "LICENSE", license_destination / "LICENSE")

    (DESTINATION / "index.txt").write_text(
        f"repository=html5lib/html5lib-tests\nrevision={revision}\n"
        f"counts={counts}\n" + "\n".join(selected) + "\n",
        encoding="utf-8",
    )
    output = ROOT / "app" / "build" / "outputs" / "htmlparser"
    output.mkdir(parents=True, exist_ok=True)
    (output / "html5lib-manifest.tsv").write_text(
        "path\tsha256\n" + "\n".join(rows) + "\n", encoding="utf-8"
    )
    (output / "html5lib-summary.txt").write_text(
        f"repository=html5lib/html5lib-tests\nrevision={revision}\ncounts={counts}\n",
        encoding="utf-8",
    )
    print(f"Prepared pinned html5lib corpus: {counts}")

if __name__ == "__main__":
    main()
