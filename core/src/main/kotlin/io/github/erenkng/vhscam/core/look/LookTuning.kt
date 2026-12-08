package io.github.erenkng.vhscam.core.look

import kotlin.math.roundToInt

/**
 * A setting made for particular looks, on top of their strength: what that camera or film
 * would let you change, or what gives it its character.
 *
 * A [Kind.SLIDER] holds 0..1, where [default] (the middle) is the look as designed; a
 * [Kind.SWITCH] holds 0 (off) or 1 (on); a [Kind.CHOICE] holds the index of one of its
 * [options] choices.
 */
enum class LookSetting(val kind: Kind, val default: Float = 0.5f, val options: Int = 0) {
    // Film.
    EXPOSURE(Kind.SLIDER),
    CONTRAST(Kind.SLIDER),
    SATURATION(Kind.SLIDER),
    WARMTH(Kind.SLIDER),
    FADE(Kind.SLIDER),
    GRAIN(Kind.SLIDER),
    GRAIN_SIZE(Kind.SLIDER),
    HALATION(Kind.SLIDER),
    LIGHT_LEAK(Kind.SLIDER),
    VIGNETTE(Kind.SLIDER),
    TEAL_SHADOWS(Kind.SLIDER),
    COLOR_SHIFT(Kind.SLIDER),
    INFRARED(Kind.SLIDER),
    CORNER_BLUR(Kind.SLIDER),

    /** Black and white film's lens filter: none, yellow, red or green. */
    BW_FILTER(Kind.CHOICE, default = 1f, options = 4),

    /** A slide's plastic mount around the picture. */
    MOUNT(Kind.SWITCH, default = 1f),

    // Instant and single-use cameras.
    FLASH(Kind.SLIDER),
    PLASTIC_LENS(Kind.SLIDER),

    /** Instant film: colour or black and white. */
    INSTANT_FILM(Kind.CHOICE, default = 0f, options = 2),
    CHEMISTRY(Kind.SLIDER),
    SOFTNESS(Kind.SLIDER),
    GLOW(Kind.SLIDER),

    // Home movies and camcorders.
    /** Super 8 projector speed: 18 or 24 pictures a second. */
    SUPER8_SPEED(Kind.CHOICE, default = 0f, options = 2),
    FLICKER(Kind.SLIDER),
    GATE_WEAVE(Kind.SLIDER),
    DUST(Kind.SLIDER),
    GATE_EDGE(Kind.SWITCH, default = 1f),
    FISHEYE(Kind.SLIDER),
    LENS_HOOD(Kind.SLIDER),
    INTERLACE(Kind.SLIDER),
    SHARPEN(Kind.SLIDER),
    GAIN(Kind.SLIDER),
    IR_LAMP(Kind.SLIDER),
    GHOSTING(Kind.SLIDER),
    NOISE(Kind.SLIDER),
    CURVATURE(Kind.SLIDER),
    PHOSPHOR_MASK(Kind.SLIDER),
    SCANLINES(Kind.SLIDER),
    GLARE(Kind.SLIDER),

    // Digital cameras.
    FRINGING(Kind.SLIDER),
    HIGHLIGHT_CLIP(Kind.SLIDER),

    /** JPEG compression baked into saved photos. */
    JPEG(Kind.SLIDER),
    SMEAR(Kind.SLIDER),

    /** The 8-bit camera's screen: green, grey pocket, backlit or printed. */
    PALETTE(Kind.CHOICE, default = 0f, options = 4),
    BRIGHTNESS(Kind.SLIDER),
    EDGE(Kind.SLIDER),
    DITHER(Kind.SWITCH, default = 1f),

    /** Webcam frame rate: 15 or 30 a second. */
    WEBCAM_RATE(Kind.CHOICE, default = 0f, options = 2),
    AUTO_EXPOSURE(Kind.SLIDER),
    COLOR_CAST(Kind.SLIDER),
    COMPRESSION(Kind.SLIDER),
    PRINT_DARKNESS(Kind.SLIDER),
    PAPER(Kind.SLIDER),

    /** Security recorder frame rate: 5, 10 or 30 a second. */
    CCTV_RATE(Kind.CHOICE, default = 0f, options = 3),
    WIDE_ANGLE(Kind.SLIDER),
    HUM(Kind.SLIDER),

    /** The thermal camera's colours: iron, rainbow, white hot or black hot. */
    HEAT_PALETTE(Kind.CHOICE, default = 0f, options = 4),

    /** How much warmer than their surroundings people show up. */
    BODY_HEAT(Kind.SLIDER),

