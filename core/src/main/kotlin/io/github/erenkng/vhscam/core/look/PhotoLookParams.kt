package io.github.erenkng.vhscam.core.look

/** Early-2000s CCD point-and-shoot. Distances are in pixels of a 1600 px wide frame. */
data class CcdParams(
    val saturation: Float = 1.22f,
    val contrast: Float = 1.1f,
    /** Where highlights start to clip hard. */
    val highlightKnee: Float = 0.82f,
    /** Purple fringing / lateral chromatic aberration near high-contrast edges. */
    val fringe: Float = 1.6f,
    val sharpen: Float = 0.7f,
    /** Colour noise that lives mostly in the shadows. */
    val noise: Float = 0.05f,
    val tintR: Float = 0.97f,
    val tintG: Float = 1.0f,
    val tintB: Float = 1.06f,
    val vignette: Float = 0.12f,
    /** JPEG quality used to bake in block artefacts when saving. */
    val jpegQuality: Int = 42,
)

/** Disposable 35 mm film camera. Distances are in pixels of a 2400 px wide frame. */
data class FilmParams(
    val saturation: Float = 0.92f,
    val contrast: Float = 0.96f,
    /** Faded blacks. */
    val fade: Float = 0.07f,
    val warmR: Float = 1.06f,
    val warmG: Float = 1.0f,
    val warmB: Float = 0.88f,
    val grain: Float = 0.085f,
    val grainSize: Float = 1.6f,
    /** Red glow that bleeds out of highlights. */
    val halation: Float = 0.38f,
    /** Light leak strength; the leak itself is randomised per shot. */
    val lightLeak: Float = 0.55f,
    val vignette: Float = 0.38f,
    /** Lens softness towards the corners. */
    val cornerSoftness: Float = 0.5f,
)

/** Instant film. Distances are in pixels of a 1600 px wide frame. */
data class PolaroidParams(
    val saturation: Float = 0.74f,
    val contrast: Float = 0.84f,
    val fade: Float = 0.12f,
    val tintR: Float = 1.02f,
    val tintG: Float = 1.03f,
    val tintB: Float = 0.94f,
    val softness: Float = 1.4f,
    val bloom: Float = 0.25f,
    /** Uneven chemistry near the borders. */
    val chemistry: Float = 0.4f,
    val vignette: Float = 0.32f,
)

/** 8-bit handheld camera. Shades are RGB, darkest first (Game Boy LCD greens). */
data class GameBoyParams(
    val contrast: Float = 1.35f,
    val brightness: Float = 0.02f,
    /** The camera's built-in edge enhancement. */
    val edge: Float = 0.55f,
    /** Ordered dithering between the four shades. */
    val dither: Float = 1f,
    val shades: List<Float> = PALETTES[0],
) {
    companion object {
        /** The screens the camera's pictures were seen on, darkest shade first. */
        val PALETTES: List<List<Float>> = listOf(
            // The original's green LCD.
            listOf(
                0.059f, 0.220f, 0.059f,
                0.188f, 0.384f, 0.188f,
                0.545f, 0.675f, 0.059f,
                0.608f, 0.737f, 0.059f,
            ),
            // The pocket model's grey screen.
            listOf(
                0.110f, 0.110f, 0.098f,
                0.333f, 0.337f, 0.310f,
                0.620f, 0.624f, 0.584f,
                0.847f, 0.851f, 0.800f,
            ),
            // The backlit model's blue-green glow.
            listOf(
                0.000f, 0.180f, 0.200f,
                0.000f, 0.420f, 0.400f,
                0.270f, 0.700f, 0.640f,
                0.560f, 0.930f, 0.850f,
            ),
            // The pocket printer's thermal paper.
            listOf(
                0.130f, 0.110f, 0.100f,
                0.420f, 0.380f, 0.340f,
                0.720f, 0.680f, 0.620f,
                0.960f, 0.940f, 0.890f,
            ),
        )
    }
}

