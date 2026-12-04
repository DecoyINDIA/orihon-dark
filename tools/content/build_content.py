#!/usr/bin/env python3
"""Compile the supplied catalogue and isolated debug subjects; never approve art.

No network, AI image generation, baked clock, cast shadow, or background is involved.
Reference drawings remain references; they are never copied into production packs.
"""
from __future__ import annotations

import argparse
from datetime import datetime
import hashlib
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

from PIL import Image, ImageColor, ImageDraw

from paper_variant import DEFAULT_VARIANT, add_variant_argument

ROOT = Path(__file__).resolve().parents[2]
REFERENCE = {1: "crane", 35: "morpho", 189: "lotus"}
# Subject silhouettes need individual top anchors to intersect the default clock.
# Keep these in the generator so a metadata rebuild preserves the native-verified layout.
REFERENCE_CLOCK_TOP = {1: .36, 35: .29, 189: .33}


def read_json(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def write_json(path: Path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def month_day(value: str) -> str:
    return datetime.strptime(value + " 2000", "%d %b %Y").strftime("%m-%d")


def extract_subject(source: Path, output: Path) -> dict:
    """Read only the SVG's subject group, keeping clocks/shadows off the alpha layer."""
    svg = ET.parse(source).getroot()
    ns = {"svg": "http://www.w3.org/2000/svg"}
    group = next(g for g in svg.findall("svg:g", ns) if g.get("filter") == "url(#grain)")
    polygons = []
    for element in group.findall("svg:polygon", ns):
        points = [tuple(map(float, item.split(","))) for item in element.attrib["points"].split()]
        polygons.append((points, element.attrib["fill"]))
    if not polygons:
        raise ValueError(f"No subject polygons in {source}")
    points = [p for polygon, _ in polygons for p in polygon]
    x0, x1 = min(p[0] for p in points), max(p[0] for p in points)
    y0, y1 = min(p[1] for p in points), max(p[1] for p in points)
    # A square subject canvas has a common coordinate system across both variants.
    # Shape is scaled without distortion and includes a 3% transparent edge.
    side = 1440
    supersample = 2
    scale = side * .94 / max(x1-x0, y1-y0)
    dx = side / 2 - (x0 + x1) / 2 * scale
    dy = side / 2 - (y0 + y1) / 2 * scale
    im = Image.new("RGBA", (side*supersample, side*supersample))
    draw = ImageDraw.Draw(im)
    for poly, color in polygons:
        draw.polygon([((x*scale+dx)*supersample, (y*scale+dy)*supersample) for x, y in poly], fill=color)
    im = im.resize((side, side), Image.Resampling.LANCZOS)
    # WebP preserves alpha; Android supports lossy WebP with alpha since API 18.
    output.parent.mkdir(parents=True, exist_ok=True)
    im.save(output, "WEBP", quality=90, method=6, exact=True)
    bbox = im.getchannel("A").getbbox()
    return {
        "size": [side, side],
        "occlusion_mask_bbox": [round(v / side, 6) for v in bbox],
        "sha256": hashlib.sha256(output.read_bytes()).hexdigest(),
        "bytes": output.stat().st_size,
    }


def compile_content(package: Path, output: Path = ROOT / "content", variant: str = DEFAULT_VARIANT) -> dict:
    catalogue_path = package / "catalogue" / "orihon_almanac_2028.json"
    if not catalogue_path.exists():
        catalogue_path = ROOT / "catalogue" / "orihon_almanac_2028.json"
    raw = read_json(catalogue_path)
    notes = {n["fold_no"]: n for n in read_json(output / "editorial_notes.json")["notes"]}
    rows = []
    for row in raw:
        num = row["fold_no"]
        note = notes.get(num)
        normalized = dict(row)
        # Unreviewed wording remains in the original design package only. It
        # must not enter an APK merely because a UI currently ignores it.
        normalized.pop("field_note_draft", None)
        normalized.update({
            "edition": 2028,
            "north_month_day": month_day(row["north_date"]),
            "south_month_day": month_day(row["south_date"]),
            "field_note": note["note"] if note else "",
            "field_note_source": note["source_url"] if note else "",
            "editorial_status": note["status"] if note else "missing",
            "art_status": "reference" if num in REFERENCE else "missing",
            "release_approved": False,
        })
        # The source catalogue defaults omit the black body used in the Morpho
        # reference. Keep the original untouched; record this art override here.
        if num == 35:
            normalized["paper_accent"] = "kuro"
            normalized["paper_override_reason"] = "The supplied Morpho reference uses kuro for its body; §2.3 permits an art override."
        rows.append(normalized)
    write_json(output / "catalogue.json", rows)
    manifest = {
        "schema_version": 1,
        "edition": 2028,
        "source_catalogue_sha256": hashlib.sha256(catalogue_path.read_bytes()).hexdigest(),
        "catalogue_count": len(rows),
        "source_checked_notes": len(notes),
        "approved_art_count": 0,
        "reference_fold_numbers": list(REFERENCE),
        "production_fold_numbers": [],
        "production_ready": False,
        "reference_only": True,
        "reference_pack": "reference/folds/2028",
        "production_pack": "production/folds/2028",
        "prelude": {"edition": "prelude-2027", "start_date": "2027-12-01", "days": 31, "approved_count": 0},
        "folds": [],
    }
    for num, subject in REFERENCE.items():
        row = rows[num-1]
        folder = output / "reference" / "folds" / "2028" / f"{num:03}"
        source_name = f"wall_{num:03}_{subject}_{variant}.svg"
        source = package / "assets" / source_name
        variants = {variant: extract_subject(source, folder / f"subject_{variant}.webp")}
        meta = {
            "schema_version": 1,
            "id": num,
            "fold_id": row["fold_id"],
            "edition": 2028,
            "name": row["name"],
            "family": row["family"],
            "field_note": row["field_note"],
            "field_note_source": row["field_note_source"],
            "editorial_status": row["editorial_status"],
            "paper": [p for p in [row["paper_primary"], row["paper_accent"]] if p],
            "pose": row["pose"],
            "anchor": {"clock": {"x": .5, "y": REFERENCE_CLOCK_TOP[num], "scale": .88}, "quiet": {"x": .5, "y": .42, "scale": .88}},
            "anchor_semantics": "x is horizontal centre; y is subject canvas top; scale is width/screen width. All normalized.",
            "occlusion_mask_bbox": variants[variant]["occlusion_mask_bbox"],
            "provenance": {"kind": "supplied_reference", "source": f"design/reference/assets/{source_name}", "rights_status": "not_verified", "description": "Vector layout stand-in supplied in orihon_package.zip, isolated without baked clock or shadow."},
            "designer": "Supplied Orihon design package; authorship not independently verified",
            "art_status": "reference",
            "release_approved": False,
            "variants": variants,
        }
        write_json(folder / "meta.json", meta)
        manifest["folds"].append({"id": num, "path": str(folder.relative_to(output)), "art_status": "reference", "variants": variants})
    write_json(output / "manifest.json", manifest)
    return manifest


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    add_variant_argument(parser)
    parser.add_argument("--package", type=Path, default=ROOT / "design" / "reference")
    parser.add_argument("--output", type=Path, default=ROOT / "content")
    args = parser.parse_args()
    manifest = compile_content(args.package, args.output, args.variant)
    print(f"Compiled {manifest['catalogue_count']} catalogue rows, {manifest['source_checked_notes']} sourced notes, 3 DEBUG reference subjects; 0 production approvals.")


if __name__ == "__main__":
    main()
