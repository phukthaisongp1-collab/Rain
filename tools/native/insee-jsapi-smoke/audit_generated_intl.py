#!/usr/bin/env python3
"""Audit and reproduce SpiderMonkey generated Intl sources with pinned inputs."""

from __future__ import annotations

import argparse
import hashlib
import json
import subprocess
import sys
import urllib.request
from pathlib import Path

MOZILLA_REVISION = "931381b1133c7a436c9a9c63fb8d6fd100f65b51"
GENERATOR = "js/src/builtin/intl/make_intl_data.py"
CLDR_URL = "https://unicode.org/Public/cldr/48.2/cldr-common-48.2.zip"
TZDATA_URL = "https://www.iana.org/time-zones/repository/releases/tzdata2026f.tar.gz"
SIX_URL = "https://www.six-group.com/dam/download/financial-information/data-center/iso-currrency/lists/list-one.xml"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def download(url: str, destination: Path) -> None:
    request = urllib.request.Request(
        url,
        headers={"User-Agent": "RAIN-INSEE-Source-Provenance/1.0"},
    )
    with urllib.request.urlopen(request, timeout=90) as response, destination.open("wb") as output:
        while True:
            chunk = response.read(1024 * 1024)
            if not chunk:
                break
            output.write(chunk)


def run_generator(source: Path, args: list[str]) -> None:
    subprocess.run(
        [sys.executable, str(source / GENERATOR), *args],
        cwd=source,
        check=True,
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
    )


def add_file(records: list[dict], source: Path, relative: str, license_name: str,
             evidence: str, notice: str = "", reproduction: str = "not-applicable") -> None:
    path = source / relative
    if not path.is_file():
        raise FileNotFoundError(f"Required Intl provenance input is missing: {relative}")
    notice_path = source / notice if notice else None
    records.append({
        "input_path": relative,
        "input_url": "",
        "input_sha256": sha256(path),
        "input_license": license_name,
        "license_evidence": evidence,
        "license_notice_path": notice,
        "license_notice_sha256": sha256(notice_path) if notice_path and notice_path.is_file() else "",
        "reproduction_check": reproduction,
    })


