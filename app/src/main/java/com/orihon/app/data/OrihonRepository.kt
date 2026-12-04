package com.orihon.app.data

import android.app.WallpaperManager
import android.content.Context
import android.content.SharedPreferences
import com.orihon.app.BuildConfig
import com.orihon.app.platform.*
import com.orihon.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID


data class FoldContent(
    val fold: Fold,
    val note: String,
    val noteSource: String,
    val artAvailable: Boolean,
    val artStatus: String,
    val clockAnchor: SubjectAnchor = SubjectAnchor(),
    val quietAnchor: SubjectAnchor = SubjectAnchor(y = .42f),
    val designer: String = "",
    val assetDirectory: String = "folds/2028/${fold.number.toString().padStart(3, '0')}",
    /** Display copy may be translated; Fold remains the canonical catalogue identity. */
    val displayName: String = fold.name,
    val backdropVariants: Set<String> = emptySet(),
) {
    fun assetPath(): String = "$assetDirectory/subject_${BuildConfig.PAPER_VARIANT}.webp"
    fun backdropPath(): String? =
        if (BuildConfig.PAPER_VARIANT in backdropVariants) "$assetDirectory/backdrop_${BuildConfig.PAPER_VARIANT}.webp" else null
}

private val DefaultClock = ClockSettings(face = ClockFace.NIGHT_SANS, verticalFraction = .22f)

data class AppSettings(
    val hemisphere: Hemisphere,
    val rotation: RotationMode = RotationMode.ALMANAC,
    val edition: Int = 2028,
    val clock: ClockSettings = DefaultClock,
    val onboarded: Boolean = false,
    val referenceNumber: Int? = null,
)

/** Selection is proposed first. Only a confirmed apply/present commits the active page and deck. */
class OrihonRepository(private val context: Context, installedFoldIds: Set<Int>? = null) {
    private val prefs = context.getSharedPreferences("orihon_state_v1", Context.MODE_PRIVATE)
    private val editionContent: Map<Int, FoldContent>
    private val preludeContent: Map<Int, FoldContent>
    private val editionAvailableIds: Set<Int>
    private val preludeAvailableIds: Set<Int>
    private val preludeSchedule: PreludeSchedule?
    private val localizedCatalogue: CatalogueLocalizer
    val content: Map<Int, FoldContent> get() = contentForEdition(displayYear())
    val catalogue: Catalogue
    val availableIds: Set<Int> get() = availableForEdition(displayYear())
    private val mutableSettings: MutableStateFlow<AppSettings>
    val settings get() = mutableSettings.asStateFlow()
    private val mutableRevision = MutableStateFlow(0L)
    val revision = mutableRevision.asStateFlow()
    private val installationSeed: Long
    private var frameDraft: FrameDraft? = null

