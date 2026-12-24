#!/usr/bin/env python3
"""Translation gate for Ruta.

English is the source language in values/strings.xml. Any additional
translation folders (values-<code>/strings.xml) are validated automatically
for matching keys, non-empty values, matching format placeholders, and
presence in locales_config.xml.

Run: python3 scripts/check-strings.py
"""

from __future__ import annotations

import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
BASE = RES / "values/strings.xml"
LOCALES = RES / "xml/locales_config.xml"
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"

PLACEHOLDER = re.compile(r"%(?:\d+\$)?[a-zA-Z]")
TOOLS_LOCALE = "{http://schemas.android.com/tools}locale"
NON_LOCALE_QUALIFIERS = {
    "night",
    "land",
    "port",
    "dark",
    "light",
    "v21",
    "v23",
    "v24",
    "v26",
    "v27",
    "v28",
    "v29",
    "v30",
    "v31",
    "v33",
    "v34",
    "v35",
    "sw600dp",
    "sw720dp",
    "large",
    "xlarge",
    "normal",
    "small",
}


def fail(message: str) -> None:
    print("FAIL:", message)
    raise SystemExit(1)


def load(path: Path) -> tuple[ET.Element, dict[str, str]]:
    if not path.is_file():
        fail(f"missing {path.relative_to(ROOT)}")
    root = ET.parse(path).getroot()
    values: dict[str, str] = {}
    for node in root:
        name = node.get("name")
        if name is None:
            fail(f"{path.relative_to(ROOT)}: element without a name")
        if node.get("translatable") == "false":
            continue
        if node.tag == "string":
            values[name] = "".join(node.itertext())
        elif node.tag in ("string-array", "plurals"):
            values[name] = "\u0000".join(
                "".join(item.itertext()) for item in node.findall("item")
            )
        else:
            continue
        if not values[name].strip():
            fail(f"{path.relative_to(ROOT)}: empty value for {name}")
    return root, values


def placeholders(text: str) -> set[str]:
    return set(PLACEHOLDER.findall(text.replace("%%", "")))


def qualifier_to_bcp47(qualifier: str) -> str:
    # Convert Android values-pt-rBR style qualifier to BCP-47 pt-BR.
    return re.sub(r"-r([A-Z]{2})$", r"-\1", qualifier)


def main() -> None:
    base_root, base = load(BASE)

    if base_root.get(TOOLS_LOCALE) != "en":
        fail('values/strings.xml must declare tools:locale="en"')

    if not LOCALES.is_file():
        fail("missing app/src/main/res/xml/locales_config.xml")
    locale_root = ET.parse(LOCALES).getroot()
    configured_locales = {
        node.get("{http://schemas.android.com/apk/res/android}name")
        for node in locale_root.findall("locale")
    }
    if "en" not in configured_locales:
        fail("locales_config.xml is missing en")

    manifest = MANIFEST.read_text(encoding="utf-8")
    if 'android:localeConfig="@xml/locales_config"' not in manifest:
        fail("AndroidManifest.xml does not reference @xml/locales_config")

    checked_locales: list[str] = []
    for folder in sorted(RES.glob("values-*")):
        strings_file = folder / "strings.xml"
        if not strings_file.is_file():
            continue
        qualifier = folder.name.removeprefix("values-")
        if qualifier in NON_LOCALE_QUALIFIERS:
            continue
        bcp47 = qualifier_to_bcp47(qualifier)
        if bcp47 not in configured_locales:
            fail(f"{strings_file.relative_to(ROOT)} found, but {bcp47} is missing from locales_config.xml")

        _, trans = load(strings_file)
        missing = sorted(base.keys() - trans.keys())
        if missing:
            fail(f"{bcp47} is missing keys: " + ", ".join(missing))
        extra = sorted(trans.keys() - base.keys())
        if extra:
            fail(f"{bcp47} has keys that English does not: " + ", ".join(extra))
        for key in sorted(base):
            base_ph = placeholders(base[key])
            trans_ph = placeholders(trans[key])
            if base_ph != trans_ph:
                fail(
                    f"{bcp47} {key}: placeholders differ, English {sorted(base_ph)} "
                    f"vs {bcp47} {sorted(trans_ph)}"
                )
        checked_locales.append(bcp47)

    if checked_locales:
        print(
            f"OK: {len(base)} translatable strings, English base, "
            f"checked translations: {', '.join(checked_locales)}"
        )
    else:
        print(f"OK: {len(base)} translatable strings, English base only")


if __name__ == "__main__":
    main()
