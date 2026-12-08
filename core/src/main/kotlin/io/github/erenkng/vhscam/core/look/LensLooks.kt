package io.github.erenkng.vhscam.core.look

import kotlin.math.PI
import kotlin.math.pow

/** Circular fisheye. */
data class FisheyeParams(
    /** A round picture on black; false bends the scene into the whole frame instead. */
    val circle: Boolean = true,
    /** How much the middle bulges: 0 is flat, and it grows ever slower past 1. */
    val bulge: Float = 1f,
    /** Colour fringes towards the edge of the picture. */
    val fringe: Float = 1f,
    /** The lens's softness towards its edge. */
    val softness: Float = 0.4f,
    /** Light falling off towards the edge. */
    val vignette: Float = 0.45f,
)

/** Star filter. Lengths are in frame heights, angles in radians. */
data class StarburstParams(
    val points: Int = 6,
    val length: Float = 0.2f,
    /** How bright a light has to be to make a star, 0..1. */
    val threshold: Float = 0.82f,
    val angle: Float = 0.26f,
    /** Rays in rainbow colours, 0..1. */
    val rainbow: Float = 0f,
    /** How bright the rays are. */
    val strength: Float = 1f,
    /** A soft halo round each light. */
    val glow: Float = 0.45f,
    /** The filter's etched glass lifting the shadows a little. */
    val diffusion: Float = 0.3f,
)

/** Multi-image prism filter. Distances are in frame heights, angles in radians. */
data class PrismParams(
    /** Three in a row, a ring of five, or the other half mirrored. */
    val shape: Int = 0,
    val spread: Float = 0.22f,
    /** How bright the copies are next to the picture itself. */
    val copies: Float = 0.5f,
    /** Rainbow edges of the copies. */
    val dispersion: Float = 0.5f,
    val angle: Float = 0f,
    val contrast: Float = 1.08f,
)

/** Kaleidoscope. Angles are in radians. */
data class KaleidoscopeParams(
    /** Mirrored slices around the middle. */
    val segments: Int = 6,
    /** How much each slice magnifies the picture. */
    val zoom: Float = 1f,
    /** Which way the slice looks into the picture. */
    val angle: Float = 0f,
    /** The round end of the tube around the picture. */
    val tube: Boolean = true,
    /** Turns a second, while filming. */
    val spin: Float = 0f,
    val saturation: Float = 1.15f,
    /** The mirrors' joins, and the light each reflection loses. */
    val seams: Float = 0.5f,
)

/** Red and cyan 3D. Distances are in frame heights. */
data class AnaglyphParams(
    /** Red and cyan, red and blue, or green and magenta glasses. */
    val glasses: Int = 0,
    /** How far apart the two eyes' pictures are. */
    val depth: Float = 0.026f,
    /** How much nearer things come out of the picture than far ones, 0..1. */
    val pop: Float = 0.5f,
    /** Colour kept in each eye's picture: 0 is grey 3D, 1 full colour. */
    val saturation: Float = 0.5f,
    /** Printed in halftone dots, like a 1950s 3D comic, 0..1. */
    val halftone: Float = 0f,
    val contrast: Float = 1.06f,
)

/** A flash with a coloured gel. Colours are r, g, b; distances are in frame heights. */
data class ColorFlashParams(
    val gel: List<Float> = GELS[0],
    /** How strongly the flash lights what is in front of it. */
    val flash: Float = 0.75f,
    /** How wide the flash's light reaches. */
    val reach: Float = 0.42f,
    /** What the rest of the scene keeps of its own light. */
    val ambient: Float = 0.42f,
    val contrast: Float = 1.12f,
    val grain: Float = 0.07f,
    val grainSize: Float = 1.6f,
    val vignette: Float = 0.35f,
) {
    companion object {
        /** Red, pink, blue, green and yellow gels. */
        val GELS: List<List<Float>> = listOf(
            listOf(1f, 0.18f, 0.22f),
            listOf(1f, 0.3f, 0.78f),
            listOf(0.28f, 0.5f, 1f),
            listOf(0.35f, 1f, 0.45f),
            listOf(1f, 0.85f, 0.25f),
        )
    }
}

/**
 * Lens filters and effects, scaled between a gentle (0) and a heavy (1) version like the
 * other looks (see PhotoLookPresets); their own settings ([LookTunings.settings]) on top.
 */
object LensPresets {

