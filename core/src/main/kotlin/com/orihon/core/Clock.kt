package com.orihon.core

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Values are persisted by enum name so adding a new face never shifts saved settings. */
enum class ClockLayout { STACKED, INLINE, DATE_ONLY, NONE }
enum class ClockFace { FRAUNCES_LIGHT, FRAUNCES_SOFT, INSTRUMENT_MEDIUM, FRAUNCES_ITALIC, NIGHT_SANS, NIGHT_CONDENSED }
enum class ClockDepth { AUTO, BEHIND, IN_FRONT }
enum class ClockAlignment { LEFT, CENTRE, RIGHT }
enum class ClockDateFormat { LONG, SHORT, COMPACT, ISO }
enum class HourFormat { SYSTEM, H12, H24 }
enum class FoldLabel { AUTO, SHOW, HIDE }
enum class ClockColour { AUTO, SHU }

data class ClockSettings(
    val layout: ClockLayout = ClockLayout.INLINE,
    val face: ClockFace = ClockFace.FRAUNCES_LIGHT,
    val depth: ClockDepth = ClockDepth.AUTO,
    val alignment: ClockAlignment = ClockAlignment.CENTRE,
    val sizeScale: Float = 1f,
    val verticalFraction: Float = .18f,
    val occlusionBudget: Float = .25f,
    val showDate: Boolean = true,
    val dateFormat: ClockDateFormat = ClockDateFormat.LONG,
    val hourFormat: HourFormat = HourFormat.SYSTEM,
    val latinDigits: Boolean = false,
    val label: FoldLabel = FoldLabel.AUTO,
    val colour: ClockColour = ClockColour.AUTO,
) {
    /** Sanitize restored data before using it in graphics code. */
    fun normalized() = copy(
        sizeScale = if (sizeScale.isFinite()) sizeScale.coerceIn(.6f, 1.4f) else 1f,
        verticalFraction = if (verticalFraction.isFinite()) verticalFraction.coerceIn(.08f, .45f) else .18f,
        occlusionBudget = if (occlusionBudget.isFinite()) occlusionBudget.coerceIn(0f, .35f) else .25f,
    )

}

data class ClockText(val hours: String, val minutes: String, val period: String?, val date: String) {
    val inline: String get() = "$hours:$minutes"
}

object ClockFormatter {
    fun format(
        now: LocalDateTime,
        settings: ClockSettings,
        locale: Locale = Locale.getDefault(),
        systemUses24Hour: Boolean = true,
    ): ClockText {
        val is24 = when (settings.hourFormat) {
            HourFormat.SYSTEM -> systemUses24Hour
            HourFormat.H12 -> false
            HourFormat.H24 -> true
        }
        val digits = if (settings.latinDigits) DecimalStyle.STANDARD else DecimalStyle.of(locale)
        fun number(value: Int) = value.toString().padStart(2, '0').map { c ->
            if (c in '0'..'9') (digits.zeroDigit.code + c.digitToInt()).toChar() else c
        }.joinToString("")
        val hour = if (is24) now.hour else ((now.hour + 11) % 12) + 1
        val datePattern = when (settings.dateFormat) {
            ClockDateFormat.LONG -> "EEEE d MMMM"
            ClockDateFormat.SHORT -> "d MMM"
            ClockDateFormat.COMPACT -> "EEE d"
            ClockDateFormat.ISO -> "uuuu-MM-dd"
        }
        val rawDate = now.format(DateTimeFormatter.ofPattern(datePattern, locale).withDecimalStyle(digits))
        return ClockText(
            hours = number(hour),
            minutes = number(now.minute),
            period = if (is24) null else now.format(DateTimeFormatter.ofPattern("a", locale)),
            date = if (settings.dateFormat == ClockDateFormat.LONG || settings.dateFormat == ClockDateFormat.SHORT) {
                rawDate.uppercase(locale)
            } else rawDate,
        )
    }
}

