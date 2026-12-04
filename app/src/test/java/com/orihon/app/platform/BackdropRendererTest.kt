package com.orihon.app.platform

import com.orihon.app.BuildConfig
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color
import com.orihon.core.ClockLayout
import com.orihon.core.ClockSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException
import java.time.ZonedDateTime
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackdropRendererTest {
    @Test fun backdropIsCoverFittedCachedAndChoosesInkOrBoneFromPixels() {
        val pale = Color.rgb(210, 194, 170)
        val deep = Color.rgb(55, 45, 70)
        val dark = BuildConfig.PAPER_VARIANT == "dark"
        val plates = mapOf("primary" to plate(deep), "alternate" to plate(pale))
        val opened = mutableListOf<String>()
        val scene = WallpaperScene(null, 1, "", "", dark, ClockSettings(layout = ClockLayout.NONE),
            backdropAssetPath = "primary")
        val minute = ZonedDateTime.parse("2028-01-01T09:11:00Z")
        WallpaperRenderer(RuntimeEnvironment.getApplication()) { path ->
            opened += path
            ByteArrayInputStream(plates[path] ?: throw FileNotFoundException(path))
        }.use { renderer ->
            fun assertPlate(frameScene: WallpaperScene, time: ZonedDateTime, colour: Int, hasGrain: Boolean = true) {
                val frame = renderer.renderBitmap(160, 480, frameScene, time)
                try {
                    for (x in listOf(0, 80, 159)) {
                        val pixel = frame.getPixel(x, 8)
                        assertEquals(255, Color.alpha(pixel))
                        // The saturated strips at the source edges are outside the centered cover crop.
                        assertTrue(abs(Color.red(pixel) - Color.red(colour)) <= 6)
                        assertTrue(abs(Color.green(pixel) - Color.green(colour)) <= 6)
                        assertTrue(abs(Color.blue(pixel) - Color.blue(colour)) <= 9)
                    }
                    assertEquals(hasGrain, (48..111).map { frame.getPixel(it, 8) }.distinct().size > 1)
                } finally { frame.recycle() }
            }
            assertPlate(scene, minute, deep)
            assertEquals(WallpaperRenderer.BONE, renderer.autoClockColour)
            assertPlate(scene, minute.plusMinutes(1), deep)
            assertEquals(listOf("primary"), opened)
            assertPlate(scene.copy(backdropAssetPath = "alternate"), minute, pale)
            assertEquals(WallpaperRenderer.INK, renderer.autoClockColour)
            val fallback = if (dark) WallpaperRenderer.SUMI else WallpaperRenderer.KOZO
            val clockColour = if (dark) WallpaperRenderer.BONE else WallpaperRenderer.INK
            assertPlate(scene.copy(backdropAssetPath = "missing"), minute, fallback, hasGrain = false)
            assertEquals(clockColour, renderer.autoClockColour)
            assertPlate(scene.copy(backdropAssetPath = null), minute, fallback, hasGrain = false)
            assertEquals(listOf("primary", "alternate", "missing"), opened)
        }
    }

    private fun plate(base: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(12, 24, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(base)
            for (y in 0 until bitmap.height) {
                bitmap.setPixel(0, y, Color.RED)
                bitmap.setPixel(bitmap.width - 1, y, Color.BLUE)
            }
            return ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        } finally { bitmap.recycle() }
    }
}