    fun fisheye(intensity: Float = 0.5f, tuning: Tuning = Tuning()): FisheyeParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = FisheyeParams()
        val p = d.copy(
            bulge = d.bulge * k,
            fringe = d.fringe * k,
            softness = d.softness * k,
            vignette = d.vignette * k,
        )
        return p.copy(
            circle = tuning.choice(LookSetting.FISHEYE_FRAME) == FISHEYE_CIRCLE,
            bulge = p.bulge * tuning.factor(LookSetting.FISHEYE),
            fringe = p.fringe * tuning.factor(LookSetting.FRINGING),
            vignette = p.vignette * tuning.factor(LookSetting.VIGNETTE),
        )
    }

    const val FISHEYE_CIRCLE = 0

    fun starburst(intensity: Float = 0.5f, tuning: Tuning = Tuning()): StarburstParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = StarburstParams()
        val p = d.copy(
            strength = d.strength * k,
            glow = d.glow * k,
            diffusion = d.diffusion * k,
        )
        val points = LookTunings.STAR_POINTS[tuning.choice(LookSetting.STAR_POINTS)]
        return p.copy(
            points = points,
            length = p.length * tuning.factor(LookSetting.RAY_LENGTH),
            threshold = 1f - (1f - p.threshold) * tuning.factor(LookSetting.SPARKLE),
            // The rays repeat every 2 pi / points: half of that either way reaches every angle.
            angle = p.angle + tuning.offset(LookSetting.ANGLE) * PI.toFloat() / points,
            rainbow = if (tuning.on(LookSetting.RAINBOW)) 1f else 0f,
            glow = p.glow * tuning.factor(LookSetting.GLOW),
        )
    }

    fun prism(intensity: Float = 0.5f, tuning: Tuning = Tuning()): PrismParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = PrismParams()
        val p = d.copy(
            copies = d.copies * k,
            dispersion = d.dispersion * k,
            contrast = 1f + (d.contrast - 1f) * k,
        )
        return p.copy(
            shape = tuning.choice(LookSetting.PRISM_SHAPE),
            spread = p.spread * tuning.factor(LookSetting.SPREAD),
            copies = p.copies * tuning.factor(LookSetting.COPIES),
            dispersion = p.dispersion * tuning.factor(LookSetting.DISPERSION),
            // A quarter turn either way.
            angle = p.angle + tuning.offset(LookSetting.ANGLE) * PI.toFloat() / 2f,
        )
    }

    fun kaleidoscope(intensity: Float = 0.5f, tuning: Tuning = Tuning()): KaleidoscopeParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = KaleidoscopeParams()
        val p = d.copy(
            saturation = 1f + (d.saturation - 1f) * k,
            seams = d.seams * k,
        )
        return p.copy(
            segments = LookTunings.MIRRORS[tuning.choice(LookSetting.MIRRORS)],
            // A little under half to a little over twice as close.
            zoom = p.zoom * 2f.pow(1.2f * tuning.offset(LookSetting.ZOOM)),
            // Turning the tube: any way into the picture.
            angle = p.angle + tuning.offset(LookSetting.ANGLE) * PI.toFloat(),
            tube = tuning.on(LookSetting.TUBE),
            spin = if (tuning.on(LookSetting.SPIN)) SPIN_TURNS else 0f,
        )
    }

    /** How fast the kaleidoscope turns while filming: once in 20 seconds. */
    const val SPIN_TURNS = 0.05f

    fun anaglyph(intensity: Float = 0.5f, tuning: Tuning = Tuning()): AnaglyphParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = AnaglyphParams()
        val p = d.copy(
            depth = d.depth * k,
            contrast = 1f + (d.contrast - 1f) * k,
        )
        return p.copy(
            glasses = tuning.choice(LookSetting.GLASSES),
            depth = p.depth * tuning.factor(LookSetting.DEPTH),
            pop = (p.pop * tuning.factor(LookSetting.POP_OUT)).coerceAtMost(1f),
            saturation = (p.saturation * tuning.factor(LookSetting.SATURATION)).coerceAtMost(1f),
            halftone = if (tuning.on(LookSetting.HALFTONE)) 1f else 0f,
        )
    }

    fun colorFlash(intensity: Float = 0.5f, tuning: Tuning = Tuning()): ColorFlashParams {
        val k = 2f * intensity.coerceIn(0f, 1f)
        val d = ColorFlashParams()
        val p = d.copy(
            flash = d.flash * k,
            ambient = (1f - (1f - d.ambient) * k).coerceAtLeast(0.05f),
            contrast = 1f + (d.contrast - 1f) * k,
            grain = d.grain * k,
            vignette = d.vignette * k,
        )
        return p.copy(
            gel = ColorFlashParams.GELS[tuning.choice(LookSetting.GEL)],
            flash = p.flash * tuning.factor(LookSetting.FLASH),
            // A third to one and two thirds as wide.
            reach = p.reach * (1f + 0.65f * tuning.offset(LookSetting.FLASH_REACH)),
            contrast = p.contrast * (1f + 0.3f * tuning.offset(LookSetting.CONTRAST)),
            grain = p.grain * tuning.factor(LookSetting.GRAIN),
        )
    }
}
