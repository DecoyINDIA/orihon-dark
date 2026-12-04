#!/usr/bin/env python3
"""Validate catalogue invariants and enforce fail-closed production content gates."""
from __future__ import annotations

import argparse
from collections import Counter
from datetime import date, timedelta
from functools import lru_cache
import hashlib
import json
import math
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter, ImageStat

from paper_variant import DEFAULT_VARIANT, add_variant_argument
from validate_references import validate_references

ROOT = Path(__file__).resolve().parents[2]
TOKENS = {"kozo", "washi", "kuro", "ai", "jade", "kraft", "gold", "sakura", "beni"}
ANCHORS = {"01-01": 1, "02-29": 60, "12-31": 366}
COUNTS = {"Bird": 100, "Animal": 110, "Insect": 66, "Flower": 90}
SUBJECT_SIZE = (1440, 1440)
PLATE_SIZE = (270, 600)
INK = (42, 38, 34)
BONE = (232, 225, 212)
MODEL_REVISION = "534d3c82d3bb8b2f0867db6dfbc3a525b8e42f67"
WEIGHTS_SHA256 = "58f621f00f5d756097615970a88a791584600dcf7c45b18a0a6267535a1ebd3c"


def record(value):
    return value if isinstance(value, dict) else {}


def load(path):
    return json.loads(Path(path).read_text(encoding="utf-8"))


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def within(value, low, high):
    return type(value) in (int, float) and low <= value <= high


def is_lossless_webp(path):
    # Accept extended WebP with ancillary chunks, provided its image is VP8L.
    with path.open("rb") as stream:
        if stream.read(4) != b"RIFF":
            return False
        stream.read(4)
        if stream.read(4) != b"WEBP":
            return False
        while chunk := stream.read(4):
            size = int.from_bytes(stream.read(4), "little")
            if chunk == b"VP8L":
                return size > 0
            if chunk in (b"VP8 ", b"ANIM", b"ANMF"):
                return False
            stream.seek(size + size % 2, 1)
    return False


def linear(channel):
    c = channel / 255
    return c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4


LINEAR_RGB = tuple(linear(c) for c in range(256))


def relative_luminance(rgb):
    return .2126 * LINEAR_RGB[rgb[0]] + .7152 * LINEAR_RGB[rgb[1]] + .0722 * LINEAR_RGB[rgb[2]]


def clock_contrast(plate):
    zone = plate.crop((0, 0, plate.width, math.ceil(plate.height * .55)))
    pixels = zone.load()
    levels = [relative_luminance(pixels[x, y]) for y in range(zone.height) for x in range(zone.width)]
    def minimum(colour):
        l = relative_luminance(colour)
        return min((max(level, l) + .05) / (min(level, l) + .05) for level in levels)
    return max(((colour, minimum(colour)) for colour in (INK, BONE)), key=lambda entry: entry[1])


def plate_stats(plate):
    w, h = plate.size
    outer = ImageStat.Stat(plate)
    inner = ImageStat.Stat(plate.crop((1, 1, w - 1, h - 1)))
    return ([round(mean) for mean in outer.mean],
            [round((a - b) / (2 * (w + h) - 4)) for a, b in zip(outer.sum, inner.sum)])


def plate_has_trace(plate):
    # A clipped, rounded quadratic has bounded third finite differences in
    # unclipped areas. Inspect all four directions so diagonal traces count.
    pixels = plate.load()
    for step in (4, 24):
        for dx, dy in ((step, 0), (0, step), (step, step), (-step, step)):
            bad = 0
            for y in range(0, plate.height - 3 * dy, step):
                for x in range(max(0, -3 * dx), min(plate.width, plate.width - 3 * dx), step):
                    a, b, c, d = (pixels[x + i * dx, y + i * dy] for i in range(4))
                    if any(0 < min(v) <= max(v) < 255 and abs(v[3] - 3*v[2] + 3*v[1] - v[0]) > 6
                           for v in zip(a, b, c, d)):
                        bad += 1
                        if bad > 3:
                            return True
    return False


