package com.orihon.app.ui

import com.orihon.app.R

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.orihon.app.BuildConfig
import com.orihon.app.data.OrihonRepository
import com.orihon.app.platform.ReminderScheduler
import com.orihon.core.Hemisphere
import com.orihon.core.RotationMode
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun SettingsScreen(repository: OrihonRepository, reminders: ReminderScheduler, reminderRevision: Int,
                   onReminder: (Boolean) -> Unit, onTimeChanged: () -> Unit) {
    val uiResources = LocalContext.current.resources
    val settings by repository.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reminder = remember(reminderRevision) { reminders.settings() }
    var about by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader(uiResources.getString(R.string.ui_make_room_for_paper_56123f), uiResources.getString(R.string.ui_settings_74a883))
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            SettingSection(uiResources.getString(R.string.ui_your_almanac_fcd8c3)) {
                Text(uiResources.getString(R.string.ui_hemisphere_b787dd))
                ChoiceRow(listOf(uiResources.getString(R.string.ui_north_43f853), uiResources.getString(R.string.ui_south_0dd2da)), settings.hemisphere.ordinal, { repository.hemisphere(Hemisphere.entries[it]) })
                Text(uiResources.getString(R.string.ui_the_same_fold_on_the_same_day_8091d4), style = MaterialTheme.typography.bodySmall)
                Text(uiResources.getString(R.string.ui_page_order_9a3fae))
                ChoiceRow(listOf(uiResources.getString(R.string.ui_almanac_63556c), uiResources.getString(R.string.ui_shuffle_317cb3)), settings.rotation.ordinal, {
                    repository.rotation(RotationMode.entries[it])
                })
                Text(uiResources.getString(R.string.ui_shuffle_keeps_a_record_on_this_phone_a93a20), style = MaterialTheme.typography.bodySmall)
            }
            SettingSection(uiResources.getString(R.string.ui_a_daily_reminder_4e96e9)) {
                SwitchRow(uiResources.getString(R.string.ui_today_s_page_2d41c9), uiResources.getString(R.string.ui_one_reminder_a_day_at_the_time_04c364), reminder.enabled, onReminder)
                OutlinedButton(onClick = {
                    TimePickerDialog(context, { _, hour, minute -> reminders.configure(reminder.enabled, hour, minute); onTimeChanged() },
                        reminder.hour, reminder.minute, android.text.format.DateFormat.is24HourFormat(context)).show()
                }, modifier = Modifier.fillMaxWidth()) {
                    Text(uiResources.getString(R.string.ui_reminder_time, LocalTime.of(reminder.hour, reminder.minute).format(DateTimeFormatter.ofPattern("HH:mm"))))
                }
                Text(uiResources.getString(R.string.ui_battery_saving_may_delay_reminders_turning_notification_d8e16f), style = MaterialTheme.typography.bodySmall)
            }
            if (BuildConfig.REFERENCE_CONTENT) SettingSection(uiResources.getString(R.string.ui_composition_studies_0dea44)) {
                Text(uiResources.getString(R.string.ui_three_supplied_layout_studies_art_approval_and_4f1ab1), style = MaterialTheme.typography.bodySmall)
                ChoiceRow(listOf(uiResources.getString(R.string.ui_crane_cf5445), uiResources.getString(R.string.ui_morpho_18d4f4), uiResources.getString(R.string.ui_lotus_a1fa80)), listOf(1, 35, 189).indexOf(settings.referenceNumber),
                    { repository.reference(listOf(1, 35, 189)[it]) })
                TextButton(onClick = { repository.reference(null) }) { Text(uiResources.getString(R.string.ui_use_today_s_real_date_312223)) }
            }
            SettingSection(uiResources.getString(R.string.ui_about_4efca0)) {
                TextButton(onClick = { about = true }) { Text(uiResources.getString(R.string.ui_about_orihon_and_artwork_credits_6816d1)) }
                TextButton(onClick = { privacy = true }) { Text(uiResources.getString(R.string.ui_privacy_and_local_data_492ba6)) }
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/DecoyINDIA/orihon-dark/issues"))) }) { Text(uiResources.getString(R.string.ui_help_and_support_3e3825)) }
                Text(uiResources.getString(R.string.ui_app_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/DecoyINDIA"))) }) { Text("powered by solver", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
    if (about) AlertDialog(onDismissRequest = { about = false }, title = { Text(uiResources.getString(R.string.ui_a_year_folded_686d24), style = MaterialTheme.typography.headlineMedium) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(uiResources.getString(R.string.ui_orihon_is_a_page_a_day_almanac_5f9fa9))
            Text(uiResources.getString(R.string.ui_typography_fraunces_by_undercase_type_instrument_sans_8f12fc))
            repository.todayContent()?.let { entry ->
                Text(uiResources.getString(R.string.ui_fold_identity, entry.fold.id, entry.displayName))
                Text(entry.designer.ifBlank { uiResources.getString(R.string.ui_the_artwork_credit_is_being_prepared_d8fc6b) })
                if (entry.noteSource.isNotBlank()) TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entry.noteSource))) }) { Text(uiResources.getString(R.string.ui_read_the_field_note_source_44ab4f)) }
            }
            Text(uiResources.getString(R.string.ui_edition_dates_follow_your_phone_s_timezone_240b2c), style = MaterialTheme.typography.bodySmall)
        } }, confirmButton = { TextButton(onClick = { about = false }) { Text(uiResources.getString(R.string.ui_close_7d9eb7)) } })
    if (privacy) AlertDialog(onDismissRequest = { privacy = false }, title = { Text(uiResources.getString(R.string.ui_your_pages_stay_here_9a53dd), style = MaterialTheme.typography.headlineMedium) },
        text = { Text(uiResources.getString(R.string.ui_orihon_has_no_account_advertising_sdk_analytics_0ff6d4)) },
        confirmButton = { TextButton(onClick = { privacy = false }) { Text(uiResources.getString(R.string.ui_close_7d9eb7)) } })
}
