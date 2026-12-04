"""Propose shared Inline clock anchors from both candidate masks before a native sweep."""

import argparse
from functools import lru_cache
import hashlib
import json
from pathlib import Path
import shutil

import numpy as np
from PIL import Image, ImageDraw, ImageFont


from paper_variant import DEFAULT_VARIANT

ROOT = Path(__file__).resolve().parents[2]
WIDTH, HEIGHT = 360, 800
SAMPLE_TIMES = ("09:11", "23:59", "00:00", "11:11", "12:34", "20:08")


def sample_glyphs():
    size = round(WIDTH * .21)
    font = ImageFont.truetype(ROOT / "app/src/main/res/font/fraunces_weight_300.ttf", size)
    baseline = round(HEIGHT * .18) + font.getmetrics()[0]
    tracking = -.03 * size
    for time in SAMPLE_TIMES:
        advances = [font.getlength(char) for char in time]
        x = (WIDTH - sum(advances) - tracking * (len(time) - 1)) / 2
        glyphs = []
        for char, advance in zip(time, advances):
            if char != ":":
                mask = Image.new("L", (WIDTH, HEIGHT))
                ImageDraw.Draw(mask).text((x, baseline), char, anchor="ls", font=font, fill=255)
                left, top, right, bottom = mask.getbbox()
                pixels = np.asarray(mask.crop((left, top, right, bottom)), dtype=np.float32)
                glyphs.append((left, top, pixels, 255 * pixels.sum()))
            x += advance + tracking
        yield glyphs


def measure(mask, left, anchor_top, glyphs):
    worst = 0.0
    for x, y, glyph, area in glyphs:
        y -= anchor_top
        x -= left
        height, width = glyph.shape
        start_y, end_y = max(0, y), min(mask.shape[0], y + height)
        start_x, end_x = max(0, x), min(mask.shape[1], x + width)
        if start_y < end_y and start_x < end_x:
            covered = (mask[start_y:end_y, start_x:end_x]
                       * glyph[start_y - y:end_y - y, start_x - x:end_x - x]).sum() / area
            worst = max(worst, float(covered))
    return worst


def propose(folder, meta, samples):
    anchor = meta["anchor"]["clock"]
    side = round(WIDTH * anchor["scale"])
    left = round(WIDTH * anchor["x"] - side / 2)
    masks = []
    for variant in (DEFAULT_VARIANT,):
        with Image.open(folder / f"subject_{variant}.webp") as subject:
            alpha = subject.getchannel("A").resize((side, side), Image.Resampling.BILINEAR)
            masks.append(np.asarray(alpha, dtype=np.float32))
    @lru_cache(maxsize=None)
    def overlap(variant, sample, top):
        return measure(masks[variant], left, top, samples[sample])

    def safe_overlap(variant, sample, top):
        # Raising the glyphs by 8 dp has the same relative geometry as
        # lowering the subject by 8 px at this 360 dp sample viewport.
        for nudge in range(0, 81, 8):
            value = overlap(variant, sample, top + nudge)
            if value <= .23:
                return value
        return 0

    best = None
    for top in range(round(.36 * HEIGHT), round(.08 * HEIGHT) - 1, -2):
        coverage = [max(safe_overlap(theme, sample, top) for sample in range(len(samples)))
                    for theme in range(len(masks))]
        minimum = min(coverage)
        if minimum >= .045:
            return round(top / HEIGHT, 6)
        if minimum >= .01 and (best is None or minimum > best[0]):
            best = minimum, top
    if best is not None:
        return round(best[1] / HEIGHT, 6)
    return None


def stage_candidate(source, destination, meta, anchor):
    def require_candidate(record):
        if (record.get("art_status") != "candidate" or record.get("release_approved") is not False
                or record.get("approval") or record.get("provenance", {}).get("rights_status")):
            raise ValueError(f"Expected unapproved candidate metadata for {source.name}")

    require_candidate(meta)
    output_meta = destination / "meta.json"
    if output_meta.is_file():
        require_candidate(json.loads(output_meta.read_text(encoding="utf-8")))
    destination.mkdir(parents=True, exist_ok=True)
    for prefix, field in (("subject", "variants"), ("backdrop", "backdrop")):
        for theme in (DEFAULT_VARIANT,):
            filename = f"{prefix}_{theme}.webp"
            original = source / filename
            with original.open("rb") as stream:
                sha = hashlib.file_digest(stream, "sha256").hexdigest()
            if sha != meta[field][theme]["sha256"]:
                raise ValueError(f"{original}: checksum mismatch")
            shutil.copyfile(original, destination / filename)
    if anchor is None or anchor == meta["anchor"]["clock"]["y"]:
        shutil.copyfile(source / "meta.json", output_meta)
    else:
        meta["anchor"]["clock"]["y"] = anchor
        meta.pop("build_signature", None)
        original_sha = hashlib.sha256((source / "meta.json").read_bytes()).hexdigest()
        meta["clock_anchor_fit"] = {"method": "sampled_inline_auto", "input_metadata_sha256": original_sha}
        pending = output_meta.with_suffix(".tmp")
        pending.write_text(json.dumps(meta, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")
        pending.replace(output_meta)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("candidates", type=Path)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--keep", type=Path, help="Keep the already verified overrides in this JSON map")
    parser.add_argument("--stage", type=Path, help="Copy checked candidate images and adjusted metadata into an ignored build folder")
    parser.add_argument("--folds", type=int, nargs="+")
    args = parser.parse_args()
    if args.stage:
        args.stage = args.stage.resolve()
        if not args.stage.is_relative_to(ROOT / "build") or args.stage == args.candidates.resolve():
            parser.error("staging needs a separate ignored build directory")
    anchors = json.loads(args.keep.read_text(encoding="utf-8")) if args.keep else {}
    samples = list(sample_glyphs())
    missing = []
    staged = set()
    for metadata in sorted(args.candidates.glob("[0-9][0-9][0-9]/meta.json")):
        folder = metadata.parent
        fold = folder.name
        if args.folds and int(fold) not in args.folds:
            continue
        staged.add(int(fold))
        meta = json.loads(metadata.read_text(encoding="utf-8"))
        if fold not in anchors:
            anchor = propose(folder, meta, samples)
            if anchor is None:
                missing.append(fold)
            else:
                anchors[fold] = anchor
        if args.stage:
            stage_candidate(folder, args.stage / fold, meta, anchors.get(fold))
    if args.folds and (absent := set(args.folds) - staged):
        parser.error(f"candidate folders missing: {sorted(absent)}")
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(anchors, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print(f"{len(anchors)} anchor overrides. No safe sampled placement for: {', '.join(missing) or 'none'}")


if __name__ == "__main__":
    main()