/** Mid-2000s USB webcam. */
data class WebcamParams(
    /** Gain of an auto-exposure that never quite copes. */
    val exposure: Float = 1.3f,
    val contrast: Float = 1.2f,
    val saturation: Float = 0.6f,
    val tintR: Float = 0.88f,
    val tintG: Float = 1.02f,
    val tintB: Float = 1.16f,
    val noise: Float = 0.11f,
    /** Motion-JPEG blocks in flat areas. */
    val blockiness: Float = 0.95f,
    val vignette: Float = 0.4f,
    /** Camera frames each picture is held for: 2 is 15 pictures a second. */
    val holdFrames: Int = 2,
)

/** Security camera. */
data class CctvParams(
    val contrast: Float = 1.45f,
    val noise: Float = 0.1f,
    /** Wide-angle barrel distortion. */
    val barrel: Float = 0.22f,
    /** Mains hum bar rolling through the picture. */
    val hum: Float = 0.12f,
    val tintR: Float = 0.92f,
    val tintG: Float = 1.0f,
    val tintB: Float = 0.94f,
    val vignette: Float = 0.5f,
    val scanlines: Float = 0.18f,
    /** Camera frames each picture is held for: 6 is a recorder's 5 pictures a second. */
    val holdFrames: Int = 6,
)

/** Super 8 home movie. Distances are in pixels of a 540 line frame. */
data class Super8Params(
    val saturation: Float = 1.18f,
    val contrast: Float = 1.14f,
    /** Warm reversal film: reds and yellows glow, blues stay deep. */
    val tintR: Float = 1.07f,
    val tintG: Float = 0.99f,
    val tintB: Float = 0.86f,
    /** Brownish blacks of an old projection print. */
    val fade: Float = 0.35f,
    val grain: Float = 0.11f,
    val grainSize: Float = 1.7f,
    /** Exposure changing from frame to frame. */
    val flicker: Float = 0.6f,
    /** The picture drifting and jumping in the gate. */
    val weave: Float = 0.6f,
    val dust: Float = 0.6f,
    val scratches: Float = 0.5f,
    val softness: Float = 0.8f,
    val vignette: Float = 0.5f,
    /** How much of the projector gate's dark rounded edge shows, 0..1. */
    val gate: Float = 1f,
    /** Pictures a second: 18 for home movies, 24 for sound film. */
    val fps: Int = 18,
)

/** Single-use camera with a flash. Distances are in pixels of a 1200 px high frame. */
data class DisposableParams(
    /** Flash fall-off: a bright middle and darker surroundings. */
    val flash: Float = 0.6f,
    val saturation: Float = 1.3f,
    val contrast: Float = 1.1f,
    val shadowTintR: Float = 0.9f,
    val shadowTintG: Float = 1.03f,
    val shadowTintB: Float = 1.0f,
    val highlightTintR: Float = 1.06f,
    val highlightTintG: Float = 1.0f,
    val highlightTintB: Float = 0.9f,
    val grain: Float = 0.1f,
    val grainSize: Float = 1.8f,
    /** Plastic lens softness towards the corners. */
    val softness: Float = 0.7f,
    /** Colour fringes towards the corners. */
    val fringe: Float = 1.2f,
    val vignette: Float = 0.5f,
)

/** Late-90s MiniDV camcorder with a fisheye. Distances are in pixels of a 480 line frame. */
data class MiniDvParams(
    /** How much the fisheye bulges the picture. */
    val fisheye: Float = 0.6f,
    /** The lens hood rounding off the corners. */
    val hood: Float = 0.6f,
    /** How far interlaced fields are out where they comb. */
    val comb: Float = 1.2f,
    val sharpen: Float = 0.6f,
    val saturation: Float = 1.15f,
    val contrast: Float = 1.1f,
    val noise: Float = 0.03f,
    val vignette: Float = 0.25f,
)

/** A camcorder's infrared night mode. Distances are in pixels of a 480 line frame. */
data class NightShotParams(
    val gain: Float = 1.5f,
    /** Bloom around lights. */
    val glow: Float = 0.6f,
    /** The picture's faint echo beside it, and trails in video. */
    val ghost: Float = 0.35f,
    val noise: Float = 0.14f,
    /** How much the infrared lamp lights the middle more than the edges. */
    val spot: Float = 0.5f,
    val scanlines: Float = 0.15f,
)

