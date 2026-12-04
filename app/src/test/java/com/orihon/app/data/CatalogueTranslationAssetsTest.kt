package com.orihon.app.data

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CatalogueTranslationAssetsTest {
    // Parsing fixture only; this is not a packaged translation or native-review claim.
    private val valid = """
        {"schema_version":1,"locale":"fr","entries":[{
          "edition":2028,"fold_no":1,"fold_id":"No. 001","family":"Bird",
          "source_name":"Red-crowned Crane","source_field_note":"An English fixture note.",
          "field_note_source":"https://example.test/crane","name":"Translated fixture name",
          "field_note":"Translated fixture note.","status":"draft",
          "native_reviewer":null,"reviewed_on":null
        }]}
    """.trimIndent()

    @Test fun validDocumentPreservesIdentityAndExplicitNulls() {
        val result = requireNotNull(CatalogueTranslationAssets.parse(valid))
        assertEquals(1, result.schemaVersion)
        assertEquals("fr", result.locale)
        assertEquals(2028, result.entries.single().edition)
        assertEquals(1, result.entries.single().foldNo)
        assertEquals("No. 001", result.entries.single().foldId)
        assertNull(result.entries.single().nativeReviewer)
    }

    @Test fun fractionalAndStringIdentitiesRejectTheWholeDocument() {
        for ((key, value) in listOf("schema_version" to 1, "edition" to 2028, "fold_no" to 1)) {
            for (malformed in listOf(value.toString(), value + .5, true)) {
                val root = JSONObject(valid)
                val target = if (key == "schema_version") root else root.getJSONArray("entries").getJSONObject(0)
                target.put(key, malformed)
                assertNull("Coerced $key: $malformed", CatalogueTranslationAssets.parse(root.toString()))
            }
        }
    }

    @Test fun numericTextAndMissingRequiredFieldsRejectTheWholeDocument() {
        for (key in listOf("locale", "fold_id", "family", "source_name", "source_field_note", "field_note_source",
            "name", "field_note", "status", "native_reviewer", "reviewed_on")) {
            val root = JSONObject(valid)
            val target = if (key == "locale") root else root.getJSONArray("entries").getJSONObject(0)
            target.put(key, 123)
            assertNull("Coerced text field $key", CatalogueTranslationAssets.parse(root.toString()))
        }
        val root = JSONObject(valid)
        root.getJSONArray("entries").getJSONObject(0).remove("reviewed_on")
        assertNull(CatalogueTranslationAssets.parse(root.toString()))
    }
}
