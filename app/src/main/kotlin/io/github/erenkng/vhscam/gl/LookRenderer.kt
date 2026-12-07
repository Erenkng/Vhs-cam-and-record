package io.github.erenkng.vhscam.gl

import android.opengl.GLES11Ext
import android.opengl.GLES30
import io.github.erenkng.vhscam.core.geometry.Affine2
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CamcorderEffects
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Runs the GLSL passes of a look. The pass graph mirrors tools/shader-lab/lab.js:
 *
 * - input: camera/photo -> upright working frame (+ burned-in OSD, camcorder effects)
 * - VHS: [trail] -> chroma (quarter width) -> tape playback
 * - CCD, 8-bit, webcam, CCTV, Super 8, disposable, MiniDV, camera phone, thermal print:
 *   single pass
 * - film / instant film / film stocks / CRT / Mavica: glow (quarter size) -> look pass
 * - NightShot: trail -> glow -> look pass
 * - present: working frame -> output surface (+ crisp OSD, vignette, scanlines, peaking,
 *   blue screen, fader)
 *
 * Must be created and used on a thread with a current GLES 3 context.
 */
class LookRenderer(shaders: ShaderLibrary, oesInput: Boolean) {

    private val inputTarget = if (oesInput) GLES11Ext.GL_TEXTURE_EXTERNAL_OES else GLES30.GL_TEXTURE_2D
    private val input = shaders.program("input.frag", setOf(if (oesInput) "INPUT_OES" else "INPUT_2D"))
    private val vhsChroma = shaders.program("vhs_chroma.frag")
    private val vhsTape = shaders.program("vhs_tape.frag")
    private val ccd = shaders.program("ccd.frag")
    private val glow = shaders.program("glow.frag")
    private val film = shaders.program("film.frag")
    private val polaroid = shaders.program("polaroid.frag")
    private val gameBoy = shaders.program("gameboy.frag")
    private val webcam = shaders.program("webcam.frag")
    private val cctv = shaders.program("cctv.frag")
    private val trail = shaders.program("trail.frag")
    private val super8 = shaders.program("super8.frag")
    private val disposable = shaders.program("disposable.frag")
    private val filmStock = shaders.program("filmstock.frag")
    private val miniDv = shaders.program("minidv.frag")
    private val nightShot = shaders.program("nightshot.frag")
    private val crt = shaders.program("crt.frag")
    private val flipPhone = shaders.program("flipphone.frag")
    private val thermal = shaders.program("thermal.frag")
    private val mavica = shaders.program("mavica.frag")
    private val present = shaders.program("present.frag")

    private val working = TargetSlot()
    private val chroma = TargetSlot()
    private val glowTarget = TargetSlot()
    private val result = TargetSlot()
    private val trailTargets = arrayOf(TargetSlot(), TargetSlot())
    private var trailIndex = 0
    private var trailValid = false

    private val vertexArray: Int
    private val vertexBuffer: Int
    private val blankTexture: Int
    private val matrix = FloatArray(16)
    private val identity = Affine2.IDENTITY.toGlMatrix()