/** A picture on a curved CRT television. */
data class CrtParams(
    val curvature: Float = 0.6f,
    /** The red, green and blue phosphor stripes. */
    val mask: Float = 0.6f,
    val scanlines: Float = 0.5f,
    val flicker: Float = 0.4f,
    val glow: Float = 0.5f,
    val saturation: Float = 1.1f,
    /** Light from the room on the glass. */
    val glare: Float = 0.35f,
    val vignette: Float = 0.35f,
)

/** 2004 camera phone filming 3GP. */
data class FlipPhoneParams(
    /** 16 x 16 macroblocks of a codec working hard. */
    val blockiness: Float = 0.7f,
    /** Purple and green sensor noise. */
    val noise: Float = 0.14f,
    val saturation: Float = 0.85f,
    val contrast: Float = 1.25f,
    val tintR: Float = 1.04f,
    val tintG: Float = 1.02f,
    val tintB: Float = 0.86f,
    val sharpen: Float = 0.5f,
)

/** Camera that prints on till roll. */
data class ThermalParams(
    val contrast: Float = 1.35f,
    val brightness: Float = 0.06f,
    /** 0 a hard threshold .. 1 a full ordered dither. */
    val dither: Float = 1f,
    /** Paper fibres and streaks from the print head. */
    val paper: Float = 0.6f,
    /** Grey rather than black print. */
    val fade: Float = 0.12f,
)

/** Late-90s floppy-disk camera with a 640 x 480 CCD. */
data class MavicaParams(
    val saturation: Float = 0.95f,
    val contrast: Float = 1.2f,
    /** Where highlights start shooting up to white: a narrow dynamic range. */
    val highlightKnee: Float = 0.74f,
    /** Vertical smear and bloom from bright lights on the CCD. */
    val smear: Float = 0.6f,
    val sharpen: Float = 0.5f,
    val noise: Float = 0.035f,
    val tintR: Float = 0.96f,
    val tintG: Float = 1.0f,
    val tintB: Float = 1.06f,
    /** JPEG quality used to bake in block artefacts when saving. */
    val jpegQuality: Int = 55,
)

/**
 * Scales a look between a gentle (0) and a heavy (1) version; 0.5 is the default design. On top
 * of that, the look's own settings ([LookTunings.settings]) change what gives it its character.
 */
object PhotoLookPresets {

    /** A tint moved towards (factor < 1) or away from (factor > 1) neutral. */
    private fun tint(value: Float, factor: Float) = 1f + (value - 1f) * factor

    /** JPEG quality: 90 is clean, lower is blockier; [factor] scales how far below 90 it goes. */
    private fun jpeg(quality: Int, factor: Float) = (90 - (90 - quality) * factor).toInt().coerceIn(20, 95)

