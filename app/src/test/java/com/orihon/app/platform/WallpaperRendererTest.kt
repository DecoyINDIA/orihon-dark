package com.orihon.app.platform

import com.orihon.app.BuildConfig
import com.orihon.app.data.AppSettings
import com.orihon.core.ClockFace
import com.orihon.core.Hemisphere
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import com.orihon.core.ClockDepth
import com.orihon.core.ClockLayout
import com.orihon.core.ClockSettings
import org.json.JSONObject
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneOffset
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipFile

/** Native Android/Skia font raster checks. These are host tests, not OEM/device results. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "en-rUS-w360dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WallpaperRendererTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val midnight = LocalDate.of(2028, 1, 1).atStartOfDay(ZoneOffset.UTC)

    @Test fun everyMinuteAcrossAllPackagedFoldsAndBothThemesPreservesDigitBudget() {
        val production = System.getProperty("orihon.validateProductionArt", "false").toBoolean()
        val candidateRoot = System.getProperty("orihon.candidateArtDir", "").takeIf(String::isNotBlank)?.let(::File)
        require(!production || candidateRoot == null) { "Candidate assets cannot provide production clock proof" }
        val scope = when {
            production -> "production"
            candidateRoot != null -> "candidate"
            else -> "reference"
        }
        val root = File(requireNotNull(System.getProperty("orihon.projectRoot")))
        val reportFile = File(root, "build/reports/clock/$scope-clock.json")
        reportFile.delete()
        val folders = if (candidateRoot == null) packagedFoldFolders() else candidateFoldFolders(candidateRoot)
        assertTrue("Clock validation requires actual artwork", folders.isNotEmpty())
        if (scope == "reference") assertTrue("Reference coverage must be exactly the three supplied folds",
            folders == listOf("folds/2028/001", "folds/2028/035", "folds/2028/189"))
        assertEquals("Production proof requires the default Inline layout", ClockLayout.INLINE, ClockSettings().layout)
        val open: (String) -> InputStream = if (candidateRoot == null) {
            { path -> context.assets.open(path) }
        } else {
            { path -> File(candidateRoot, path).inputStream() }
        }
        android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "24")
        val frame = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(frame)
        var frames = 0
        val findings = JSONObject()
        val assets = JSONObject()
        try {
            WallpaperRenderer(context, openAsset = open).use { renderer ->
                for (folder in folders) {
                    val theme = BuildConfig.PAPER_VARIANT
                    val scene = scene(folder, open)
                    listOfNotNull("$folder/meta.json", scene.subjectAssetPath, scene.backdropAssetPath).forEach { path ->
                        assets.put(path, sha256(open(path).use(InputStream::readBytes)))
                    }
                    var overlappingFrames = 0
                    var badFrames = 0
                    var firstBadMinute: Int? = null
                    var maxOcclusion = 0.0
                    for (minute in 0 until 1440) {
                        val preview = minute == 9 * 60 + 11
                        val checkpoint = canvas.save()
                        // Only the preview is rasterized across the full output. Every minute
                        // still runs the real native glyph/mask solver at the full viewport size.
                        if (!preview) canvas.clipRect(0, 0, 1, 1)
                        renderer.draw(canvas, scene, midnight.plusMinutes(minute.toLong()), WallpaperSurface.HOME)
                        canvas.restoreToCount(checkpoint)
                        val solution = requireNotNull(renderer.lastDepthSolution)
                        maxOcclusion = maxOf(maxOcclusion, solution.maxOcclusion)
                        if (!solution.fitsViewport || solution.maxOcclusion > scene.clock.occlusionBudget + .000001) {
                            badFrames++
                            if (firstBadMinute == null) firstBadMinute = minute
                        }
                        if (solution.maxOcclusion > .0001) overlappingFrames++
                        if (preview) {
                            val sample = File(root,
                                "build/reports/clock/previews/${folder.replace('/', '-')}-${theme}.png")
                            requireNotNull(sample.parentFile).mkdirs()
                            sample.outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        }
                        frames++
                    }
                    val overlap = if (scope != "reference" || overlappingFrames > 0) overlappingFrames > 0 else {
                        // Preserve the original depth composition of these legacy art fixtures
                        // with the selectable Stacked layout as a separate regression.
                        val stacked = scene.copy(clock = scene.clock.copy(layout = ClockLayout.STACKED))
                        (0 until 1440).any { minute ->
                            val checkpoint = canvas.save()
                            canvas.clipRect(0, 0, 1, 1)
                            renderer.draw(canvas, stacked, midnight.plusMinutes(minute.toLong()), WallpaperSurface.HOME)
                            canvas.restoreToCount(checkpoint)
                            val solution = requireNotNull(renderer.lastDepthSolution)
                            solution.fitsViewport && solution.maxOcclusion in .0001..scene.clock.occlusionBudget.toDouble()
                        }
                    }
                    if (!overlap || badFrames > 0) {
                        findings.put("$folder/$theme", JSONObject()
                            .put("missing_depth", !overlap).put("invalid_minutes", badFrames)
                            .put("first_invalid_minute", firstBadMinute ?: JSONObject.NULL)
                            .put("max_digit_occlusion", maxOcclusion))
                    }
                }
            }
        } finally { frame.recycle() }
        assertTrue("Every packaged fold needs its paper variant and all minute values", frames == folders.size * 1440)
        val sources = listOf(
            "app/src/main/java/com/orihon/app/data/OrihonRepository.kt",
            "app/src/main/java/com/orihon/app/platform/WallpaperRenderer.kt",
            "app/src/main/java/com/orihon/app/platform/SubjectArt.kt",
            "app/src/main/java/com/orihon/app/platform/WallpaperScene.kt",
            "app/src/main/res/drawable-nodpi/paper_grain.png",
            "core/src/main/kotlin/com/orihon/core/Clock.kt",
            "app/src/test/java/com/orihon/app/platform/WallpaperRendererTest.kt",
        ) + File(root, "app/src/main/res/font").listFiles().orEmpty().map { it.relativeTo(root).invariantSeparatorsPath }
        val sourceHashes = JSONObject().apply { sources.sorted().forEach { put(it, sha256(File(root, it).readBytes())) } }
        val report = JSONObject().put("scope", scope).put("passed", findings.length() == 0)
            .put("fold_paths", JSONArray(folders)).put("frames", frames).put("minutes_per_fold", 1440)
            .put("variants", JSONArray(listOf(BuildConfig.PAPER_VARIANT))).put("width", 1080).put("height", 2400)
            .put("sdk", 35).put("hour_format", "24").put("graphics", "Robolectric native Android/Skia")
            .put("layout", "inline").put("findings", findings)
            .put("asset_sha256", assets).put("source_sha256", sourceHashes)
        reportFile.apply { requireNotNull(parentFile).mkdirs(); writeText(report.toString(2)) }
        assertTrue("Clock fit, occlusion, or depth failures are recorded in $reportFile", findings.length() == 0)
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

    @Test fun landscapeWithLargeLowForegroundClockFitsTheViewport() {
        WallpaperRenderer(context).use { renderer ->
            val frame = renderer.renderBitmap(1600, 720, scene(35).copy(clock = ClockSettings(
                layout = ClockLayout.STACKED, depth = ClockDepth.IN_FRONT, sizeScale = 1.4f, verticalFraction = .45f)),
                midnight.plusHours(23).plusMinutes(59), WallpaperSurface.HOME)
            frame.recycle()
            assertTrue(requireNotNull(renderer.lastDepthSolution).fitsViewport)
        }
    }

    @Test fun newInstallUsesNightSansAtTwentyTwoPercent() {
        val clock = AppSettings(Hemisphere.NORTH).clock
        assertEquals(ClockFace.NIGHT_SANS, clock.face)
        assertEquals(.22f, clock.verticalFraction, 0f)
    }

    @Test fun defaultInlineClockFitsAtFullSizeFor0911And2359() {
        android.provider.Settings.System.putString(context.contentResolver, android.provider.Settings.System.TIME_12_24, "24")
        val frame = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
        try {
            WallpaperRenderer(context).use { renderer ->
                for (minute in listOf(9 * 60 + 11, 23 * 60 + 59)) {
                    val scene = scene(1)
                    val foreground = scene.copy(clock = scene.clock.copy(depth = ClockDepth.IN_FRONT))
                    renderer.draw(Canvas(frame), foreground, midnight.plusMinutes(minute.toLong()), WallpaperSurface.HOME)
                    val solution = requireNotNull(renderer.lastDepthSolution)
                    assertTrue(solution.fitsViewport)
                    assertEquals(1f, solution.placement.sizeScale, 0f)
                }
            }
        } finally { frame.recycle() }
    }

    @Test fun lockPaperHasNoClockLayer() {
        WallpaperRenderer(context).use { renderer ->
            val frame = renderer.renderBitmap(360, 800, scene(1), midnight, WallpaperSurface.LOCK_PAPER)
            frame.recycle()
            assertTrue(renderer.lastDepthSolution == null)
        }
    }

    private fun scene(id: Int): WallpaperScene {
        return scene("folds/2028/${id.toString().padStart(3, '0')}")
    }

    private fun packagedFoldFolders(): List<String> {
        // Robolectric 4.18's native AssetManager can open these assets but omits directory
        // entries when listing an APK that contains only file entries. Enumerate the actual
        // AGP test APK instead; every discovered image is still opened/decoded by Android.
        val properties = Properties()
        requireNotNull(javaClass.classLoader?.getResourceAsStream("com/android/tools/test_config.properties"))
            .use { properties.load(it) }
        val path = requireNotNull(properties.getProperty("android_resource_apk"))
        val apk = File(path).let { if (it.isAbsolute) it else File(System.getProperty("orihon.projectRoot"), "app/$path") }
        return ZipFile(apk).use { zip -> zip.entries().asSequence()
            .map { it.name }.filter { it.startsWith("assets/") && it.endsWith("/subject_${BuildConfig.PAPER_VARIANT}.webp") }
            .map { it.removePrefix("assets/").removeSuffix("/subject_${BuildConfig.PAPER_VARIANT}.webp") }.sorted().toList() }
    }

    private fun candidateFoldFolders(root: File): List<String> {
        val requested = System.getProperty("orihon.candidateClockFolds", "").split(',')
            .filter(String::isNotBlank).map { it.trim().toInt() }.toSet()
        val discovered = root.walkTopDown().filter { it.isFile && it.name == "meta.json" }
            .map { it.parentFile.relativeTo(root).invariantSeparatorsPath }
            .filter { path -> path.substringAfterLast('/').matches(Regex("[0-9]{3}")) }
            .filter { path -> requested.isEmpty() || path.substringAfterLast('/').toInt() in requested }
            .sorted().toList()
        require(requested.isEmpty() || discovered.map { it.substringAfterLast('/').toInt() }.toSet() == requested) {
            "Candidate clock sweep is missing one or more requested folds"
        }
        return discovered
    }

    private fun scene(folder: String, open: (String) -> InputStream = { context.assets.open(it) }): WallpaperScene {
        val id = folder.substringAfterLast('/').toInt()
        val meta = open("$folder/meta.json").bufferedReader().use { JSONObject(it.readText()) }
        val variant = BuildConfig.PAPER_VARIANT
        val path = "$folder/subject_$variant.webp"
        val backdrop = if (meta.has("backdrop")) "$folder/backdrop_$variant.webp" else null
        if (backdrop != null) {
            val plate = open(backdrop).use(BitmapFactory::decodeStream)
            assertNotNull("Declared backdrop must decode in Android", plate)
            plate?.recycle()
        }
        val sample = open(path).use { BitmapFactory.decodeStream(it, null,
            BitmapFactory.Options().apply { inSampleSize = 8 }) }
        assertNotNull("Asset must decode in Android before an occlusion result counts", sample)
        val pixels = IntArray(sample!!.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        assertTrue("Subject must contain visible alpha", pixels.any { it ushr 24 > 0 })
        sample.recycle()
        fun anchor(name: String): SubjectAnchor {
            val data = meta.getJSONObject("anchor").getJSONObject(name)
            return SubjectAnchor(data.getDouble("x").toFloat(), data.getDouble("y").toFloat(), data.getDouble("scale").toFloat())
        }
        return WallpaperScene(path, id,
            meta.getString("name"), meta.optString("field_note"), variant == "dark",
            clock = AppSettings(Hemisphere.NORTH).clock,
            clockAnchor = anchor("clock"), quietAnchor = anchor("quiet"), backdropAssetPath = backdrop)
    }
}
