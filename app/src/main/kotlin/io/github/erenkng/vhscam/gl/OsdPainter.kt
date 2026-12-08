package io.github.erenkng.vhscam.gl

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.core.osd.SegmentFont
import io.github.erenkng.vhscam.core.osd.StampColor
import io.github.erenkng.vhscam.core.osd.StampText
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * Draws the on-screen displays. Layouts match tools/shader-lab/osd.js so the lab previews
 * what the app produces. Sizes are relative to the layer, which is in upright space.
 *
 * Stamps take a title (the user's own words, above the date) and a colour; null keeps the
 * look's own. A line too long for the frame is drawn smaller, never cut.
 */
class OsdPainter(context: Context) {

    private val vt323: Typeface =
        ResourcesCompat.getFont(context, R.font.vt323) ?: Typeface.MONOSPACE

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = vt323 }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = vt323
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = Color.argb(217, 0, 0, 0)
    }
    private val shape = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()

    private fun outlinedText(canvas: Canvas, text: String, x: Float, y: Float, size: Float, color: Int) {
        stroke.textSize = size
        stroke.strokeWidth = max(1f, size * 0.12f)
        fill.textSize = size
        fill.color = color
        canvas.drawText(text, x, y, stroke)
        canvas.drawText(text, x, y, fill)
    }

    /** [size], or smaller so that [text] is at most [maxWidth] wide. */
    private fun fitted(text: String, size: Float, maxWidth: Float): Float {
        fill.textSize = size
        val width = fill.measureText(text)
        return if (width > maxWidth && width > 0f) size * maxWidth / width else size
    }

    private fun width(text: String, size: Float): Float {
        fill.textSize = size
        return fill.measureText(text)
    }

    /** Camcorder date/time, bottom-left, with the title above them. Burned in before the tape degrades the picture. */
    fun camcorderStamp(canvas: Canvas, w: Int, h: Int, title: String?, time: String?, date: String?, color: Int? = null) {
        val size = h * 0.075f
        val x = w * 0.07f
        var y = h * 0.91f
        listOfNotNull(title, time, date).asReversed().forEach { line ->
            outlinedText(canvas, line, x, y, fitted(line, size, w * 0.86f), color ?: Color.WHITE)
            y -= size * 1.05f
        }
    }

    /** VCR overlay: "PLAY ▶" top-left, speed and tape counter top-right. */
    fun vcrOverlay(canvas: Canvas, w: Int, h: Int, play: Boolean, speed: String?, counter: String?) {
        val size = h * 0.07f
        val y = h * 0.13f
        if (play) {
            val x = w * 0.07f
            outlinedText(canvas, "PLAY", x, y, size, Color.WHITE)
            fill.textSize = size
            val tx = x + fill.measureText("PLAY ")
            val th = size * 0.5f
            path.reset()
            path.moveTo(tx, y - th * 1.15f)
            path.lineTo(tx + th * 0.9f, y - th * 0.65f)
            path.lineTo(tx, y - th * 0.15f)
            path.close()
            stroke.strokeWidth = max(1f, size * 0.12f)
            canvas.drawPath(path, stroke)
            shape.color = Color.WHITE
            shape.setShadowLayer(0f, 0f, 0f, 0)
            canvas.drawPath(path, shape)
        }
        if (counter != null) {
            val text = if (speed != null) "$speed  $counter" else counter
            fill.textSize = size
            val tw = fill.measureText(text)
            outlinedText(canvas, text, w * 0.93f - tw, y, size, Color.WHITE)
        }
    }

    /** Security camera overlay: camera name (or the title) top-left, date and time top-right. */
    fun cctvOverlay(canvas: Canvas, w: Int, h: Int, camera: String, stamp: String?, color: Int? = null) {
        val size = h * 0.06f
        val y = h * 0.1f
        val ink = color ?: Color.WHITE
        val stampWidth = stamp?.let { width(it, size) } ?: 0f
        val room = (w * 0.9f - stampWidth - (if (stamp != null) size else 0f)).coerceAtLeast(w * 0.2f)
        outlinedText(canvas, camera, w * 0.05f, y, fitted(camera, size, room), ink)
        if (stamp != null) outlinedText(canvas, stamp, w * 0.95f - stampWidth, y, size, ink)
    }

    /** MiniDV display: the tape's timecode top-right, the data code (title, time, date) bottom-right. */
    fun dvOverlay(
        canvas: Canvas,
        w: Int,
        h: Int,
        timecode: String?,
        title: String?,
        time: String?,
        date: String?,
        color: Int? = null,
    ) {
        val size = h * 0.065f
        if (timecode != null) {
            outlinedText(canvas, timecode, w * 0.93f - width(timecode, size), h * 0.13f, size, Color.WHITE)
        }
        var y = h * 0.91f
        for (line in listOfNotNull(date, time, title)) {
            val s = fitted(line, size, w * 0.86f)
            outlinedText(canvas, line, w * 0.93f - width(line, s), y, s, color ?: Color.WHITE)
            y -= size * 1.05f
        }
    }

    /** Digital camera imprint, amber, bottom-right, with the title above the date. */
    fun digitalStamp(canvas: Canvas, w: Int, h: Int, title: String?, text: String?, color: Int? = null) {
        val size = h * 0.055f
        var y = h * 0.94f
        for (line in listOfNotNull(text, title)) {
            val s = fitted(line, size, w * 0.88f)
            outlinedText(canvas, line, w * 0.94f - width(line, s), y, s, color ?: AMBER)
            y -= size * 1.15f
        }
    }

    /**
     * Seven-segment LED imprint of a 35 mm data back, glowing orange, bottom-right. A title
     * goes on a line above the date, in fourteen-segment letters (see [SegmentFont]).
     */
    fun filmStamp(canvas: Canvas, w: Int, h: Int, title: String?, text: String?, color: Int? = null) {
        val dh = h * 0.045f
        val lit = color ?: FILM_ORANGE
        shape.color = lit
        val glow = Color.argb(230, Color.red(lit), Color.green(lit), Color.blue(lit))
        var base = h * 0.93f
        for (line in listOfNotNull(text, title?.let { StampText.forSegments(it) })) {
            val natural = segmentWidth(line, dh)
            val size = if (natural > w * 0.88f) dh * w * 0.88f / natural else dh
            shape.setShadowLayer(size * 0.35f, 0f, 0f, glow)
            segmentLine(canvas, line, right = w * 0.94f, base = base, dh = size)
            base -= dh * 1.6f
        }
        shape.setShadowLayer(0f, 0f, 0f, 0)
    }

    /**
     * A heat camera's readout, crisp on top: a crosshair in the middle, and the colour scale
     * down the right edge, hottest at the top, with the span of temperatures it shows.
     *
     * @param palette five RGB stops, coldest first.
     */
    fun heatOverlay(canvas: Canvas, w: Int, h: Int, palette: List<Float>) {
        val u = minOf(w, h).toFloat()
        val thickness = max(1.5f, u * 0.006f)
        val cx = w / 2f
        val cy = h / 2f
        val gap = u * 0.025f
        val arm = u * 0.065f
        for ((color, strokeWidth) in listOf(OUTLINE to thickness * 2.6f, Color.WHITE to thickness)) {
            line.color = color
            line.strokeWidth = strokeWidth
            canvas.drawLine(cx - arm, cy, cx - gap, cy, line)
            canvas.drawLine(cx + gap, cy, cx + arm, cy, line)
            canvas.drawLine(cx, cy - arm, cx, cy - gap, line)
            canvas.drawLine(cx, cy + gap, cx, cy + arm, line)
        }

        val barW = u * 0.035f
        val barH = u * 0.5f
        val x = w - u * 0.06f - barW
        val y = (h - barH) / 2f
        val stops = palette.chunked(3).map { (r, g, b) -> Color.rgb((r * 255).roundToInt(), (g * 255).roundToInt(), (b * 255).roundToInt()) }
        shape.setShadowLayer(0f, 0f, 0f, 0)
        shape.color = OUTLINE
        canvas.drawRect(x - thickness, y - thickness, x + barW + thickness, y + barH + thickness, shape)
        shape.shader = LinearGradient(
            0f, y + barH, 0f, y, stops.toIntArray(), FloatArray(stops.size) { it / (stops.size - 1f) }, Shader.TileMode.CLAMP,
        )
        canvas.drawRect(x, y, x + barW, y + barH, shape)
        shape.shader = null
        val size = u * 0.055f
        outlinedText(canvas, HEAT_MAX, x + barW - width(HEAT_MAX, size), y - size * 0.4f, size, Color.WHITE)
        outlinedText(canvas, HEAT_MIN, x + barW - width(HEAT_MIN, size), y + barH + size * 0.95f, size, Color.WHITE)
    }

    private fun advance(ch: Char, dh: Float): Float {
        val dw = dh * 0.56f
        return when (ch) {
            ' ' -> dw * 0.6f
            '\'' -> dh * 0.22f
            in SegmentFont.DOTTED -> dw * 0.5f
            else -> dw
        } + dh * 0.22f
    }

    private fun segmentWidth(text: String, dh: Float): Float = text.sumOf { advance(it, dh).toDouble() }.toFloat()

    /** One line of LED characters, right-aligned at [right], standing on [base]. */
    private fun segmentLine(canvas: Canvas, text: String, right: Float, base: Float, dh: Float) {
        val dw = dh * 0.56f
        val t = dh * 0.13f
        val slant = tan(Math.toRadians(8.0)).toFloat()
        var x = right - segmentWidth(text, dh)

        fun poly(vararg points: Float) {
            path.reset()
            var i = 0
            while (i < points.size) {
                val px = points[i] + (base - points[i + 1]) * slant
                if (i == 0) path.moveTo(px, points[i + 1]) else path.lineTo(px, points[i + 1])
                i += 2
            }
            path.close()
            canvas.drawPath(path, shape)
        }
        fun hSeg(x0: Float, x1: Float, y: Float) = poly(
            x0, y, x0 + t / 2, y - t / 2, x1 - t / 2, y - t / 2, x1, y, x1 - t / 2, y + t / 2, x0 + t / 2, y + t / 2,
        )
        fun vSeg(xx: Float, y0: Float, y1: Float) = poly(
            xx, y0, xx + t / 2, y0 + t / 2, xx + t / 2, y1 - t / 2, xx, y1, xx - t / 2, y1 - t / 2, xx - t / 2, y0 + t / 2,
        )
        fun dSeg(x0: Float, y0: Float, x1: Float, y1: Float) {
            val length = hypot(x1 - x0, y1 - y0).coerceAtLeast(1e-3f)
            val nx = -(y1 - y0) / length * t * 0.4f
            val ny = (x1 - x0) / length * t * 0.4f
            poly(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny)
        }
        fun dot(cx: Float, cy: Float) = poly(cx - t / 2, cy - t / 2, cx + t / 2, cy - t / 2, cx + t / 2, cy + t / 2, cx - t / 2, cy + t / 2)

        for (ch in text) {
            val top = base - dh
            val mid = base - dh / 2
            val l = x + t / 2
            val r = x + dw - t / 2
            val cx = x + dw / 2
            when (ch) {
                '\'' -> poly(x + t * 0.5f, top, x + t * 1.4f, top, x + t * 0.9f, base - dh * 0.72f, x + t * 0.2f, base - dh * 0.72f)
                '.' -> dot(x + t, base - t / 2)
                ':' -> {
                    dot(x + t, mid - dh * 0.2f)
                    dot(x + t, mid + dh * 0.2f)
                }
                else -> {
                    val segments = SegmentFont.segments(ch).orEmpty()
                    for (s in segments) {
                        when (s) {
                            'a' -> hSeg(l, r, top)
                            'd' -> hSeg(l, r, base)
                            'f' -> vSeg(l, top, mid)
                            'b' -> vSeg(r, top, mid)
                            'e' -> vSeg(l, mid, base)
                            'c' -> vSeg(r, mid, base)
                            // Both halves of the middle bar make the digits' single bar.
                            'g' -> if ('G' in segments) hSeg(l, r, mid) else hSeg(l, cx, mid)
                            'G' -> if ('g' !in segments) hSeg(cx, r, mid)
                            'i' -> vSeg(cx, top, mid)
                            'l' -> vSeg(cx, mid, base)
                            'h' -> dSeg(l + t * 0.6f, top + t * 0.6f, cx - t * 0.4f, mid - t * 0.6f)
                            'j' -> dSeg(r - t * 0.6f, top + t * 0.6f, cx + t * 0.4f, mid - t * 0.6f)
                            'k' -> dSeg(cx - t * 0.4f, mid + t * 0.6f, l + t * 0.6f, base - t * 0.6f)
                            'm' -> dSeg(cx + t * 0.4f, mid + t * 0.6f, r - t * 0.6f, base - t * 0.6f)
                        }
                    }
                    if (ch == '!') dot(cx, base - t / 2)
                }
            }
            x += advance(ch, dh)
        }
    }

    private companion object {
        val AMBER = Color.rgb(0xFF, 0xB2, 0x38)
        val OUTLINE = Color.argb(217, 0, 0, 0)

        /** The span of temperatures the heat camera's colour scale shows. */
        const val HEAT_MAX = "40°"
        const val HEAT_MIN = "15°"
        val FILM_ORANGE = StampColor.ORANGE.argb ?: Color.rgb(0xFF, 0x6A, 0x1A)
    }
}
