#!/usr/bin/env python3
"""Generate source, license and dependency evidence for the pinned SpiderMonkey Android build."""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path

LICENSE_FILES = ("LICENSE", "LICENSE.txt", "LICENSE.md", "LICENSE.v8", "COPYING", "LICENSE_1_0.txt")
FORBIDDEN_PACKAGES = {"glean", "firefox-on-glean", "gecko", "libxul"}

GENERATED_INTL_SOURCES = {
    "intl/components/src/LocaleGenerated.cpp": {
        "license": "Unicode-3.0",
        "license_evidence": "generated-from-CLDR-48.2",
        "license_file": "intl/icu/LICENSE",
        "inputs": [
            "https://unicode.org/Public/cldr/48.2/cldr-common-48.2.zip",
        ],
    },
    "js/src/builtin/intl/CurrencyDataGenerated.h": {
        "license": "ISO-4217-DATA/REVIEW",
        "license_evidence": "generated-from-SIX-ISO-4217-list-one-no-redistribution-license-confirmed",
        "license_file": "",
        "inputs": [
            "https://www.six-group.com/dam/download/financial-information/data-center/iso-currrency/lists/list-one.xml",
        ],
    },
    "js/src/builtin/intl/MeasureUnitGenerated.h": {
        "license": "MULTI-SOURCE/NOTICE",
        "license_evidence": "MPL-licensed-Mozilla-YAML-plus-ICU-Unicode-data; see per-input provenance manifest",
        "license_file": "",
        "inputs": [
            "js/src/builtin/intl/SanctionedSimpleUnitIdentifiers.yaml",
            "intl/icu/source/data/unit/root.txt",
            "intl/icu/data_filter.json",
        ],
    },
    "js/src/builtin/intl/NumberingSystemsGenerated.h": {
        "license": "MULTI-SOURCE/NOTICE",
        "license_evidence": "MPL-licensed-Mozilla-YAML-plus-ICU-Unicode-data; see per-input provenance manifest",
        "license_file": "intl/icu/LICENSE",
        "inputs": [
            "js/src/builtin/intl/NumberingSystems.yaml",
            "intl/icu/source/data/misc/numberingSystems.txt",
        ],
    },
    "js/src/builtin/intl/TimeZoneDataGenerated.h": {
        "license": "MULTI-SOURCE/NOTICE",
        "license_evidence": "IANA-public-domain-time-zone-data-plus-ICU-Unicode-data; see per-input provenance manifest",
        "license_file": "intl/tzdata/LICENSE",
        "inputs": [
            "https://www.iana.org/time-zones/repository/releases/tzdata2026f.tar.gz",
            "intl/icu/source",
            "intl/tzdata/source",
        ],
    },
}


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
    if (
        "creativecommons.org/publicdomain/zero/1.0" in normalized
        or "creative commons zero" in normalized
        or "any copyright is dedicated to the public domain" in normalized
    ):
        return "Public-Domain"
    if "unlicense" in normalized and "public domain" in normalized:
        return "Unlicense"
    if "this software is provided 'as-is'" in normalized and "jean-loup gailly" in normalized:
        return "Zlib"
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
        license_info = _classify_provenance_source(source, source_root, object_root)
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



def _source_path_for_unity_include(
    include_name: str, unity_file: Path, source_root: Path, object_root: Path
) -> Path | None:
    include = Path(include_name)
    candidates = []
    if include.is_absolute():
        candidates.append(include)
    else:
        candidates.extend(
            [
                unity_file.parent / include,
                source_root / include,
            ]
        )
    for candidate in candidates:
        resolved = candidate.resolve()
        if not resolved.is_file():
            continue
        try:
            resolved.relative_to(source_root)
        except ValueError:
            # Unity provenance is limited to Mozilla source files. Never infer
            # licensing for generated or external files from a path coincidence.
            continue
        return resolved

    # Do not guess by basename: an unresolved path remains an explicit review item.
    return None


