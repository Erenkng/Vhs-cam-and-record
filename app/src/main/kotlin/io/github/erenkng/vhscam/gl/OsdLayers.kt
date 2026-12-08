package io.github.erenkng.vhscam.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.opengl.GLES30
import android.opengl.GLUtils
import io.github.erenkng.vhscam.core.look.Look

/**
 * The two OSD textures of a frame: text the camera burns into the picture (degraded with it)
 * and a crisp overlay drawn after the look. Bitmaps are re-painted only when their text or
 * size changes. Must be used on the GL thread.
 */
class OsdLayers(private val painter: OsdPainter) {

    var burnedTexture = 0
        private set
    var overlayTexture = 0
        private set
    var hasBurned = false
        private set
    var hasOverlay = false
        private set

    private var burnedKey: Any? = null
    private var overlayKey: Any? = null

    fun update(
        look: Look,
        content: OsdContent,
        burnedWidth: Int,
        burnedHeight: Int,
        overlayWidth: Int,
        overlayHeight: Int,
    ) {
        val burnedText: List<Any?> = when (look) {
            Look.VHS, Look.NIGHTSHOT -> listOf(content.title, content.camcorderTime, content.camcorderDate, content.stampColor)
            in FILM_STAMP -> listOf(content.title, content.filmStamp, content.stampColor)
            else -> emptyList()
        }
        val newBurnedKey = listOf(look, burnedText, burnedWidth, burnedHeight)
        if (newBurnedKey != burnedKey) {
            burnedKey = newBurnedKey
            hasBurned = when (look) {
                Look.VHS, Look.NIGHTSHOT -> content.title != null || content.camcorderTime != null || content.camcorderDate != null
                in FILM_STAMP -> content.title != null || content.filmStamp != null
                else -> false
            }
            if (hasBurned) {
                burnedTexture = upload(burnedTexture, burnedWidth, burnedHeight) { canvas, w, h ->
                    when (look) {
                        Look.VHS, Look.NIGHTSHOT -> painter.camcorderStamp(
                            canvas, w, h, content.title, content.camcorderTime, content.camcorderDate, content.stampColor,
                        )
                        in FILM_STAMP -> painter.filmStamp(canvas, w, h, content.title, content.filmStamp, content.stampColor)
                        else -> Unit
                    }
                }
            }
        }

        val overlayText: List<Any?> = when (look) {
            Look.VHS -> listOf(content.playIndicator, content.speedLabel, content.counter)
            Look.CCD -> listOf(content.title, content.digitalStamp, content.stampColor)
            Look.CCTV -> listOf(content.title, content.cctvStamp, content.stampColor)
            Look.MINIDV -> listOf(content.timecode, content.title, content.camcorderTime, content.camcorderDate, content.stampColor)
            Look.HEAT -> listOf(content.heatScale)
            else -> emptyList()
        }
        val newOverlayKey = listOf(look, overlayText, overlayWidth, overlayHeight)
        if (newOverlayKey != overlayKey) {
            overlayKey = newOverlayKey
            hasOverlay = when (look) {
                Look.VHS -> content.playIndicator || content.counter != null
                Look.CCD -> content.digitalStamp != null || content.title != null
                Look.CCTV -> true
                Look.MINIDV -> content.timecode != null || content.camcorderDate != null || content.title != null
                Look.HEAT -> content.heatScale != null
                else -> false
            }
            if (hasOverlay) {
                overlayTexture = upload(overlayTexture, overlayWidth, overlayHeight) { canvas, w, h ->
                    when (look) {
                        Look.VHS -> painter.vcrOverlay(canvas, w, h, content.playIndicator, content.speedLabel, content.counter)
                        Look.CCD -> painter.digitalStamp(canvas, w, h, content.title, content.digitalStamp, content.stampColor)
                        Look.CCTV -> painter.cctvOverlay(canvas, w, h, content.title ?: CCTV_CAMERA, content.cctvStamp, content.stampColor)
                        Look.MINIDV -> painter.dvOverlay(
                            canvas, w, h, content.timecode, content.title, content.camcorderTime, content.camcorderDate,
                            content.stampColor,
                        )
                        Look.HEAT -> content.heatScale?.let { painter.heatOverlay(canvas, w, h, it) }
                        else -> Unit
                    }
                }
            }
        }
    }

    private inline fun upload(texture: Int, width: Int, height: Int, paint: (Canvas, Int, Int) -> Unit): Int {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.TRANSPARENT)
        val canvas = Canvas(bitmap)
        // GL textures start at the bottom row, so paint upside down.
        canvas.scale(1f, -1f, 0f, h / 2f)
        paint(canvas, w, h)
        val id = if (texture != 0) texture else IntArray(1).also { GLES30.glGenTextures(1, it, 0) }[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        RenderTarget.setLinearClamp(GLES30.GL_TEXTURE_2D)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
        bitmap.recycle()
        return id
    }

    fun release() {
        val ids = intArrayOf(burnedTexture, overlayTexture).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES30.glDeleteTextures(ids.size, ids, 0)
        burnedTexture = 0
        overlayTexture = 0
        burnedKey = null
        overlayKey = null
    }

    private companion object {
        const val CCTV_CAMERA = "CAM 01"

        /** Looks whose film data back prints the date in orange. */
        val FILM_STAMP = setOf(
            Look.FILM, Look.GOLD, Look.PORTRAIT, Look.CINE, Look.RED_GRAIN, Look.REDSCALE, Look.DISPOSABLE,
            Look.SILVER, Look.AEROCHROME, Look.CROSS, Look.SLIDE, Look.COLOR_FLASH,
        )
    }
}
