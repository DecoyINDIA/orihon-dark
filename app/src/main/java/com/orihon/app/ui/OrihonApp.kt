package com.orihon.app.ui

import com.orihon.app.R

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.orihon.app.data.FoldContent
import com.orihon.app.data.OrihonRepository
import com.orihon.app.platform.*
import com.orihon.app.sharing.ShareCards
import com.orihon.core.ClockLayout
import com.orihon.core.FoldLabel
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.ZonedDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrihonApp(repository: OrihonRepository) {
    val uiResources = LocalContext.current.resources
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val settings by repository.settings.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var showApply by rememberSaveable { mutableStateOf(false) }
    var setupStarted by rememberSaveable { mutableStateOf(false) }
    var openedFold by remember { mutableStateOf<FoldContent?>(null) }
    var busy by remember { mutableStateOf(false) }
    var reminderRevision by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reminders = remember { ReminderScheduler(context) }

    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                now = ZonedDateTime.now()
                delay((60_000L - System.currentTimeMillis() % 60_000L).coerceAtLeast(100))
            }
        }
    }
    LaunchedEffect(tab, settings.onboarded, settings.rotation, settings.referenceNumber,
        settings.hemisphere, now.toLocalDate()) {
        if (tab == 0 && settings.onboarded) repository.recordOpened(now.toLocalDate())
    }
    fun message(text: String) { scope.launch { snackbar.showSnackbar(text) } }
    fun share(kind: Int, entry: FoldContent? = repository.todayContent(), archiveDate: LocalDate? = null) {
        if (busy) return
        scope.launch {
            busy = true
            runCatching {
                withContext(Dispatchers.IO) {
                    val cards = ShareCards(context)
                    when (kind) {
                        1 -> cards.weekly(repository, now.toLocalDate())
                        2 -> cards.year(repository, repository.displayYear(now.toLocalDate()))
                        else -> cards.fold(repository, requireNotNull(entry), repository.referenceDate() ?: archiveDate ?: now.toLocalDate())
                    }
                }
            }.onSuccess { context.startActivity(Intent.createChooser(it, uiResources.getString(R.string.ui_share_a_page_5a5319))) }
                .onFailure { snackbar.showSnackbar(uiResources.getString(R.string.ui_couldn_t_prepare_this_page_to_share_36093d)) }
            busy = false
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val applied = runCatching { WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName }.getOrDefault(false)
        val saved = if (applied) repository.confirmPending() else { repository.cancelPending(); false }
        message(if (saved) uiResources.getString(R.string.ui_orihon_is_your_live_wallpaper_5ed06f) else uiResources.getString(R.string.ui_wallpaper_settings_closed_you_can_set_the_48783e))
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val old = reminders.settings()
        reminders.configure(granted, old.hour, old.minute)
        reminderRevision++
        if (!granted) message(uiResources.getString(R.string.ui_reminders_are_off_you_can_enable_them_b9cdc9))
    }
    fun liveWallpaper(archive: Int? = null) {
        val alreadyActive = runCatching { WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName }.getOrDefault(false)
        val prepared = if (alreadyActive) {
            if (archive != null) repository.applyArchive(archive) else repository.turnPage()
        } else {
            if (archive != null) repository.stageArchive(archive) else repository.stagePage()
        }
        if (!prepared) { message(uiResources.getString(R.string.ui_a_new_page_is_waiting_in_an_d2e714)); return }
        if (alreadyActive) { message(uiResources.getString(R.string.ui_your_new_page_is_ready_on_the_d56246)); return }
        runCatching { picker.launch(WallpaperActions.livePickerIntent(context)) }
            .onFailure { repository.cancelPending(); message(uiResources.getString(R.string.ui_couldn_t_open_wallpaper_settings_on_this_173df4)) }
    }
    fun staticWallpaper(target: StaticTarget) {
        scope.launch {
            busy = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    check(repository.stagePage(forStatic = true)) { "Missing art" }
                    val scene = repository.pendingScene(now).copy(clock = settings.clock.copy(layout = ClockLayout.NONE,
                        label = if (target == StaticTarget.LOCK) FoldLabel.SHOW else FoldLabel.HIDE))
                    check(scene.subjectAssetPath != null) { "Missing art" }
                    WallpaperRenderer(context).use { renderer ->
                        val bitmap = renderer.renderBitmap(1440, 3200, scene, now,
                            if (target == StaticTarget.HOME) WallpaperSurface.HOME else WallpaperSurface.LOCK_PAPER)
                        try { WallpaperActions.setStatic(context, bitmap, target).getOrThrow() } finally { bitmap.recycle() }
                    }
                    check(repository.completeStaticPage(preserveLivePage = target == StaticTarget.LOCK)) { uiResources.getString(R.string.ui_couldn_t_save_this_page_cd6e6d) }
                }
            }
            if (result.isFailure) repository.cancelPending()
            busy = false
            showApply = false
            snackbar.showSnackbar(if (result.isSuccess) uiResources.getString(R.string.ui_today_s_paper_is_set_ca463b) else uiResources.getString(R.string.ui_couldn_t_set_the_wallpaper_your_phone_f84fc9))
        }
    }

    val darkTheme = repository.dark()
    SideEffect {
        (context as? Activity)?.let { activity ->
            WindowCompat.getInsetsController(activity.window, activity.window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    OrihonTheme() {
        if (!settings.onboarded && !setupStarted) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
            Welcome(repository, now, onStart = { setupStarted = true }, onSkip = { repository.completeOnboarding() })
        } else if (!settings.onboarded) {
            Onboarding(repository, now, onFinish = { repository.completeOnboarding() },
                onSet = { if (repository.completeOnboarding()) liveWallpaper() })
        } else {
            Scaffold(containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbar) },
                bottomBar = {
                    Surface(tonalElevation = 0.dp) {
                        Column(Modifier.navigationBarsPadding()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .25f))
                            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp)) {
                                listOf(uiResources.getString(R.string.ui_today_2b065c), uiResources.getString(R.string.ui_year_book_806c08), uiResources.getString(R.string.ui_clock_93ff92), uiResources.getString(R.string.ui_settings_74a883)).forEachIndexed { index, title ->
                                    TextButton(onClick = { tab = index }, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(Modifier.width(16.dp).height(2.dp).background(if (tab == index) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.background))
                                            Text(title, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }) { padding ->
                Box(Modifier.padding(padding).fillMaxSize()) {
                    when (tab) {
                        0 -> TodayScreen(repository, now, busy, onSet = { showApply = true }, onShare = { share(0) }, onYearBook = { tab = 1 })
                        1 -> YearBookScreen(repository, now, onFold = { openedFold = it },
                            onWeekly = { share(1) }, onYear = { share(2) })
                        2 -> ClockScreen(repository, now)
                        3 -> SettingsScreen(repository, reminders, reminderRevision,
                            onReminder = { enabled ->
                                if (enabled && Build.VERSION.SDK_INT >= 33 && !reminders.notificationsAllowed()) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else {
                                    val r = reminders.settings(); reminders.configure(enabled, r.hour, r.minute); reminderRevision++
                                    if (enabled && !reminders.notificationsAllowed()) message(uiResources.getString(R.string.ui_allow_orihon_notifications_in_your_phone_s_535881))
                                }
                            }, onTimeChanged = { reminderRevision++ })
                    }
                }
            }
        }
        if (showApply) ModalBottomSheet(onDismissRequest = { if (!busy) showApply = false }, containerColor = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(uiResources.getString(R.string.ui_a_page_for_your_phone_aafef6), style = MaterialTheme.typography.headlineMedium)
                Text(WallpaperActions.capabilities(context).explanation, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { showApply = false; liveWallpaper() }, enabled = !busy && WallpaperActions.capabilities(context).canSetWallpaper,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(uiResources.getString(R.string.ui_home_screen_live_depth_clock_e460a9)) }
                OutlinedButton(onClick = { staticWallpaper(StaticTarget.LOCK) }, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text(uiResources.getString(R.string.ui_lock_screen_paper_only_66b56c)) }
                TextButton(onClick = { staticWallpaper(StaticTarget.BOTH) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(uiResources.getString(R.string.ui_paper_only_on_both_screens_0fcc4d)) }
                Text(uiResources.getString(R.string.ui_your_phone_s_wallpaper_picker_controls_where_41669d), style = MaterialTheme.typography.bodySmall)
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Spacer(Modifier.height(20.dp))
            }
        }
        openedFold?.let { entry ->
            ModalBottomSheet(onDismissRequest = { openedFold = null }, containerColor = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Eyebrow(entry.fold.id)
                    Column(Modifier.clearAndSetSemantics { contentDescription = entry.accessibilityLabel() }, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(entry.displayName, style = MaterialTheme.typography.headlineMedium)
                        FoldThumbnail(entry, Modifier.fillMaxWidth().height(260.dp), accessible = false)
                        Text(entry.note.ifBlank { uiResources.getString(R.string.ui_this_page_is_waiting_for_its_field_16a7eb) })
                    }
                    if (!entry.artAvailable) Text(uiResources.getString(R.string.ui_a_new_page_is_waiting_in_an_d2e714), style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { openedFold = null; liveWallpaper(entry.fold.number) },
                        enabled = entry.artAvailable && !busy, modifier = Modifier.fillMaxWidth()) { Text(uiResources.getString(R.string.ui_set_this_fold_as_wallpaper_0023b1)) }
                    OutlinedButton(onClick = { share(0, entry, entry.fold.dateIn(repository.displayYear(now.toLocalDate()),
                        if (repository.isPrelude(now.toLocalDate())) com.orihon.core.Hemisphere.NORTH else settings.hemisphere)) }, enabled = entry.artAvailable && !busy, modifier = Modifier.fillMaxWidth()) { Text(uiResources.getString(R.string.ui_share_this_fold_cbce7c)) }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