    /** Thermal camera frame rate: 9 (as sold abroad) or 30 a second. */
    HEAT_RATE(Kind.CHOICE, default = 0f, options = 2),

    /** The thermal camera's crosshair and colour scale. */
    HUD(Kind.SWITCH, default = 1f),
    RGB_SPLIT(Kind.SLIDER),
    TEARING(Kind.SLIDER),
    BLOCKS(Kind.SLIDER),

    /** Fewer colours, as if bits were lost. */
    BIT_CRUSH(Kind.SLIDER),

    /** How often a glitch breaks the picture anew, while filming. */
    GLITCH_RATE(Kind.SLIDER),

    // Film, on top of the above.
    /** The toy camera's film: colour, cross-processed or black and white. */
    TOY_FILM(Kind.CHOICE, default = 0f, options = 3),

    /** The black edge of the negative around the picture. */
    FILM_BORDER(Kind.SWITCH, default = 1f),

    /** Wet plate: tintype (tin), ambrotype (glass) or daguerreotype (silvered copper). */
    PLATE(Kind.CHOICE, default = 0f, options = 3),

    /** The uneven, hand-poured edges of a wet plate. */
    PLATE_EDGE(Kind.SLIDER),

    // Lenses and effects.
    /** Circular fisheye picture on black, or one that fills the frame. */
    FISHEYE_FRAME(Kind.CHOICE, default = 0f, options = 2),

    /** Rays of a star filter: 4, 6 or 8. */
    STAR_POINTS(Kind.CHOICE, default = 1f, options = 3),
    RAY_LENGTH(Kind.SLIDER),

    /** How bright a light has to be to make a star. */
    SPARKLE(Kind.SLIDER),

    /** Turns the filter: the angle of a star's rays, a prism's copies or a kaleidoscope's mirrors. */
    ANGLE(Kind.SLIDER),

    /** Rays split into rainbow colours, like a diffraction filter. */
    RAINBOW(Kind.SWITCH, default = 0f),

    /** Prism filter: three in a row, a ring of five or a mirrored half. */
    PRISM_SHAPE(Kind.CHOICE, default = 0f, options = 3),

    /** How far the prism's copies are from the middle. */
    SPREAD(Kind.SLIDER),

    /** How bright the prism's copies are. */
    COPIES(Kind.SLIDER),

    /** Rainbow edges, from light split by the glass. */
    DISPERSION(Kind.SLIDER),

    /** Mirrors of a kaleidoscope: 4, 6, 8 or 12. */
    MIRRORS(Kind.CHOICE, default = 1f, options = 4),
    ZOOM(Kind.SLIDER),

    /** The round end of the kaleidoscope's tube around the picture. */
    TUBE(Kind.SWITCH, default = 1f),

    /** The kaleidoscope turns slowly while filming. */
    SPIN(Kind.SWITCH, default = 0f),

    /** 3D glasses: red and cyan, red and blue, or green and magenta. */
    GLASSES(Kind.CHOICE, default = 0f, options = 3),

    /** How far apart the two eyes' pictures are. */
    DEPTH(Kind.SLIDER),

    /** How much nearer things come out of the picture than far ones. */
    POP_OUT(Kind.SLIDER),

    /** Printed in halftone dots, like a 1950s 3D comic. */
    HALFTONE(Kind.SWITCH, default = 0f),

    /** The flash's coloured gel: red, pink, blue, green or yellow. */
    GEL(Kind.CHOICE, default = 0f, options = 5),

    /** How wide the flash lights the scene. */
    FLASH_REACH(Kind.SLIDER),
    ;

    enum class Kind { SLIDER, SWITCH, CHOICE }

    /** Brings a stored value into this setting's range. */
    fun valid(value: Float): Float = when (kind) {
        Kind.SLIDER -> value.coerceIn(0f, 1f)
        Kind.SWITCH -> if (value >= 0.5f) 1f else 0f
        Kind.CHOICE -> value.roundToInt().coerceIn(0, options - 1).toFloat()
    }
}

/**
 * How the user set up one look; settings missing from [values] are at their default.
 *
 * Sliders are read as a [factor] on the designed amount (0 at the left end, 1 in the middle,
 * 2 at the right end) or as an [offset] around it (-1..1).
 */
data class Tuning(val values: Map<LookSetting, Float> = emptyMap()) {

    operator fun get(setting: LookSetting): Float = setting.valid(values[setting] ?: setting.default)

    fun factor(setting: LookSetting): Float = 2f * get(setting)

    fun offset(setting: LookSetting): Float = 2f * get(setting) - 1f