    init {
        val ids = IntArray(1)
        GLES30.glGenVertexArrays(1, ids, 0)
        vertexArray = ids[0]
        GLES30.glBindVertexArray(vertexArray)
        GLES30.glGenBuffers(1, ids, 0)
        vertexBuffer = ids[0]
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        val data = ByteBuffer.allocateDirect(quad.size * 4).order(ByteOrder.nativeOrder())
            .asFloatBuffer().put(quad).also { it.position(0) }
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vertexBuffer)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, quad.size * 4, data, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, 0)

        GLES30.glGenTextures(1, ids, 0)
        blankTexture = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, blankTexture)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, 1, 1, 0, GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE, ByteBuffer.allocateDirect(4),
        )
        RenderTarget.setLinearClamp(GLES30.GL_TEXTURE_2D)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
    }

    /** The processed frame of the last [process] call, in upright space. */
    val resultTarget: RenderTarget? get() = result.peek()

    /**
     * Renders [spec] from [inputTexture] into the working targets.
     *
     * @param uprightToTexture maps upright uv to input texture coordinates.
     * @param mosaic block size in working pixels (mosaic effect, blocky digital zoom); 0 is off.
     */
    fun process(
        inputTexture: Int,
        uprightToTexture: Affine2,
        workWidth: Int,
        workHeight: Int,
        spec: LookSpec,
        time: Float,
        frame: Int,
        osd: OsdLayers,
        osdMirror: Boolean,
        mosaic: Float = 0f,
    ) {
        GLES30.glBindVertexArray(vertexArray)
        val w = workWidth.coerceAtLeast(4)
        val h = workHeight.coerceAtLeast(4)
        val a = working.get(w, h)
        val out = result.get(w, h)
        val effect = (spec as? LookSpec.Vhs)?.effect ?: CamcorderEffect.NONE
        val effectLevel = (spec as? LookSpec.Vhs)?.effectLevel ?: CamcorderEffects.DEFAULT_LEVEL

        a.bind()
        input.use()
        input.setMatrix("uUvTransform", uprightToTexture.toGlMatrix(matrix))
        input.set("uPixelX", uprightToTexture.a / w, uprightToTexture.b / w)
        input.set("uPixelY", uprightToTexture.c / h, uprightToTexture.d / h)
        input.set("uWorkSize", w.toFloat(), h.toFloat())
        input.set(
            "uMosaic",
            if (effect == CamcorderEffect.MOSAIC) maxOf(mosaic, h / 40f * CamcorderEffects.mosaicScale(effectLevel)) else mosaic,
        )
        input.set("uEffect", effect.shaderIndex())
        input.set("uNightGain", CamcorderEffects.nightGain(effectLevel))
        input.set(
            "uEffectAmount",
            when (effect) {
                CamcorderEffect.SEPIA -> CamcorderEffects.sepiaTone(effectLevel)
                CamcorderEffect.MONO -> CamcorderEffects.monoContrast(effectLevel)
                else -> 1f
            },
        )
        input.set("uOsdEnabled", if (osd.hasBurned) 1f else 0f)
        input.set("uOsdMirror", if (osdMirror) 1f else 0f)
        input.setTexture("uInput", 0, inputTarget, inputTexture)
        input.setTexture("uOsd", 1, GLES30.GL_TEXTURE_2D, if (osd.hasBurned) osd.burnedTexture else blankTexture)
        draw()

        // Trail: blend with the previous output of this pass (ping-pong between two targets).
        // Night mode's ghosting trails moving things the same way, a little shorter.
        val trailAmount = when {
            effect == CamcorderEffect.TRAIL -> CamcorderEffects.trail(effectLevel)
            spec is LookSpec.NightShot -> (spec.params.ghost * NIGHT_TRAIL).coerceAtMost(TRAIL_AMOUNT)
            else -> 0f
        }
        val source = if (trailAmount > 0f) {
            val previous = trailTargets[trailIndex].peek()?.takeIf { trailValid && it.width == w && it.height == h }
            trailIndex = 1 - trailIndex
            val next = trailTargets[trailIndex].get(w, h)
            next.bind()
            trail.use()
            trail.setMatrix("uUvTransform", identity)
            trail.set("uTrail", trailAmount)
            trail.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
            trail.setTexture("uPrevious", 1, GLES30.GL_TEXTURE_2D, (previous ?: a).texture)
            draw()
            trailValid = true
            next
        } else {
            trailValid = false
            a
        }

        when (spec) {
            is LookSpec.Vhs -> {
                val p = spec.params
                val c = chroma.get((w / 4f).roundToInt(), h)
                c.bind()
                vhsChroma.use()
                vhsChroma.setMatrix("uUvTransform", identity)
                vhsChroma.set("uSrcSize", w.toFloat(), h.toFloat())
                vhsChroma.set("uChromaBlur", p.chromaBlur)
                vhsChroma.set("uChromaShift", p.chromaShift)
                vhsChroma.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, source.texture)
                draw()

                out.bind()
                vhsTape.use()
                vhsTape.setMatrix("uUvTransform", identity)
                vhsTape.set("uSrcSize", w.toFloat(), h.toFloat())
                vhsTape.set("uTime", time)
                vhsTape.setUnsigned("uFrame", frame)
                vhsTape.set("uLumaBlur", p.lumaBlur)
                vhsTape.set("uSharpen", p.sharpen)
                vhsTape.set("uChromaNoise", p.chromaNoise)
                vhsTape.set("uLumaNoise", p.lumaNoise)
                vhsTape.set("uJitter", p.jitter)
                vhsTape.set("uTracking", p.tracking)
                vhsTape.set("uHeadSwitch", p.headSwitch)
                vhsTape.set("uDropouts", p.dropouts)
                vhsTape.set("uSaturation", p.saturation)
                vhsTape.set("uContrast", p.contrast)
                vhsTape.set("uBlackLift", p.blackLift)
                vhsTape.set("uTint", p.tintR, p.tintG, p.tintB)
                vhsTape.set("uGlitch", spec.glitch)
                vhsTape.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, source.texture)
                vhsTape.setTexture("uChroma", 1, GLES30.GL_TEXTURE_2D, c.texture)
                draw()
            }
            is LookSpec.GameBoy -> {
                val p = spec.params
                val s = p.shades
                out.bind()
                gameBoy.use()
                gameBoy.setMatrix("uUvTransform", identity)
                gameBoy.set("uSrcSize", w.toFloat(), h.toFloat())
                gameBoy.set("uContrast", p.contrast)
                gameBoy.set("uBrightness", p.brightness)
                gameBoy.set("uEdge", p.edge)
                gameBoy.set("uDither", p.dither)
                gameBoy.set("uShade0", s[0], s[1], s[2])
                gameBoy.set("uShade1", s[3], s[4], s[5])
                gameBoy.set("uShade2", s[6], s[7], s[8])
                gameBoy.set("uShade3", s[9], s[10], s[11])
                gameBoy.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Webcam -> {
                val p = spec.params
                out.bind()
                webcam.use()
                webcam.setMatrix("uUvTransform", identity)
                webcam.set("uSrcSize", w.toFloat(), h.toFloat())
                webcam.setUnsigned("uFrame", frame)
                webcam.set("uExposure", p.exposure)
                webcam.set("uContrast", p.contrast)
                webcam.set("uSaturation", p.saturation)
                webcam.set("uTint", p.tintR, p.tintG, p.tintB)
                webcam.set("uNoise", p.noise)
                webcam.set("uBlockiness", p.blockiness)
                webcam.set("uVignette", p.vignette)
                webcam.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Cctv -> {
                val p = spec.params
                out.bind()
                cctv.use()
                cctv.setMatrix("uUvTransform", identity)
                cctv.set("uSrcSize", w.toFloat(), h.toFloat())
                cctv.setUnsigned("uFrame", frame)
                cctv.set("uTime", time)
                cctv.set("uContrast", p.contrast)
                cctv.set("uNoise", p.noise)
                cctv.set("uBarrel", p.barrel)
                cctv.set("uHum", p.hum)
                cctv.set("uTint", p.tintR, p.tintG, p.tintB)
                cctv.set("uVignette", p.vignette)
                cctv.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Super8 -> {
                val p = spec.params
                out.bind()
                super8.use()
                super8.setMatrix("uUvTransform", identity)
                super8.set("uSrcSize", w.toFloat(), h.toFloat())
                super8.set("uScale", h / 540f)
                super8.setUnsigned("uFrame", frame)
                super8.set("uSaturation", p.saturation)
                super8.set("uContrast", p.contrast)
                super8.set("uTint", p.tintR, p.tintG, p.tintB)
                super8.set("uFade", p.fade)
                super8.set("uGrain", p.grain)
                super8.set("uGrainSize", p.grainSize)
                super8.set("uFlicker", p.flicker)
                super8.set("uWeave", p.weave)
                super8.set("uDust", p.dust)
                super8.set("uScratches", p.scratches)
                super8.set("uSoftness", p.softness)
                super8.set("uVignette", p.vignette)
                super8.set("uGate", p.gate)
                super8.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.FilmStock -> {
                val p = spec.params
                val g = renderGlow(a, w, h, threshold = 0.7f, radius = minOf(w, h) * 0.025f)
                out.bind()
                filmStock.use()
                filmStock.setMatrix("uUvTransform", identity)
                filmStock.set("uSrcSize", w.toFloat(), h.toFloat())
                filmStock.set("uScale", minOf(w, h) / 1600f)
                filmStock.setUnsigned("uFrame", frame)
                filmStock.set("uExposure", p.exposure)
                filmStock.set("uContrast", p.contrast)
                filmStock.set("uFade", p.fade)
                filmStock.setMatrix3RowMajor("uMatrix", p.matrix)
                filmStock.set("uSaturation", p.saturation)
                filmStock.set("uShadowTint", p.shadowTint[0], p.shadowTint[1], p.shadowTint[2])
                filmStock.set("uHighlightTint", p.highlightTint[0], p.highlightTint[1], p.highlightTint[2])
                filmStock.set("uHalation", p.halation)
                filmStock.set("uHalationTint", p.halationTint[0], p.halationTint[1], p.halationTint[2])
                filmStock.set("uGrain", p.grain)
                filmStock.set("uGrainSize", p.grainSize)
                filmStock.set("uRedGrain", p.redGrain)
                filmStock.set("uVignette", p.vignette)
                filmStock.set("uSoftness", p.softness)
                filmStock.set("uMount", p.mount)
                filmStock.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                filmStock.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.MiniDv -> {
                val p = spec.params
                out.bind()
                miniDv.use()
                miniDv.setMatrix("uUvTransform", identity)
                miniDv.set("uSrcSize", w.toFloat(), h.toFloat())
                miniDv.set("uScale", h / 480f)
                miniDv.setUnsigned("uFrame", frame)
                miniDv.set("uTime", time)
                miniDv.set("uFisheye", p.fisheye)
                miniDv.set("uHood", p.hood)
                miniDv.set("uComb", p.comb)
                miniDv.set("uSharpen", p.sharpen)
                miniDv.set("uSaturation", p.saturation)
                miniDv.set("uContrast", p.contrast)
                miniDv.set("uNoise", p.noise)
                miniDv.set("uVignette", p.vignette)
                miniDv.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.NightShot -> {
                val p = spec.params
                val g = renderGlow(source, w, h, threshold = 0.55f, radius = h * 0.03f)
                out.bind()
                nightShot.use()
                nightShot.setMatrix("uUvTransform", identity)
                nightShot.set("uSrcSize", w.toFloat(), h.toFloat())
                nightShot.set("uScale", h / 480f)
                nightShot.setUnsigned("uFrame", frame)
                nightShot.set("uGain", p.gain)
                nightShot.set("uGlowAmount", p.glow)
                nightShot.set("uGhost", p.ghost)
                nightShot.set("uNoise", p.noise)
                nightShot.set("uSpot", p.spot)
                nightShot.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, source.texture)
                nightShot.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.Crt -> {
                val p = spec.params
                val g = renderGlow(a, w, h, threshold = 0.6f, radius = h * 0.02f)
                out.bind()
                crt.use()
                crt.setMatrix("uUvTransform", identity)
                crt.set("uSrcSize", w.toFloat(), h.toFloat())
                crt.set("uScale", h / 720f)
                crt.setUnsigned("uFrame", frame)
                crt.set("uTime", time)
                crt.set("uCurvature", p.curvature)
                crt.set("uMask", p.mask)
                crt.set("uScanlines", p.scanlines)
                crt.set("uFlicker", p.flicker)
                crt.set("uGlowAmount", p.glow)
                crt.set("uSaturation", p.saturation)
                crt.set("uGlare", p.glare)
                crt.set("uVignette", p.vignette)
                crt.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                crt.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.FlipPhone -> {
                val p = spec.params
                out.bind()
                flipPhone.use()
                flipPhone.setMatrix("uUvTransform", identity)
                flipPhone.set("uSrcSize", w.toFloat(), h.toFloat())
                flipPhone.setUnsigned("uFrame", frame)
                flipPhone.set("uBlockiness", p.blockiness)
                flipPhone.set("uNoise", p.noise)
                flipPhone.set("uSaturation", p.saturation)
                flipPhone.set("uContrast", p.contrast)
                flipPhone.set("uTint", p.tintR, p.tintG, p.tintB)
                flipPhone.set("uSharpen", p.sharpen)
                flipPhone.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Thermal -> {
                val p = spec.params
                out.bind()
                thermal.use()
                thermal.setMatrix("uUvTransform", identity)
                thermal.set("uSrcSize", w.toFloat(), h.toFloat())
                thermal.set("uContrast", p.contrast)
                thermal.set("uBrightness", p.brightness)
                thermal.set("uDither", p.dither)
                thermal.set("uPaper", p.paper)
                thermal.set("uFade", p.fade)
                thermal.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Mavica -> {
                val p = spec.params
                val g = renderGlow(a, w, h, threshold = 0.75f, radius = h * 0.02f)
                out.bind()
                mavica.use()
                mavica.setMatrix("uUvTransform", identity)
                mavica.set("uSrcSize", w.toFloat(), h.toFloat())
                mavica.setUnsigned("uFrame", frame)
                mavica.set("uSaturation", p.saturation)
                mavica.set("uContrast", p.contrast)
                mavica.set("uKnee", p.highlightKnee)
                mavica.set("uSmear", p.smear)
                mavica.set("uSharpen", p.sharpen)
                mavica.set("uNoise", p.noise)
                mavica.set("uTint", p.tintR, p.tintG, p.tintB)
                mavica.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                mavica.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.Disposable -> {
                val p = spec.params
                out.bind()
                disposable.use()
                disposable.setMatrix("uUvTransform", identity)
                disposable.set("uSrcSize", w.toFloat(), h.toFloat())
                disposable.set("uScale", minOf(w, h) / 1200f)
                disposable.setUnsigned("uFrame", frame)
                disposable.set("uFlash", p.flash)
                disposable.set("uSaturation", p.saturation)
                disposable.set("uContrast", p.contrast)
                disposable.set("uShadowTint", p.shadowTintR, p.shadowTintG, p.shadowTintB)
                disposable.set("uHighlightTint", p.highlightTintR, p.highlightTintG, p.highlightTintB)
                disposable.set("uGrain", p.grain)
                disposable.set("uGrainSize", p.grainSize)
                disposable.set("uSoftness", p.softness)
                disposable.set("uFringe", p.fringe)
                disposable.set("uVignette", p.vignette)
                disposable.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Ccd -> {
                val p = spec.params
                out.bind()
                ccd.use()
                ccd.setMatrix("uUvTransform", identity)
                ccd.set("uSrcSize", w.toFloat(), h.toFloat())
                ccd.set("uScale", minOf(w, h) / 1200f)
                ccd.setUnsigned("uFrame", frame)
                ccd.set("uSaturation", p.saturation)
                ccd.set("uContrast", p.contrast)
                ccd.set("uKnee", p.highlightKnee)
                ccd.set("uFringe", p.fringe)
                ccd.set("uSharpen", p.sharpen)
                ccd.set("uNoise", p.noise)
                ccd.set("uTint", p.tintR, p.tintG, p.tintB)
                ccd.set("uVignette", p.vignette)
                ccd.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Film -> {
                val p = spec.params
                val g = renderGlow(a, w, h, threshold = 0.72f, radius = minOf(w, h) * 0.02f)
                out.bind()
                film.use()
                film.setMatrix("uUvTransform", identity)
                film.set("uSrcSize", w.toFloat(), h.toFloat())
                film.set("uScale", minOf(w, h) / 1600f)
                film.setUnsigned("uFrame", frame)
                film.set("uSaturation", p.saturation)
                film.set("uContrast", p.contrast)
                film.set("uFade", p.fade)
                film.set("uWarm", p.warmR, p.warmG, p.warmB)
                film.set("uGrain", p.grain)
                film.set("uGrainSize", p.grainSize)
                film.set("uHalation", p.halation)
                film.set("uLeak", p.lightLeak)
                film.set("uLeakSeed", spec.leakSeed)
                film.set("uVignette", p.vignette)
                film.set("uCornerSoftness", p.cornerSoftness)
                film.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                film.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.Polaroid -> {
                val p = spec.params
                val g = renderGlow(a, w, h, threshold = 0.6f, radius = minOf(w, h) * 0.03f)
                out.bind()
                polaroid.use()
                polaroid.setMatrix("uUvTransform", identity)
                polaroid.set("uSrcSize", w.toFloat(), h.toFloat())
                polaroid.set("uScale", minOf(w, h) / 1600f)
                polaroid.set("uSeed", spec.seed)
                polaroid.set("uSaturation", p.saturation)
                polaroid.set("uContrast", p.contrast)
                polaroid.set("uFade", p.fade)
                polaroid.set("uTint", p.tintR, p.tintG, p.tintB)
                polaroid.set("uSoftness", p.softness)
                polaroid.set("uBloom", p.bloom)
                polaroid.set("uChemistry", p.chemistry)
                polaroid.set("uVignette", p.vignette)
                polaroid.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                polaroid.setTexture("uGlow", 1, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
        }
    }

    private fun renderGlow(source: RenderTarget, w: Int, h: Int, threshold: Float, radius: Float): RenderTarget {
        val g = glowTarget.get((w / 4f).roundToInt(), (h / 4f).roundToInt())
        g.bind()
        glow.use()
        glow.setMatrix("uUvTransform", identity)
        glow.set("uSrcSize", w.toFloat(), h.toFloat())
        glow.set("uThreshold", threshold)
        glow.set("uRadius", radius)
        glow.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, source.texture)
        draw()
        return g
    }

    /**
     * Draws the processed frame onto the current surface ([target] == null) or into [target].
     *
     * @param outputToUpright maps output uv to upright uv; uv outside the frame comes out black.
     * @param peaking 0..1 strength of the focus-peaking highlight (preview only).
     */
    fun present(
        outputToUpright: Affine2,
        width: Int,
        height: Int,
        spec: LookSpec,
        osd: OsdLayers,
        osdMirror: Boolean,
        peaking: Float,
        target: RenderTarget? = null,
        fx: PresentFx = PresentFx(),
    ) {
        val out = result.peek() ?: return
        val clean = working.peek() ?: return
        GLES30.glBindVertexArray(vertexArray)
        if (target != null) {
            target.bind()
        } else {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, width, height)
        }
        present.use()
        present.setMatrix("uUvTransform", outputToUpright.toGlMatrix(matrix))
        present.set("uSrcSize", out.width.toFloat(), out.height.toFloat())
        present.set("uOverlayEnabled", if (osd.hasOverlay) 1f else 0f)
        present.set("uOverlayMirror", if (osdMirror) 1f else 0f)
        present.set("uVignette", spec.vignette)
        present.set("uScanlines", spec.scanlines)
        present.set("uPeaking", peaking)
        present.set("uPeakColor", 1f, 0.25f, 0.65f)
        present.set("uBlueScreen", fx.blueScreen)
        present.set("uFade", fx.fade)
        if (fx.fadeWhite) present.set("uFadeColor", 1f, 1f, 1f) else present.set("uFadeColor", 0f, 0f, 0f)
        present.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, out.texture)
        val filter = if (spec.nearest) GLES30.GL_NEAREST else GLES30.GL_LINEAR
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, filter)
        present.setTexture("uOverlay", 1, GLES30.GL_TEXTURE_2D, if (osd.hasOverlay) osd.overlayTexture else blankTexture)
        present.setTexture("uPeakSrc", 2, GLES30.GL_TEXTURE_2D, clean.texture)
        draw()
    }

    private fun draw() {
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun release() {
        listOf(
            input, vhsChroma, vhsTape, ccd, glow, film, polaroid, gameBoy, webcam, cctv, trail, super8, disposable, filmStock,
            miniDv, nightShot, crt, flipPhone, thermal, mavica, present,
        ).forEach { it.release() }
        (listOf(working, chroma, glowTarget, result) + trailTargets).forEach { it.release() }
        GLES30.glDeleteBuffers(1, intArrayOf(vertexBuffer), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vertexArray), 0)
        GLES30.glDeleteTextures(1, intArrayOf(blankTexture), 0)
    }

    private companion object {
        /** The longest trail NightShot's ghosting leaves: the trail effect's designed length. */
        const val TRAIL_AMOUNT = 0.82f

        /** How much night mode's trail keeps of the previous frame, at full ghost. */
        const val NIGHT_TRAIL = 1.4f

        fun CamcorderEffect.shaderIndex(): Float = when (this) {
            CamcorderEffect.NIGHT_VISION -> 1f
            CamcorderEffect.SEPIA -> 2f
            CamcorderEffect.MONO -> 3f
            else -> 0f
        }
    }
}
