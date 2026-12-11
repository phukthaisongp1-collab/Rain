#!/usr/bin/env python3
"""Resolve and audit the exact standalone WebRender/SWGL Android feature graph."""

from __future__ import annotations

import json
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
MOZ_SRC = Path(".native/firefox").resolve()
MANIFEST = MOZ_SRC / "gfx/wr/webrender/Cargo.toml"
OUTPUT = Path("artifacts/singto-arm64-feasibility")
FORBIDDEN = {"glean", "firefox-on-glean"}


def main() -> None:
    OUTPUT.mkdir(parents=True, exist_ok=True)
    command = [
        "cargo", "metadata", "--locked", "--format-version", "1",
        "--manifest-path", str(MANIFEST),
        "--no-default-features",
        "--features", "sw_compositor,static_freetype",
        "--filter-platform", "aarch64-linux-android",
    ]
    completed = subprocess.run(
        command, cwd=MOZ_SRC, check=True, capture_output=True, text=True
    )
    metadata = json.loads(completed.stdout)
    packages = {package["id"]: package for package in metadata["packages"]}
    nodes = {node["id"]: node for node in metadata["resolve"]["nodes"]}
    roots = [
        package_id for package_id, package in packages.items()
        if package["name"] == "webrender"
        and Path(package["manifest_path"]).resolve() == MANIFEST.resolve()
    ]
    if len(roots) != 1:
        raise SystemExit(f"Expected exactly one WebRender root, found {len(roots)}")

    visited: set[str] = set()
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

    resolved = []
    for package_id in sorted(visited):
        package = packages[package_id]
        resolved.append({
            "name": package["name"],
            "version": package["version"],
            "license": package.get("license") or "UNDECLARED/REVIEW",
            "source": package.get("source") or "workspace",
            "features": nodes[package_id].get("features", []),
        })

    names = {item["name"].lower() for item in resolved}
    forbidden_found = sorted(names & FORBIDDEN)
    if forbidden_found:
        raise SystemExit(
            "Forbidden telemetry crates are in the active SINGTO graph: "
            + ", ".join(forbidden_found)
        )
    if "swgl" not in names:
        raise SystemExit("SWGL is not present in the resolved WebRender feature graph")

    report = {
        "target": "aarch64-linux-android",
        "mozilla_revision": "931381b1133c7a436c9a9c63fb8d6fd100f65b51",
        "root": "webrender 0.62.0",
        "requested_features": ["sw_compositor", "static_freetype"],
        "default_features": False,
        "resolved_package_count": len(resolved),
        "swgl_present": "swgl" in names,
        "forbidden_telemetry_crates": forbidden_found,
        "packages": resolved,
        "license_notice": (
            "Cargo package license metadata is an inventory, not a legal conclusion. "
            "Missing licenses and bundled/generated files still require source-level review."
        ),
    }
    (OUTPUT / "cargo-feature-graph.json").write_text(
        json.dumps(report, indent=2) + "\n", encoding="utf-8"
    )
    print(json.dumps({key: value for key, value in report.items() if key != "packages"}, indent=2))


if __name__ == "__main__":
    main()
