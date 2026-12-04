package com.orihon.app.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.orihon.app.data.OrihonRepository
import com.orihon.app.platform.ReminderScheduler
import java.time.ZonedDateTime

private val previewTime = ZonedDateTime.parse("2028-01-01T09:41:00+05:30")
private val previewFoldIds = setOf(1, 35, 189)

@Composable
private fun PreviewPaper(content: @Composable () -> Unit) {
    OrihonTheme() {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
    }
}

@Composable
private fun previewRepository(): OrihonRepository {
    val context = LocalContext.current
    return remember(context) { OrihonRepository(PreviewContext(context), installedFoldIds = previewFoldIds) }
}

/** Layoutlib's preference editor is a stub. Keep previews isolated from device data. */
private class PreviewContext(base: Context) : ContextWrapper(base) {
    private val stores = mutableMapOf<String, SharedPreferences>()
    override fun getApplicationContext(): Context = this
    override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        stores.getOrPut(name) { PreviewPreferences() }
}

private class PreviewPreferences : SharedPreferences {
    private val values = mutableMapOf<String, Any?>()
    private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()
    override fun getAll(): MutableMap<String, *> = values.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = values[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (values[key] as? Set<*>)?.filterIsInstance<String>()?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = values[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = values[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = values[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = values[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = values.containsKey(key)
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) listeners += listener
    }
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) listeners -= listener
    }
    override fun edit(): SharedPreferences.Editor = object : SharedPreferences.Editor {
        private val edits = mutableMapOf<String, Any?>()
        private var clearRequested = false
        private fun put(key: String?, value: Any?) = apply { if (key != null) edits[key] = value }
        override fun putString(key: String?, value: String?) = put(key, value)
        override fun putStringSet(key: String?, values: MutableSet<String>?) = put(key, values?.toSet())
        override fun putInt(key: String?, value: Int) = put(key, value)
        override fun putLong(key: String?, value: Long) = put(key, value)
        override fun putFloat(key: String?, value: Float) = put(key, value)
        override fun putBoolean(key: String?, value: Boolean) = put(key, value)
        override fun remove(key: String?) = put(key, null)
        override fun clear() = apply { clearRequested = true }
        override fun commit(): Boolean {
            if (clearRequested) values.clear()
            edits.forEach { (key, value) ->
                if (value == null) values.remove(key) else values[key] = value
                listeners.forEach { it.onSharedPreferenceChanged(this@PreviewPreferences, key) }
            }
            return true
        }
        override fun apply() { commit() }
    }
}

@Preview(name = "Today", widthDp = 390, heightDp = 844)
@Composable
fun TodayPreview() {
    val repo = previewRepository()
    PreviewPaper { TodayScreen(repo, previewTime, false, {}, {}, {}) }
}

@Preview(name = "Year Book", widthDp = 390, heightDp = 844)
@Composable
fun YearBookPreview() {
    val repo = previewRepository()
    PreviewPaper { YearBookScreen(repo, previewTime, {}, {}, {}) }
}

@Preview(name = "Clock", widthDp = 390, heightDp = 844)
@Composable
fun ClockPreview() {
    val repo = previewRepository()
    PreviewPaper { ClockScreen(repo, previewTime) }
}

@Preview(name = "Settings", widthDp = 390, heightDp = 844)
@Composable
fun SettingsPreview() {
    val base = LocalContext.current
    val context = remember(base) { PreviewContext(base) }
    val repo = remember(context) { OrihonRepository(context, installedFoldIds = previewFoldIds) }
    PreviewPaper { SettingsScreen(repo, ReminderScheduler(context), 0, {}, {}) }
}