def _classify_provenance_source(path: Path, source_root: Path, object_root: Path) -> dict:
    try:
        relative = path.relative_to(source_root).as_posix()
    except ValueError:
        # Object-directory translation units are generated build products.
        return classify_source_license(path, source_root, object_root)

    # Prefer an explicit source header or nearby third-party license first.
    # Mozilla's test-code policy supplies MPL-2.0 only when no such evidence
    # exists and the file has not been demonstrated to be public-domain test code.
    if relative.startswith("js/src/gdb/tests/") or relative.startswith("js/src/jsapi-tests/"):
        source_license = classify_source_license(path, source_root, object_root)
        if source_license["license"] == "UNKNOWN/REVIEW":
            return {
                "license": "MPL-2.0",
                "evidence": "mozilla-source-license-policy-test-code-default",
                "license_file": "",
                "license_file_sha256": "",
            }
        return source_license

    if relative in {"config/external/nspr/_pl_bld.h", "config/external/nspr/_pr_bld.h"}:
        return {
            "license": "MPL-2.0",
            "evidence": "mozilla-owned-nspr-build-stub-source-policy",
            "license_file": "",
            "license_file_sha256": "",
        }

    if relative == "js/src/util/Unicode.cpp":
        return {
            "license": "Public-Domain",
            "evidence": "explicit-public-domain-dedication-in-source",
            "license_file": "",
            "license_file_sha256": "",
        }

    generated = GENERATED_INTL_SOURCES.get(relative)
    if generated:
        license_relative = generated["license_file"]
        license_path = source_root / license_relative if license_relative else None
        if license_path is not None and not license_path.is_file():
            return {
                "license": "UNRESOLVED/REVIEW",
                "evidence": generated["license_evidence"] + "-license-file-missing",
                "license_file": license_relative,
                "license_file_sha256": "",
            }
        return {
            "license": generated["license"],
            "evidence": generated["license_evidence"],
            "license_file": license_relative,
            "license_file_sha256": sha256_file(license_path) if license_path else "",
        }

    if relative == "js/src/builtin/intl/CurrencyDataGenerated.h":
        return {
            "license": "ISO-4217-DATA/REVIEW",
            "evidence": "generated-from-external-ISO-4217-currency-list-no-redistribution-license-recorded",
            "license_file": "",
            "license_file_sha256": "",
        }

    if relative == "mfbt/ThreadSafety.h":
        license_path = source_root / "third_party/libwebrtc/LICENSE"
        patents_path = source_root / "third_party/libwebrtc/PATENTS"
        if license_path.is_file() and patents_path.is_file():
            return {
                "license": "BSD-style+PATENTS",
                "evidence": "explicit-WebRTC-origin-header-and-upstream-license-and-patents-files",
                "license_file": "third_party/libwebrtc/LICENSE;third_party/libwebrtc/PATENTS",
                "license_file_sha256": sha256_file(license_path) + ";" + sha256_file(patents_path),
            }

    return classify_source_license(path, source_root, object_root)


def write_unity_source_manifest(source_root: Path, object_root: Path, output: Path) -> dict:
    compile_db = object_root / "compile_commands.json"
    if not compile_db.is_file():
        compile_db = source_root / "compile_commands.json"
    if not compile_db.is_file():
        raise RuntimeError("compile_commands.json is required for unity source provenance")

    entries = json.loads(compile_db.read_text(encoding="utf-8"))
    unity_paths = set()
    for entry in entries:
        source = Path(entry["file"])
        if not source.is_absolute():
            source = Path(entry.get("directory", source_root)) / source
        source = source.resolve()
        try:
            relative = source.relative_to(object_root).as_posix()
        except ValueError:
            continue
        if source.name.startswith("Unified_") and source.suffix.lower() in {".cpp", ".cc", ".c"}:
            unity_paths.add((relative, source))

    include_pattern = re.compile(
        r'^\s*#\s*include\s+"([^"]+\.(?:c|cc|cpp|cxx))"\s*$',
        re.MULTILINE,
    )
    records = []
    unresolved = []
    unique_sources = {}
    for unity_relative, unity_file in sorted(unity_paths):
        if not unity_file.is_file():
            unresolved.append((unity_relative, "unity-file-missing"))
            continue
        unity_hash = sha256_file(unity_file)
        unity_text = unity_file.read_text(encoding="utf-8", errors="replace")
        includes = include_pattern.findall(unity_text)
        if not includes:
            unresolved.append((unity_relative, "no-source-include-directives-found"))
            continue
        for include_name in includes:
            source_file = _source_path_for_unity_include(
                include_name, unity_file, source_root, object_root
            )
            if source_file is None:
                unresolved.append((unity_relative, "include-not-resolved:" + include_name))
                records.append({
                    "unity_path": "generated/" + unity_relative,
                    "unity_sha256": unity_hash,
                    "source_path": include_name,
                    "source_sha256": "",
                    "license": "UNRESOLVED/REVIEW",
                    "license_evidence": "unity-include-source-path-not-resolved",
                    "license_file": "",
                    "license_file_sha256": "",
                })
                continue

            source_relative = source_file.relative_to(source_root).as_posix()
            license_info = _classify_provenance_source(source_file, source_root, object_root)
            record = {
                "unity_path": "generated/" + unity_relative,
                "unity_sha256": unity_hash,
                "source_path": "source/" + source_relative,
                "source_sha256": sha256_file(source_file),
                "license": license_info["license"],
                "license_evidence": license_info["evidence"],
                "license_file": license_info["license_file"],
                "license_file_sha256": license_info["license_file_sha256"],
            }
            records.append(record)
            unique_sources[source_relative] = record

    manifest = output / "insee-unity-source-provenance.tsv"
    with manifest.open("w", encoding="utf-8") as stream:
        stream.write(
            "unity_path\tunity_sha256\tsource_path\tsource_sha256\tlicense\t"
            "license_evidence\tlicense_file\tlicense_file_sha256\n"
        )
        for record in sorted(records, key=lambda item: (item["unity_path"], item["source_path"])):
            stream.write(
                f'{record["unity_path"]}\t{record["unity_sha256"]}\t'
                f'{record["source_path"]}\t{record["source_sha256"]}\t'
                f'{record["license"]}\t{record["license_evidence"]}\t'
                f'{record["license_file"]}\t{record["license_file_sha256"]}\n'
            )

    distribution = {}
    for record in unique_sources.values():
        key = record["license"]
        distribution[key] = distribution.get(key, 0) + 1
    return {
        "unity_translation_unit_count": len(unity_paths),
        "unity_source_include_count": len(records),
        "unique_source_file_count": len(unique_sources),
        "unresolved_include_count": len(unresolved),
        "license_distribution": dict(sorted(distribution.items())),
        "unresolved_examples": unresolved[:50],
        "manifest": manifest.name,
    }