    fun on(setting: LookSetting): Boolean = get(setting) >= 0.5f

    fun choice(setting: LookSetting): Int = get(setting).roundToInt()

    fun with(setting: LookSetting, value: Float): Tuning = Tuning(values + (setting to setting.valid(value)))

    /** Every setting is where the look was designed. */
    val isDefault: Boolean get() = values.all { (setting, value) -> setting.valid(value) == setting.default }
}

/** Which settings each look has, and what their choices are worth. */
object LookTunings {

    private val settings: Map<Look, List<LookSetting>> = mapOf(
        // VHS has its own: tape speed, tape wear and fine tuning (VhsAdjustments).
        Look.VHS to emptyList(),
        Look.SUPER8 to listOf(
            LookSetting.SUPER8_SPEED, LookSetting.FLICKER, LookSetting.GATE_WEAVE, LookSetting.DUST,
            LookSetting.GRAIN, LookSetting.GATE_EDGE,
        ),
        Look.MINIDV to listOf(LookSetting.FISHEYE, LookSetting.LENS_HOOD, LookSetting.INTERLACE, LookSetting.SHARPEN),
        Look.NIGHTSHOT to listOf(
            LookSetting.GAIN, LookSetting.IR_LAMP, LookSetting.GLOW, LookSetting.GHOSTING, LookSetting.NOISE,
        ),
        Look.CRT to listOf(
            LookSetting.CURVATURE, LookSetting.PHOSPHOR_MASK, LookSetting.SCANLINES, LookSetting.GLOW,
            LookSetting.FLICKER, LookSetting.GLARE,
        ),
        Look.FILM to listOf(
            LookSetting.LIGHT_LEAK, LookSetting.WARMTH, LookSetting.HALATION, LookSetting.GRAIN, LookSetting.FADE,
            LookSetting.VIGNETTE,
        ),
        Look.GOLD to listOf(LookSetting.EXPOSURE, LookSetting.WARMTH, LookSetting.HALATION, LookSetting.GRAIN),
        Look.PORTRAIT to listOf(LookSetting.EXPOSURE, LookSetting.CONTRAST, LookSetting.SATURATION, LookSetting.GRAIN),
        Look.CINE to listOf(LookSetting.HALATION, LookSetting.TEAL_SHADOWS, LookSetting.EXPOSURE, LookSetting.GRAIN),
        Look.RED_GRAIN to listOf(LookSetting.GRAIN, LookSetting.GRAIN_SIZE, LookSetting.FADE, LookSetting.EXPOSURE),
        Look.REDSCALE to listOf(LookSetting.EXPOSURE, LookSetting.CONTRAST, LookSetting.GRAIN, LookSetting.VIGNETTE),
        Look.SILVER to listOf(LookSetting.BW_FILTER, LookSetting.CONTRAST, LookSetting.GRAIN, LookSetting.VIGNETTE),
        Look.AEROCHROME to listOf(LookSetting.INFRARED, LookSetting.HALATION, LookSetting.GRAIN, LookSetting.EXPOSURE),
        Look.CROSS to listOf(LookSetting.COLOR_SHIFT, LookSetting.CORNER_BLUR, LookSetting.CONTRAST, LookSetting.VIGNETTE),
        Look.SLIDE to listOf(LookSetting.MOUNT, LookSetting.EXPOSURE, LookSetting.SATURATION, LookSetting.VIGNETTE),
        Look.DISPOSABLE to listOf(LookSetting.FLASH, LookSetting.PLASTIC_LENS, LookSetting.COLOR_SHIFT, LookSetting.GRAIN),
        Look.POLAROID to listOf(
            LookSetting.INSTANT_FILM, LookSetting.CHEMISTRY, LookSetting.FADE, LookSetting.SOFTNESS, LookSetting.GLOW,
        ),
        Look.CCD to listOf(
            LookSetting.FRINGING, LookSetting.HIGHLIGHT_CLIP, LookSetting.SHARPEN, LookSetting.NOISE, LookSetting.JPEG,
        ),
        Look.MAVICA to listOf(LookSetting.SMEAR, LookSetting.HIGHLIGHT_CLIP, LookSetting.NOISE, LookSetting.JPEG),
        Look.GAMEBOY to listOf(
            LookSetting.PALETTE, LookSetting.BRIGHTNESS, LookSetting.CONTRAST, LookSetting.EDGE, LookSetting.DITHER,
        ),
        Look.WEBCAM to listOf(
            LookSetting.WEBCAM_RATE, LookSetting.AUTO_EXPOSURE, LookSetting.COLOR_CAST, LookSetting.COMPRESSION,
            LookSetting.NOISE,
        ),
        Look.FLIP to listOf(LookSetting.COMPRESSION, LookSetting.NOISE, LookSetting.SHARPEN, LookSetting.COLOR_CAST),
        Look.THERMAL to listOf(
            LookSetting.PRINT_DARKNESS, LookSetting.CONTRAST, LookSetting.DITHER, LookSetting.PAPER, LookSetting.FADE,
        ),
        Look.CCTV to listOf(
            LookSetting.CCTV_RATE, LookSetting.WIDE_ANGLE, LookSetting.HUM, LookSetting.NOISE, LookSetting.SCANLINES,
        ),
        Look.TOY to listOf(
            LookSetting.TOY_FILM, LookSetting.LIGHT_LEAK, LookSetting.VIGNETTE, LookSetting.PLASTIC_LENS,
            LookSetting.FILM_BORDER,
        ),
        Look.TINTYPE to listOf(
            LookSetting.PLATE, LookSetting.EXPOSURE, LookSetting.PLATE_EDGE, LookSetting.CORNER_BLUR, LookSetting.DUST,
        ),
        Look.HEAT to listOf(
            LookSetting.HEAT_PALETTE, LookSetting.BODY_HEAT, LookSetting.CONTRAST, LookSetting.EDGE, LookSetting.HEAT_RATE,
            LookSetting.HUD,
        ),
        Look.GLITCH to listOf(
            LookSetting.RGB_SPLIT, LookSetting.TEARING, LookSetting.BLOCKS, LookSetting.BIT_CRUSH, LookSetting.GLITCH_RATE,
        ),
        Look.FISHEYE to listOf(LookSetting.FISHEYE_FRAME, LookSetting.FISHEYE, LookSetting.FRINGING, LookSetting.VIGNETTE),
        Look.STARBURST to listOf(
            LookSetting.STAR_POINTS, LookSetting.RAY_LENGTH, LookSetting.SPARKLE, LookSetting.ANGLE, LookSetting.RAINBOW,
            LookSetting.GLOW,
        ),
        Look.PRISM to listOf(
            LookSetting.PRISM_SHAPE, LookSetting.SPREAD, LookSetting.COPIES, LookSetting.DISPERSION, LookSetting.ANGLE,
        ),
        Look.KALEIDOSCOPE to listOf(
            LookSetting.MIRRORS, LookSetting.ZOOM, LookSetting.ANGLE, LookSetting.TUBE, LookSetting.SPIN,
        ),
        Look.ANAGLYPH to listOf(
            LookSetting.GLASSES, LookSetting.DEPTH, LookSetting.POP_OUT, LookSetting.SATURATION, LookSetting.HALFTONE,
        ),
        Look.COLOR_FLASH to listOf(
            LookSetting.GEL, LookSetting.FLASH, LookSetting.FLASH_REACH, LookSetting.CONTRAST, LookSetting.GRAIN,
        ),
    )