    init {
        // Enumerate installed directories once, avoiding hundreds of failing AssetManager opens.
        // Tooling may supply discovery results; metadata, images and approval still require real assets.
        val installed = installedFoldIds ?: context.assets.list("folds/2028").orEmpty().mapNotNull { it.toIntOrNull() }.toSet()
        val raw = JSONArray(context.assets.open("catalogue.json").bufferedReader().use { it.readText() })
        val entries = (0 until raw.length()).map { i ->
            val item = raw.getJSONObject(i)
            val number = item.getInt("fold_no")
            val fold = Fold(number, item.getString("name"), item.getString("family"),
                MonthDay.parse("--" + item.getString("north_month_day")),
                MonthDay.parse("--" + item.getString("south_month_day")),
                item.getString("paper_primary"), item.optString("paper_accent").ifBlank { null },
                pose = item.optString("pose"), nativeRegion = item.optString("native_region"))
            val metadata = if (number in installed) runCatching {
                JSONObject(context.assets.open("folds/2028/${number.toString().padStart(3, '0')}/meta.json")
                    .bufferedReader().use { it.readText() })
            }.getOrNull() else null
            val assetPresent = metadata != null && hasSubject("folds/2028/${number.toString().padStart(3, '0')}")
            val approved = metadata?.optBoolean("release_approved") == true
            fun anchor(kind: String, fallback: SubjectAnchor): SubjectAnchor {
                val a = metadata?.optJSONObject("anchor")?.optJSONObject(kind) ?: return fallback
                return SubjectAnchor(a.optDouble("x", .5).toFloat(), a.optDouble("y", fallback.y.toDouble()).toFloat(),
                    a.optDouble("scale", .88).toFloat())
            }
            val source = item.optString("field_note_source")
            val note = item.optString("field_note").takeIf { source.startsWith("https://") }.orEmpty()
            FoldContent(fold, note, source, assetPresent && (BuildConfig.REFERENCE_CONTENT || approved),
                metadata?.optString("art_status") ?: "missing",
                anchor("clock", SubjectAnchor()), anchor("quiet", SubjectAnchor(y = .42f)),
                metadata?.optString("designer").orEmpty(), backdropVariants = backdropVariants(metadata))
        }
        editionContent = entries.associateBy { it.fold.number }
        catalogue = Catalogue.fromFolds(entries.map { it.fold })
        editionAvailableIds = entries.filter { it.artAvailable }.mapTo(mutableSetOf()) { it.fold.number }
        val prelude = loadPrelude()
        preludeSchedule = prelude.first
        preludeContent = prelude.second
        preludeAvailableIds = preludeContent.values.filter { it.artAvailable }.mapTo(mutableSetOf()) { it.fold.number }
        localizedCatalogue = CatalogueLocalizer(
            english = mapOf(2028 to editionContent, PreludeSchedule.YEAR to preludeContent),
            configurationLocales = { context.resources.configuration.locales.toLanguageTags() },
            readDocument = CatalogueTranslationAssets(context.assets)::read,
        )
        mutableSettings = MutableStateFlow(readSettings())
        installationSeed = if (prefs.contains("shuffle_seed")) prefs.getLong("shuffle_seed", 0L) else SecureRandom().nextLong()
        if (!prefs.contains("shuffle_seed")) commitSafely(prefs.edit().putLong("shuffle_seed", installationSeed))
    }

    fun isPrelude(date: LocalDate = LocalDate.now()): Boolean = !isReference() && PreludeSchedule.contains(date)
    fun displayYear(date: LocalDate = LocalDate.now()): Int = if (isPrelude(date)) PreludeSchedule.YEAR else settings.value.edition
    fun displayPeriodLabel(date: LocalDate = LocalDate.now()): String = if (isPrelude(date)) "Prelude 2027" else "Edition ${settings.value.edition}"
    fun contentFor(number: Int, date: LocalDate = LocalDate.now()): FoldContent? = contentForEdition(displayYear(date))[number]
    private fun contentForEdition(year: Int): Map<Int, FoldContent> =
        localizedCatalogue.content(if (year == PreludeSchedule.YEAR) PreludeSchedule.YEAR else 2028)
    private fun availableForEdition(year: Int): Set<Int> = if (year == PreludeSchedule.YEAR) preludeAvailableIds else editionAvailableIds
    fun isReference() = BuildConfig.REFERENCE_CONTENT && settings.value.referenceNumber != null
    fun referenceDate(): LocalDate? = settings.value.referenceNumber?.takeIf { isReference() }
        ?.let { catalogue.fold(it).dateIn(2028, settings.value.hemisphere) }

    fun effectiveMode(today: LocalDate = LocalDate.now()): RotationMode = when {
        isPrelude(today) -> RotationMode.ALMANAC
        today.year > settings.value.edition -> RotationMode.SHUFFLE
        else -> settings.value.rotation
    }

    @Synchronized
    fun todayContent(today: LocalDate = LocalDate.now()): FoldContent? {
        if (isReference()) return content[settings.value.referenceNumber]
        if (isArchivePinned(today)) return activePage()?.let { contentFor(it.foldNumber, today) }
        val result = selection(today)
        // Missing Almanac art keeps its truthful metadata; the applied wallpaper retains the old fold.
        val number = if (result.mode == RotationMode.ALMANAC && result.expectedFoldNumber != null) {
            result.expectedFoldNumber
        } else result.active?.foldNumber
        return number?.let { contentFor(it, today) }
    }

    @Synchronized
    fun pageStatus(today: LocalDate = LocalDate.now()): PageStatus =
        if (isReference() || isArchivePinned(today)) PageStatus.READY else selection(today).status

    fun dark(): Boolean = BuildConfig.PAPER_VARIANT == "dark"

    fun previewScene(number: Int? = todayContent()?.fold?.number, now: ZonedDateTime = ZonedDateTime.now()): WallpaperScene =
        scene(number, now, settings.value.clock)

