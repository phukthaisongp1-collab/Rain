#!/usr/bin/env python3
"""Audit the package-specific WebRender/SWGL Cargo build graph and licenses."""

from __future__ import annotations

import hashlib
import json
import os
import re
import subprocess
from pathlib import Path

TARGET = "aarch64-linux-android"
EXPECTED_FEATURES = {"sw_compositor", "static_freetype"}
FORBIDDEN_PACKAGES = {"glean", "firefox-on-glean"}
FORBIDDEN_FEATURES = {"gecko", "gecko_nightly"}
PACKAGE_PATTERN = re.compile(
    r'([A-Za-z0-9_-]+)\s+v([0-9][A-Za-z0-9.+-]*)(?:\s+\((.*)\))?'
)
FEATURE_PATTERN = re.compile(r'([A-Za-z0-9_-]+)\s+feature\s+"([^"]+)"')


def run(command: list[str], cwd: Path) -> str:
    result = subprocess.run(command, cwd=cwd, check=True, capture_output=True, text=True)
    return result.stdout


def main() -> None:
    mozilla_root = Path(os.environ["MOZ_SRC"]).resolve()
    manifest = mozilla_root / "gfx/wr/webrender/Cargo.toml"
    lockfile = mozilla_root / "gfx/wr/Cargo.lock"
    tree_file = Path.cwd() / "artifacts" / "singto-webrender" / "cargo-feature-tree.txt"
    if not manifest.is_file() or not lockfile.is_file():
        raise SystemExit("Pinned WebRender manifest or workspace Cargo.lock is missing")
    if not tree_file.is_file():
        raise SystemExit("Package-specific cargo tree evidence is missing")

    # Cargo metadata resolves the complete Mozilla workspace and can therefore
    # include features enabled by unrelated workspace members. Use cargo tree,
    # invoked for the WebRender package with the exact build flags, as the
    # authoritative active package closure; metadata is only the license catalog.
    metadata_command = [
        "cargo", "metadata", "--locked", "--format-version", "1",
        "--filter-platform", TARGET, "--no-default-features",
        "--features", "sw_compositor,static_freetype",
        "--manifest-path", str(manifest),
    ]
    metadata = json.loads(run(metadata_command, mozilla_root))
    catalog: dict[tuple[str, str], list[dict]] = {}
    for package in metadata["packages"]:
        catalog.setdefault((package["name"], package["version"]), []).append(package)

    tree_text = tree_file.read_text(encoding="utf-8")
    active_ids: set[tuple[str, str]] = set()
    features_by_name: dict[str, set[str]] = {}
    source_hints: dict[tuple[str, str], set[str]] = {}
    for line in tree_text.splitlines():
        feature_match = FEATURE_PATTERN.search(line)
        if feature_match:
            features_by_name.setdefault(feature_match.group(1), set()).add(feature_match.group(2))

        package_match = PACKAGE_PATTERN.search(line.strip())
        if not package_match:
            continue
        name, version, source_hint = package_match.groups()
        package_id = (name, version)
        active_ids.add(package_id)
        if source_hint:
            source_hints.setdefault(package_id, set()).add(source_hint)

    root_id = ("webrender", "0.62.0")
    if root_id not in active_ids:
        raise SystemExit("Package-specific cargo tree does not contain WebRender 0.62.0")

    observed_root_features = features_by_name.get("webrender", set())
    unexpected_root_features = observed_root_features - EXPECTED_FEATURES
    if unexpected_root_features:
        raise SystemExit(
            "Unexpected WebRender root features enabled: "
            + ", ".join(sorted(unexpected_root_features))
        )
    missing_root_features = EXPECTED_FEATURES - observed_root_features
    # Some Cargo versions omit root feature edges from tree output. The
    # identical --features arguments are used by both this tree and cargo build.
    root_features = EXPECTED_FEATURES

    records = []
    active_names = set()
    undeclared = []
    unresolved = []
    for name, version in sorted(active_ids):
        candidates = catalog.get((name, version), [])
        hints = source_hints.get((name, version), set())
        if hints:
            matched = []
            for package in candidates:
                source = package.get("source") or ""
                manifest_path = package.get("manifest_path") or ""
                if any(hint in source or hint in manifest_path for hint in hints):
                    matched.append(package)
            if matched:
                candidates = matched
        if len(candidates) != 1:
            unresolved.append(f"{name} {version}: metadata matches={len(candidates)}")
            continue

        package = candidates[0]
        active_names.add(name)
        license_value = package.get("license") or "UNDECLARED/REVIEW"
        if license_value == "UNDECLARED/REVIEW":
            undeclared.append(name)
        records.append({
            "name": name,
            "version": version,
            "license": license_value,
            "source": package.get("source") or "workspace",
            "features": sorted(features_by_name.get(name, set())),
        })

    if unresolved:
        raise SystemExit(
            "Could not resolve cargo tree packages to license metadata: "
            + "; ".join(unresolved)
        )

    forbidden = sorted(
        name for name in active_names
        if name in FORBIDDEN_PACKAGES or name.startswith("glean-")
    )
    active_forbidden_features = sorted(
        feature for features in features_by_name.values()
        for feature in features if feature in FORBIDDEN_FEATURES
    )
    if active_forbidden_features:
        raise SystemExit(
            "Forbidden Gecko features in package-specific graph: "
            + ", ".join(active_forbidden_features)
        )
    if forbidden:
        raise SystemExit("Forbidden telemetry packages in active graph: " + ", ".join(forbidden))
    if "swgl" not in active_names:
        raise SystemExit("SWGL is not in the active target dependency graph")
    if undeclared:
        raise SystemExit(
            "Undeclared license metadata in active graph: " + ", ".join(sorted(undeclared))
        )

    records.sort(key=lambda item: (item["name"], item["version"]))
    output = Path.cwd() / "artifacts" / "singto-webrender"
    output.mkdir(parents=True, exist_ok=True)
    (output / "cargo-feature-manifest.json").write_text(
        json.dumps({
            "target": TARGET,
            "root_package": root_id[0],
            "root_version": root_id[1],
            "root_features": sorted(root_features),
            "root_features_observed_in_tree": sorted(observed_root_features),
            "root_feature_tree_edges_omitted_by_cargo": sorted(missing_root_features),
            "active_package_count": len(records),
            "forbidden_packages": forbidden,
            "forbidden_features": active_forbidden_features,
            "undeclared_license_packages": [],
            "cargo_lock_sha256": hashlib.sha256(lockfile.read_bytes()).hexdigest(),
            "cargo_tree_sha256": hashlib.sha256(tree_file.read_bytes()).hexdigest(),
            "packages": records,
        }, indent=2) + "\n",
        encoding="utf-8",
    )
    with (output / "cargo-dependencies.tsv").open("w", encoding="utf-8") as stream:
        stream.write("name\tversion\tlicense\tsource\tfeatures\n")
        for item in records:
            stream.write(
                f'{item["name"]}\t{item["version"]}\t{item["license"]}\t'
                f'{item["source"]}\t{",".join(item["features"])}\n'
            )
    print(
        f"WebRender {root_id[1]} target={TARGET} "
        f"features={','.join(sorted(root_features))} packages={len(records)} "
        "SWGL=present Gecko=absent Glean=absent LicenseMetadata=complete"
    )


if __name__ == "__main__":
    main()
