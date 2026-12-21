#!/usr/bin/env python3
"""Audit locale string coverage (excl. changelog EN/SV-only policy)."""
from __future__ import annotations

import pathlib
import re
import sys

RES = pathlib.Path(__file__).resolve().parents[1] / "app" / "src" / "main" / "res"

CHANGELOG_EXACT = {
    "settings_title_changelog",
    "settings_changelog",
    "settings_changelog_hint",
    "settings_changelog_open",
    "settings_changelog_unlocked",
    "settings_changelog_intro",
    "settings_section_whats_new",
}


def is_changelog(name: str) -> bool:
    return name in CHANGELOG_EXACT or name.startswith("changelog_")


def parse_strings(text: str) -> dict[str, str]:
    out: dict[str, str] = {}
    for m in re.finditer(
        r'<string\s+name="([^"]+)"(?:\s+translatable="false")?>(.*?)</string>',
        text,
        re.DOTALL,
    ):
        if 'translatable="false"' in m.group(0):
            continue
        out[m.group(1)] = m.group(2)
    for m in re.finditer(r'<plurals\s+name="([^"]+)">(.*?)</plurals>', text, re.DOTALL):
        out[m.group(1)] = m.group(2)
    return out


def main() -> int:
    en = parse_strings((RES / "values" / "strings.xml").read_text(encoding="utf-8"))
    sv = parse_strings((RES / "values-sv" / "strings.xml").read_text(encoding="utf-8"))
    required = [k for k in en if not is_changelog(k)]

    print("=== Missing required keys (excl. changelog) ===")
    total_missing = 0
    for path in sorted(RES.glob("values-*/strings.xml")):
        names = set(parse_strings(path.read_text(encoding="utf-8")))
        missing = [k for k in required if k not in names]
        total_missing += len(missing)
        if missing:
            print(f"{path.parent.name}: {len(missing)}")
            for k in missing[:10]:
                print(f"  - {k}")
    print(f"Total missing: {total_missing}\n")

    print("=== Likely untranslated (matches EN, SV differs, has space) ===")
    for path in sorted(RES.glob("values-*/strings.xml")):
        loc = parse_strings(path.read_text(encoding="utf-8"))
        suspects = []
        for k in required:
            if k not in loc or k not in sv:
                continue
            if loc[k] == en[k] and sv[k] != en[k] and " " in en[k]:
                suspects.append(k)
        if suspects:
            print(f"{path.parent.name}: {len(suspects)}")
            for k in suspects[:8]:
                print(f"  - {k}")
            if len(suspects) > 8:
                print(f"  ... +{len(suspects) - 8}")

    return 0 if total_missing == 0 else 1


if __name__ == "__main__":
    raise SystemExit(main())