    private fun hasSubject(directory: String): Boolean = runCatching {
        context.assets.open("$directory/subject_${BuildConfig.PAPER_VARIANT}.webp").use { it.read() >= 0 }
    }.getOrDefault(false)

    private fun scene(number: Int?, now: ZonedDateTime, clock: ClockSettings, token: String? = null,
                      editionYear: Int = displayYear(now.toLocalDate())): WallpaperScene {
        val entry = number?.let { contentForEdition(editionYear)[it] }
        val art = entry?.takeIf { it.artAvailable }
        return WallpaperScene(
            subjectAssetPath = art?.assetPath(),
            foldNo = entry?.fold?.number ?: 0, name = entry?.displayName.orEmpty(), fieldNote = entry?.note.orEmpty(),
            dark = dark(), clock = clock, clockAnchor = entry?.clockAnchor ?: SubjectAnchor(),
            quietAnchor = entry?.quietAnchor ?: SubjectAnchor(y = .42f), contentMissing = entry?.artAvailable != true,
            presentationToken = token,
            backdropAssetPath = art?.backdropPath(),
        )
    }

    /** A read prepares an immutable frame without consuming a Shuffle draw. */
    @Synchronized
    fun wallpaperScene(now: ZonedDateTime, surface: WallpaperSurface): WallpaperScene {
        val today = now.toLocalDate()
        val pending = validPending(today)
        if (surface == WallpaperSurface.PREVIEW) return if (pending != null) sceneForPending(pending, now) else previewScene(now = now)
        if (pending?.liveEligible == true) return sceneForPending(pending, now)
        val referenceActive = prefs.getInt("reference_active", 0).takeIf { BuildConfig.REFERENCE_CONTENT && it in editionAvailableIds }
        if (referenceActive != null) return scene(referenceActive, now, settings.value.clock, editionYear = settings.value.edition)
        val result = selection(today)
        val key = contextKey(today) + ":" + prefs.getString("active", "") + ":" + prefs.getString("shuffle_${settings.value.edition}", "")
        val draft = frameDraft?.takeIf { it.key == key } ?: FrameDraft(UUID.randomUUID().toString(), key,
            contextKey(today), today, result).also { frameDraft = it }
        val activeEdition = result.active?.editionYear ?: displayYear(today)
        return scene(result.active?.foldNumber, now,
            settings.value.clock, draft.token, activeEdition)
    }

    /** Invoked only by a non-preview engine after unlockCanvasAndPost succeeds. */
    @Synchronized
    fun onWallpaperScenePresented(scene: WallpaperScene) {
        val token = scene.presentationToken ?: return
        if (scene.contentMissing) return
        val today = LocalDate.now()
        val pending = validPending(today)
        if (pending?.token == token && pending.liveEligible) {
            commitPending(pending)
            return
        }
        if (pending?.liveEligible == true) return // A newer live request supersedes an in-flight automatic frame.
        val draft = frameDraft?.takeIf { it.token == token && it.date == today && it.context == contextKey(today) } ?: return
        val shown = draft.result.active ?: return
        if (shown.foldNumber != scene.foldNo) return
        persistSelection(draft.result, today, archive = isArchivePinned(today), clearPending = false)
    }

    /** New picker/static operation: stage durable data; no active wallpaper or deck changes yet. */
    @Synchronized
    fun stagePage(forStatic: Boolean = false): Boolean = stage(archiveNumber = null, forStatic = forStatic)

    /** Existing live wallpaper: the next successful visible render confirms the staged request. */
    @Synchronized
    fun turnPage(): Boolean = stagePage().also { if (it) OrihonWallpaperService.refresh(context) }

    @Synchronized
    fun stageArchive(number: Int, forStatic: Boolean = false): Boolean = stage(archiveNumber = number, forStatic = forStatic)

    @Synchronized
    fun applyArchive(number: Int): Boolean = stageArchive(number).also { if (it) OrihonWallpaperService.refresh(context) }

