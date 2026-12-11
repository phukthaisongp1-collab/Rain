#!/usr/bin/env python3
"""Generate source, license and dependency evidence for the pinned SpiderMonkey Android build."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path

LICENSE_FILES = ("LICENSE", "LICENSE.txt", "LICENSE.md", "COPYING", "LICENSE_1_0.txt")
FORBIDDEN_PACKAGES = {"glean", "firefox-on-glean", "gecko", "libxul"}


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def classify_license_text(value: str) -> str:
    normalized = re.sub(r"\s+", " ", value.lower())
    if "mozilla public" in normalized and "license" in normalized and "2.0" in normalized:
        return "MPL-2.0"
    if "unicode license v3" in normalized or "unicode-3.0" in normalized:
        return "Unicode-3.0"
    if "boost software license" in normalized and "1.0" in normalized:
        return "BSL-1.0"
    if "apache license" in normalized or "apache-2.0" in normalized:
        return "Apache-2.0"
    if "mit license" in normalized or "permission is hereby granted, free of charge" in normalized:
        return "MIT"
    if "redistribution and use in source and binary forms" in normalized:
        return "BSD"
    if "isc license" in normalized:
        return "ISC"
    if "unlicense" in normalized and "public domain" in normalized:
        return "Unlicense"
    return ""


def classify_source_license(path: Path, source_root: Path, object_root: Path) -> dict:
    try:
        relative = path.relative_to(source_root).as_posix()
    except ValueError:
        relative = path.as_posix()

    try:
        path.relative_to(object_root)
        return {
            "license": "GENERATED/REVIEW",
            "evidence": "generated-object-directory",
            "license_file": "",
            "license_file_sha256": "",
        }
    except ValueError:
        pass

    if relative.startswith("obj-rain-insee/"):
        return {
            "license": "GENERATED/REVIEW",
            "evidence": "generated-object-directory",
            "license_file": "",
            "license_file_sha256": "",
        }

    try:
        header_text = "\n".join(path.read_text(encoding="utf-8", errors="replace").splitlines()[:100])
    except OSError:
        return {
            "license": "UNREADABLE",
            "evidence": "source-header-unreadable",
            "license_file": "",
            "license_file_sha256": "",
        }

    header_license = classify_license_text(header_text)
    if header_license:
        return {
            "license": header_license,
            "evidence": "source-header",
            "license_file": "",
            "license_file_sha256": "",
        }

    # Third-party code must be tied to its own license or explicit source header;
    # do not inherit Mozilla's repository-level licensing by assumption.
    for parent in path.parents:
        if parent == source_root.parent:
            break
        for candidate_name in LICENSE_FILES:
            candidate = parent / candidate_name
            if not candidate.is_file():
                continue
            try:
                license_text = candidate.read_text(encoding="utf-8", errors="replace")
            except OSError:
                continue
            license_value = classify_license_text(license_text)
            if license_value:
                return {
                    "license": license_value,
                    "evidence": "ancestor-license-file",
                    "license_file": candidate.relative_to(source_root).as_posix(),
                    "license_file_sha256": sha256_file(candidate),
                }

    if relative.startswith("config/external/nspr/") and path.name in {"_pl_bld.h", "_pr_bld.h"}:
        return {
            "license": "GENERATED/REVIEW",
            "evidence": "generated-nspr-config-header",
            "license_file": "",
            "license_file_sha256": "",
        }

    return {
        "license": "UNKNOWN/REVIEW",
        "evidence": "no-license-header-or-nearby-license-file",
        "license_file": "",
        "license_file_sha256": "",
    }


def relative_path(path: Path, source_root: Path, object_root: Path) -> str:
    try:
        return "source/" + path.relative_to(source_root).as_posix()
    except ValueError:
        pass
    try:
        return "generated/" + path.relative_to(object_root).as_posix()
    except ValueError:
        return path.as_posix()


def write_compile_manifest(source_root: Path, object_root: Path, output: Path) -> dict:
    candidates = [
        object_root / "compile_commands.json",
        source_root / "compile_commands.json",
    ]
    compile_db = next((item for item in candidates if item.is_file()), None)
    if compile_db is None:
        found = list(object_root.glob("**/compile_commands.json"))
        compile_db = found[0] if found else None
    if compile_db is None:
        raise RuntimeError("compile_commands.json was not generated by the Mozilla CompileDB backend")

    entries = json.loads(compile_db.read_text(encoding="utf-8"))
    records = {}
    for entry in entries:
        source = Path(entry["file"])
        if not source.is_absolute():
            source = Path(entry.get("directory", source_root)) / source
        source = source.resolve()
        if not source.is_file():
            continue
        license_info = classify_source_license(source, source_root, object_root)
        records[source.as_posix()] = {
            "path": relative_path(source, source_root, object_root),
            "sha256": sha256_file(source),
            "license_header": license_info["license"],
            "license_evidence": license_info["evidence"],
            "license_file": license_info["license_file"],
            "license_file_sha256": license_info["license_file_sha256"],
        }

    manifest_path = output / "insee-compiled-sources.tsv"
    with manifest_path.open("w", encoding="utf-8") as stream:
        stream.write("path\tsha256\tlicense\tlicense_evidence\tlicense_file\tlicense_file_sha256\n")
        for record in sorted(records.values(), key=lambda item: item["path"]):
            stream.write(
                f'{record["path"]}\t{record["sha256"]}\t{record["license_header"]}\t'
                f'{record["license_evidence"]}\t{record["license_file"]}\t'
                f'{record["license_file_sha256"]}\n'
            )

    license_counts = {}
    for record in records.values():
        license_counts[record["license_header"]] = license_counts.get(record["license_header"], 0) + 1

    return {
        "compile_database": relative_path(compile_db.resolve(), source_root, object_root),
        "compiled_source_count": len(records),
        "unknown_or_review_source_count": sum(
            item["license_header"] in {"UNKNOWN/REVIEW", "GENERATED/REVIEW", "UNREADABLE"}
            for item in records.values()
        ),
        "unknown_source_count": sum(
            item["license_header"] in {"UNKNOWN/REVIEW", "UNREADABLE"}
            for item in records.values()
        ),
        "generated_source_count": sum(
            item["license_header"] == "GENERATED/REVIEW" for item in records.values()
        ),
        "license_distribution": dict(sorted(license_counts.items())),
    }


def resolve_package_license(package: dict) -> dict:
    license_value = package.get("license")
    license_file = package.get("license_file")
    if license_value:
        return {
            "license": license_value,
            "license_source": "cargo-license-expression",
            "license_file": Path(license_file).name if license_file else "",
            "license_file_sha256": "",
        }

    if license_file:
        license_path = Path(license_file)
        if not license_path.is_absolute():
            license_path = Path(package["manifest_path"]).parent / license_path
        if license_path.is_file():
            try:
                license_text = license_path.read_text(encoding="utf-8", errors="replace")
                classified = classify_license_text(license_text)
            except OSError:
                classified = ""
            return {
                "license": classified or "LICENSE-FILE/REVIEW",
                "license_source": "cargo-license-file",
                "license_file": license_path.name,
                "license_file_sha256": sha256_file(license_path),
            }

    return {
        "license": "UNDECLARED/REVIEW",
        "license_source": "missing-cargo-license-metadata",
        "license_file": "",
        "license_file_sha256": "",
    }


def write_cargo_manifest(source_root: Path, output: Path) -> dict:
    command = [
        "cargo",
        "metadata",
        "--locked",
        "--format-version",
        "1",
        "--filter-platform",
        "aarch64-linux-android",
        "--manifest-path",
        str(source_root / "js/src/rust/Cargo.toml"),
    ]
    result = subprocess.run(
        command,
        cwd=source_root,
        check=True,
        capture_output=True,
        text=True,
    )
    metadata = json.loads(result.stdout)
    packages = {package["id"]: package for package in metadata["packages"]}
    nodes = {node["id"]: node for node in metadata["resolve"]["nodes"]}

    roots = [
        package_id
        for package_id, package in packages.items()
        if package["name"] == "jsrust"
    ]
    if len(roots) != 1:
        raise RuntimeError(f"Expected one jsrust package root, found {len(roots)}")

    visited = set()
    pending = [roots[0]]
    while pending:
        package_id = pending.pop()
        if package_id in visited:
            continue
        visited.add(package_id)
        node = nodes.get(package_id)
        if node is None:
            continue
        pending.extend(dependency["pkg"] for dependency in node["deps"])

    records = []
    for package_id in visited:
        package = packages[package_id]
        license_info = resolve_package_license(package)
        records.append({
            "name": package["name"],
            "version": package["version"],
            "license": license_info["license"],
            "license_source": license_info["license_source"],
            "license_file": license_info["license_file"],
            "license_file_sha256": license_info["license_file_sha256"],
            "source": package.get("source") or "workspace",
        })

    records.sort(key=lambda item: (item["name"], item["version"]))
    manifest_path = output / "insee-rust-dependencies.tsv"
    with manifest_path.open("w", encoding="utf-8") as stream:
        stream.write("name\tversion\tlicense\tlicense_source\tlicense_file\tlicense_file_sha256\tsource\n")
        for record in records:
            stream.write(
                f'{record["name"]}\t{record["version"]}\t{record["license"]}\t'
                f'{record["license_source"]}\t{record["license_file"]}\t'
                f'{record["license_file_sha256"]}\t{record["source"]}\n'
            )

    forbidden = sorted(
        record["name"]
        for record in records
        if record["name"].lower() in FORBIDDEN_PACKAGES
        or record["name"].lower().startswith("glean-")
    )
    undeclared = sum(record["license"] == "UNDECLARED/REVIEW" for record in records)
    license_file_review = sum(record["license"] == "LICENSE-FILE/REVIEW" for record in records)
    if forbidden:
        raise RuntimeError(
            "Forbidden Gecko/Glean crates entered the jsrust dependency closure: "
            + ", ".join(forbidden)
        )

    return {
        "rust_dependency_count": len(records),
        "undeclared_license_count": undeclared,
        "license_file_review_count": license_file_review,
        "license_file_declared_count": sum(
            record["license_source"] == "cargo-license-file" for record in records
        ),
        "telemetry_or_gecko_crates_in_jsrust_closure": forbidden,
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mozilla-src", required=True, type=Path)
    parser.add_argument("--object-dir", required=True, type=Path)
    parser.add_argument("--output-dir", required=True, type=Path)
    args = parser.parse_args()

    source_root = args.mozilla_src.resolve()
    object_root = args.object_dir.resolve()
    output = args.output_dir.resolve()
    output.mkdir(parents=True, exist_ok=True)

    compile_summary = write_compile_manifest(source_root, object_root, output)
    cargo_summary = write_cargo_manifest(source_root, output)
    summary = {
        "mozilla_source": str(source_root),
        "object_dir": str(object_root),
        "target": "aarch64-linux-android",
        "compile": compile_summary,
        "cargo": cargo_summary,
        "note": (
            "License classification uses source headers and nearby license files; "
            "generated and unresolved files remain review items. This is technical "
            "evidence for review, not a legal conclusion."
        ),
    }
    (output / "insee-source-dependency-summary.json").write_text(
        json.dumps(summary, indent=2) + "\n",
        encoding="utf-8",
    )
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
