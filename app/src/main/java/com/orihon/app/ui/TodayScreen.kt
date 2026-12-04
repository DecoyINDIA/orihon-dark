package com.orihon.app.ui

import androidx.compose.ui.platform.LocalContext

import com.orihon.app.R

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.orihon.app.data.OrihonRepository
import com.orihon.core.FoldLabel
import com.orihon.core.PageStatus
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(repository: OrihonRepository, now: ZonedDateTime, busy: Boolean, onSet: () -> Unit,
                onShare: () -> Unit, onYearBook: () -> Unit) {
    val uiResources = LocalContext.current.resources
    val settings by repository.settings.collectAsStateWithLifecycle()
    val revision by repository.revision.collectAsStateWithLifecycle()
    val entry = remember(settings, revision, now.toLocalDate()) { repository.todayContent(now.toLocalDate()) }
    val status = remember(settings, revision, now.toLocalDate()) { repository.pageStatus(now.toLocalDate()) }
    val date = repository.referenceDate() ?: now.toLocalDate()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("orihon", fontFamily = DisplayFont, fontSize = 34.sp)
                Eyebrow(if (repository.isPrelude(now.toLocalDate())) uiResources.getString(R.string.ui_prelude_title)
                    else uiResources.getString(R.string.ui_edition, settings.edition))
            }
        }
        if (repository.isReference()) item {
            Text(uiResources.getString(R.string.ui_composition_study_not_final_artwork_c9a42a), Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal = 24.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelSmall)
        }
        val statusMessage = when (status) {
            PageStatus.SHUFFLE_EXHAUSTED -> uiResources.getString(R.string.ui_every_downloaded_fold_has_had_its_turn_b1107a)
            PageStatus.UPDATE_REQUIRED -> uiResources.getString(R.string.ui_new_pages_are_needed_your_last_downloaded_9f541a)
            PageStatus.EDITION_ENDED -> uiResources.getString(R.string.ui_this_edition_has_ended_your_last_fold_93a63d)
            PageStatus.CLOCK_ROLLED_BACK -> uiResources.getString(R.string.ui_the_date_changed_your_last_fold_stays_a14619)
            else -> null
        }
        statusMessage?.let { notice -> item {
            Text(notice, Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 24.dp, vertical = 12.dp), style = MaterialTheme.typography.bodySmall)
        } }
        item {
            Column(Modifier.padding(horizontal = 24.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Eyebrow(date.format(DateTimeFormatter.ofPattern("EEEE d MMMM")))
                Text(if (repository.isReference()) uiResources.getString(R.string.ui_the_first_pages_b74d1b) else uiResources.getString(R.string.ui_one_fold_one_day_685bae), style = MaterialTheme.typography.headlineLarge)
            }
        }
        item {
            if (entry?.artAvailable == true) {
                PaperPreview(repository.previewScene(now = now).let { it.copy(clock = it.clock.copy(label = FoldLabel.HIDE)) },
                    now.with(date), Modifier.fillMaxWidth().aspectRatio(.72f), accessible = false)
            } else {
                Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(if (now.year < settings.edition && !repository.isPrelude(now.toLocalDate())) uiResources.getString(R.string.ui_a_year_is_taking_shape_82a2b8) else uiResources.getString(R.string.ui_a_new_page_is_waiting_in_an_d2e714), style = MaterialTheme.typography.headlineMedium)
                    Text(if (now.year < settings.edition && !repository.isPrelude(now.toLocalDate())) uiResources.getString(R.string.ui_edition_begins, settings.edition)
                        else uiResources.getString(R.string.ui_your_last_downloaded_fold_stays_on_your_4ce968), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 28.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                entry?.let {
                  Column(Modifier.clearAndSetSemantics { contentDescription = it.accessibilityLabel() }, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Eyebrow(uiResources.getString(R.string.ui_fold_identity, it.fold.id, uiResources.getString(when (it.fold.family) { "Bird" -> R.string.ui_family_bird; "Animal" -> R.string.ui_family_animal; "Insect" -> R.string.ui_family_insect; else -> R.string.ui_family_flower })))
                    Text(it.displayName, style = MaterialTheme.typography.headlineMedium)
                    Box(Modifier.width(36.dp).height(3.dp).background(Shu))
                    Text(it.note.ifBlank { uiResources.getString(R.string.ui_the_field_note_for_this_page_is_0a4987) }, style = MaterialTheme.typography.bodyLarge)
                  }
                }
                Spacer(Modifier.height(16.dp))
                Button(onClick = onSet, enabled = entry?.artAvailable == true && !busy && status == PageStatus.READY,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) { Text(uiResources.getString(R.string.ui_set_as_wallpaper_299fde)) }
                OutlinedButton(onClick = onShare, enabled = entry?.artAvailable == true && !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(if (busy) uiResources.getString(R.string.ui_preparing_your_page_4339de) else uiResources.getString(R.string.ui_share_this_fold_cbce7c)) }
                TextButton(onClick = onYearBook, modifier = Modifier.fillMaxWidth()) { Text(uiResources.getString(R.string.ui_open_your_year_book_029e25)) }
                Text(uiResources.getString(R.string.ui_a_year_folded_686d24), fontFamily = DisplayFont, fontStyle = FontStyle.Italic,
                    style = MaterialTheme.typography.bodyLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }
}