@lru_cache(maxsize=2)
def study_manifest(studies_root):
    return {item["id"]: item for item in load(studies_root / "manifest.json")["items"]}


def study_source(studies_root, row, variant, source_record):
    item = study_manifest(studies_root)[row["fold_no"]]
    relative = Path("originals") / variant / item["filename"]
    path = studies_root / relative
    expected = item["variants"][variant]["sha256"]
    if source_record.get("path") != (Path("assets/wallpapers") / relative).as_posix():
        raise ValueError("source path does not identify this fold's own study")
    if source_record.get("sha256") != expected or digest(path) != expected:
        raise ValueError("source study checksum mismatch")
    return path


def plate_comparison(plate, source, matte, source_box):
    # Project the final alpha into source coordinates. The nearby shadow
    # exclusion is deliberately larger below and to the right of the paper.
    w, h = source.size
    if (not isinstance(source_box, list) or len(source_box) != 4 or
            any(type(n) is not int for n in source_box)):
        raise ValueError("invalid source-space matte bbox")
    left, top, right, bottom = source_box
    if not (0 <= left < right <= w and 0 <= top < bottom <= h):
        raise ValueError("source-space matte bbox outside the study")
    source_matte = Image.new("L", source.size)
    source_matte.paste(matte.resize((right - left, bottom - top), Image.Resampling.LANCZOS), (left, top))
    small_size = (135, 300)
    exclude = source_matte.resize(small_size, Image.Resampling.LANCZOS).point(lambda n: 255 if n > 8 else 0)
    dilated = exclude.filter(ImageFilter.MaxFilter(13))
    shifted = Image.new("L", small_size)
    shifted.paste(dilated, (6, 10))
    outside = ImageChops.invert(ImageChops.lighter(dilated, shifted))
    small_plate = plate.resize(small_size, Image.Resampling.BOX)
    small_study = source.resize(small_size, Image.Resampling.LANCZOS)
    rgb_diff = ImageChops.difference(small_plate, small_study).split()
    residual = ImageChops.lighter(ImageChops.lighter(rgb_diff[0], rgb_diff[1]), rgb_diff[2])
    histogram = residual.histogram(mask=outside)
    samples = sum(histogram)
    if samples < small_size[0] * small_size[1] * .15:
        return "insufficient clean backdrop area for source comparison"
    if sum(histogram[24:]) > samples * .10:
        return "backdrop differs by at least 24 RGB levels in over 10% of pixels outside the subject/shadow mask"
    return None