def verify_generated(source: Path, output: Path, name: str, command: list[str],
                     generated_relative: str) -> str:
    generated = source / generated_relative
    before = sha256(generated)
    temporary = output / f"reproduced-{name}"
    run_generator(source, [*command, "--out", str(temporary)])
    if not temporary.is_file():
        raise RuntimeError(f"Generator did not produce {temporary}")
    after = sha256(temporary)
    return ("MATCH:" if before == after else "MISMATCH:") + after


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mozilla-src", required=True, type=Path)
    parser.add_argument("--output-dir", required=True, type=Path)
    args = parser.parse_args()

    source = args.mozilla_src.resolve()
    output = args.output_dir.resolve()
    output.mkdir(parents=True, exist_ok=True)

    generator = source / GENERATOR
    if not generator.is_file():
        raise FileNotFoundError(generator)
    generator_hash = sha256(generator)

    cldr_archive = output / "cldr-common-48.2.zip"
    tzdata_archive = output / "tzdata2026f.tar.gz"
    six_xml = output / "six-iso4217-list-one.xml"
    for url, path in ((CLDR_URL, cldr_archive), (TZDATA_URL, tzdata_archive), (SIX_URL, six_xml)):
        download(url, path)

    generated = [
        ("intl/components/src/LocaleGenerated.cpp", "CLDR 48.2", "Unicode-3.0"),
        ("js/src/builtin/intl/CurrencyDataGenerated.h", "SIX ISO 4217 List One", "UNRESOLVED/REVIEW"),
        ("js/src/builtin/intl/MeasureUnitGenerated.h", "Mozilla YAML + ICU unit data", "MULTI-SOURCE"),
        ("js/src/builtin/intl/NumberingSystemsGenerated.h", "Mozilla YAML + ICU numbering data", "MULTI-SOURCE"),
        ("js/src/builtin/intl/TimeZoneDataGenerated.h", "IANA tzdata 2026f + ICU timezone data", "MULTI-SOURCE"),
    ]
    output_hashes = {path: sha256(source / path) for path, _, _ in generated}
    records: list[dict] = []

    # Reproduce downloaded-data outputs from the exact downloaded archives.
    locale_check = verify_generated(
        source, output, "locale",
        ["langtags", "--version", "48.2", str(cldr_archive)],
        "intl/components/src/LocaleGenerated.cpp",
    )
    # Currency data is intentionally not regenerated or adopted while SIX
    # redistribution rights remain unresolved. Keep the downloaded input hash
    # as evidence, but do not treat the excluded output as a reproducibility gate.
    currency_check = "EXCLUDED:UNRESOLVED/REVIEW"
    timezone_check = verify_generated(
        source, output, "timezone", ["tzdata", "--tz", str(tzdata_archive)],
        "js/src/builtin/intl/TimeZoneDataGenerated.h",
    )

    # These two generator modes write to fixed source paths; restore the pinned
    # outputs after checking so the audit never mutates the Mozilla checkout.
    def verify_in_place(name: str, command: list[str], relative: str) -> str:
        target = source / relative
        original = target.read_bytes()
        expected = hashlib.sha256(original).hexdigest()
        try:
            run_generator(source, command)
            reproduced = sha256(target)
        finally:
            target.write_bytes(original)
        return ("MATCH:" if expected == reproduced else "MISMATCH:") + reproduced

    units_check = verify_in_place(
        "units", ["units"], "js/src/builtin/intl/MeasureUnitGenerated.h"
    )
    numbering_check = verify_in_place(
        "numbering", ["numbering"], "js/src/builtin/intl/NumberingSystemsGenerated.h"
    )

    # Each row is one real input, not a guessed single license for a mixed output.
    add_file(records, source, GENERATOR, "MPL-2.0", "explicit Mozilla Public License 2.0 source header")
    add_file(records, source, "intl/icu/LICENSE", "Unicode-3.0 + ICU legacy notices", "ICU upstream license notice")
    add_file(records, source, "intl/tzdata/LICENSE", "Unicode-3.0+Public-Domain-Notice",
             "Unicode license and included IANA TZ database public-domain notice")
    add_file(records, source, "js/src/builtin/intl/SanctionedSimpleUnitIdentifiers.yaml",
             "MPL-2.0", "explicit Mozilla Public License 2.0 source header")
    add_file(records, source, "intl/icu/source/data/unit/root.txt",
             "Unicode-3.0", "ICU data license notice", "intl/icu/LICENSE")
    add_file(records, source, "intl/icu/data_filter.json",
             "MPL-2.0", "Mozilla repository build configuration; root MPL-2.0 license")
    add_file(records, source, "js/src/builtin/intl/NumberingSystems.yaml",
             "MPL-2.0", "explicit Mozilla Public License 2.0 source header")
    add_file(records, source, "intl/icu/source/data/misc/numberingSystems.txt",
             "Unicode-3.0", "ICU data license notice", "intl/icu/LICENSE")
    add_file(records, source, "intl/icu/source/data/misc/supplementalData.txt",
             "Unicode-3.0", "ICU data license notice", "intl/icu/LICENSE")
    add_file(records, source, "js/src/builtin/intl/TimeZoneMapping.yaml",
             "MPL-2.0", "Mozilla source file; pinned generator input")
    add_file(records, source, "intl/tzdata/source/zoneinfo64.txt",
             "Unicode-3.0+Public-Domain", "ICU timezone resource plus IANA-derived TZ database; ICU notice",
             "intl/tzdata/LICENSE")
    add_file(records, source, "intl/tzdata/source/timezoneTypes.txt",
             "Unicode-3.0", "ICU timezone canonicalization data; Unicode/ICU notice",
             "intl/tzdata/LICENSE")
    add_file(records, source, "intl/icu/source/tools/tzcode/icuzones",
             "Unicode-3.0+Public-Domain", "ICU legacy timezone data; ICU/TZ database notices",
             "intl/icu/LICENSE")

    records.extend([
        {
            "input_path": "external/cldr-common-48.2.zip",
            "input_url": CLDR_URL,
            "input_sha256": sha256(cldr_archive),
            "input_license": "Unicode-3.0",
            "license_evidence": "Unicode CLDR 48.2 data release and Unicode license; https://cldr.unicode.org/index/downloads",
            "license_notice_path": "intl/icu/LICENSE",
            "license_notice_sha256": sha256(source / "intl/icu/LICENSE"),
            "reproduction_check": locale_check,
        },
        {
            "input_path": "external/tzdata2026f.tar.gz",
            "input_url": TZDATA_URL,
            "input_sha256": sha256(tzdata_archive),
            "input_license": "Public-Domain",
            "license_evidence": "IANA tzdata 2026f; TZ database is public domain; https://data.iana.org/time-zones/tz-link.html",
            "license_notice_path": "intl/tzdata/LICENSE",
            "license_notice_sha256": sha256(source / "intl/tzdata/LICENSE"),
            "reproduction_check": timezone_check,
        },
        {
            "input_path": "external/six-iso4217-list-one.xml",
            "input_url": SIX_URL,
            "input_sha256": sha256(six_xml),
            "input_license": "UNRESOLVED/REVIEW",
            "license_evidence": "SIX terms reserve rights in website content; no explicit data redistribution grant confirmed; excluded from RAIN reuse pending written permission; https://www.six-group.com/en/services/legal/terms-and-conditions/terms-of-use.html",
            "license_notice_path": "",
            "license_notice_sha256": "",
            "reproduction_check": currency_check,
        },
    ])

    checks = {
        "LocaleGenerated.cpp": locale_check,
        "CurrencyDataGenerated.h": currency_check,
        "MeasureUnitGenerated.h": units_check,
        "NumberingSystemsGenerated.h": numbering_check,
        "TimeZoneDataGenerated.h": timezone_check,
    }
    manifest = output / "insee-generated-intl-input-provenance.tsv"
    columns = [
        "input_path", "input_url", "input_sha256", "input_license", "license_evidence",
        "license_notice_path", "license_notice_sha256", "reproduction_check",
    ]
    with manifest.open("w", encoding="utf-8") as stream:
        stream.write("\t".join(columns) + "\n")
        for record in sorted(records, key=lambda item: item["input_path"]):
            stream.write("\t".join(str(record[column]).replace("\t", " ") for column in columns) + "\n")

    non_excluded_outputs = {
        key: value for key, value in checks.items() if key != "CurrencyDataGenerated.h"
    }
    summary = {
        "mozilla_revision": MOZILLA_REVISION,
        "generator_path": GENERATOR,
        "generator_sha256": generator_hash,
        "generated_outputs": checks,
        "non_excluded_reproduction_mismatch_count": sum(
            not value.startswith("MATCH:") for value in non_excluded_outputs.values()
        ),
        "input_record_count": len(records),
        "unresolved_license_input_count": sum(
            record["input_license"] == "UNRESOLVED/REVIEW" for record in records
        ),
        "policy": (
            "SIX ISO 4217 source data is explicitly excluded from RAIN source reuse and "
            "redistribution until written rights are established. Reproduction verifies "
            "the pinned Mozilla generated output only; it is not a legal conclusion."
        ),
        "manifest": manifest.name,
    }
    (output / "insee-generated-intl-input-provenance.json").write_text(
        json.dumps(summary, indent=2) + "\n", encoding="utf-8"
    )
    print(json.dumps(summary, indent=2))
    if summary["non_excluded_reproduction_mismatch_count"] != 0:
        raise RuntimeError(
            "One or more non-excluded generated Intl outputs failed exact reproduction"
        )


if __name__ == "__main__":
    main()
