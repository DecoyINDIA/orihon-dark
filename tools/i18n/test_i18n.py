import sys
from pathlib import Path
import unittest
import tempfile
import json
import xml.etree.ElementTree as ET

sys.path.insert(0,str(Path(__file__).resolve().parent))
from extract_ui import literals, decode_kotlin, android_text, key_for, resource_text
from validate import validate, packaged_resource_errors, reviewed, catalogue_errors


class I18nTests(unittest.TestCase):
    def test_comments_and_nested_interpolation_are_not_spurious_labels(self):
        source='// "ignore"\nText("Clock") /* outer "x" /* inner */ done */\nText("Time ${f(\"HH:mm\")}")'
        self.assertEqual(["Clock",'Time ${f("HH:mm")}'],[s[2] for s in literals(source)])

    def test_unicode_and_android_escaping_are_preserved(self):
        text=decode_kotlin('Today’s fold\\nA & B')
        self.assertEqual("Today’s fold\nA & B",text)
        encoded=android_text("Today's \"paper\" & ink")
        node=ET.fromstring(f"<string>{encoded}</string>")
        self.assertEqual("Today\\'s \\\"paper\\\" & ink",node.text)

    def test_keys_stable_and_text_changes_get_new_keys(self):
        self.assertEqual(key_for("Today"),key_for("Today"))
        self.assertNotEqual(key_for("Today"),key_for("Today."))

    def test_drafts_are_valid_but_cannot_pass_release(self):
        self.assertTrue(validate(False)["valid"])
        self.assertFalse(validate(True)["release_ready"])

    def test_android_quoted_whitespace_and_escaped_quotes_are_distinct(self):
        self.assertEqual("%1$s  ·  %2$s", resource_text('"%1$s  ·  %2$s"'))
        self.assertEqual('"paper"', resource_text('\\"paper\\"'))

    def test_reviewed_ledger_cannot_replace_missing_or_changed_packaged_resources(self):
        expected = {"greeting": {"translation": "Bonjour"}}
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.assertTrue(packaged_resource_errors("fr", expected, root))
            folder = root / "app/src/main/res/values-fr"
            folder.mkdir(parents=True)
            path = folder / "strings.xml"
            path.write_text('<resources><string name="greeting">Salut</string></resources>')
            self.assertTrue(packaged_resource_errors("fr", expected, root))
            path.write_text('<resources><string name="greeting">Bonjour</string></resources>')
            self.assertEqual([], packaged_resource_errors("fr", expected, root))

    def test_missing_reviewer_or_future_review_date_is_not_approval(self):
        self.assertFalse(reviewed({"status":"reviewed", "native_reviewer":"", "reviewed_on":"2026-01-01"}))
        self.assertFalse(reviewed({"status":"reviewed", "native_reviewer":"Editor", "reviewed_on":"2999-01-01"}))
        self.assertFalse(reviewed({"status":"reviewed", "native_reviewer":"Editor", "reviewed_on":"20260101"}))

    def test_catalogue_gate_rejects_coercible_identity_and_120_character_note(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = {"fold_no":1, "fold_id":"No. 001", "family":"Bird", "name":"Crane",
                "field_note":"A sourced fixture note.", "field_note_source":"https://example.org/fixture"}
            content = root / "content"
            content.mkdir()
            (content / "catalogue.json").write_text(json.dumps([source]))
            prelude = content / "production/prelude-2027"
            prelude.mkdir(parents=True)
            (prelude / "manifest.json").write_text('{"folds":[]}')
            folder = content / "production/folds/2028/001"
            folder.mkdir(parents=True)
            (folder / "meta.json").write_text('{}')
            localized = content / "production/catalogue_locales"
            localized.mkdir()
            row = {"edition":2028, "fold_no":1, "fold_id":"No. 001", "family":"Bird",
                "source_name":"Crane", "source_field_note":source["field_note"],
                "field_note_source":source["field_note_source"], "name":"Grue", "field_note":"Note de test.",
                "status":"reviewed", "native_reviewer":"Synthetic test fixture", "reviewed_on":"2026-01-01"}
            def write():
                (localized / "fr.json").write_text(json.dumps({"schema_version":1, "locale":"fr", "entries":[row]}))
            write()
            self.assertEqual([], catalogue_errors("fr", root))
            row["edition"] = 2028.0
            write()
            self.assertTrue(catalogue_errors("fr", root))
            row["edition"] = 2028
            row["field_note"] = "x" * 120
            write()
            self.assertTrue(catalogue_errors("fr", root))


if __name__=="__main__":unittest.main()