def cutout_trace_checks(subject, plate, source_size, source_box):
    # These are screening heuristics. Paper can match its own background
    # locally, so only coherent regions or widespread edge tint are flagged.
    issues = []
    small = subject.resize((360, 360), Image.Resampling.NEAREST)
    box = small.getchannel("A").getbbox()
    if box is None:
        return issues
    src_w, src_h = source_size
    left, top, right, bottom = source_box
    plate_box = (left * plate.width / src_w, top * plate.height / src_h,
                 right * plate.width / src_w, bottom * plate.height / src_h)
    crop = small.crop(box)
    back = plate.resize(crop.size, Image.Resampling.BILINEAR, box=plate_box)
    pixels = crop.load()
    edge = tinted = 0
    shadows = Image.new("L", crop.size)
    shadow_pixels = shadows.load()
    for y in range(crop.height):
        for x in range(crop.width):
            r, g, b, a = pixels[x, y]
            if a < 32:
                continue
            base = back.getpixel((x, y))
            offsets = tuple(p - q for p, q in zip((r, g, b), base))
            if 32 <= a <= 223:
                neighbours = [(x + dx, y + dy) for dx, dy in ((3, 0), (-3, 0), (0, 3), (0, -3))]
                if any(other[3] >= 245 and max(abs(p-q) for p, q in zip(other, base)) >= 32
                       for nx, ny in neighbours if 0 <= nx < crop.width and 0 <= ny < crop.height
                       for other in (pixels[nx, ny],)):
                    edge += 1
                    if max(map(abs, offsets)) <= 12:
                        tinted += 1
            if (y >= crop.height * .55 and max(offsets) <= -8 and min(offsets) >= -52
                    and (max(offsets) - min(offsets) <= 10 or max(r, g, b) - min(r, g, b) <= 22)):
                shadow_pixels[x, y] = 255
    if tinted > max(12, edge * .10):
        issues.append(f"possible halo: {tinted}/{edge} sampled fractional edge pixels carry backdrop tint")
    if shadows.histogram()[255] > max(100, crop.width * crop.height * .0125):
        # Interior folds commonly have the same tone range as a cast shadow.
        # Require a coherent dark patch at the matte exterior and a broad soft
        # edge. Opaque residuals and ambiguous paper still require visual review.
        matte = small.getchannel("A").point(lambda a: 255 if a >= 32 else 0)
        exterior = ImageChops.invert(matte.filter(ImageFilter.MinFilter(15)).crop(box))
        coherent = ImageChops.multiply(shadows.filter(ImageFilter.BoxBlur(5)), exterior)
        region = coherent.point(lambda n: 255 if n >= 192 else 0)
        samples = crop.getchannel("A").histogram(mask=region)
        if sum(samples[32:224]) > max(25, sum(samples) * .15):
            issues.append("possible leftover shadow: coherent low-contrast dark region contacting the lower matte edge")
    return issues


