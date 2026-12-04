#!/usr/bin/env python3
"""Pin the supplied OFL variable fonts to the app's actual display axes.

Static instances work on API 26 and Layoutlib without XML variation support.
The original fonts and licenses stay bundled; no network request is made.
"""
from pathlib import Path
import hashlib
import json

import fontTools
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

ROOT = Path(__file__).resolve().parents[2]
FONTS = ROOT / "app/src/main/res/font"
VERSION = "4.61.1"
SOURCES = {
    "fraunces": "177ff6c0f14e5550a3c624247cd1189611d4eb65d000b14944c63d967958abbb",
    "fraunces_italic": "b24448c43702fac4ee856781d461a0dfba8d8e594b6e8e190234b75fed2c0e01",
    "instrument_sans": "b24f1812584816958afcf22e22d08e44318c5e51651e25d2438efdde389b33b1",
}
INSTANCES = {
    "fraunces_weight_300": ("fraunces", {"wght": 300, "opsz": 144, "SOFT": 0, "WONK": 1}),
    "fraunces_soft": ("fraunces", {"wght": 300, "opsz": 144, "SOFT": 100, "WONK": 1}),
    "fraunces_light_italic": ("fraunces_italic", {"wght": 300, "opsz": 144, "SOFT": 0, "WONK": 1}),
    "instrument_medium": ("instrument_sans", {"wght": 500, "wdth": 100}),
}
MARKER = "Generated static font instances"


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    if fontTools.__version__ != VERSION:
        raise SystemExit(f"Install tools/platform/requirements-fonts.txt; expected fontTools {VERSION}.")
    for name, expected in SOURCES.items():
        if digest(FONTS / f"{name}.ttf") != expected:
            raise SystemExit(f"Source hash mismatch: {name}")
    records = [MARKER, f"Generator: tools/platform/build_static_fonts.py (fontTools {VERSION})",
               "These instances remain licensed under the bundled SIL Open Font License 1.1.",
               "Creation/modification timestamps are inherited from the verified sources."]
    for output, (source, axes) in INSTANCES.items():
        font = TTFont(FONTS / f"{source}.ttf", recalcTimestamp=False)
        instantiateVariableFont(font, axes, inplace=True, optimize=True, updateFontNames=True)
        assert "fvar" not in font
        assert font["OS/2"].usWeightClass == axes["wght"]
        path = FONTS / f"{output}.ttf"
        font.save(path, reorderTables=True)
        font.close()
        records += ["", f"font/{output}.ttf", f"Source: font/{source}.ttf",
                    f"Source SHA-256 {SOURCES[source]}", f"Axes: {json.dumps(axes, sort_keys=True)}",
                    f"SHA-256 {digest(path)}"]
        print(f"{output}.ttf: {path.stat().st_size} bytes, {digest(path)}")
    provenance = ROOT / "app/src/main/res/raw/font_sources.txt"
    originals = provenance.read_text().split(MARKER, 1)[0].rstrip()
    provenance.write_text(originals + "\n\n" + "\n".join(records) + "\n")


if __name__ == "__main__":
    main()
