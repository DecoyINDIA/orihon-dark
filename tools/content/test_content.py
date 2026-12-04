"""Run with python -m unittest discover -s tools/content -p 'test_*.py'."""
import copy
from paper_variant import DEFAULT_VARIANT
from datetime import date
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_content import compile_content, write_json
from build_prelude import manifest as prelude_manifest
from validate_content import (MODEL_REVISION, WEIGHTS_SHA256, clock_contrast, cutout_trace_checks, digest, load,
                              plate_stats, required_folds, validate_candidate, validate_catalogue,
                              validate_fold, validate_release)

ROOT = Path(__file__).resolve().parents[2]


class ContentTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.rows = load(ROOT / "content" / "catalogue.json")

    def test_canonical_catalogue_and_all_day_maps(self):
        self.assertEqual([], validate_catalogue(self.rows))

    def test_southern_hemisphere_changes_buffer(self):
        needed = required_folds(self.rows, date(2028, 1, 1), 90)
        self.assertEqual(90, len(needed["north"]))
        self.assertEqual(90, len(needed["south"]))
        self.assertGreater(len(needed["north"] | needed["south"]), 90)
        self.assertIn(189, needed["south"])
        self.assertNotIn(189, needed["north"])

    def test_century_leap_rules(self):
        for year, expected in ((2027, False), (2028, True), (2029, False), (2100, False), (2400, True)):
            needed = required_folds(self.rows, date(year, 1, 1), 90)
            for hemi in needed:
                self.assertEqual(expected, 60 in needed[hemi], (year, hemi))

    def test_reject_short_buffer(self):
        with self.assertRaises(ValueError):
            required_folds(self.rows, date(2028, 1, 1), 89)

    def test_duplicate_mapping_and_moved_anchor_rejected(self):
        changed = copy.deepcopy(self.rows)
        changed[0]["south_month_day"] = "01-02"
        errors = validate_catalogue(changed)
        self.assertTrue(any("permutation" in e for e in errors))
        self.assertTrue(any("01-01 must map" in e for e in errors))

    def test_unsourced_note_rejected(self):
        changed = copy.deepcopy(self.rows)
        changed[0]["field_note_source"] = ""
        self.assertTrue(any("primary source" in e for e in validate_catalogue(changed)))

    def test_no_ui_accent_in_art(self):
        changed = copy.deepcopy(self.rows)
        changed[0]["paper_accent"] = "shu"
        self.assertTrue(any("paper token" in e for e in validate_catalogue(changed)))

    def test_reference_layers_have_alpha(self):
        for num in (1, 35, 189):
            folder = ROOT / "content/reference/folds/2028" / f"{num:03}"
            self.assertEqual([], validate_fold(folder, self.rows[num-1], False))

    def test_reference_never_satisfies_production(self):
        errors = validate_fold(ROOT / "content/reference/folds/2028/001", self.rows[0], True)
        self.assertTrue(any("no production approval" in e for e in errors))
        self.assertTrue(any("rights have not" in e for e in errors))

    def study_candidate(self, tmp):
        row = self.rows[0]
        folder = tmp / "001"
        folder.mkdir()
        studies = tmp / "studies"
        meta = load(ROOT / "content/reference/folds/2028/001/meta.json")
        meta.update(art_status="candidate", release_approved=False, approval={}, provenance={
            "kind": "ai_study_cutout", "sources": {}, "cutout_model": {
                "name": "onnx-community/BiRefNet-ONNX", "revision": MODEL_REVISION,
                "weights_sha256": WEIGHTS_SHA256, "licence_text": "license: mit",
                "licence_source": f"https://huggingface.co/onnx-community/BiRefNet-ONNX/blob/{MODEL_REVISION}/README.md",
            },
        }, occlusion_mask_bbox={}, canvas_normalization={}, backdrop={}, variants={})
        study = {"id": 1, "filename": "001-test.png", "variants": {}}
        for variant, colour, left in (("light", (220, 215, 209), 200), ("dark", (38, 27, 42), 180)):
            # Deliberately different mask boxes. An old shared-mask check fails this healthy pair.
            subject = Image.new("RGBA", (1440, 1440))
            ImageDraw.Draw(subject).rectangle((left, 500, left + 979, 899), fill="#915431")
            plate = Image.new("RGB", (270, 600), colour)
            original = Image.new("RGB", (600, 1000), colour)
            src_box = [40, 400, 560, 610]
            ImageDraw.Draw(original).rectangle((40, 400, 559, 609), fill="#915431")
            relative = Path("originals") / variant / study["filename"]
            path = studies / relative
            path.parent.mkdir(parents=True)
            original.save(path)
            study["variants"][variant] = {"sha256": digest(path)}
            meta["provenance"]["sources"][variant] = {
                "path": (Path("assets/wallpapers") / relative).as_posix(), "sha256": digest(path),
            }
            meta["occlusion_mask_bbox"][variant] = [round(n / 1440, 6) for n in subject.getbbox()]
            meta["canvas_normalization"][variant] = {"scale": 1.88, "fit": "Lanczos", "source_bbox": src_box}
            for stem, image, key in (("subject", subject, "variants"), ("backdrop", plate, "backdrop")):
                output = folder / f"{stem}_{variant}.webp"
                image.save(output, lossless=True)
                meta[key][variant] = {"sha256": digest(output), "size": list(image.size), "bytes": output.stat().st_size}
            mean, edge = plate_stats(plate)
            rgb, ratio = clock_contrast(plate)
            meta["backdrop"][variant].update(fit_method="quadratic_rgb", mean_rgb=mean, edge_rgb=edge,
                                              clock_rgb=list(rgb), clock_contrast_ratio=ratio)
        write_json(folder / "meta.json", meta)
        write_json(studies / "manifest.json", {"items": [study]})
        return folder, row, meta, studies

    def test_study_checks_selected_mask_and_candidate_fails_release(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder, row, meta, studies = self.study_candidate(Path(tmp))
            self.assertEqual([], validate_candidate(folder, row, studies))
            errors = validate_fold(folder, row, True, studies_root=studies)
            self.assertTrue(any("no production approval" in e for e in errors))
            self.assertTrue(any("generator terms" in e for e in errors))
            meta["occlusion_mask_bbox"]["dark"] = meta["occlusion_mask_bbox"]["light"]
            write_json(folder / "meta.json", meta)
            self.assertEqual(["No. 001 dark: occlusion mask bbox disagrees with its alpha"],
                             validate_candidate(folder, row, studies, variant="dark"))
            self.assertEqual([], validate_candidate(folder, row, studies, variant="light"))

    def test_study_plate_checks_bytes_trace_and_contrast(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder, row, _, studies = self.study_candidate(Path(tmp))
            path = folder / "backdrop_dark.webp"
            plate = Image.new("RGB", (270, 600), "#999999")
            ImageDraw.Draw(plate).rectangle((160, 85, 230, 125), fill="#444444")
            plate.save(path, lossless=True)
            errors = validate_candidate(folder, row, studies, variant="dark")
            self.assertTrue(any("dark: backdrop checksum" in e for e in errors))
            # Rehashing the changed file does not clear the independent pixel checks.
            meta = load(folder / "meta.json")
            meta["backdrop"]["dark"].update(sha256=digest(path), bytes=path.stat().st_size)
            write_json(folder / "meta.json", meta)
            errors = validate_candidate(folder, row, studies, variant="dark")
            self.assertTrue(any("dark: backdrop minimum clock contrast" in e for e in errors))
            self.assertTrue(any("dark: backdrop contains non-quadratic detail" in e for e in errors))
            self.assertTrue(any("dark: backdrop differs" in e for e in errors))

    def test_study_cutout_screen_flags_backdrop_tint_and_soft_shadow(self):
        plate = Image.new("RGB", (270, 600), (210, 210, 210))
        subject = Image.new("RGBA", (1440, 1440))
        pixels = ImageDraw.Draw(subject)
        pixels.rectangle((180, 400, 1259, 879), fill=(51, 40, 36, 255))
        pixels.rectangle((180, 388, 1259, 399), fill=(210, 210, 210, 128))
        pixels.rectangle((180, 880, 1259, 1023), fill=(183, 183, 183, 128))
        errors = cutout_trace_checks(subject, plate, (600, 1000), [20, 300, 580, 650])
        self.assertTrue(any("possible halo" in e for e in errors))
        self.assertTrue(any("possible leftover shadow" in e for e in errors))

    def test_gate_zero_candidates_are_complete_layers_but_not_approved(self):
        manifest_path = ROOT / "content/gate0/manifest.json"
        if not manifest_path.exists():
            self.skipTest("Optional Blender candidate package not generated")
        manifest = load(manifest_path)
        self.assertEqual(10, len(manifest["candidates"]))
        self.assertEqual([], manifest["approved"])
        self.assertFalse(manifest["gate0_passed"])
        for num in manifest["candidates"]:
            folder = ROOT / "content/gate0/folds/2028" / f"{num:03}"
            self.assertEqual([], validate_fold(folder, self.rows[num-1], False))
            self.assertTrue(validate_fold(folder, self.rows[num-1], True))

    def test_release_fails_closed_without_art_or_prelude(self):
        report = validate_release(ROOT / "content", date(2028, 1, 1))
        self.assertFalse(report["release_ready"])
        self.assertTrue(any("Gate 0" in e for e in report["errors"]))
        self.assertTrue(any("Prelude" in e for e in report["errors"]))

    def test_rollover_cannot_borrow_same_dates_from_old_edition(self):
        report = validate_release(ROOT / "content", date(2028, 12, 1))
        self.assertTrue(any("crosses/mismatches" in e for e in report["errors"]))

    def test_every_shipped_fold_is_checked_beyond_minimum_buffer(self):
        needed = required_folds(self.rows, date(2028, 1, 1), 90)
        outside = next(r for r in self.rows if r["fold_no"] not in needed["north"] | needed["south"])
        with tempfile.TemporaryDirectory() as tmp:
            content = Path(tmp)
            write_json(content / "catalogue.json", self.rows)
            extra = content / "production/folds/2028" / f"{outside['fold_no']:03}"
            extra.mkdir(parents=True)
            with patch("validate_content.validate_fold", return_value=[]) as check:
                validate_release(content, date(2028, 1, 1), require_prelude=False)
            check.assert_any_call(extra, outside, True, variant=DEFAULT_VARIANT)

    def test_shipped_unknown_edition_and_noncanonical_folder_are_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            content = Path(tmp)
            write_json(content / "catalogue.json", self.rows)
            (content / "production/folds/2029/001").mkdir(parents=True)
            (content / "production/folds/2028/1").mkdir(parents=True)
            (content / "production/folds/2028/extra.webp").touch()
            report = validate_release(content, date(2028, 1, 1), require_prelude=False)
            self.assertTrue(any("Shipped Edition 2029" in e for e in report["errors"]))
            self.assertTrue(any("noncanonical" in e for e in report["errors"]))
            self.assertTrue(any("Unexpected file" in e for e in report["errors"]))

    def test_prelude_is_explicit_global_schedule_and_never_an_approval(self):
        data = prelude_manifest(self.rows)
        self.assertEqual("shared", data["hemisphere_policy"])
        self.assertFalse(data["release_approved"])
        self.assertEqual(list(range(336, 367)), [r["fold_no"] for r in data["folds"]])
        self.assertEqual([f"2027-12-{day:02}" for day in range(1, 32)], [r["date"] for r in data["folds"]])
        with tempfile.TemporaryDirectory() as tmp:
            content = Path(tmp)
            write_json(content / "catalogue.json", self.rows)
            data["folds"][0]["name"] = "An unrelated subject"
            data["folds"][1]["date"] = "2027-12-01"
            write_json(content / "production/prelude-2027/manifest.json", data)
            report = validate_release(content, date(2028, 1, 1))
            self.assertTrue(any("schedule has no release approval" in e for e in report["errors"]))
            self.assertTrue(any("name disagrees" in e for e in report["errors"]))
            self.assertTrue(any("all 31 date approvals" in e for e in report["errors"]))
            self.assertTrue(any("canonical northern December" in e for e in report["errors"]))

    def test_all_published_notes_are_sourced_and_short(self):
        self.assertTrue(all("field_note_draft" not in r for r in self.rows))
        notes = [r for r in self.rows if r.get("field_note")]
        self.assertGreaterEqual(len(notes), 5)
        self.assertEqual(len(load(ROOT / "content/editorial_notes.json")["notes"]), len(notes))
        self.assertTrue(all(len(r["field_note"]) < 120 for r in notes))
        self.assertTrue(all(r["field_note_source"].startswith("https://") for r in notes))


if __name__ == "__main__":
    unittest.main()