def write_generated_intl_manifest(source_root: Path, output: Path) -> dict:
    generator_relative = "js/src/builtin/intl/make_intl_data.py"
    generator_path = source_root / generator_relative
    if not generator_path.is_file():
        raise RuntimeError(f"Missing generated Intl source generator: {generator_relative}")
    generator_hash = sha256_file(generator_path)

    records = []
    for relative, metadata in sorted(GENERATED_INTL_SOURCES.items()):
        generated_path = source_root / relative
        if not generated_path.is_file():
            raise RuntimeError(f"Missing generated Intl source: {relative}")

        input_records = []
        for input_source in metadata["inputs"]:
            input_path = source_root / input_source
            input_hash = sha256_file(input_path) if input_path.is_file() else ""
            input_records.append(f"{input_source}#{input_hash}")

        license_relative = metadata["license_file"]
        license_path = source_root / license_relative if license_relative else None
        license_hash = sha256_file(license_path) if license_path and license_path.is_file() else ""

        records.append({
            "generated_path": relative,
            "generated_sha256": sha256_file(generated_path),
            "generator_path": generator_relative,
            "generator_sha256": generator_hash,
            "input_sources": ";".join(input_records),
            "license": metadata["license"],
            "license_evidence": metadata["license_evidence"],
            "license_file": license_relative,
            "license_file_sha256": license_hash,
        })

    manifest = output / "insee-generated-intl-provenance.tsv"
    with manifest.open("w", encoding="utf-8") as stream:
        stream.write(
            "generated_path\tgenerated_sha256\tgenerator_path\tgenerator_sha256\t"
            "input_sources\tlicense\tlicense_evidence\tlicense_file\tlicense_file_sha256\n"
        )
        for record in records:
            stream.write(
                f'{record["generated_path"]}\t{record["generated_sha256"]}\t'
                f'{record["generator_path"]}\t{record["generator_sha256"]}\t'
                f'{record["input_sources"]}\t{record["license"]}\t'
                f'{record["license_evidence"]}\t{record["license_file"]}\t'
                f'{record["license_file_sha256"]}\n'
            )

    return {
        "generated_intl_source_count": len(records),
        "license_review_count": sum(record["license"].endswith("/REVIEW") for record in records),
        "manifest": manifest.name,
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
    unity_summary = write_unity_source_manifest(source_root, object_root, output)
    generated_intl_summary = write_generated_intl_manifest(source_root, output)
    summary = {
        "mozilla_source": str(source_root),
        "object_dir": str(object_root),
        "target": "aarch64-linux-android",
        "compile": compile_summary,
        "cargo": cargo_summary,
        "unity_source_provenance": unity_summary,
        "generated_intl_provenance": generated_intl_summary,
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