    private fun stage(archiveNumber: Int?, forStatic: Boolean): Boolean {
        val today = LocalDate.now()
        if (!prefs.contains("shuffle_seed") && !commitSafely(prefs.edit().putLong("shuffle_seed", installationSeed))) return false
        val reference = if (isReference()) settings.value.referenceNumber else null
        val archive = reference == null && (archiveNumber != null || isArchivePinned(today))
        val result: PageSelection?
        if (reference != null) {
            if (reference !in availableIds || (archiveNumber != null && archiveNumber != reference)) return false
            result = null
        } else if (archiveNumber != null) {
            val year = displayYear(today)
            val fold = contentFor(archiveNumber, today)?.takeIf { it.artAvailable }?.fold ?: return false
            val date = if (year == PreludeSchedule.YEAR) preludeSchedule?.dateOf(archiveNumber)
                else fold.dateIn(year, settings.value.hemisphere)
            if (date == null || date.isAfter(today)) return false
            result = PageSelection(ActivePage(year, archiveNumber, today), archiveNumber,
                effectiveMode(today), PageStatus.READY)
        } else {
            result = selection(today)
            val active = result.active
            if (active == null || active.foldNumber !in availableIds || result.needsUpdate ||
                result.status in setOf(PageStatus.EDITION_NOT_STARTED, PageStatus.EDITION_ENDED, PageStatus.CLOCK_ROLLED_BACK)) return false
        }
        val pending = PendingPage(UUID.randomUUID().toString(), today, settingsKey(), reference, result, archive, liveEligible = !forStatic)
        val saved = commitSafely(prefs.edit().putString("pending_page", encodePending(pending).toString()))
        if (saved) { frameDraft = null; mutableRevision.value++ }
        return saved
    }

    @Synchronized
    fun pendingScene(now: ZonedDateTime = ZonedDateTime.now()): WallpaperScene =
        validPending(now.toLocalDate())?.let { sceneForPending(it, now) } ?: previewScene(now = now)

    private fun sceneForPending(pending: PendingPage, now: ZonedDateTime): WallpaperScene =
        scene(pending.referenceNumber ?: pending.selection?.active?.foldNumber, now,
            settings.value.clock, pending.token,
            if (pending.referenceNumber != null) settings.value.edition else pending.selection?.active?.editionYear ?: displayYear(pending.date))

    /** Pass false only after WallpaperManager.setBitmap has successfully returned. */
    @Synchronized
    fun confirmPending(requireLiveWallpaper: Boolean = true): Boolean {
        if (requireLiveWallpaper && !isOurLiveWallpaper()) return false
        val pending = validPending(LocalDate.now())
        if (pending == null) {
            if (prefs.contains("pending_page")) { cancelPending(); return false }
            return true // The normal wallpaper engine may already have confirmed this token.
        }
        return commitPending(pending)
    }

    /** Confirm a successful static set without changing the other wallpaper surface. */
    @Synchronized
    fun completeStaticPage(preserveLivePage: Boolean): Boolean {
        val pending = validPending(LocalDate.now()) ?: return false
        if (pending.liveEligible) return false // The static flow must explicitly stage forStatic=true.
        if (!preserveLivePage) return commitPending(pending)
        val editor = prefs.edit().remove("pending_page")
        val active = pending.selection?.active
        if (active != null) appendHistory(editor, pending.date, active.foldNumber,
            requireNotNull(pending.selection).mode, replaceDay = false, editionYear = active.editionYear)
        val saved = commitSafely(editor)
        if (saved) { frameDraft = null; mutableRevision.value++ }
        // No live refresh, pin change, or replacement of the live deck's current-day selection.
        return saved
    }

    @Synchronized
    fun cancelPending(): Boolean {
        val saved = commitSafely(prefs.edit().remove("pending_page"))
        if (saved) { frameDraft = null; mutableRevision.value++; OrihonWallpaperService.refresh(context) }
        return saved
    }

    private fun commitPending(pending: PendingPage): Boolean {
        val reference = pending.referenceNumber
        return if (reference != null) {
            val saved = commitSafely(prefs.edit().putInt("reference_active", reference).remove("pending_page").remove("archive_pin_date"))
            if (saved) { frameDraft = null; mutableRevision.value++; OrihonWallpaperService.refresh(context) }
            saved
        } else pending.selection?.let { persistSelection(it, pending.date, pending.archive, clearPending = true) } ?: false
    }

