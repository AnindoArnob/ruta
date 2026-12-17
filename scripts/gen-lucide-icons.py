#!/usr/bin/env python3
"""Generate RutaIcons.kt from the Lucide ICONS map used by the v5 prototype.

Lucide is ISC licensed, 24x24 grid, 2 stroke, round caps and joins.
The prototype stores each icon as inner SVG markup. This script converts
circle, line, rect and path nodes into one path string per icon, then
writes a Compose file with an ImageVector cache.

Usage:
    python3 scripts/gen-lucide-icons.py design/reference/proto.js

The generated file is committed. Re-run only when the icon set changes.
"""

from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app/src/main/java/com/omersusin/ruta/ui/components/RutaIcons.kt"

SHAPE = re.compile(r"<(path|circle|line|rect)\b([^>]*)/>")
ATTR = re.compile(r'([a-zA-Z0-9-]+)="([^"]*)"')


def number(value: str | float) -> str:
    text = f"{float(value):.4f}".rstrip("0").rstrip(".")
    return "0" if text in ("", "-0") else text


def rect_path(x: float, y: float, w: float, h: float, rx: float) -> str:
    if rx <= 0:
        return f"M{number(x)} {number(y)}H{number(x + w)}V{number(y + h)}H{number(x)}Z"
    x2, y2 = x + w, y + h
    return (
        f"M{number(x + rx)} {number(y)}"
        f"H{number(x2 - rx)}"
        f"A{number(rx)} {number(rx)} 0 0 1 {number(x2)} {number(y + rx)}"
        f"V{number(y2 - rx)}"
        f"A{number(rx)} {number(rx)} 0 0 1 {number(x2 - rx)} {number(y2)}"
        f"H{number(x + rx)}"
        f"A{number(rx)} {number(rx)} 0 0 1 {number(x)} {number(y2 - rx)}"
        f"V{number(y + rx)}"
        f"A{number(rx)} {number(rx)} 0 0 1 {number(x + rx)} {number(y)}"
        "Z"
    )


def to_path(markup: str) -> str:
    parts: list[str] = []
    for match in SHAPE.finditer(markup):
        tag = match.group(1)
        attrs = {k: v for k, v in ATTR.findall(match.group(2))}
        if tag == "path":
            # A leading lowercase moveto is absolute per SVG for a new path
            # element; once merged, it must stay absolute or it shifts.
            # Remaining pairs after that first moveto are implicit relative
            # linetos, so make them an explicit l command.
            d = attrs["d"].lstrip()
            if d.startswith("m"):
                match_m = re.match(
                    r"m\s*([+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?)"
                    r"[\s,]+([+-]?(?:\d+\.?\d*|\.\d+)(?:[eE][+-]?\d+)?)(.*)",
                    d,
                    re.S,
                )
                if not match_m:
                    raise SystemExit(f"bad leading moveto in {d[:40]}")
                x, y, rest = match_m.groups()
                rest = rest.strip()
                d = f"M{x} {y}" + (f"l{rest}" if rest else "")
            parts.append(d)
        elif tag == "circle":
            cx, cy, r = (float(attrs["cx"]), float(attrs["cy"]), float(attrs["r"]))
            parts.append(
                f"M{number(cx - r)} {number(cy)}"
                f"a{number(r)} {number(r)} 0 1 0 {number(2 * r)} 0"
                f"a{number(r)} {number(r)} 0 1 0 {number(-2 * r)} 0"
                "Z"
            )
        elif tag == "line":
            parts.append(
                f"M{number(attrs['x1'])} {number(attrs['y1'])}"
                f"L{number(attrs['x2'])} {number(attrs['y2'])}"
            )
        elif tag == "rect":
            parts.append(
                rect_path(
                    float(attrs["x"]),
                    float(attrs["y"]),
                    float(attrs["width"]),
                    float(attrs["height"]),
                    float(attrs.get("rx", 0)),
                )
            )
    if not parts:
        raise SystemExit(f"no drawable shapes in {markup[:60]}")
    return " ".join(parts)


def enum_name(key: str) -> str:
    name = "".join(word[:1].upper() + word[1:] for word in key.split("-"))
    if name[0].isdigit():
        name = "N" + name
    return name


def main() -> None:
    source = Path(sys.argv[1] if len(sys.argv) > 1 else "proto.js")
    text = source.read_text(encoding="utf-8")
    body = text.split("const ICONS = {", 1)[1].split("\n};", 1)[0]

    icons: dict[str, str] = {}
    for line in body.splitlines():
        match = re.match(r"\s*'?([a-zA-Z-]+)'?:\s*'((?:[^'\\]|\\.)*)',?\s*$", line)
        if match:
            icons[match.group(1)] = match.group(2)
    if len(icons) < 42:
        raise SystemExit(f"expected at least 42 icons, found {len(icons)}")

    entries = []
    for key, markup in icons.items():
        path = to_path(markup)
        escaped = path.replace("\\", "\\\\").replace('"', '\\"')
        entries.append(f'    RutaIconKey.{enum_name(key)} to "{escaped}",')

    names = ",\n".join(f"    {enum_name(key)}" for key in icons)

    out = f'''package com.omersusin.ruta.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Generated by scripts/gen-lucide-icons.py. Do not edit by hand.
// Icon geometry: Lucide (ISC), 24x24 grid, 2 stroke, round caps and joins.
// One global set for the whole app. Canvas stays for route geometry,
// the live dot and charts only.

/** The v5 approved icon set: Lucide, 24x24, 2 stroke. */
enum class RutaIconKey {{
{names},
}}

private val PathData: Map<RutaIconKey, String> = mapOf(
{chr(10).join(entries)}
)

private val VectorCache = HashMap<Pair<RutaIconKey, Float>, ImageVector>()

private fun rutaVector(key: RutaIconKey, strokeWidth: Float): ImageVector =
    synchronized(VectorCache) {{
        VectorCache.getOrPut(key to strokeWidth) {{
            ImageVector.Builder(
                name = "Ruta/${{key.name}}",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).addPath(
                pathData = addPathNodes(PathData.getValue(key)),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()
        }}
    }}

/**
 * One icon from the global set. Active navigation items use a 2.4 stroke
 * and keep the same optical size; everything else uses 2.
 */
@Composable
fun RutaIcon(
    key: RutaIconKey,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    tint: Color = LocalContentColor.current,
    active: Boolean = false,
) {{
    Icon(
        imageVector = rutaVector(key, if (active) 2.4f else 2f),
        contentDescription = contentDescription,
        modifier = modifier.size(size),
        tint = tint,
    )
}}
'''
    OUT.write_text(out, encoding="utf-8")
    print(f"wrote {OUT.relative_to(ROOT)} with {len(icons)} icons")


if __name__ == "__main__":
    main()