    /** [look]'s own settings, in the order they are shown. */
    fun settings(look: Look): List<LookSetting> = settings.getValue(look)

    /** Pictures a second for each choice of a frame-rate setting. */
    fun frameRates(setting: LookSetting): List<Int> = when (setting) {
        LookSetting.SUPER8_SPEED -> SUPER8_RATES
        LookSetting.WEBCAM_RATE -> WEBCAM_RATES
        LookSetting.CCTV_RATE -> CCTV_RATES
        LookSetting.HEAT_RATE -> HEAT_RATES
        else -> emptyList()
    }

    /** What each choice of a counting setting stands for: a star's rays, a kaleidoscope's mirrors. */
    fun counts(setting: LookSetting): List<Int> = when (setting) {
        LookSetting.STAR_POINTS -> STAR_POINTS
        LookSetting.MIRRORS -> MIRRORS
        else -> emptyList()
    }

    val SUPER8_RATES = listOf(18, 24)
    val WEBCAM_RATES = listOf(15, 30)
    val CCTV_RATES = listOf(5, 10, 30)
    val HEAT_RATES = listOf(9, 30)
    val STAR_POINTS = listOf(4, 6, 8)
    val MIRRORS = listOf(4, 6, 8, 12)

    /** Camera frames each picture is held for, at a 30 fps camera, to make [rate] a second. */
    fun holdFrames(rate: Int): Int = (CAMERA_RATE / rate.coerceIn(1, CAMERA_RATE)).coerceAtLeast(1)

    private const val CAMERA_RATE = 30
}