    fun ccd(intensity: Float = 0.5f, tuning: Tuning = Tuning()): CcdParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = CcdParams()
        val p = d.copy(
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            fringe = d.fringe * k,
            sharpen = d.sharpen * k,
            noise = d.noise * k,
            vignette = d.vignette * k,
            jpegQuality = jpeg(d.jpegQuality, k),
        )
        return p.copy(
            fringe = p.fringe * tuning.factor(LookSetting.FRINGING),
            highlightKnee = 1f - (1f - p.highlightKnee) * tuning.factor(LookSetting.HIGHLIGHT_CLIP),
            sharpen = p.sharpen * tuning.factor(LookSetting.SHARPEN),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
            jpegQuality = jpeg(p.jpegQuality, tuning.factor(LookSetting.JPEG)),
        )
    }

    fun film(intensity: Float = 0.5f, tuning: Tuning = Tuning()): FilmParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = FilmParams()
        val p = d.copy(
            fade = d.fade * k,
            grain = d.grain * k,
            halation = d.halation * k,
            lightLeak = d.lightLeak * k,
            vignette = d.vignette * k,
            cornerSoftness = d.cornerSoftness * k,
        )
        val warmth = tuning.factor(LookSetting.WARMTH)
        return p.copy(
            lightLeak = p.lightLeak * tuning.factor(LookSetting.LIGHT_LEAK),
            warmR = tint(p.warmR, warmth),
            warmG = tint(p.warmG, warmth),
            warmB = tint(p.warmB, warmth),
            halation = p.halation * tuning.factor(LookSetting.HALATION),
            grain = p.grain * tuning.factor(LookSetting.GRAIN),
            fade = p.fade * tuning.factor(LookSetting.FADE),
            vignette = p.vignette * tuning.factor(LookSetting.VIGNETTE),
        )
    }

    fun super8(intensity: Float = 0.5f, tuning: Tuning = Tuning()): Super8Params {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = Super8Params()
        val p = d.copy(
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            tintR = 1f + (d.tintR - 1f) * k,
            tintG = 1f + (d.tintG - 1f) * k,
            tintB = 1f + (d.tintB - 1f) * k,
            fade = d.fade * k,
            grain = d.grain * k,
            flicker = d.flicker * k,
            weave = d.weave * k,
            dust = (d.dust * k).coerceAtMost(1f),
            scratches = (d.scratches * k).coerceAtMost(1f),
            softness = d.softness * k,
            vignette = d.vignette * k,
            gate = (d.gate * k).coerceAtMost(1f),
        )
        val dust = tuning.factor(LookSetting.DUST)
        return p.copy(
            fps = LookTunings.SUPER8_RATES[tuning.choice(LookSetting.SUPER8_SPEED)],
            flicker = p.flicker * tuning.factor(LookSetting.FLICKER),
            weave = p.weave * tuning.factor(LookSetting.GATE_WEAVE),
            dust = (p.dust * dust).coerceAtMost(1f),
            scratches = (p.scratches * dust).coerceAtMost(1f),
            grain = p.grain * tuning.factor(LookSetting.GRAIN),
            gate = if (tuning.on(LookSetting.GATE_EDGE)) p.gate else 0f,
        )
    }

    fun disposable(intensity: Float = 0.5f, tuning: Tuning = Tuning()): DisposableParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = DisposableParams()
        val p = d.copy(
            flash = d.flash * k,
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            shadowTintR = 1f + (d.shadowTintR - 1f) * k,
            shadowTintG = 1f + (d.shadowTintG - 1f) * k,
            shadowTintB = 1f + (d.shadowTintB - 1f) * k,
            highlightTintR = 1f + (d.highlightTintR - 1f) * k,
            highlightTintG = 1f + (d.highlightTintG - 1f) * k,
            highlightTintB = 1f + (d.highlightTintB - 1f) * k,
            grain = d.grain * k,
            softness = d.softness * k,
            fringe = d.fringe * k,
            vignette = d.vignette * k,
        )
        val lens = tuning.factor(LookSetting.PLASTIC_LENS)
        val shift = tuning.factor(LookSetting.COLOR_SHIFT)
        return p.copy(
            flash = p.flash * tuning.factor(LookSetting.FLASH),
            softness = p.softness * lens,
            fringe = p.fringe * lens,
            shadowTintR = tint(p.shadowTintR, shift),
            shadowTintG = tint(p.shadowTintG, shift),
            shadowTintB = tint(p.shadowTintB, shift),
            highlightTintR = tint(p.highlightTintR, shift),
            highlightTintG = tint(p.highlightTintG, shift),
            highlightTintB = tint(p.highlightTintB, shift),
            grain = p.grain * tuning.factor(LookSetting.GRAIN),
        )
    }

    fun polaroid(intensity: Float = 0.5f, tuning: Tuning = Tuning()): PolaroidParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = PolaroidParams()
        val p = d.copy(
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            fade = d.fade * k,
            softness = d.softness * k,
            bloom = d.bloom * k,
            chemistry = d.chemistry * k,
            vignette = d.vignette * k,
        )
        val tuned = p.copy(
            chemistry = p.chemistry * tuning.factor(LookSetting.CHEMISTRY),
            fade = p.fade * tuning.factor(LookSetting.FADE),
            softness = p.softness * tuning.factor(LookSetting.SOFTNESS),
            bloom = p.bloom * tuning.factor(LookSetting.GLOW),
        )
        // Black and white instant film: no colour at all, and a cool, neutral tone.
        return if (tuning.choice(LookSetting.INSTANT_FILM) == INSTANT_MONO) {
            tuned.copy(saturation = 0f, tintR = 0.98f, tintG = 1f, tintB = 1.03f)
        } else {
            tuned
        }
    }

    const val INSTANT_MONO = 1

    fun gameBoy(intensity: Float = 0.5f, tuning: Tuning = Tuning()): GameBoyParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = GameBoyParams()
        val p = d.copy(
            contrast = 1f + (d.contrast - 1f) * k,
            edge = d.edge * k,
            dither = (0.5f + 0.5f * k).coerceAtMost(1f),
        )
        return p.copy(
            shades = GameBoyParams.PALETTES[tuning.choice(LookSetting.PALETTE)],
            brightness = p.brightness + 0.25f * tuning.offset(LookSetting.BRIGHTNESS),
            contrast = p.contrast * (1f + 0.3f * tuning.offset(LookSetting.CONTRAST)),
            edge = p.edge * tuning.factor(LookSetting.EDGE),
            dither = if (tuning.on(LookSetting.DITHER)) p.dither else 0f,
        )
    }

    fun webcam(intensity: Float = 0.5f, tuning: Tuning = Tuning()): WebcamParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = WebcamParams()
        val p = d.copy(
            exposure = 1f + (d.exposure - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            saturation = 1f + (d.saturation - 1f) * k,
            tintR = 1f + (d.tintR - 1f) * k,
            tintG = 1f + (d.tintG - 1f) * k,
            tintB = 1f + (d.tintB - 1f) * k,
            noise = d.noise * k,
            blockiness = (d.blockiness * k).coerceAtMost(1f),
            vignette = d.vignette * k,
        )
        val cast = tuning.factor(LookSetting.COLOR_CAST)
        return p.copy(
            holdFrames = LookTunings.holdFrames(LookTunings.WEBCAM_RATES[tuning.choice(LookSetting.WEBCAM_RATE)]),
            exposure = tint(p.exposure, tuning.factor(LookSetting.AUTO_EXPOSURE)),
            tintR = tint(p.tintR, cast),
            tintG = tint(p.tintG, cast),
            tintB = tint(p.tintB, cast),
            blockiness = (p.blockiness * tuning.factor(LookSetting.COMPRESSION)).coerceAtMost(1f),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
        )
    }

    fun miniDv(intensity: Float = 0.5f, tuning: Tuning = Tuning()): MiniDvParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = MiniDvParams()
        val p = d.copy(
            fisheye = d.fisheye * k,
            hood = (d.hood * k).coerceAtMost(1f),
            comb = d.comb * k,
            sharpen = d.sharpen * k,
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            noise = d.noise * k,
            vignette = d.vignette * k,
        )
        return p.copy(
            fisheye = p.fisheye * tuning.factor(LookSetting.FISHEYE),
            hood = (p.hood * tuning.factor(LookSetting.LENS_HOOD)).coerceAtMost(1f),
            comb = p.comb * tuning.factor(LookSetting.INTERLACE),
            sharpen = p.sharpen * tuning.factor(LookSetting.SHARPEN),
        )
    }

    /** Night mode stays green at any strength; the strength is how much the camera struggles. */
    fun nightShot(intensity: Float = 0.5f, tuning: Tuning = Tuning()): NightShotParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = NightShotParams()
        val p = d.copy(
            glow = d.glow * k,
            ghost = d.ghost * k,
            noise = d.noise * k,
            spot = (d.spot * k).coerceAtMost(1f),
            scanlines = d.scanlines * k,
        )
        return p.copy(
            // Half to one and a half times the designed gain.
            gain = p.gain * (1f + 0.5f * tuning.offset(LookSetting.GAIN)),
            spot = (p.spot * tuning.factor(LookSetting.IR_LAMP)).coerceAtMost(1f),
            glow = p.glow * tuning.factor(LookSetting.GLOW),
            ghost = p.ghost * tuning.factor(LookSetting.GHOSTING),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
        )
    }

    fun crt(intensity: Float = 0.5f, tuning: Tuning = Tuning()): CrtParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = CrtParams()
        val p = d.copy(
            curvature = d.curvature * k,
            mask = (d.mask * k).coerceAtMost(1f),
            scanlines = (d.scanlines * k).coerceAtMost(1f),
            flicker = d.flicker * k,
            glow = d.glow * k,
            saturation = 1f + (d.saturation - 1f) * k,
            glare = d.glare * k,
            vignette = d.vignette * k,
        )
        return p.copy(
            curvature = p.curvature * tuning.factor(LookSetting.CURVATURE),
            mask = (p.mask * tuning.factor(LookSetting.PHOSPHOR_MASK)).coerceAtMost(1f),
            scanlines = (p.scanlines * tuning.factor(LookSetting.SCANLINES)).coerceAtMost(1f),
            glow = p.glow * tuning.factor(LookSetting.GLOW),
            flicker = p.flicker * tuning.factor(LookSetting.FLICKER),
            glare = p.glare * tuning.factor(LookSetting.GLARE),
        )
    }

    fun flipPhone(intensity: Float = 0.5f, tuning: Tuning = Tuning()): FlipPhoneParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = FlipPhoneParams()
        val p = d.copy(
            blockiness = (d.blockiness * k).coerceAtMost(1f),
            noise = d.noise * k,
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            tintR = 1f + (d.tintR - 1f) * k,
            tintG = 1f + (d.tintG - 1f) * k,
            tintB = 1f + (d.tintB - 1f) * k,
            sharpen = d.sharpen * k,
        )
        val cast = tuning.factor(LookSetting.COLOR_CAST)
        return p.copy(
            blockiness = (p.blockiness * tuning.factor(LookSetting.COMPRESSION)).coerceAtMost(1f),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
            sharpen = p.sharpen * tuning.factor(LookSetting.SHARPEN),
            tintR = tint(p.tintR, cast),
            tintG = tint(p.tintG, cast),
            tintB = tint(p.tintB, cast),
        )
    }

    /** Always printed in dots; the strength is contrast, paper and how faded the print is. */
    fun thermal(intensity: Float = 0.5f, tuning: Tuning = Tuning()): ThermalParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = ThermalParams()
        val p = d.copy(
            contrast = 1f + (d.contrast - 1f) * k,
            brightness = d.brightness * k,
            paper = d.paper * k,
            fade = d.fade * k,
        )
        return p.copy(
            // A hotter print head prints more dots: the picture comes out darker.
            brightness = p.brightness - 0.3f * tuning.offset(LookSetting.PRINT_DARKNESS),
            contrast = p.contrast * (1f + 0.3f * tuning.offset(LookSetting.CONTRAST)),
            dither = if (tuning.on(LookSetting.DITHER)) p.dither else 0f,
            paper = p.paper * tuning.factor(LookSetting.PAPER),
            fade = p.fade * tuning.factor(LookSetting.FADE),
        )
    }

    fun mavica(intensity: Float = 0.5f, tuning: Tuning = Tuning()): MavicaParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = MavicaParams()
        val p = d.copy(
            saturation = 1f + (d.saturation - 1f) * k,
            contrast = 1f + (d.contrast - 1f) * k,
            highlightKnee = 1f - (1f - d.highlightKnee) * k,
            smear = d.smear * k,
            sharpen = d.sharpen * k,
            noise = d.noise * k,
            tintR = 1f + (d.tintR - 1f) * k,
            tintG = 1f + (d.tintG - 1f) * k,
            tintB = 1f + (d.tintB - 1f) * k,
            jpegQuality = jpeg(d.jpegQuality, k),
        )
        return p.copy(
            smear = p.smear * tuning.factor(LookSetting.SMEAR),
            highlightKnee = 1f - (1f - p.highlightKnee) * tuning.factor(LookSetting.HIGHLIGHT_CLIP),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
            jpegQuality = jpeg(p.jpegQuality, tuning.factor(LookSetting.JPEG)),
        )
    }

    fun cctv(intensity: Float = 0.5f, tuning: Tuning = Tuning()): CctvParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = CctvParams()
        val p = d.copy(
            contrast = 1f + (d.contrast - 1f) * k,
            noise = d.noise * k,
            barrel = d.barrel * k,
            hum = d.hum * k,
            vignette = d.vignette * k,
            scanlines = d.scanlines * k,
        )
        return p.copy(
            holdFrames = LookTunings.holdFrames(LookTunings.CCTV_RATES[tuning.choice(LookSetting.CCTV_RATE)]),
            barrel = p.barrel * tuning.factor(LookSetting.WIDE_ANGLE),
            hum = p.hum * tuning.factor(LookSetting.HUM),
            noise = p.noise * tuning.factor(LookSetting.NOISE),
            scanlines = p.scanlines * tuning.factor(LookSetting.SCANLINES),
        )
    }
}
