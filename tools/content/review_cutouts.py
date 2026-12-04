"""Render local candidate study comparisons and 200% edge crops."""

import argparse
import hashlib
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont, ImageOps


from paper_variant import DEFAULT_VARIANT

ROOT = Path(__file__).resolve().parents[2]
FONT = ROOT / "app/src/main/res/font/fraunces_weight_300.ttf"
GRAIN = ROOT / "app/src/main/res/drawable-nodpi/paper_grain.png"
THEMES = (DEFAULT_VARIANT,)
PANEL = (144, 320)
EDGE_SIZE = 100
PAPER = "#f2ede4"
INK = "#2a2622"


def native_preview(folder, theme, report_path, report):
    key = f"folds/2028/{folder.name}"
    assets = ("meta.json", f"subject_{theme}.webp", f"backdrop_{theme}.webp")
    preview = report_path.parent / "previews" / f"folds-2028-{folder.name}-{theme}.png"
    hashes = report.get("asset_sha256", {})
    if not preview.is_file() or preview.stat().st_mtime > report_path.stat().st_mtime:
        return None
    for name in assets:
        path = folder / name
        if hashlib.sha256(path.read_bytes()).hexdigest() != hashes.get(f"{key}/{name}"):
            return None
    return preview


def preview_layers(subject, plate, meta, theme, grain):
    # Approximation for folds without a matching Android frame. Android solves
    # glyph occlusion natively and uses BlurMaskFilter for the two shadows.
    width, height = (360, 800)
    canvas = ImageOps.fit(plate, (width, height), Image.Resampling.BILINEAR).convert("RGBA")
    colour = tuple(meta["backdrop"][theme]["clock_rgb"])
    tile = Image.new("RGBA", grain.size, "white" if colour[0] < 100 else "black")
    tile.putalpha(grain)
    for y in range(0, height, tile.height):
        for x in range(0, width, tile.width):
            canvas.alpha_composite(tile, (x, y))
    draw = ImageDraw.Draw(canvas)
    size = round(width * .21)
    font = ImageFont.truetype(FONT, size)
    glyphs = "09:11"
    widths = [draw.textlength(letter, font=font) for letter in glyphs]
    tracking = -.03 * size
    x = (width - sum(widths) - tracking * (len(glyphs) - 1)) / 2
    baseline = round(height * .18) + font.getmetrics()[0]
    for glyph, advance in zip(glyphs, widths):
        draw.text((x, baseline), glyph, font=font, anchor="ls", fill=colour)
        x += advance + tracking
    anchor = meta["anchor"]["clock"]
    side = round(width * anchor["scale"])
    left = round(width * anchor["x"] - side / 2)
    top = round(height * anchor["y"])
    laid = Image.new("RGBA", canvas.size)
    laid.alpha_composite(subject.resize((side, side), Image.Resampling.LANCZOS), (left, top))
    alpha = laid.getchannel("A")
    for blur, shift, light, dark in ((.025, .03, .26, .50), (.006, .005, .14, .30)):
        offset = round(side * shift)
        mask = alpha.filter(ImageFilter.GaussianBlur(side * blur))
        shadow = Image.new("RGBA", canvas.size)
        shadow.putalpha(mask.point(lambda value: round(value * (dark if theme == "dark" else light))))
        canvas.alpha_composite(shadow, (offset, offset))
    canvas.alpha_composite(laid)
    return canvas.convert("RGB")