def validate_study_assets(folder, row, meta, studies_root, variant):
    errors = []
    label = row["fold_id"]
    provenance = record(meta.get("provenance"))
    model = record(provenance.get("cutout_model"))
    if (model.get("name") != "onnx-community/BiRefNet-ONNX" or model.get("revision") != MODEL_REVISION
            or model.get("weights_sha256") != WEIGHTS_SHA256 or model.get("licence_text") != "license: mit"
            or not str(model.get("licence_source", "")).endswith(f"/{MODEL_REVISION}/README.md")):
        errors.append(f"{label}: missing pinned cutout-model and model-card licence record")
    if type(meta.get("schema_version")) is not int or meta["schema_version"] != 1:
        errors.append(f"{label}: study cutout schema_version must be 1")
    backdrop = record(meta.get("backdrop"))
    bboxes = record(meta.get("occlusion_mask_bbox"))
    scales = record(meta.get("canvas_normalization"))
    sources = record(provenance.get("sources"))
    for name, records in (("backdrop", backdrop), ("mask bbox", bboxes), ("normalization", scales),
                          ("source", sources), ("subject", record(meta.get("variants")))):
        if variant not in records:
            errors.append(f"{label}: {name} records must include the {variant} variant")
    prefix = f"{label} {variant}"
    folder_errors = []
    for kind, specs, size, mode in (("subject", record(meta.get("variants")), SUBJECT_SIZE, "RGBA"),
                                   ("backdrop", backdrop, PLATE_SIZE, "RGB")):
        path = folder / f"{kind}_{variant}.webp"
        spec = record(specs.get(variant))
        try:
            with Image.open(path) as image:
                if (image.format, image.size, image.mode, image.n_frames) != ("WEBP", size, mode, 1) or not is_lossless_webp(path):
                    folder_errors.append(f"{prefix}: {kind} must be {size[0]}×{size[1]} lossless {mode} WebP")
                if (spec.get("sha256") != digest(path) or spec.get("size") != list(size)
                        or spec.get("bytes") != path.stat().st_size):
                    folder_errors.append(f"{prefix}: {kind} checksum or size mismatch")
                if kind == "subject":
                    subject = image.convert("RGBA")
                else:
                    plate = image.convert("RGB")
        except (OSError, ValueError, AttributeError) as exc:
            folder_errors.append(f"{prefix}: unreadable {kind}: {exc}")
    if folder_errors:
        return errors + folder_errors
    alpha = subject.getchannel("A")
    box = alpha.getbbox()
    if not box or alpha.getextrema()[0] != 0:
        errors.append(f"{prefix}: missing subject or transparency")
    if box:
        if bboxes.get(variant) != [round(v / 1440, 6) for v in box]:
            errors.append(f"{prefix}: occlusion mask bbox disagrees with its alpha")
        if box[0] == 0 or box[1] == 0 or box[2] == 1440 or box[3] == 1440:
            errors.append(f"{prefix}: subject alpha touches canvas edge")
        width = (box[2] - box[0]) / 1440
        max_fill = 1.0 if row["family"] == "Flower" and meta.get("fill_width_exception") == "flower_leaf_or_pad" else .90
        if not .55 <= width <= max_fill:
            errors.append(f"{prefix}: fill width {width:.1%} outside 55–{max_fill:.0%}")
    normalization = record(scales.get(variant))
    scale = normalization.get("scale")
    if not within(scale, 0, math.inf) or not scale or not math.isfinite(scale) or "Lanczos" not in str(normalization.get("fit", "")):
        errors.append(f"{prefix}: missing or invalid Lanczos normalization record")
    elif scale > 2:
        errors.append(f"{prefix}: Lanczos enlargement {scale:.2f}× exceeds 2.0×")
    plate_spec = record(backdrop.get(variant))
    mean, edge = plate_stats(plate)
    if plate_spec.get("fit_method") != "quadratic_rgb" or plate_spec.get("mean_rgb") != mean or plate_spec.get("edge_rgb") != edge:
        errors.append(f"{prefix}: backdrop fit method or RGB statistics mismatch")
    colour, contrast = clock_contrast(plate)
    declared = plate_spec.get("clock_contrast_ratio")
    if plate_spec.get("clock_rgb") != list(colour) or not within(declared, contrast - .001, contrast + .001):
        errors.append(f"{prefix}: backdrop clock contrast metadata disagrees with pixels")
    if contrast < 4.5:
        errors.append(f"{prefix}: backdrop minimum clock contrast {contrast:.2f}:1 is below 4.5:1")
    if plate_has_trace(plate):
        errors.append(f"{prefix}: backdrop contains non-quadratic detail (possible subject/shadow trace)")
    if box:
        try:
            path = study_source(studies_root, row, variant, record(sources.get(variant)))
            with Image.open(path) as image:
                source_box = normalization.get("source_bbox")
                issue = plate_comparison(plate, image.convert("RGB"), alpha.crop(box), source_box)
                if issue:
                    errors.append(f"{prefix}: {issue}")
                errors.extend(f"{prefix}: {issue}"
                              for issue in cutout_trace_checks(subject, plate, image.size, source_box))
        except (KeyError, OSError, ValueError) as exc:
            errors.append(f"{prefix}: source comparison failed: {exc}")
    return errors


