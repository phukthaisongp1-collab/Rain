#!/usr/bin/env bash
set -euo pipefail
: "${MOZ_SRC:?Set MOZ_SRC to the pinned Mozilla source checkout}"
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to the pinned NDK}"
: "${MOZILLA_REVISION:?Set MOZILLA_REVISION}"
: "${ANDROID_NDK_VERSION:?Set ANDROID_NDK_VERSION}"
: "${ARTIFACT_DIR:?Set ARTIFACT_DIR}"
NDK="$ANDROID_NDK_HOME"
NDK_BIN="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
OBJDIR="${MOZ_OBJDIR:-${MOZ_SRC}/obj-rain-insee}"
DIST_BIN="$OBJDIR/dist/bin"
EVIDENCE="$ARTIFACT_DIR/provenance"
mkdir -p "$EVIDENCE"
if [[ -s "$ARTIFACT_DIR/insee-diagnostic-apk-verification.txt" ]]; then
  cp "$ARTIFACT_DIR/insee-diagnostic-apk-verification.txt" "$EVIDENCE/"
fi
test "$(git -C "$MOZ_SRC" rev-parse HEAD)" = "$MOZILLA_REVISION"
test "$(grep "Pkg.Revision" "$NDK/source.properties" | cut -d= -f2 | xargs)" = "$ANDROID_NDK_VERSION"
git -C "$MOZ_SRC" ls-tree -r --full-tree "$MOZILLA_REVISION" > "$EVIDENCE/mozilla-source-tree.txt"
git -C "$MOZ_SRC" rev-parse "$MOZILLA_REVISION" > "$EVIDENCE/mozilla-source-revision.txt"
(cd "$MOZ_SRC" && ./mach licenses -o "$EVIDENCE/mozilla-license.html")
(cd "$MOZ_SRC" && ./mach sbom --strict -o "$EVIDENCE/mozilla-sbom.cdx.json")
(cd "$MOZ_SRC" && ./mach sbom --build-tooling -o "$EVIDENCE/mozilla-build-tooling-sbom.cdx.json")
test -s "$EVIDENCE/mozilla-license.html"
test -s "$EVIDENCE/mozilla-sbom.cdx.json"
test -s "$EVIDENCE/mozilla-build-tooling-sbom.cdx.json"
mkdir -p "$EVIDENCE/ndk-notices"
while IFS= read -r -d '' notice_file; do
  relative_path="${notice_file#"$NDK"/}"
  destination="$EVIDENCE/ndk-notices/$relative_path"
  mkdir -p "$(dirname "$destination")"
  cp -p "$notice_file" "$destination"
done < <(
  find "$NDK" -type f \( -iname "license*" -o -iname "notice*" -o -iname "copyright*" \) -print0
)
find "$EVIDENCE/ndk-notices" -type f -print0 | sort -z | xargs -0 -r sha256sum > "$EVIDENCE/ndk-license-notice-hashes.txt"
test -s "$EVIDENCE/ndk-license-notice-hashes.txt"
LIBCXX="$NDK/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/aarch64-linux-android/libc++_shared.so"
test -f "$LIBCXX"
sha256sum "$LIBCXX" > "$EVIDENCE/libcxx-sha256.txt"
for binary in "$ARTIFACT_DIR/insee-b3-diagnostics" "$ARTIFACT_DIR/android-jni/libinsee_runtime.so" "$DIST_BIN"/libmozjs-*.so "$DIST_BIN/libmozglue.so" "$LIBCXX"; do
  test -f "$binary"
  name="$(basename "$binary")"
  "$NDK_BIN/llvm-readelf" -h "$binary" > "$EVIDENCE/$name.elf-header.txt"
  "$NDK_BIN/llvm-readelf" -d "$binary" > "$EVIDENCE/$name.dynamic-dependencies.txt"
