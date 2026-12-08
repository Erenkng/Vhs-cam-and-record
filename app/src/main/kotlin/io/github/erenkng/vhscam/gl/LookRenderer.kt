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
 * - toy camera, tintype, heat camera, glitch, fisheye, prism, kaleidoscope, 3D, gel flash:
 *   single pass
 * - star filter: lights (quarter size) -> rays (half size), glow -> look pass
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
    private val toy = shaders.program("toy.frag")
    private val tintype = shaders.program("tintype.frag")
    private val heat = shaders.program("heat.frag")
    private val glitch = shaders.program("glitch.frag")
    private val fisheye = shaders.program("fisheye.frag")
    private val starPoints = shaders.program("star_points.frag")
    private val starRays = shaders.program("star_rays.frag")
    private val starburst = shaders.program("starburst.frag")
    private val prism = shaders.program("prism.frag")
    private val kaleidoscope = shaders.program("kaleidoscope.frag")
    private val anaglyph = shaders.program("anaglyph.frag")
    private val colorFlash = shaders.program("colorflash.frag")
    private val present = shaders.program("present.frag")

    private val working = TargetSlot()
    private val chroma = TargetSlot()
    private val glowTarget = TargetSlot()
    private val starTarget = TargetSlot()
    private val rayTarget = TargetSlot()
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
            is LookSpec.Toy -> {
                val p = spec.params
                out.bind()
                toy.use()
                toy.setMatrix("uUvTransform", identity)
                toy.set("uSrcSize", w.toFloat(), h.toFloat())
                toy.set("uScale", minOf(w, h) / 1600f)
                toy.setUnsigned("uFrame", frame)
                toy.set("uSeed", spec.seed)
                toy.set("uSaturation", p.saturation)
                toy.set("uContrast", p.contrast)
                toy.set("uShadowTint", p.shadowTint[0], p.shadowTint[1], p.shadowTint[2])
                toy.set("uHighlightTint", p.highlightTint[0], p.highlightTint[1], p.highlightTint[2])
                toy.set("uCross", p.cross)
                toy.set("uLeak", p.leak)
                toy.set("uVignette", p.vignette)
                toy.set("uSoftness", p.softness)
                toy.set("uBorder", p.border)
                toy.set("uGrain", p.grain)
                toy.set("uGrainSize", p.grainSize)
                toy.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Tintype -> {
                val p = spec.params
                out.bind()
                tintype.use()
                tintype.setMatrix("uUvTransform", identity)
                tintype.set("uSrcSize", w.toFloat(), h.toFloat())
                tintype.set("uScale", minOf(w, h) / 1600f)
                tintype.set("uSeed", spec.seed)
                tintype.set("uExposure", p.exposure)
                tintype.set("uContrast", p.contrast)
                tintype.set("uShadow", p.shadow[0], p.shadow[1], p.shadow[2])
                tintype.set("uMid", p.mid[0], p.mid[1], p.mid[2])
                tintype.set("uHighlight", p.highlight[0], p.highlight[1], p.highlight[2])
                tintype.set("uEdge", p.edge)
                tintype.set("uSwirl", p.swirl)
                tintype.set("uDust", p.dust)
                tintype.set("uTarnish", p.tarnish)
                tintype.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Heat -> {
                val p = spec.params
                out.bind()
                heat.use()
                heat.setMatrix("uUvTransform", identity)
                heat.set("uSrcSize", w.toFloat(), h.toFloat())
                heat.setUnsigned("uFrame", frame)
                for (i in 0 until HEAT_STOPS) {
                    heat.set("uPalette[$i]", p.palette[i * 3], p.palette[i * 3 + 1], p.palette[i * 3 + 2])
                }
                heat.set("uBodyHeat", p.bodyHeat)
                heat.set("uContrast", p.contrast)
                heat.set("uEdge", p.edges)
                heat.set("uNoise", p.noise)
                heat.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Glitch -> {
                val p = spec.params
                out.bind()
                glitch.use()
                glitch.setMatrix("uUvTransform", identity)
                glitch.set("uSrcSize", w.toFloat(), h.toFloat())
                glitch.set("uScale", minOf(w, h) / 720f)
                glitch.setUnsigned("uFrame", frame)
                glitch.set("uTime", time)
                glitch.set("uSplit", p.split)
                glitch.set("uTearing", p.tearing)
                glitch.set("uBlocks", p.blocks)
                glitch.set("uCrush", p.crush)
                glitch.set("uRate", p.rate)
                glitch.set("uNoise", p.noise)
                glitch.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Fisheye -> {
                val p = spec.params
                out.bind()
                fisheye.use()
                fisheye.setMatrix("uUvTransform", identity)
                fisheye.set("uSrcSize", w.toFloat(), h.toFloat())
                fisheye.set("uCircle", if (p.circle) 1f else 0f)
                fisheye.set("uBulge", p.bulge)
                fisheye.set("uFringe", p.fringe)
                fisheye.set("uSoftness", p.softness)
                fisheye.set("uVignette", p.vignette)
                fisheye.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Starburst -> {
                val p = spec.params
                val points = starTarget.get((w / 4f).roundToInt(), (h / 4f).roundToInt())
                points.bind()
                starPoints.use()
                starPoints.setMatrix("uUvTransform", identity)
                starPoints.set("uSrcSize", w.toFloat(), h.toFloat())
                starPoints.set("uThreshold", p.threshold)
                starPoints.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()

                val rays = rayTarget.get((w / 2f).roundToInt(), (h / 2f).roundToInt())
                rays.bind()
                starRays.use()
                starRays.setMatrix("uUvTransform", identity)
                starRays.set("uSrcSize", w.toFloat(), h.toFloat())
                starRays.setUnsigned("uFrame", frame)
                starRays.set("uLines", p.points / 2f)
                starRays.set("uLength", p.length)
                starRays.set("uAngle", p.angle)
                starRays.set("uRainbow", p.rainbow)
                starRays.setTexture("uPoints", 0, GLES30.GL_TEXTURE_2D, points.texture)
                draw()

                val g = renderGlow(a, w, h, threshold = (1f + p.threshold) / 2f, radius = minOf(w, h) * 0.025f)
                out.bind()
                starburst.use()
                starburst.setMatrix("uUvTransform", identity)
                starburst.set("uStrength", p.strength)
                starburst.set("uGlowAmount", p.glow)
                starburst.set("uDiffusion", p.diffusion)
                starburst.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                starburst.setTexture("uRays", 1, GLES30.GL_TEXTURE_2D, rays.texture)
                starburst.setTexture("uGlow", 2, GLES30.GL_TEXTURE_2D, g.texture)
                draw()
            }
            is LookSpec.Prism -> {
                val p = spec.params
                out.bind()
                prism.use()
                prism.setMatrix("uUvTransform", identity)
                prism.set("uSrcSize", w.toFloat(), h.toFloat())
                prism.set("uShape", p.shape.toFloat())
                prism.set("uSpread", p.spread)
                prism.set("uCopies", p.copies)
                prism.set("uDispersion", p.dispersion)
                prism.set("uAngle", p.angle)
                prism.set("uContrast", p.contrast)
                prism.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Kaleidoscope -> {
                val p = spec.params
                out.bind()
                kaleidoscope.use()
                kaleidoscope.setMatrix("uUvTransform", identity)
                kaleidoscope.set("uSrcSize", w.toFloat(), h.toFloat())
                kaleidoscope.set("uTime", time)
                kaleidoscope.set("uSegments", p.segments.toFloat())
                kaleidoscope.set("uZoom", p.zoom)
                kaleidoscope.set("uAngle", p.angle)
                kaleidoscope.set("uSpin", p.spin)
                kaleidoscope.set("uTube", if (p.tube) 1f else 0f)
                kaleidoscope.set("uSaturation", p.saturation)
                kaleidoscope.set("uSeams", p.seams)
                kaleidoscope.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.Anaglyph -> {
                val p = spec.params
                out.bind()
                anaglyph.use()
                anaglyph.setMatrix("uUvTransform", identity)
                anaglyph.set("uSrcSize", w.toFloat(), h.toFloat())
                anaglyph.set("uScale", minOf(w, h) / 1200f)
                anaglyph.set("uGlasses", p.glasses.toFloat())
                anaglyph.set("uDepth", p.depth)
                anaglyph.set("uPop", p.pop)
                anaglyph.set("uSaturation", p.saturation)
                anaglyph.set("uHalftone", p.halftone)
                anaglyph.set("uContrast", p.contrast)
                anaglyph.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
                draw()
            }
            is LookSpec.ColorFlash -> {
                val p = spec.params
                out.bind()
                colorFlash.use()
                colorFlash.setMatrix("uUvTransform", identity)
                colorFlash.set("uSrcSize", w.toFloat(), h.toFloat())
                colorFlash.set("uScale", minOf(w, h) / 1200f)
                colorFlash.setUnsigned("uFrame", frame)
                colorFlash.set("uGel", p.gel[0], p.gel[1], p.gel[2])
                colorFlash.set("uFlash", p.flash)
                colorFlash.set("uReach", p.reach)
                colorFlash.set("uAmbient", p.ambient)
                colorFlash.set("uContrast", p.contrast)
                colorFlash.set("uGrain", p.grain)
                colorFlash.set("uGrainSize", p.grainSize)
                colorFlash.set("uVignette", p.vignette)
                colorFlash.setTexture("uSrc", 0, GLES30.GL_TEXTURE_2D, a.texture)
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
            miniDv, nightShot, crt, flipPhone, thermal, mavica, toy, tintype, heat, glitch, fisheye, starPoints, starRays,
            starburst, prism, kaleidoscope, anaglyph, colorFlash, present,
        ).forEach { it.release() }
        (listOf(working, chroma, glowTarget, starTarget, rayTarget, result) + trailTargets).forEach { it.release() }
        GLES30.glDeleteBuffers(1, intArrayOf(vertexBuffer), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vertexArray), 0)
        GLES30.glDeleteTextures(1, intArrayOf(blankTexture), 0)
    }

    private companion object {
        /** The longest trail NightShot's ghosting leaves: the trail effect's designed length. */
        const val TRAIL_AMOUNT = 0.82f

        /** How much night mode's trail keeps of the previous frame, at full ghost. */
        const val NIGHT_TRAIL = 1.4f

        /** Colour stops of a heat camera's palette (heat.frag's uPalette). */
        const val HEAT_STOPS = 5

        fun CamcorderEffect.shaderIndex(): Float = when (this) {
            CamcorderEffect.NIGHT_VISION -> 1f
            CamcorderEffect.SEPIA -> 2f
            CamcorderEffect.MONO -> 3f
            else -> 0f
        }
    }
}