def validate_catalogue(rows: list[dict]) -> list[str]:
    errors = []
    if len(rows) != 366:
        errors.append(f"Expected 366 rows; got {len(rows)}")
    if sorted(r["fold_no"] for r in rows) != list(range(1, 367)):
        errors.append("Fold numbers must be exactly 1–366")
    if len({r["name"].casefold() for r in rows}) != len(rows):
        errors.append("Duplicate subject names")
    if Counter(r["family"] for r in rows) != COUNTS:
        errors.append("Incorrect family distribution")
    for hemi in ("north", "south"):
        key = f"{hemi}_month_day"
        values = [r[key] for r in rows]
        calendar_days = {(date(2000, 1, 1) + timedelta(days=n)).strftime("%m-%d") for n in range(366)}
        if set(values) != calendar_days or len(values) != len(set(values)):
            errors.append(f"{hemi}: date mapping is not a leap-year permutation")
        mapping = {r[key]: r["fold_no"] for r in rows}
        for day, num in ANCHORS.items():
            if mapping.get(day) != num:
                errors.append(f"{hemi}: {day} must map to No. {num:03}")
        ordered = sorted(rows, key=lambda r: r[key])
        for i in range(2, len(ordered)):
            if len({r["family"] for r in ordered[i-2:i+1]}) == 1:
                errors.append(f"{hemi}: family run longer than two at {ordered[i][key]}")
    for row in rows:
        num = row["fold_no"]
        expected = (date(2000, 1, 1) + timedelta(days=num-1)).strftime("%m-%d")
        if row["north_month_day"] != expected or row["fold_id"] != f"No. {num:03}":
            errors.append(f"No. {num:03}: date-index or catalogue-label mismatch")
        paper = [row["paper_primary"], row.get("paper_accent", "")]
        if not paper[0] or any(p and p not in TOKENS for p in paper):
            errors.append(f"No. {num:03}: invalid paper token")
        if row["family"] == "Flower":
            if int(row["north_month_day"][:2]) != int(row["peak_bloom_month_north"]):
                errors.append(f"No. {num:03}: flower is outside declared bloom month")
        if row.get("field_note"):
            if len(row["field_note"]) >= 120:
                errors.append(f"No. {num:03}: note must be under 120 characters")
            if not row.get("field_note_source", "").startswith("https://"):
                errors.append(f"No. {num:03}: note has no recorded HTTPS primary source")
            if row.get("editorial_status") != "source_checked":
                errors.append(f"No. {num:03}: note is not source checked")
    return errors


def validate_candidate(folder, row, studies_root=ROOT / "assets/wallpapers", *, variant=DEFAULT_VARIANT):
    return validate_fold(folder, row, False, candidate=True, studies_root=studies_root, variant=variant)