done
X86_OBJDIR="${MOZ_SRC}/obj-rain-insee-x86_64"
X86_DIST_BIN="${X86_OBJDIR}/dist/bin"
LIBCXX_X86_64="${NDK}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/x86_64-linux-android/libc++_shared.so"
for binary in \
  "${ARTIFACT_DIR}/x86_64/insee-b3-diagnostics" \
  "${ARTIFACT_DIR}/x86_64/android-jni/libinsee_runtime.so" \
  "${ARTIFACT_DIR}/x86_64"/libmozjs-*.so \
  "${X86_DIST_BIN}/libmozglue.so" \
  "${LIBCXX_X86_64}"; do
  test -s "${binary}"
  name="$(basename "${binary}")"
  "${NDK_BIN}/llvm-readelf" -h "${binary}" > "${EVIDENCE}/x86_64-${name}.elf-header.txt"
  "${NDK_BIN}/llvm-readelf" -d "${binary}" > "${EVIDENCE}/x86_64-${name}.dynamic-dependencies.txt"
done
sha256sum \
  "${ARTIFACT_DIR}/x86_64/insee-b3-diagnostics" \
  "${ARTIFACT_DIR}/x86_64/android-jni/libinsee_runtime.so" \
  "${ARTIFACT_DIR}/x86_64"/libmozjs-*.so \
  "${X86_DIST_BIN}/libmozglue.so" "${LIBCXX_X86_64}" \
  > "${EVIDENCE}/x86_64-binary-sha256.txt"
python3 - "$EVIDENCE/mozilla-sbom.cdx.json" "$EVIDENCE/mozilla-build-tooling-sbom.cdx.json" <<'PY' | tee "$EVIDENCE/sbom-summary.txt"
import json
import sys

def summarize(path):
    with open(path, encoding="utf-8") as source:
        bom = json.load(source)
    components = bom.get("components", [])
    licenses = set()
    missing = []
    for component in components:
        component_licenses = component.get("licenses", [])
        if not component_licenses:
            missing.append(component.get("name", "<unnamed>"))
        for item in component_licenses:
            license_data = item.get("license", {})
            value = (
                item.get("expression")
                or license_data.get("expression")
                or license_data.get("id")
                or license_data.get("name")
            )
            if value:
                licenses.add(value)
    return len(components), sorted(licenses), sorted(missing)

for label, path in (("PRODUCT", sys.argv[1]), ("BUILD_TOOLING", sys.argv[2])):
    count, licenses, missing = summarize(path)
    print(f"{label}_SBOM_COMPONENT_COUNT={count}")
    print(f"{label}_SBOM_LICENSE_VALUES=" + ";".join(licenses))
    print(f"{label}_SBOM_COMPONENTS_WITHOUT_LICENSE={len(missing)}")
    if missing:
        print(f"{label}_SBOM_UNLICENSED_COMPONENT_NAMES=" + ";".join(missing))
PY
echo "MOZILLA_LICENSE_DISCLOSURE_BYTES=$(wc -c < "$EVIDENCE/mozilla-license.html")" | tee -a "$EVIDENCE/sbom-summary.txt"
echo "NDK_LICENSE_NOTICE_HASH_COUNT=$(wc -l < "$EVIDENCE/ndk-license-notice-hashes.txt")" | tee -a "$EVIDENCE/sbom-summary.txt"
for dependency_file in "$EVIDENCE"/*.dynamic-dependencies.txt; do
  dependency_name="$(basename "$dependency_file" .dynamic-dependencies.txt)"
  needed="$(grep '(NEEDED)' "$dependency_file" | grep -oE '\[[^]]+\]' | tr -d '[]' | paste -sd ';' - || true)"
  echo "ELF_NEEDED_DEPENDENCIES_${dependency_name}=${needed:-none}" | tee -a "$EVIDENCE/elf-dependency-summary.txt"
done
find "$EVIDENCE" -type f ! -name "evidence-sha256.txt" -print0 | sort -z | xargs -0 -r sha256sum > "$EVIDENCE/evidence-sha256.txt"
cat "$EVIDENCE/sbom-summary.txt" | tee -a "$GITHUB_STEP_SUMMARY"
echo "PROVENANCE_EVIDENCE_GENERATION=PASS" | tee -a "$GITHUB_STEP_SUMMARY"
echo "BINARY_UPLOAD=DISABLED; EVIDENCE_RETENTION=EPHEMERAL_RUNNER_ONLY" | tee -a "$GITHUB_STEP_SUMMARY"