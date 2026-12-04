"""Exercise actual copy drift without changing source files in the checkout."""
import json
from pathlib import Path
import shutil
import tempfile
import unittest

from validate_references import LEDGER, ROOT, validate_references


class IdentityReferenceTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        ledger = json.loads((ROOT / LEDGER).read_text())
        files = {str(LEDGER), ledger["canonical_catalogue"], ledger["reference_picker"]["file"]}
        files |= {entry["file"] for entry in ledger["references"] + ledger["counts"]}
        for relative in files:
            target = self.root / relative
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(ROOT / relative, target)

    def change(self, relative, old, new):
        path = self.root / relative
        source = path.read_text()
        self.assertIn(old, source)
        path.write_text(source.replace(old, new))

    def test_current_copy_and_picker_resolve_to_the_canonical_catalogue(self):
        self.assertEqual([], validate_references(self.root))

    def test_changed_subject_label_and_misbound_picker_are_rejected(self):
        self.change("app/src/main/res/values/strings_ui.xml", ">Crane</string>", ">Swan</string>")
        self.change("app/src/main/java/com/orihon/app/ui/SettingsScreen.kt", "listOf(1, 35, 189)", "listOf(35, 1, 189)")
        errors = validate_references(self.root)
        self.assertTrue(any("reference_crane_label" in error for error in errors))
        self.assertTrue(any("picker resource order" in error for error in errors))

    def test_listing_date_drift_is_rejected(self):
        self.change("store/listing.md", "source for fold 060", "source for fold 061")
        self.assertTrue(any("listing_missing_leap_fold" in error for error in validate_references(self.root)))

    def test_changed_canonical_identity_cannot_silently_reuse_the_old_claim(self):
        self.change("catalogue/orihon_almanac_2028.json", '"Sacred Lotus"', '"American Lotus"')
        errors = validate_references(self.root)
        self.assertTrue(any("name disagrees" in error for error in errors))

    def test_new_literal_claims_must_be_registered_and_valid(self):
        path = self.root / "app/src/main/res/values/strings_extra.xml"
        path.write_text('<resources><string name="wrong">Dragon (No. 309). Unknown (No. 999).</string></resources>')
        errors = validate_references(self.root)
        self.assertTrue(any("No. 309 needs an explicit" in error for error in errors))
        self.assertTrue(any("unknown literal No. 999" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