def validate_fold(folder: Path, row: dict, production: bool, *, candidate=False,
                  studies_root=ROOT / "assets/wallpapers", variant=DEFAULT_VARIANT) -> list[str]:
    errors = []
    label = row["fold_id"]
    if not (folder / "meta.json").is_file():
        return [f"{label}: missing metadata ({folder})"]
    try:
        meta = load(folder / "meta.json")
    except (OSError, ValueError) as exc:
        return [f"{label}: invalid metadata: {exc}"]
    if not isinstance(meta, dict):
        return [f"{label}: invalid metadata object"]
    provenance = record(meta.get("provenance"))
    study = (provenance.get("kind") == "ai_study_cutout" or "backdrop" in meta
             or isinstance(meta.get("occlusion_mask_bbox"), dict)
             or (folder / f"backdrop_{variant}.webp").exists())
    if candidate and provenance.get("kind") != "ai_study_cutout":
        errors.append(f"{label}: expected AI study cutout provenance")
    for field, expected in (("id", row["fold_no"]), ("fold_id", row["fold_id"]),
                            ("name", row["name"]), ("family", row["family"])):
        if meta.get(field) != expected:
            errors.append(f"{label}: metadata {field} disagrees with catalogue")
    if "edition" in row and meta.get("edition") != row["edition"]:
        errors.append(f"{label}: metadata edition disagrees with content scope")
    note = meta.get("field_note", "")
    source = meta.get("field_note_source", "")
    if not isinstance(note, str) or not isinstance(source, str):
        errors.append(f"{label}: malformed field note or source")
    elif (production or not candidate or note) and (not note or not source.startswith("https://")):
        errors.append(f"{label}: missing sourced field note")
    if isinstance(note, str) and len(note) >= 120:
        errors.append(f"{label}: field note must be under 120 characters")
    for key in ("field_note", "field_note_source"):
        if key in row and meta.get(key) != row[key]:
            errors.append(f"{label}: metadata {key} disagrees with editorial ledger")
    expected_papers = [p for p in (row.get("paper_primary"), row.get("paper_accent")) if p]
    if expected_papers and meta.get("paper") != expected_papers:
        errors.append(f"{label}: paper materials disagree with catalogue")
    for placement in ("clock", "quiet"):
        anchor = record(record(meta.get("anchor")).get(placement))
        if not all(type(anchor.get(k)) in (float, int) for k in ("x", "y", "scale")):
            errors.append(f"{label}: missing {placement} normalized anchor")
            continue
        if not (0 <= anchor["x"] <= 1 and 0 <= anchor["y"] <= 1 and .55 <= anchor["scale"] <= 1):
            errors.append(f"{label}: {placement} anchor is outside its safe range")
        if placement == "quiet" and anchor["y"] < .3:
            errors.append(f"{label}: quiet anchor must preserve the top 30%")
    if not provenance or (not candidate and not meta.get("designer")):
        errors.append(f"{label}: missing provenance/designer")
    if candidate and (meta.get("art_status") != "candidate" or meta.get("release_approved") is not False
                      or meta.get("approval") or provenance.get("rights_status")):
        errors.append(f"{label}: candidate unexpectedly has approval or rights information")
    if production:
        if meta.get("art_status") != "approved" or meta.get("release_approved") is not True:
            errors.append(f"{label}: artwork has no production approval")
        approval = record(meta.get("approval"))
        if not approval.get("reviewer") or not approval.get("reviewed_on"):
            errors.append(f"{label}: missing named/date-stamped art approval")
        else:
            try:
                date.fromisoformat(approval["reviewed_on"])
            except (ValueError, TypeError):
                errors.append(f"{label}: art approval date must be an ISO calendar date")
        if provenance.get("rights_status") != "cleared":
            errors.append(f"{label}: rights have not been cleared")
        if not provenance.get("kind") or (not study and not provenance.get("source")):
            errors.append(f"{label}: provenance must identify the artwork origin and source")
        if meta.get("editorial_status") != "source_checked":
            errors.append(f"{label}: field note has not been source checked")
        if study:
            generator = record(provenance.get("generator"))
            terms = record(provenance.get("generator_terms"))
            if not all(isinstance(generator.get(key), str) and generator[key].strip()
                       for key in ("tool", "model", "version")):
                errors.append(f"{label}: missing study generator tool, model, or version")
            if not isinstance(terms.get("url"), str) or not terms["url"].startswith("https://"):
                errors.append(f"{label}: missing study generator terms URL")
            try:
                date.fromisoformat(terms.get("checked_on"))
            except (ValueError, TypeError):
                errors.append(f"{label}: missing valid study generator terms check date")
    if study or candidate:
        return errors + validate_study_assets(folder, row, meta, studies_root, variant)
    path = folder / f"subject_{variant}.webp"
    if not path.is_file():
        errors.append(f"{label}: missing {variant} subject")
        return errors
    try:
        with Image.open(path) as image:
            if image.height != 1440 or "A" not in image.getbands():
                errors.append(f"{label}: {variant} must be 1440px high with alpha")
            rgba = image.convert("RGBA")
            alpha = rgba.getchannel("A")
            if not alpha.getbbox() or alpha.getextrema()[0] != 0:
                errors.append(f"{label}: {variant} must contain subject and transparent background")
        declared = record(record(meta.get("variants")).get(variant)).get("sha256")
        if production and (not isinstance(declared, str) or len(declared) != 64):
            errors.append(f"{label}: missing {variant} asset checksum")
        if declared and declared != digest(path):
            errors.append(f"{label}: {variant} asset checksum mismatch")
    except (OSError, ValueError) as exc:
        errors.append(f"{label}: unreadable {variant}: {exc}")
    return errors