/** A glyph or subject alpha raster placed in viewport coordinates. Alpha is 0..255. */
class AlphaMask private constructor(
    val width: Int,
    val height: Int,
    private val raster: Raster,
    val originX: Int,
    val originY: Int,
) {
    constructor(width: Int, height: Int, alpha: ByteArray, originX: Int = 0, originY: Int = 0) :
        this(width, height, Raster(alpha.copyOf()), originX, originY) {
        require(width > 0 && height > 0) { "Mask dimensions must be positive" }
        require(width.toLong() * height == alpha.size.toLong()) { "Mask size does not match pixels" }
    }

    private class Raster(val pixels: ByteArray) {
        val alphaArea: Long by lazy { pixels.sumOf { (it.toInt() and 255).toLong() } }
    }

    /** Reposition a raster without copying its immutable pixels. */
    fun withOrigin(x: Int, y: Int): AlphaMask =
        if (x == originX && y == originY) this else AlphaMask(width, height, raster, x, y)

    fun alphaAt(x: Int, y: Int): Int {
        val localX = x - originX
        val localY = y - originY
        return if (localX in 0 until width && localY in 0 until height) {
            raster.pixels[localY * width + localX].toInt() and 255
        } else 0
    }
    val alphaArea: Long get() = raster.alphaArea

    /** Fraction of this glyph's alpha area hidden by the subject, never a union bounding box. */
    fun occludedBy(subject: AlphaMask): Double {
        val startX = max(originX, subject.originX)
        val endX = min(originX + width, subject.originX + subject.width)
        val startY = max(originY, subject.originY)
        val endY = min(originY + height, subject.originY + subject.height)
        if (startX >= endX || startY >= endY) return 0.0
        val area = alphaArea
        if (area == 0L) return 0.0
        val glyphPixels = raster.pixels
        val subjectPixels = subject.raster.pixels
        val overlapWidth = endX - startX
        var covered = 0L
        for (y in startY until endY) {
            val glyphRow = (y - originY) * width + (startX - originX)
            val subjectRow = (y - subject.originY) * subject.width + (startX - subject.originX)
            for (i in 0 until overlapWidth) {
                val glyphAlpha = glyphPixels[glyphRow + i].toInt() and 255
                val subjectAlpha = subjectPixels[subjectRow + i].toInt() and 255
                covered += glyphAlpha * subjectAlpha
            }
        }
        return covered.toDouble() / (255.0 * area)
    }

    fun fitsInside(width: Int, height: Int): Boolean {
        if (originX >= 0 && originY >= 0 && originX.toLong() + this.width <= width && originY.toLong() + this.height <= height) return true
        // Ignore transparent padding. A glyph outside the viewport is not a legible fallback.
        for (y in 0 until this.height) for (x in 0 until this.width) {
            if ((raster.pixels[y * this.width + x].toInt() and 255) > 0 &&
                (x + originX !in 0 until width || y + originY !in 0 until height)) return false
        }
        return true
    }

    companion object {
        fun opaqueRect(width: Int, height: Int, x: Int = 0, y: Int = 0) =
            AlphaMask(width, height, ByteArray(width * height) { 255.toByte() }, x, y)
    }
}

data class ClockPlacement(val topPx: Float, val sizeScale: Float, val inFront: Boolean = false)
enum class DepthReason { REQUESTED, NUDGED_UP, REDUCED_SIZE, FOREGROUND_FALLBACK }
data class DepthSolution(
    val placement: ClockPlacement,
    val reason: DepthReason,
    val maxOcclusion: Double,
    val attempts: Int,
    val fitsViewport: Boolean = true,
)

object DepthSolver {
    /**
     * The Android adapter rasterizes each digit independently with the real bundled typeface.
     * Both AUTO and BEHIND honor legibility; a requested overlap cannot hide an unreadable digit.
     * No image, font, Android, or UI dependencies are needed for this decision.
     */
    fun resolve(
        settings: ClockSettings,
        viewportWidth: Int,
        viewportHeight: Int,
        density: Float,
        subject: AlphaMask,
        rasterizeGlyphs: (ClockPlacement) -> List<AlphaMask>,
    ): DepthSolution {
        require(viewportWidth > 0 && viewportHeight > 0)
        require(density.isFinite() && density > 0f)
        val config = settings.normalized()
        val original = ClockPlacement(viewportHeight * config.verticalFraction, config.sizeScale, config.depth == ClockDepth.IN_FRONT)
        var attempts = 0
        fun inspect(placement: ClockPlacement, reason: DepthReason): DepthSolution {
            attempts++
            val glyphs = rasterizeGlyphs(placement)
            return DepthSolution(
                placement,
                reason,
                if (placement.inFront) 0.0 else glyphs.maxOfOrNull { it.occludedBy(subject) } ?: 0.0,
                attempts,
                glyphs.all { it.fitsInside(viewportWidth, viewportHeight) },
            )
        }
        fun DepthSolution.isSafe() = fitsViewport && maxOcclusion <= config.occlusionBudget + .000001
        var result = inspect(original, DepthReason.REQUESTED)
        if (result.isSafe()) return result

        val minimumTop = viewportHeight * .08f
        var top = original.topPx
        val step = 8f * density
        while (top > minimumTop) {
            top = max(minimumTop, top - step)
            result = inspect(original.copy(topPx = top), DepthReason.NUDGED_UP)
            if (result.isSafe()) return result
        }
        var size = config.sizeScale
        while (size > .60001f) {
            size = max(.6f, size - .05f)
            result = inspect(ClockPlacement(minimumTop, size, original.inFront), DepthReason.REDUCED_SIZE)
            if (result.isSafe()) return result
        }
        // Foreground restores the chosen composition when it fits. If it does not, keep the
        // smallest placement and expose fitsViewport=false rather than claim a pass.
        val foreground = inspect(original.copy(inFront = true), DepthReason.FOREGROUND_FALLBACK)
        return if (foreground.fitsViewport) foreground else inspect(
            ClockPlacement(minimumTop, .6f, true), DepthReason.FOREGROUND_FALLBACK,
        )
    }
}
