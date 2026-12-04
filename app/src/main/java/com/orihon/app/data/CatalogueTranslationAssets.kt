package com.orihon.app.data

import android.content.res.AssetManager
import org.json.JSONObject

/** Optional install-time assets; missing or malformed translations always retain English. */
internal class CatalogueTranslationAssets(private val assets: AssetManager) {
    fun read(locale: String): CatalogueTranslationDocument? = runCatching {
        require(locale in setOf("hi", "es", "pt-BR", "de", "fr", "ja", "id"))
        parse(assets.open("catalogue_locales/$locale.json").bufferedReader().use { it.readText() })
    }.getOrNull()

    companion object {
        /** JSONObject's coercive getters are unsuitable for canonical identities or review evidence. */
        fun parse(text: String): CatalogueTranslationDocument? = runCatching {
            val root = JSONObject(text)
            val rows = root.getJSONArray("entries")
            CatalogueTranslationDocument(root.strictInt("schema_version"), root.strictString("locale"),
                (0 until rows.length()).map { index ->
                    val row = rows.getJSONObject(index)
                    CatalogueTranslation(
                        edition = row.strictInt("edition"), foldNo = row.strictInt("fold_no"),
                        foldId = row.strictString("fold_id"), family = row.strictString("family"),
                        sourceName = row.strictString("source_name"), sourceFieldNote = row.strictString("source_field_note"),
                        fieldNoteSource = row.strictString("field_note_source"), name = row.nullableString("name"),
                        fieldNote = row.nullableString("field_note"), status = row.strictString("status"),
                        nativeReviewer = row.nullableString("native_reviewer"), reviewedOn = row.nullableString("reviewed_on"),
                    )
                })
        }.getOrNull()

        private fun JSONObject.strictInt(key: String): Int =
            get(key) as? Int ?: error("Expected an integer JSON value for $key")

        private fun JSONObject.strictString(key: String): String =
            get(key) as? String ?: error("Expected a string JSON value for $key")

        private fun JSONObject.nullableString(key: String): String? {
            val value = get(key)
            if (value === JSONObject.NULL) return null
            return value as? String ?: error("Expected a string or null JSON value for $key")
        }
    }
}
