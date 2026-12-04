package com.orihon.app.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.format.DateFormat
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.LruCache
import com.orihon.app.R
import com.orihon.app.BuildConfig
import com.orihon.core.AlphaMask
import com.orihon.core.ClockAlignment
import com.orihon.core.ClockColour
import com.orihon.core.ClockDepth
import com.orihon.core.ClockFace
import com.orihon.core.ClockFormatter
import com.orihon.core.ClockLayout
import com.orihon.core.ClockPlacement
import com.orihon.core.ClockSettings
import com.orihon.core.ClockText
import com.orihon.core.DepthSolution
import com.orihon.core.DepthSolver
import com.orihon.core.FoldLabel
import java.io.InputStream
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.floor
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Software-canvas compositor shared by the live engine, preview, static export and tests.
 * Background and art/shadow layers are cached. Only clock glyphs change each minute.
 * The instance belongs to one rendering thread; close it when its surface disappears.
 */
class WallpaperRenderer(
    private val context: Context,
    private val openAsset: (String) -> InputStream = { context.assets.open(it) },
) : AutoCloseable {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = context.resources.getFont(R.font.instrument_sans)
    }
    private val faces = mapOf(
        ClockFace.FRAUNCES_LIGHT to context.resources.getFont(R.font.fraunces_weight_300),
        ClockFace.FRAUNCES_SOFT to context.resources.getFont(R.font.fraunces_soft),
        ClockFace.INSTRUMENT_MEDIUM to context.resources.getFont(R.font.instrument_medium),
        ClockFace.FRAUNCES_ITALIC to context.resources.getFont(R.font.fraunces_light_italic),
        ClockFace.NIGHT_SANS to Typeface.create("sans-serif-light", Typeface.NORMAL),
        ClockFace.NIGHT_CONDENSED to Typeface.create("sans-serif-condensed-light", Typeface.NORMAL),
    )
    private var layerKey: LayerKey? = null
    private var backgroundKey: BackgroundKey? = null
    private var background: Bitmap? = null
    private var grain: Bitmap? = null
    internal var autoClockColour = INK
        private set
    private var art: Bitmap? = null
    private var subjectMask = AlphaMask(1, 1, byteArrayOf(0))
    private var cachedClockKey: ClockKey? = null
    private var cachedSolution: DepthSolution? = null
    private val glyphRasters = object : LruCache<GlyphRasterKey, AlphaMask>(3 * 1024 * 1024) {
        override fun sizeOf(key: GlyphRasterKey, value: AlphaMask): Int = value.width * value.height
    }

    var lastDepthSolution: DepthSolution? = null
        private set

    fun renderBitmap(
        width: Int,
        height: Int,
        scene: WallpaperScene,
        now: ZonedDateTime,
        surface: WallpaperSurface = WallpaperSurface.PREVIEW,
    ): Bitmap {
        require(width in 1..4096 && height in 1..8192) { "Invalid wallpaper dimensions" }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            draw(Canvas(it), scene, now, surface)
        }
    }

    fun draw(
        canvas: Canvas,
        scene: WallpaperScene,
        now: ZonedDateTime,
        surface: WallpaperSurface = WallpaperSurface.HOME,
    ) {
        val width = canvas.width
        val height = canvas.height
        if (width <= 0 || height <= 0) return
        val quiet = surface == WallpaperSurface.LOCK_PAPER
        val anchor = if (quiet) scene.quietAnchor else scene.clockAnchor
        ensureBackground(BackgroundKey(width, height, scene.backdropAssetPath, scene.dark))
        ensureLayers(LayerKey(width, height, scene.subjectAssetPath, scene.dark, anchor))
        val studyBackdrop = background
        if (studyBackdrop != null) canvas.drawBitmap(studyBackdrop, 0f, 0f, null)
        else canvas.drawColor(if (scene.dark) SUMI else KOZO)
        var config = scene.clock.normalized()
        val text = ClockFormatter.format(now.toLocalDateTime(), config, Locale.getDefault(), DateFormat.is24HourFormat(context))
        val hasClock = !quiet && config.layout != ClockLayout.NONE
        var solution = if (hasClock) solveDepth(config, text, width, height) else null
        if (solution?.fitsViewport == false) {
            // Landscape launchers and unusually short preview surfaces can defeat stacked type.
            // Preserve a readable time with an explicit compact foreground fallback.
            config = config.copy(layout = ClockLayout.INLINE, sizeScale = .6f,
                verticalFraction = .08f, depth = ClockDepth.IN_FRONT)
            solution = solveDepth(config, text, width, height)
        }
        lastDepthSolution = solution
        if (hasClock && solution?.placement?.inFront == false) drawClock(canvas, config, text, solution.placement)
        art?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        if (hasClock && solution?.placement?.inFront == true) drawClock(canvas, config, text, solution.placement)
        if (hasClock && solution != null) drawSmallClockLabels(canvas, config, text, solution.placement)
        val showLabel = surface != WallpaperSurface.HOME && config.label != FoldLabel.HIDE
        if (showLabel && scene.name.isNotBlank()) drawFoldLabel(canvas, scene)
    }

    private fun solveDepth(config: ClockSettings, text: ClockText, width: Int, height: Int): DepthSolution {
        val key = ClockKey(layerKey, config, text.hours, text.minutes)
        if (cachedClockKey == key) return requireNotNull(cachedSolution)
        val solution = DepthSolver.resolve(config, width, height, context.resources.displayMetrics.density, subjectMask) { placement ->
            glyphs(config, text, placement, width).filter { it.value != ":" }.map(::rasterizeGlyph)
        }
        cachedClockKey = key
        cachedSolution = solution
        return solution
    }

    private fun ensureBackground(key: BackgroundKey) {
        if (backgroundKey == key) return
        background?.recycle()
        background = null
        backgroundKey = key
        autoClockColour = if (key.dark) BONE else INK
        val plate = key.path?.let { decodeArt(it, openAsset, BuildConfig.ART_KEY) } ?: return
        try {
            val scale = max(key.width.toFloat() / plate.width, key.height.toFloat() / plate.height)
            val left = (key.width - plate.width * scale) / 2f
            val top = (key.height - plate.height * scale) / 2f
            val destination = RectF(left, top, left + plate.width * scale, top + plate.height * scale)
            val visibleClockZone = Rect(
                (floor(-left / scale).toInt() - 1).coerceAtLeast(0),
                (floor(-top / scale).toInt() - 1).coerceAtLeast(0),
                (ceil((key.width - left) / scale).toInt() + 1).coerceAtMost(plate.width),
                (ceil((key.height * .55f - top) / scale).toInt() + 1).coerceAtMost(plate.height),
            )
            autoClockColour = plateClockColour(plate, visibleClockZone)
            val texture = grain ?: BitmapFactory.decodeResource(context.resources, R.drawable.paper_grain).also { grain = it }
            val grainPaint = Paint().apply {
                shader = BitmapShader(texture, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                // Add grain in the direction that preserves or improves the chosen contrast.
                colorFilter = PorterDuffColorFilter(if (autoClockColour == INK) Color.WHITE else Color.BLACK,
                    PorterDuff.Mode.SRC_IN)
            }
            background = Bitmap.createBitmap(key.width, key.height, Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                canvas.drawBitmap(plate, null, destination, Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.drawPaint(grainPaint)
            }
        } finally {
            plate.recycle()
        }
    }

    private fun ensureLayers(key: LayerKey) {
        if (layerKey == key) return
        art?.recycle()
        art = null
        layerKey = key
        cachedClockKey = null
        val w = key.width
        val h = key.height
        subjectMask = AlphaMask(1, 1, byteArrayOf(0))
        val source = key.path?.let { decodeArt(it, openAsset, BuildConfig.ART_KEY) } ?: return
        art = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val scaledWidth = (w * key.anchor.scale.coerceIn(.1f, 1.2f)).roundToInt().coerceAtLeast(1)
            val scaledHeight = (source.height * scaledWidth.toFloat() / source.width).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
            try {
                val left = (w * key.anchor.x - scaledWidth / 2f).roundToInt()
                val top = (h * key.anchor.y).roundToInt()
                subjectMask = alphaMask(scaled, left, top)
                val c = Canvas(requireNotNull(art))
                drawShadow(c, scaled, left, top, scaledHeight * .025f, scaledHeight * .03f,
                    if (key.dark) .50f else .26f)
                drawShadow(c, scaled, left, top, scaledHeight * .006f, scaledHeight * .005f,
                    if (key.dark) .30f else .14f)
                c.drawBitmap(scaled, left.toFloat(), top.toFloat(), null)
            } finally {
                if (scaled !== source) scaled.recycle()
            }
        } finally { source.recycle() }
    }

    private fun plateClockColour(plate: Bitmap, zone: Rect): Int {
        val pixels = IntArray(zone.width() * zone.height())
        plate.getPixels(pixels, 0, zone.width(), zone.left, zone.top, zone.width(), zone.height())
        val ink = luminance(INK)
        val bone = luminance(BONE)
        var minInk = Double.POSITIVE_INFINITY
        var minBone = Double.POSITIVE_INFINITY
        for (pixel in pixels) {
            val light = luminance(pixel)
            minInk = min(minInk, (max(ink, light) + .05) / (min(ink, light) + .05))
            minBone = min(minBone, (max(bone, light) + .05) / (min(bone, light) + .05))
        }
        return if (minInk >= minBone) INK else BONE
    }

    private fun drawShadow(canvas: Canvas, subject: Bitmap, left: Int, top: Int, blur: Float, offset: Float, opacity: Float) {
        val blurPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(blur.coerceAtLeast(.1f), BlurMaskFilter.Blur.NORMAL) }
        val origin = IntArray(2)
        val alpha = subject.extractAlpha(blurPaint, origin)
        paint.color = Color.BLACK
        paint.alpha = (opacity * 255).roundToInt()
        canvas.drawBitmap(alpha, left + offset + origin[0], top + offset + origin[1], paint)
        paint.alpha = 255
        alpha.recycle()
    }

    private data class Glyph(val value: String, val x: Float, val baseline: Float, val size: Float, val face: Typeface)
    private data class GlyphRasterKey(val value: String, val localX: Float, val localBaseline: Float, val size: Float, val face: Typeface)

    private fun glyphs(config: ClockSettings, text: ClockText, placement: ClockPlacement, width: Int): List<Glyph> {
        if (config.layout == ClockLayout.NONE || config.layout == ClockLayout.DATE_ONLY) return emptyList()
        val face = requireNotNull(faces[config.face])
        val size = width * (if (config.layout == ClockLayout.STACKED) .30f else .21f) * placement.sizeScale
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face; textSize = size }
        val tracking = -size * .03f
        val lines = if (config.layout == ClockLayout.STACKED) listOf(text.hours, text.minutes) else listOf(text.inline)
        return lines.flatMapIndexed { row, line ->
            val characters = line.map { it.toString() }
            val totalWidth = characters.sumOf { p.measureText(it).toDouble() }.toFloat() + tracking * (characters.size - 1)
            var x = when (config.alignment) {
                ClockAlignment.LEFT -> width * .08f
                ClockAlignment.CENTRE -> (width - totalWidth) / 2f
                ClockAlignment.RIGHT -> width * .92f - totalWidth
            }
            val baseline = placement.topPx - p.fontMetrics.ascent + row * size * .90f
            characters.map { char -> Glyph(char, x, baseline, size, face).also { x += p.measureText(char) + tracking } }
        }
    }

    private fun rasterizeGlyph(glyph: Glyph): AlphaMask {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = glyph.face; textSize = glyph.size; color = Color.WHITE }
        val bounds = Rect()
        p.getTextBounds(glyph.value, 0, glyph.value.length, bounds)
        val pad = 2
        val width = max(1, bounds.width() + pad * 2 + 1)
        val height = max(1, bounds.height() + pad * 2 + 1)
        val originX = floor(glyph.x + bounds.left).toInt() - pad
        val originY = floor(glyph.baseline + bounds.top).toInt() - pad
        // Keep the exact local drawing offsets used by Skia, including fractions.
        val key = GlyphRasterKey(glyph.value, glyph.x - originX, glyph.baseline - originY, glyph.size, glyph.face)
        glyphRasters.get(key)?.let { return it.withOrigin(originX, originY) }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val raster = try {
            Canvas(bitmap).drawText(glyph.value, key.localX, key.localBaseline, p)
            alphaMask(bitmap, 0, 0)
        } finally {
            bitmap.recycle()
        }
        glyphRasters.put(key, raster)
        return raster.withOrigin(originX, originY)
    }

    private fun drawClock(canvas: Canvas, config: ClockSettings, text: ClockText, placement: ClockPlacement) {
        paint.shader = null
        paint.alpha = 255
        paint.color = if (config.colour == ClockColour.SHU) SHU else autoClockColour
        glyphs(config, text, placement, canvas.width).forEach { glyph ->
            paint.typeface = glyph.face
            paint.textSize = glyph.size
            canvas.drawText(glyph.value, glyph.x, glyph.baseline, paint)
        }
    }

    /** Date and AM/PM remain foreground text, independent of the decorative occlusion layer. */
    private fun drawSmallClockLabels(canvas: Canvas, config: ClockSettings, text: ClockText, placement: ClockPlacement) {
        if (config.layout == ClockLayout.NONE) return
        val w = canvas.width.toFloat()
        labelPaint.typeface = context.resources.getFont(R.font.instrument_sans)
        labelPaint.color = autoClockColour
        labelPaint.textAlign = when (config.alignment) {
            ClockAlignment.LEFT -> Paint.Align.LEFT
            ClockAlignment.CENTRE -> Paint.Align.CENTER
            ClockAlignment.RIGHT -> Paint.Align.RIGHT
        }
        val x = when (config.alignment) { ClockAlignment.LEFT -> w * .08f; ClockAlignment.CENTRE -> w * .5f; ClockAlignment.RIGHT -> w * .92f }
        labelPaint.textSize = min(w * .025f, canvas.height * .06f)
        if (config.showDate || config.layout == ClockLayout.DATE_ONLY) {
            val measured = labelPaint.measureText(text.date)
            if (measured > w * .84f) labelPaint.textSize *= w * .84f / measured
            val proposed = if (config.layout == ClockLayout.DATE_ONLY) placement.topPx else placement.topPx - w * .035f
            val pad = min(w * .02f, canvas.height * .04f)
            val baseline = proposed.coerceIn(-labelPaint.fontMetrics.ascent + pad,
                canvas.height - labelPaint.fontMetrics.descent - pad)
            drawDirectionalLabel(canvas, text.date, x, baseline)
        }
        val period = text.period
        if (period != null && config.layout != ClockLayout.DATE_ONLY) {
            val size = w * (if (config.layout == ClockLayout.STACKED) .30f else .21f) * placement.sizeScale
            val rows = if (config.layout == ClockLayout.STACKED) 2 else 1
            val periodBaseline = (placement.topPx + size * (if (rows == 2) 2.15f else 1.25f))
                .coerceAtMost(canvas.height - w * .03f)
            canvas.drawText(period, x, periodBaseline, labelPaint)
        }
    }

    /** StaticLayout applies bidi ordering to Arabic/Hebrew dates; raw Canvas.drawText does not. */
    private fun drawDirectionalLabel(canvas: Canvas, value: String, x: Float, baseline: Float) {
        val textPaint = TextPaint(labelPaint).apply { textAlign = Paint.Align.LEFT }
        val width = max(1, ceil(textPaint.measureText(value)).toInt() + 1)
        val layout = StaticLayout.Builder.obtain(value, 0, value.length, textPaint, width)
            .setIncludePad(false).setMaxLines(1).setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR).build()
        val left = when (labelPaint.textAlign) {
            Paint.Align.CENTER -> x - width / 2f
            Paint.Align.RIGHT -> x - width
            else -> x
        }
        val checkpoint = canvas.save()
        canvas.translate(left, baseline - layout.getLineBaseline(0))
        layout.draw(canvas)
        canvas.restoreToCount(checkpoint)
    }

    private fun drawFoldLabel(canvas: Canvas, scene: WallpaperScene) {
        val w = canvas.width.toFloat()
        val y = canvas.height * .88f
        labelPaint.color = if (scene.dark) BONE else INK
        labelPaint.textAlign = Paint.Align.CENTER
        labelPaint.typeface = context.resources.getFont(R.font.instrument_sans)
        labelPaint.textSize = w * .022f
        canvas.drawText(context.getString(R.string.wallpaper_fold_number, scene.foldNo.toString().padStart(3, '0')), w * .5f, y, labelPaint)
        labelPaint.typeface = context.resources.getFont(R.font.fraunces_light_italic)
        labelPaint.textSize = w * .050f
        // Ellipsize catalogue names rather than let a translated label run off screen.
        val name = android.text.TextUtils.ellipsize(scene.name, android.text.TextPaint(labelPaint), w * .88f,
            android.text.TextUtils.TruncateAt.END).toString()
        canvas.drawText(name, w * .5f, y + w * .07f, labelPaint)
        paint.color = SHU
        // A shu clock already owns the screen's single accent.
        if (scene.clock.colour != ClockColour.SHU) canvas.drawRect(w * .5f - w / 20f, y + w * .105f, w * .5f + w / 20f, y + w * .113f, paint)
    }

    private fun alphaMask(bitmap: Bitmap, x: Int, y: Int): AlphaMask {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return AlphaMask(bitmap.width, bitmap.height, ByteArray(pixels.size) { (pixels[it] ushr 24).toByte() }, x, y)
    }

    override fun close() {
        glyphRasters.evictAll()
        background?.recycle(); background = null
        art?.recycle(); art = null
        grain?.recycle(); grain = null
        backgroundKey = null
        layerKey = null
        cachedClockKey = null
        cachedSolution = null
        subjectMask = AlphaMask(1, 1, byteArrayOf(0))
    }

    private data class BackgroundKey(val width: Int, val height: Int, val path: String?, val dark: Boolean)
    private data class LayerKey(val width: Int, val height: Int, val path: String?, val dark: Boolean, val anchor: SubjectAnchor)
    private data class ClockKey(val layer: LayerKey?, val config: ClockSettings, val hour: String, val minute: String)
    companion object {
        const val KOZO = -0xD121C // #F2EDE4
        const val SUMI = -0xE9ECF1 // #16130F
        const val INK = -0xD5D9DE // #2A2622
        const val BONE = -0x171E2C // #E8E1D4
        const val SHU = -0x37BBD1 // #C8442F

        private val linear = DoubleArray(256) {
            val srgb = it / 255.0
            if (srgb <= .04045) srgb / 12.92 else ((srgb + .055) / 1.055).pow(2.4)
        }

        private fun luminance(colour: Int): Double =
            .2126 * linear[Color.red(colour)] + .7152 * linear[Color.green(colour)] + .0722 * linear[Color.blue(colour)]
    }
}