def required_folds(rows: list[dict], start: date, days: int) -> dict[str, set[int]]:
    if days < 90:
        raise ValueError("Production requires a minimum of 90 future days")
    maps = {hemi: {r[f"{hemi}_month_day"]: r["fold_no"] for r in rows} for hemi in ("north", "south")}
    result = {"north": set(), "south": set()}
    for n in range(days):
        day = (start + timedelta(days=n)).strftime("%m-%d")
        for hemi in maps:
            result[hemi].add(maps[hemi][day])
    return result


def validate_release(content: Path, start: date, days: int = 90, require_prelude: bool = True, *, variant=DEFAULT_VARIANT) -> dict:
    rows = load(content / "catalogue.json")
    errors = validate_catalogue(rows)
    required = required_folds(rows, start, days)
    # An Edition covers one calendar year. Never satisfy a rollover with the old
    # Edition's catalogue, even when the month/day happens to be identical.
    edition = rows[0]["edition"]
    if start.year != edition or (start + timedelta(days=days-1)).year != edition:
        errors.append("Buffer crosses/mismatches an Edition; validate and bundle the next Edition separately")
    both = sorted(required["north"] | required["south"])
    by_id = {r["fold_no"]: r for r in rows}
    for num in both:
        errors.extend(validate_fold(content / "production" / "folds" / str(edition) / f"{num:03}", by_id[num], True, variant=variant))
    # Install-time packs contain the whole production tree, including dates
    # outside the minimum buffer. Nothing unapproved may hide in those extras.
    for folder in sorted((content / "production" / "folds").glob("*/*")):
        if not folder.is_dir():
            errors.append(f"Unexpected file in production fold tree: {folder}")
            continue
        if folder.parent.name != str(edition):
            errors.append(f"Shipped Edition {folder.parent.name} has no registered canonical catalogue in this release")
            continue
        try:
            num = int(folder.name)
        except ValueError:
            errors.append(f"Invalid production fold directory: {folder}")
            continue
        if num not in by_id or folder.name != f"{num:03}":
            errors.append(f"Unknown/noncanonical production fold directory: {folder}")
        elif num not in both:
            errors.extend(validate_fold(folder, by_id[num], True, variant=variant))
    gate0 = load(content / "gate0" / "manifest.json") if (content / "gate0" / "manifest.json").exists() else {}
    approvals = gate0.get("approved", [])
    if len(set(approvals)) < 10:
        errors.append("Gate 0 needs ten distinct approved folds; candidates are not approvals")
    for num in set(approvals):
        if num not in by_id:
            errors.append(f"Gate 0 approval references unknown fold {num}")
        else:
            errors.extend(validate_fold(content / "gate0" / "folds" / str(edition) / f"{num:03}", by_id[num], True, variant=variant))
    if require_prelude:
        prelude = content / "production" / "prelude-2027" / "manifest.json"
        if not prelude.exists():
            errors.append("December Prelude: no approved 31-day manifest")
        else:
            data = load(prelude)
            if data.get("id") != "prelude-2027" or data.get("year") != 2027 or data.get("hemisphere_policy") != "shared":
                errors.append("December Prelude: expected the explicit global 2027 gift schedule")
            if data.get("release_approved") is not True:
                errors.append("December Prelude: schedule has no release approval")
            records = data.get("folds", [])
            if sorted(r.get("date", "") for r in records) != [f"2027-12-{n:02}" for n in range(1, 32)]:
                errors.append("December Prelude: all 31 date approvals are required")
            if len({r.get("fold_no") for r in records}) != 31 or len({r.get("name") for r in records}) != 31:
                errors.append("December Prelude: 31 distinct folds are required")
            for row in records:
                if not all(k in row for k in ("fold_no", "fold_id", "name", "family")):
                    errors.append("December Prelude: malformed fold entry")
                    continue
                canonical = by_id.get(row["fold_no"])
                if canonical is None or row.get("date") != "2027-" + canonical["north_month_day"] or not canonical["north_month_day"].startswith("12-"):
                    errors.append("December Prelude: date must use its canonical northern December fold")
                    continue
                for key in ("fold_id", "name", "family", "field_note", "field_note_source"):
                    if row.get(key, "") != canonical.get(key, ""):
                        errors.append(f"December Prelude: {key} disagrees with canonical ledger for {row['fold_no']}")
                expected = dict(canonical, edition=2027)
                errors.extend(validate_fold(prelude.parent / f"{row['fold_no']:03}", expected, True, variant=variant))
            expected_dirs = {f"{r['fold_no']:03}" for r in records if isinstance(r.get("fold_no"), int)}
            for folder in prelude.parent.iterdir():
                if folder.is_dir() and folder.name not in expected_dirs:
                    errors.append(f"Unmanifested Prelude folder would be shipped: {folder.name}")
    return {"release_ready": not errors, "edition": edition, "from": start.isoformat(), "days": days,
            "required_north": sorted(required["north"]), "required_south": sorted(required["south"]),
            "required_unique_folds": len(both), "errors": errors}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    add_variant_argument(parser)
    parser.add_argument("--content", type=Path, default=ROOT / "content")
    scope = parser.add_mutually_exclusive_group()
    scope.add_argument("--release", action="store_true")
    scope.add_argument("--candidates", metavar="FOLD_ROOT", type=Path)
    parser.add_argument("--folds", metavar="ID", type=int, nargs="+",
                        help="Candidate IDs to check. By default checks every ID in the study manifest.")
    parser.add_argument("--from-date", type=date.fromisoformat, default=date(2028, 1, 1))
    parser.add_argument("--days", type=int, default=90)
    parser.add_argument("--report", type=Path)
    args = parser.parse_args()
    if args.folds and not args.candidates:
        parser.error("--folds requires --candidates")
    if args.candidates:
        rows = load(args.content / "catalogue.json")
        by_id = {row["fold_no"]: row for row in rows}
        expected = sorted(set(args.folds or study_manifest(ROOT / "assets/wallpapers")))
        if not all(num in by_id for num in expected):
            parser.error("--folds must contain canonical fold IDs")
        errors_by_fold = {f"{num:03}": validate_candidate(args.candidates / f"{num:03}", by_id[num], variant=args.variant) for num in expected}
        errors = validate_catalogue(rows) + [issue for issues in errors_by_fold.values() for issue in issues]
        report = {"scope": "candidates", "release_ready": False, "folds_checked": len(expected),
                  "folds_passed": sum(not issues for issues in errors_by_fold.values()),
                  "findings": {num: issues for num, issues in errors_by_fold.items() if issues}, "errors": errors}
    elif args.release:
        report = validate_release(args.content, args.from_date, args.days, variant=args.variant)
    else:
        rows = load(args.content / "catalogue.json")
        errors = validate_catalogue(rows)
        by_id = {r["fold_no"]: r for r in rows}
        for num in load(args.content / "manifest.json")["reference_fold_numbers"]:
            errors.extend(validate_fold(args.content / "reference" / "folds" / "2028" / f"{num:03}", by_id[num], False, variant=args.variant))
        report = {"reference_valid": not errors, "release_ready": False, "errors": errors,
                  "note": "Passing reference validation does not authorize production release."}
    if not args.candidates:
        reference_errors = validate_references(ROOT)
        report["errors"].extend(reference_errors)
        report["identity_references_valid"] = not reference_errors
        if args.release:
            report["release_ready"] = not report["errors"]
        else:
            report["reference_valid"] = not report["errors"]
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(json.dumps(report, indent=2) + "\n")
    display = dict(report)
    display.pop("findings", None)
    if len(report["errors"]) > 12:
        display["errors"] = report["errors"][:12]
        display["additional_errors"] = len(report["errors"]) - 12
    print(json.dumps(display, indent=2))
    raise SystemExit(bool(report["errors"]))


if __name__ == "__main__":
    main()
