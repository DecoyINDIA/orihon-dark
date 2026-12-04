package com.orihon.app.ui

import androidx.compose.ui.platform.LocalContext

import com.orihon.app.R

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.orihon.app.data.OrihonRepository
import com.orihon.core.*
import java.time.ZonedDateTime
import kotlin.math.roundToInt

@Composable
fun ClockScreen(repository: OrihonRepository, now: ZonedDateTime) {
    val uiResources = LocalContext.current.resources
    val settings by repository.settings.collectAsStateWithLifecycle()
    val clock = settings.clock
    fun change(next: ClockSettings) { repository.clock(next) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageHeader(uiResources.getString(R.string.ui_the_time_behind_paper_582ada), uiResources.getString(R.string.ui_clock_93ff92))
        PaperPreview(repository.previewScene(now = now), now, Modifier.align(Alignment.CenterHorizontally).width(240.dp).height(374.dp))
        Column(Modifier.padding(24.dp)) {
            SettingSection(uiResources.getString(R.string.ui_layout_a51190)) {
                val layouts = listOf(
                    ClockLayout.INLINE to R.string.ui_inline_99ed40,
                    ClockLayout.STACKED to R.string.ui_stacked_c2fed7,
                    ClockLayout.DATE_ONLY to R.string.ui_date_only_3280b0,
                    ClockLayout.NONE to R.string.ui_none_dc937b,
                )
                ChoiceRow(
                    layouts.map { (_, label) -> uiResources.getString(label) },
                    layouts.indexOfFirst { (layout, _) -> layout == clock.layout },
                    { change(clock.copy(layout = layouts[it].first)) },
                )
            }
            SettingSection(uiResources.getString(R.string.ui_face_304afc)) {
                ChoiceRow(listOf("Fraunces Light", "Fraunces Soft", "Instrument Sans", "Fraunces Italic",
                        uiResources.getString(R.string.clock_face_night_sans), uiResources.getString(R.string.clock_face_night_condensed)), clock.face.ordinal,
                    { change(clock.copy(face = ClockFace.entries[it])) })
            }
            SettingSection(uiResources.getString(R.string.ui_size_and_position_69abeb)) {
                Text(uiResources.getString(R.string.ui_size_percent, (clock.sizeScale * 100).roundToInt()))
                Slider(clock.sizeScale, { change(clock.copy(sizeScale = it)) }, valueRange = .6f..1.4f, steps = 15)
                Text(uiResources.getString(R.string.ui_vertical_percent, (clock.verticalFraction * 100).roundToInt()))
                Slider(clock.verticalFraction, { change(clock.copy(verticalFraction = it)) }, valueRange = .08f..0.45f)
                ChoiceRow(listOf(uiResources.getString(R.string.ui_left_58eb90), uiResources.getString(R.string.ui_centre_45c193), uiResources.getString(R.string.ui_right_883361)), clock.alignment.ordinal,
                    { change(clock.copy(alignment = ClockAlignment.entries[it])) })
            }
            SettingSection(uiResources.getString(R.string.ui_depth_f1dbc3)) {
                ChoiceRow(listOf(uiResources.getString(R.string.ui_auto_028624), uiResources.getString(R.string.ui_behind_the_paper_aa02a5), uiResources.getString(R.string.ui_in_front_8a5b9b)), clock.depth.ordinal,
                    { change(clock.copy(depth = ClockDepth.entries[it])) })
                Text(uiResources.getString(R.string.ui_occlusion_percent, (clock.occlusionBudget * 100).roundToInt()))
                Slider(clock.occlusionBudget, { change(clock.copy(occlusionBudget = it)) }, valueRange = 0f..0.35f, steps = 6)
                Text(uiResources.getString(R.string.ui_auto_moves_the_clock_up_reduces_its_b49b12), style = MaterialTheme.typography.bodySmall)
            }
            SettingSection(uiResources.getString(R.string.ui_date_and_numerals_03a350)) {
                SwitchRow(uiResources.getString(R.string.ui_show_the_date_92b307), checked = clock.showDate, onChange = { change(clock.copy(showDate = it)) })
                ChoiceRow(listOf(uiResources.getString(R.string.ui_long_d1d87c), uiResources.getString(R.string.ui_short_f5d61e), uiResources.getString(R.string.ui_compact_994526), "ISO"), clock.dateFormat.ordinal,
                    { change(clock.copy(dateFormat = ClockDateFormat.entries[it])) })
                ChoiceRow(listOf(uiResources.getString(R.string.ui_system_time_d34649), uiResources.getString(R.string.ui_12_hour_9ce198), uiResources.getString(R.string.ui_24_hour_84f069)), clock.hourFormat.ordinal,
                    { change(clock.copy(hourFormat = HourFormat.entries[it])) })
                SwitchRow(uiResources.getString(R.string.ui_use_latin_numerals_480ab3), uiResources.getString(R.string.ui_otherwise_numerals_follow_your_language_037e02), clock.latinDigits,
                    { change(clock.copy(latinDigits = it)) })
            }
            SettingSection(uiResources.getString(R.string.ui_finishing_touches_93a32b)) {
                Text(uiResources.getString(R.string.ui_fold_label_d3e3e2))
                ChoiceRow(listOf(uiResources.getString(R.string.ui_automatic_d461a4), uiResources.getString(R.string.ui_show_0df6f1), uiResources.getString(R.string.ui_hide_ac20a5)), clock.label.ordinal,
                    { change(clock.copy(label = FoldLabel.entries[it])) })
                Text(uiResources.getString(R.string.ui_numeral_colour_0b4120))
                ChoiceRow(listOf(uiResources.getString(R.string.ui_ink_bone_7d17e6), uiResources.getString(R.string.ui_vermilion_88f4d8)), clock.colour.ordinal,
                    { change(clock.copy(colour = ClockColour.entries[it])) })
                Text(uiResources.getString(R.string.ui_home_screen_labels_stay_clear_of_your_1ee05a), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(onClick = { change(ClockSettings()) }, modifier = Modifier.fillMaxWidth()) { Text(uiResources.getString(R.string.ui_reset_clock_settings_0aff11)) }
        }
    }
}