def edge_crops(original, subject, plate, meta, theme):
    alpha = subject.getchannel("A")
    box = alpha.getbbox()
    source_box = meta["canvas_normalization"][theme]["source_bbox"]
    left, top, right, bottom = box
    sl, st, sr, sb = source_box
    sx, sy = (sr - sl) / (right - left), (sb - st) / (bottom - top)
    # Reproject the plate into the cutout's own source coordinates. This view
    # makes edge contamination visible without the decorative runtime shadow.
    transform = (sx * plate.width / original.width, 0, (sl - left * sx) * plate.width / original.width,
                 0, sy * plate.height / original.height, (st - top * sy) * plate.height / original.height)
    bg = plate.transform(subject.size, Image.Transform.AFFINE, transform, Image.Resampling.BILINEAR).convert("RGBA")
    bg.alpha_composite(subject)
    solid = alpha.point(lambda value: 255 if value >= 16 else 0)
    if solid.getbbox() is None:
        solid = alpha
    l, t, r, b = solid.getbbox()
    lines = (
        [(x, t) for x in range(l, r)], [(x, b - 1) for x in range(l, r)],
        [(l, y) for y in range(t, b)], [(r - 1, y) for y in range(t, b)],
    )
    points = [max(line, key=lambda point: alpha.getpixel(point)) for line in lines]
    # A model can erase both antennae and move the entire top edge down. Sample
    # the open space above the middle as well as the four surviving extrema.
    points.append(((l + r) // 2, max(0, t - EDGE_SIZE // 4)))
    # Keep the reprojected study coordinates inside the fitted plate.
    min_x = max(0, math.ceil(left - sl / sx))
    min_y = max(0, math.ceil(top - st / sy))
    max_x = min(subject.width, math.floor(left + (original.width - sl) / sx)) - EDGE_SIZE
    max_y = min(subject.height, math.floor(top + (original.height - st) / sy)) - EDGE_SIZE
    for x, y in points:
        x0 = min(max(x - EDGE_SIZE // 2, min_x), max_x)
        y0 = min(max(y - EDGE_SIZE // 2, min_y), max_y)
        ox = min(max(round(sl + (x - left) * sx) - EDGE_SIZE // 2, 0), original.width - EDGE_SIZE)
        oy = min(max(round(st + (y - top) * sy) - EDGE_SIZE // 2, 0), original.height - EDGE_SIZE)
        yield tuple(
            image.crop((cx, cy, cx + EDGE_SIZE, cy + EDGE_SIZE)).resize(
                (EDGE_SIZE * 2, EDGE_SIZE * 2), Image.Resampling.NEAREST)
            for image, cx, cy in ((original, ox, oy), (bg, x0, y0))
        )


def labelled_cell(destination, image, x, y, size, label):
    thumb = ImageOps.contain(image, size, Image.Resampling.LANCZOS)
    destination.paste(thumb, (x + (size[0] - thumb.width) // 2, y))
    ImageDraw.Draw(destination).text((x + 4, y + size[1] + 3), label, fill=INK)


def render_sheet(folders, destination, report_path, report, grain):
    col, image_h = PANEL
    row = image_h + 42
    sheet = Image.new("RGB", (2 * col, row * len(folders)), PAPER)
    for index, folder in enumerate(folders):
        meta = json.loads((folder / "meta.json").read_text(encoding="utf-8"))
        size = EDGE_SIZE * 2
        details = Image.new("RGB", (2 * size, 24 + 5 * (size + 18)), PAPER)
        ImageDraw.Draw(sheet).text((4, index * row + 4),
                                   f'{meta["fold_id"]}  {meta["name"]}  |  Candidate', fill=INK)
        ImageDraw.Draw(details).text((4, 4),
                                     f'{meta["fold_id"]}  {meta["name"]}  |  Edge samples at 200%', fill=INK)
        for theme_index, theme in enumerate(THEMES):
            source = ROOT / meta["provenance"]["sources"][theme]["path"]
            with Image.open(source) as original, Image.open(folder / f"subject_{theme}.webp") as subject, \
                    Image.open(folder / f"backdrop_{theme}.webp") as plate:
                path = native_preview(folder, theme, report_path, report) if report else None
                if path is None:
                    preview = preview_layers(subject, plate, meta, theme, grain)
                else:
                    with Image.open(path) as frame:
                        preview = frame.convert("RGB")
                x, y = theme_index * 2 * col, index * row + 20
                labelled_cell(sheet, original, x, y, PANEL, f"{theme.title()} study")
                labelled_cell(sheet, preview, x + col, y, PANEL, "Android 09:11" if path else "Approx. 09:11")
                for edge_index, pair in enumerate(edge_crops(original, subject, plate, meta, theme)):
                    top = 24 + edge_index * (size + 18)
                    edge = ("top", "bottom", "left", "right", "top centre")[edge_index]
                    for compare_index, image in enumerate(pair):
                        kind = "source" if compare_index == 0 else "cutout"
                        labelled_cell(details, image, (theme_index * 2 + compare_index) * size, top,
                                      (size, size), f"{theme.title()} {edge} / {kind}")
        details.save(destination / f"{folder.name}-edges-200.png")
    sheet.save(destination / f"overview-{folders[0].name}-{folders[-1].name}.jpg", quality=93, subsampling=0)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("candidates", type=Path, help="Parent directory of three-digit fold folders")
    parser.add_argument("--folds", nargs="+", type=int)
    parser.add_argument("--output", type=Path, default=ROOT / "build/cutout-review")
    parser.add_argument("--native-report", type=Path, help="Candidate sweep report beside its previews directory")
    args = parser.parse_args()
    folders = sorted(path.parent for path in args.candidates.glob("[0-9][0-9][0-9]/meta.json"))
    if args.folds:
        folders = [folder for folder in folders if int(folder.name) in args.folds]
        if {int(folder.name) for folder in folders} != set(args.folds):
            parser.error("one or more selected candidates are missing")
    if not folders:
        parser.error("no candidate folds found")
    report = json.loads(args.native_report.read_text(encoding="utf-8")) if args.native_report else {}
    if report and report.get("scope") != "candidate":
        parser.error("expected a candidate-scope native report")
    args.output.mkdir(parents=True, exist_ok=True)
    with Image.open(GRAIN) as grain_asset:
        grain = grain_asset.getchannel("A")
    for offset in range(0, len(folders), 4):
        render_sheet(folders[offset:offset + 4], args.output, args.native_report, report, grain)


if __name__ == "__main__":
    main()
