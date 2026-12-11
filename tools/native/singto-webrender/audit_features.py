#!/usr/bin/env python3
"""Audit the target-filtered WebRender Cargo feature and dependency closure."""

from __future__ import annotations

import hashlib
import json
import os
import subprocess
from pathlib import Path

TARGET = "aarch64-linux-android"
EXPECTED_FEATURES = {"sw_compositor", "static_freetype"}
FORBIDDEN_PACKAGES = {"glean", "firefox-on-glean"}


def run(command: list[str], cwd: Path) -> str:
    result = subprocess.run(command, cwd=cwd, check=True, capture_output=True, text=True)
    return result.stdout


def main() -> None:
    mozilla_root = Path(os.environ["MOZ_SRC"]).resolve()
    manifest = mozilla_root / "gfx/wr/webrender/Cargo.toml"
    lockfile = mozilla_root / "gfx/wr/Cargo.lock"
    if not manifest.is_file() or not lockfile.is_file():
        raise SystemExit("Pinned WebRender manifest or workspace Cargo.lock is missing")

    command = [
        "cargo", "metadata", "--locked", "--format-version", "1",
        "--filter-platform", TARGET, "--no-default-features",
        "--features", "sw_compositor,static_freetype",
        "--manifest-path", str(manifest),
    ]
    metadata = json.loads(run(command, mozilla_root))
    packages = {package["id"]: package for package in metadata["packages"]}
    nodes = {node["id"]: node for node in metadata["resolve"]["nodes"]}

    root_id = metadata["resolve"].get("root")
    if root_id is None or packages.get(root_id, {}).get("name") != "webrender":
        roots = [package_id for package_id, package in packages.items()
                 if package["name"] == "webrender" and package["version"] == "0.62.0"]
        if len(roots) != 1:
            raise SystemExit(f"Expected one WebRender 0.62.0 root, found {len(roots)}")
        root_id = roots[0]

    root_features = set(nodes[root_id]["features"])
    missing = EXPECTED_FEATURES - root_features
    forbidden_features = {"gecko", "gecko_nightly"} & root_features
    if missing:
        raise SystemExit("Required WebRender features missing: " + ", ".join(sorted(missing)))
    if forbidden_features:
        raise SystemExit("Forbidden Gecko feature enabled: " + ", ".join(sorted(forbidden_features)))

    visited: set[str] = set()
    pending = [root_id]
    while pending:
        package_id = pending.pop()
        if package_id in visited:
            continue
        visited.add(package_id)
        node = nodes.get(package_id)
        if node is not None:
            pending.extend(dependency["pkg"] for dependency in node["deps"])

    records = []
    active_names = set()
    active_forbidden_features = set()
    undeclared = []
    for package_id in visited:
        package = packages[package_id]
        name = package["name"]
        active_names.add(name)
        active_forbidden_features.update(
            {"gecko", "gecko_nightly"} & set(nodes.get(package_id, {}).get("features", []))
        )
        license_value = package.get("license") or "UNDECLARED/REVIEW"
        if license_value == "UNDECLARED/REVIEW":
            undeclared.append(name)
        records.append({
            "name": name,
            "version": package["version"],
            "license": license_value,
            "source": package.get("source") or "workspace",
            "features": sorted(nodes.get(package_id, {}).get("features", [])),
        })

    forbidden = sorted(
        name for name in active_names
        if name in FORBIDDEN_PACKAGES or name.startswith("glean-")
    )
    if active_forbidden_features:
        raise SystemExit(
            "Forbidden Gecko features in active graph: "
            + ", ".join(sorted(active_forbidden_features))
        )
    if forbidden:
        raise SystemExit("Forbidden telemetry packages in active graph: " + ", ".join(forbidden))
    if "swgl" not in active_names:
        raise SystemExit("SWGL is not in the active target dependency graph")

    records.sort(key=lambda item: (item["name"], item["version"]))
    output = Path.cwd() / "artifacts" / "singto-webrender"
    output.mkdir(parents=True, exist_ok=True)
    (output / "cargo-feature-manifest.json").write_text(
        json.dumps({
            "target": TARGET,
            "root_package": packages[root_id]["name"],
            "root_version": packages[root_id]["version"],
            "root_features": sorted(root_features),
            "active_package_count": len(records),
            "forbidden_packages": forbidden,
            "undeclared_license_packages": sorted(undeclared),
            "cargo_lock_sha256": hashlib.sha256(lockfile.read_bytes()).hexdigest(),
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
        f"WebRender {packages[root_id]['version']} target={TARGET} "
        f"features={','.join(sorted(root_features))} packages={len(records)} "
        "SWGL=present Gecko=absent Glean=absent"
    )
    if undeclared:
        print("License review required for: " + ", ".join(sorted(undeclared)))


if __name__ == "__main__":
    main()