    fun isOurLiveWallpaper(): Boolean = runCatching {
        WallpaperManager.getInstance(context).wallpaperInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun isArchivePinned(today: LocalDate = LocalDate.now()): Boolean =
        prefs.getString("archive_pin_date", null) == today.toString() && activePage()?.editionYear == displayYear(today)

    private fun selection(today: LocalDate): PageSelection {
        val active = activePage()
        if (isArchivePinned(today) && active != null) {
            return PageSelection(active, active.foldNumber, effectiveMode(today), PageStatus.READY)
        }
        if (isPrelude(today)) {
            return preludeSchedule?.select(today, preludeAvailableIds, active)
                ?: PageSelection(active?.takeIf { it.editionYear == PreludeSchedule.YEAR && it.foldNumber in preludeAvailableIds },
                    null, RotationMode.ALMANAC, PageStatus.NO_CONTENT)
        }
        return DailyPageSelector.select(catalogue, settings.value.edition, today, settings.value.hemisphere,
            settings.value.rotation, editionAvailableIds, active, installationSeed, readShuffle(today))
    }

    /** App views count as opened pages; a Shuffle view never claims the day's unrelated Almanac fold. */
    @Synchronized
    fun recordOpened(date: LocalDate = LocalDate.now(), number: Int? = todayContent(date)?.fold?.number,
                     mode: RotationMode = effectiveMode(date)) {
        if (isReference() || number == null || number !in availableForEdition(displayYear(date)) || date.isAfter(LocalDate.now()) || date.year < displayYear(date)) return
        val editor = prefs.edit()
        if (appendHistory(editor, date, number, mode, replaceDay = false, editionYear = displayYear(date))) {
            if (commitSafely(editor)) mutableRevision.value++
        }
    }

    fun openedDates(editionYear: Int = displayYear()): Set<LocalDate> = prefs.getStringSet(openedKey(editionYear), emptySet())
        .orEmpty().mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.filterTo(mutableSetOf()) { !it.isAfter(LocalDate.now()) }

    /** Actual local dates -> actual subjects, including Shuffle. Future dates stay inaccessible. */
    fun livedHistory(editionYear: Int = displayYear()): Map<LocalDate, Int> = readHistory(editionYear).filterKeys { !it.isAfter(LocalDate.now()) }
    fun openedDayCount(year: Int = displayYear()): Int = livedHistory(if (year == PreludeSchedule.YEAR) year else settings.value.edition).keys.count { it.year == year }

    fun yearBook(today: LocalDate = LocalDate.now()): List<YearBookPage> = if (isPrelude(today)) {
        preludeSchedule?.pages(catalogue, today, openedDates(PreludeSchedule.YEAR)).orEmpty()
    } else YearBook.pages(catalogue, settings.value.edition,
        if (isReference()) referenceDate() ?: today else today, settings.value.hemisphere, openedDates(settings.value.edition))

    fun completeOnboarding() = update { copy(onboarded = true) }
    fun hemisphere(value: Hemisphere) = update { copy(hemisphere = value) }
    fun rotation(value: RotationMode) = update { copy(rotation = value) }
    fun resetClock() = clock(DefaultClock)
    fun clock(value: ClockSettings) = update { copy(clock = value.normalized()) }
    fun reference(number: Int?) {
        if (BuildConfig.REFERENCE_CONTENT && (number == null || number in editionAvailableIds)) update { copy(referenceNumber = number) }
    }

    @Synchronized
    private fun update(transform: AppSettings.() -> AppSettings): Boolean {
        val updated = transform(settings.value)
        if (updated == settings.value) return true
        val saved = commitSafely(prefs.edit().putString("settings", encodeSettings(updated).toString()).remove("pending_page"))
        if (saved) {
            mutableSettings.value = updated
            frameDraft = null
            mutableRevision.value++
            OrihonWallpaperService.refresh(context)
        }
        return saved
    }

    private fun activePage(): ActivePage? = runCatching {
        decodeActive(JSONObject(prefs.getString("active", null) ?: return null))
    }.getOrNull()

    private fun readShuffle(today: LocalDate): ShuffleState {
        val saved = runCatching {
            decodeShuffle(JSONObject(prefs.getString("shuffle_${settings.value.edition}", null) ?: return@runCatching null))
        }.getOrNull()?.takeIf { it.editionYear == settings.value.edition }
        val lived = prefs.getStringSet("lived_${settings.value.edition}_${today.year}", emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull()?.takeIf { number -> number in 1..366 } }.toSet()
        return ShuffleHistory.resume(settings.value.edition, today, installationSeed, saved,
            readHistory(settings.value.edition), lived, editionAvailableIds)
    }

    private fun persistSelection(result: PageSelection, date: LocalDate, archive: Boolean, clearPending: Boolean): Boolean {
        val active = result.active ?: return false
        if (active.editionYear !in setOf(settings.value.edition, PreludeSchedule.YEAR) || active.foldNumber !in availableForEdition(active.editionYear)) return false
        val editor = prefs.edit()
        var changed = false
        val activeJson = encodeActive(active).toString()
        if (prefs.getString("active", null) != activeJson) { editor.putString("active", activeJson); changed = true }
        result.shuffleState?.let { state ->
            val seen = prefs.getStringSet("lived_${state.editionYear}_${state.cycleYear}", emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.filter { it in 1..366 }
            val json = encodeShuffle(state.copy(usedNumbers = state.usedNumbers + seen)).toString()
            val key = "shuffle_${state.editionYear}"
            if (prefs.getString(key, null) != json) { editor.putString(key, json); changed = true }
        }
        if (active.selectedOn == date) changed = appendHistory(editor, date, active.foldNumber, result.mode, replaceDay = true, editionYear = active.editionYear) || changed
        val pin = if (archive) date.toString() else null
        if (prefs.getString("archive_pin_date", null) != pin) {
            if (pin == null) editor.remove("archive_pin_date") else editor.putString("archive_pin_date", pin)
            changed = true
        }
        if (prefs.contains("reference_active")) { editor.remove("reference_active"); changed = true }
        if (clearPending && prefs.contains("pending_page")) { editor.remove("pending_page"); changed = true }
        if (!changed) return true
        val saved = commitSafely(editor)
        if (saved) { frameDraft = null; mutableRevision.value++; OrihonWallpaperService.refresh(context) }
        return saved
    }

    private fun readHistory(editionYear: Int = displayYear()): Map<LocalDate, Int> = runCatching {
        val value = JSONObject(prefs.getString("history_$editionYear", "{}") ?: "{}")
        buildMap {
            for (key in value.keys()) {
                val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: continue
                val number = value.optInt(key, 0)
                if (number in 1..366) put(date, number)
            }
        }
    }.getOrDefault(emptyMap())

    /** Mutates one editor only, so active/deck/history/archive pin have one durable transaction. */
    private fun appendHistory(editor: SharedPreferences.Editor, date: LocalDate, number: Int, mode: RotationMode,
                              replaceDay: Boolean, editionYear: Int = displayYear(date)): Boolean {
        var changed = false
        val history = readHistory(editionYear).toMutableMap()
        if (date !in history || (replaceDay && history[date] != number)) {
            history[date] = number
            val json = JSONObject()
            history.toSortedMap().forEach { (day, fold) -> json.put(day.toString(), fold) }
            editor.putString("history_$editionYear", json.toString())
            changed = true
        }
        val livedKey = "lived_${editionYear}_${date.year}"
        val lived = prefs.getStringSet(livedKey, emptySet()).orEmpty()
        if (number.toString() !in lived) { editor.putStringSet(livedKey, lived + number.toString()); changed = true }
        val matchesCalendar = if (editionYear == PreludeSchedule.YEAR) preludeSchedule?.foldOn(date) == number
            else date.year == editionYear && catalogue.foldOn(date, settings.value.hemisphere).number == number
        if (mode == RotationMode.ALMANAC && matchesCalendar) {
            val key = openedKey(editionYear)
            val dates = prefs.getStringSet(key, emptySet()).orEmpty()
            if (date.toString() !in dates) { editor.putStringSet(key, dates + date.toString()); changed = true }
        }
        return changed
    }

    private fun openedKey(editionYear: Int): String = if (editionYear == PreludeSchedule.YEAR) "opened_2027_SHARED"
        else "opened_${editionYear}_${settings.value.hemisphere}"

    private fun loadPrelude(): Pair<PreludeSchedule?, Map<Int, FoldContent>> = runCatching {
        val manifest = JSONObject(context.assets.open("prelude-2027/manifest.json").bufferedReader().use { it.readText() })
        require(manifest.getInt("schema_version") == 1 && manifest.getString("id") == "prelude-2027" &&
            manifest.getInt("year") == PreludeSchedule.YEAR && manifest.getString("hemisphere_policy") == "shared")
        val rows = manifest.getJSONArray("folds")
        val mappings = (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            val fold = catalogue.fold(row.getInt("fold_no"))
            require(row.getString("fold_id") == fold.id && row.getString("name") == fold.name && row.getString("family") == fold.family)
            PreludeEntry(LocalDate.parse(row.getString("date")), fold.number)
        }
        val schedule = PreludeSchedule.fromEntries(mappings, catalogue)
        val approved = manifest.optBoolean("release_approved", false)
        val installed = context.assets.list("prelude-2027").orEmpty().toSet()
        val entries = mappings.mapIndexed { index, entry ->
            val row = rows.getJSONObject(index)
            val fold = catalogue.fold(entry.foldNumber)
            val directory = "prelude-2027/${entry.foldNumber.toString().padStart(3, '0')}"
            val meta = if (entry.foldNumber.toString().padStart(3, '0') in installed) runCatching {
                JSONObject(context.assets.open("$directory/meta.json").bufferedReader().use { it.readText() })
            }.getOrNull() else null
            val available = approved && meta?.optBoolean("release_approved", false) == true && meta?.optInt("edition", 0) == PreludeSchedule.YEAR &&
                hasSubject(directory)
            fun anchor(kind: String, fallback: SubjectAnchor): SubjectAnchor {
                val value = meta?.optJSONObject("anchor")?.optJSONObject(kind) ?: return fallback
                return SubjectAnchor(value.optDouble("x", .5).toFloat(), value.optDouble("y", fallback.y.toDouble()).toFloat(), value.optDouble("scale", .88).toFloat())
            }
            val source = row.optString("field_note_source")
            FoldContent(fold, row.optString("field_note").takeIf { source.startsWith("https://") }.orEmpty(), source,
                available, meta?.optString("art_status").orEmpty(), anchor("clock", SubjectAnchor()),
                anchor("quiet", SubjectAnchor(y = .42f)), meta?.optString("designer").orEmpty(), directory,
                backdropVariants = backdropVariants(meta))
        }
        schedule to entries.associateBy { it.fold.number }
    }.getOrDefault(null to emptyMap())

    private fun backdropVariants(meta: JSONObject?): Set<String> {
        val backdrop = meta?.optJSONObject("backdrop") ?: return emptySet()
        return setOf("light", "dark").filterTo(mutableSetOf()) { backdrop.optJSONObject(it) != null }
    }

    private data class FrameDraft(val token: String, val key: String, val context: String, val date: LocalDate, val result: PageSelection)
    private data class PendingPage(val token: String, val date: LocalDate, val context: String,
        val referenceNumber: Int?, val selection: PageSelection?, val archive: Boolean, val liveEligible: Boolean)

    private fun settingsKey(): String = with(settings.value) { "$edition|$hemisphere|$rotation|${referenceNumber ?: 0}" }
    private fun contextKey(date: LocalDate) = "${settingsKey()}|$date"
    private fun validPending(today: LocalDate): PendingPage? = runCatching {
        val p = decodePending(JSONObject(prefs.getString("pending_page", null) ?: return null))
        p.takeIf { it.date == today && it.context == settingsKey() &&
            (it.referenceNumber == null || (BuildConfig.REFERENCE_CONTENT && it.referenceNumber in editionAvailableIds)) }
    }.getOrNull()

    private fun encodeActive(active: ActivePage) = JSONObject().put("edition", active.editionYear).put("fold", active.foldNumber).put("date", active.selectedOn.toString())
    private fun decodeActive(o: JSONObject) = ActivePage(o.getInt("edition"), o.getInt("fold"), LocalDate.parse(o.getString("date")))
    private fun encodeShuffle(s: ShuffleState) = JSONObject().put("edition", s.editionYear).put("year", s.cycleYear)
        .put("seed", s.seed).put("used", JSONArray(s.usedNumbers.sorted())).put("date", s.lastDate?.toString().orEmpty()).put("fold", s.lastFoldNumber ?: 0)
    private fun decodeShuffle(o: JSONObject): ShuffleState {
        val used = o.getJSONArray("used")
        return ShuffleState(o.getInt("edition"), o.getInt("year"), o.getLong("seed"),
            (0 until used.length()).map { used.getInt(it) }.toSet(), o.optString("date").takeIf { it.isNotBlank() }?.let(LocalDate::parse), o.optInt("fold", 0).takeIf { it > 0 })
    }
    private fun encodePending(p: PendingPage): JSONObject = JSONObject().put("token", p.token).put("date", p.date.toString()).put("context", p.context)
        .put("reference", p.referenceNumber ?: 0).put("archive", p.archive).put("live", p.liveEligible).also { json ->
            p.selection?.let { s ->
                json.put("mode", s.mode.name).put("status", s.status.name).put("expected", s.expectedFoldNumber ?: 0)
                s.active?.let { json.put("active", encodeActive(it)) }
                s.shuffleState?.let { json.put("shuffle", encodeShuffle(it)) }
            }
        }
    private fun decodePending(o: JSONObject): PendingPage {
        val ref = o.optInt("reference", 0).takeIf { it > 0 }
        val result = if (ref != null) null else PageSelection(o.optJSONObject("active")?.let(::decodeActive),
            o.optInt("expected", 0).takeIf { it > 0 }, RotationMode.valueOf(o.getString("mode")), PageStatus.valueOf(o.getString("status")),
            o.optJSONObject("shuffle")?.let(::decodeShuffle))
        return PendingPage(o.getString("token"), LocalDate.parse(o.getString("date")), o.getString("context"), ref, result, o.optBoolean("archive"), o.optBoolean("live", true))
    }

    /** commit() can fail after changing SharedPreferences' memory; restore the previous memory too. */
    private fun commitSafely(editor: SharedPreferences.Editor): Boolean {
        val previous = prefs.all.mapValues { (_, value) -> if (value is Set<*>) value.toSet() else value }
        if (editor.commit()) return true
        val rollback = prefs.edit().clear()
        previous.forEach { (key, value) -> when (value) {
            is String -> rollback.putString(key, value)
            is Int -> rollback.putInt(key, value)
            is Long -> rollback.putLong(key, value)
            is Float -> rollback.putFloat(key, value)
            is Boolean -> rollback.putBoolean(key, value)
            is Set<*> -> rollback.putStringSet(key, value.filterIsInstance<String>().toSet())
        } }
        rollback.commit()
        return false
    }

    private inline fun <reified T : Enum<T>> JSONObject.enum(key: String, fallback: T): T =
        runCatching { enumValueOf<T>(optString(key)) }.getOrDefault(fallback)

    private fun readSettings(): AppSettings {
        val defaults = AppSettings(Hemisphere.suggested(ZoneId.systemDefault()), referenceNumber = if (BuildConfig.REFERENCE_CONTENT) 1 else null)
        return runCatching {
            val o = JSONObject(prefs.getString("settings", null) ?: return defaults)
            val c = o.optJSONObject("clock") ?: JSONObject()
            defaults.copy(hemisphere = o.enum("hemisphere", defaults.hemisphere),
                rotation = o.enum("rotation", defaults.rotation), onboarded = o.optBoolean("onboarded"),
                referenceNumber = if (BuildConfig.REFERENCE_CONTENT) o.optInt("reference", 0).takeIf { it in editionAvailableIds } else null,
                clock = ClockSettings(layout = c.enum("layout", defaults.clock.layout), face = c.enum("face", defaults.clock.face),
                    depth = c.enum("depth", ClockDepth.AUTO), alignment = c.enum("alignment", ClockAlignment.CENTRE),
                    sizeScale = c.optDouble("size", 1.0).toFloat(), verticalFraction = c.optDouble("vertical", defaults.clock.verticalFraction.toDouble()).toFloat(),
                    occlusionBudget = c.optDouble("budget", .25).toFloat(), showDate = c.optBoolean("showDate", true),
                    dateFormat = c.enum("dateFormat", ClockDateFormat.LONG), hourFormat = c.enum("hourFormat", HourFormat.SYSTEM),
                    latinDigits = c.optBoolean("latinDigits"), label = c.enum("label", FoldLabel.AUTO), colour = c.enum("colour", ClockColour.AUTO)).normalized())
        }.getOrDefault(defaults)
    }

    private fun encodeSettings(s: AppSettings): JSONObject = JSONObject().put("hemisphere", s.hemisphere)
        .put("rotation", s.rotation).put("onboarded", s.onboarded).put("reference", s.referenceNumber ?: 0)
        .put("clock", JSONObject().put("layout", s.clock.layout).put("face", s.clock.face).put("depth", s.clock.depth)
            .put("alignment", s.clock.alignment).put("size", s.clock.sizeScale).put("vertical", s.clock.verticalFraction)
            .put("budget", s.clock.occlusionBudget).put("showDate", s.clock.showDate).put("dateFormat", s.clock.dateFormat)
            .put("hourFormat", s.clock.hourFormat).put("latinDigits", s.clock.latinDigits).put("label", s.clock.label).put("colour", s.clock.colour))

    companion object {
    }
}
