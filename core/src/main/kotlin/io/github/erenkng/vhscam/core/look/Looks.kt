package io.github.erenkng.vhscam.core.look

import kotlin.math.roundToInt

/**
 * Capture modes offered by the camera screen. [DUAL] films with two cameras at once; [PRO]
 * takes photos with manual ISO, shutter speed, focus and white balance.
 */
enum class CaptureMode {
    PHOTO,
    VIDEO,
    DUAL,
    PRO,
    ;

    /** Takes photos, with the photo look. */
    val takesPhotos: Boolean get() = this == PHOTO || this == PRO

    /** Records video, with the video look. */
    val films: Boolean get() = this == VIDEO || this == DUAL
}

/** What one press of the shutter does in photo mode. */
enum class ShotKind {
    SINGLE,

    /** Four shots with a countdown, printed as a photobooth strip. */
    BOOTH,

    /** Two shots on the same frame, like film wound back. */
    DOUBLE,

    /** Every press adds a frame to an animation. */
    STOP_MOTION,
}

/** How looks are grouped when browsing them. [LENS] holds lens filters and effects. */
enum class LookCategory { HOME_VIDEO, FILM, DIGITAL, LENS }

/**
 * Retro looks, in the order they are offered: home video, then film, then digital cameras,
 * then lens filters and effects. Every look takes photos; the ones with [video] can also record.
 *
 * @param cropAspect fixed width / height of the look's photos (landscape orientation), or
 *   `null` when the look follows the user's aspect-ratio setting.
 * @param stillLongEdge long edge, in pixels, of the processed photo.
 * @param workLines height of the working frame the look is rendered at, for the looks that get
 *   their character from a low resolution; `null` renders photos at the output resolution and
 *   the preview and videos at the preview's.
 * @param holdFrames the look shows a new picture every this many camera frames (low frame rate).
 * @param pictureRate the look shows this many pictures a second, whatever the camera's frame
 *   rate; takes the place of [holdFrames] when set.
 */
enum class Look(
    val category: LookCategory,
    val cropAspect: Float?,
    val stillLongEdge: Int,
    val filePrefix: String,
    val video: Boolean,
    val workLines: Int?,
    val holdFrames: Int = 1,
    val pictureRate: Int? = null,
) {
    VHS(LookCategory.HOME_VIDEO, cropAspect = null, stillLongEdge = 1440, filePrefix = "VHS", video = true, workLines = 480),

    /** Super 8 home movie: 18 pictures a second, inside the projector gate's rounded edge. */
    SUPER8(
        LookCategory.HOME_VIDEO, cropAspect = 4f / 3f, stillLongEdge = 1440, filePrefix = "SUPER8", video = true,
        workLines = 540, pictureRate = 18,
    ),

    /** Late-90s MiniDV camcorder with a fisheye: the skate video look, with the tape's timecode. */
    MINIDV(LookCategory.HOME_VIDEO, cropAspect = 4f / 3f, stillLongEdge = 1440, filePrefix = "MINIDV", video = true, workLines = 480),

    /** A camcorder's infrared night mode: phosphor green, lit by the camera's own lamp. */
    NIGHTSHOT(
        LookCategory.HOME_VIDEO, cropAspect = 4f / 3f, stillLongEdge = 1440, filePrefix = "NIGHTSHOT", video = true,
        workLines = 480,
    ),

    /** The picture on a curved CRT television. */
    CRT(LookCategory.HOME_VIDEO, cropAspect = 4f / 3f, stillLongEdge = 1440, filePrefix = "CRT", video = true, workLines = 720),

    /** 35 mm compact camera with light leaks. */
    FILM(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "FILM", video = false, workLines = null),

    // Colour film stocks, all drawn by the film stock shader (see FilmStocks).
    GOLD(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "GOLD", video = false, workLines = null),
    PORTRAIT(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "PORTRAIT", video = false, workLines = null),
    CINE(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "CINE800", video = false, workLines = null),
    RED_GRAIN(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "REDGRAIN", video = false, workLines = null),
    REDSCALE(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "REDSCALE", video = false, workLines = null),

    /** Black and white darkroom film: deep contrast, coarse silver grain, a hard vignette. */
    SILVER(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "SILVER400", video = false, workLines = null),

    /** False-colour infrared film: green leaves turn pink and red, skies go deep. */
    AEROCHROME(
        LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "AEROCHROME", video = false, workLines = null,
    ),

    /** Film developed in the wrong chemistry, through a plastic lens: green shadows, magenta flares. */
    CROSS(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "XPRO", video = false, workLines = null),

    /** Slide film in its mount: very saturated colour and deep blacks. */
    SLIDE(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 2400, filePrefix = "SLIDE50", video = false, workLines = null),

    /** Single-use camera with a flash: shots go on a 27-exposure roll that has to be developed. */
    DISPOSABLE(LookCategory.FILM, cropAspect = 3f / 2f, stillLongEdge = 1800, filePrefix = "DISPO", video = false, workLines = null),

    /** Medium-format toy camera: a square negative, a leaky back and a plastic lens. */
    TOY(LookCategory.FILM, cropAspect = 1f, stillLongEdge = 2000, filePrefix = "TOY120", video = false, workLines = null),
    POLAROID(LookCategory.FILM, cropAspect = 1f, stillLongEdge = 1600, filePrefix = "POLA", video = false, workLines = null),

    /** 1850s wet plate: only blue light makes a mark, on tin or glass, with hand-poured edges. */
    TINTYPE(LookCategory.FILM, cropAspect = 5f / 4f, stillLongEdge = 2000, filePrefix = "TINTYPE", video = false, workLines = null),

    CCD(LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 1600, filePrefix = "CCD", video = false, workLines = null),

    /** Late-90s floppy-disk camera: 640 x 480, a narrow range and CCD smear; pixels scaled up sharp. */
    MAVICA(LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 1280, filePrefix = "MVC", video = false, workLines = 480),

    /** 8-bit handheld camera: 128 x 112 pixels in four shades of green, 8x magnified photos. */
    GAMEBOY(
        LookCategory.DIGITAL, cropAspect = 8f / 7f, stillLongEdge = 1024, filePrefix = "8BIT", video = true, workLines = 112,
        holdFrames = 2,
    ),

    /** Mid-2000s USB webcam: QVGA, 15 fps. */
    WEBCAM(
        LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 960, filePrefix = "WEBCAM", video = true, workLines = 240,
        holdFrames = 2,
    ),

    /** 2004 camera phone: 176 x 144 3GP video at 15 fps, macroblocks and purple-green noise. */
    FLIP(
        LookCategory.DIGITAL, cropAspect = 11f / 9f, stillLongEdge = 880, filePrefix = "3GP", video = true, workLines = 144,
        holdFrames = 2,
    ),

    /** Camera that prints on till roll: 384 one-bit dots across, on a receipt. */
    THERMAL(LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 1536, filePrefix = "THERMAL", video = false, workLines = 288),

    /** Security camera: black and white, 5 fps, time stamp. */
    CCTV(
        LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 1152, filePrefix = "CCTV", video = true, workLines = 288,
        holdFrames = 6,
    ),

    /** Thermal imaging camera: warm things glow in false colour, 9 pictures a second. */
    HEAT(
        LookCategory.DIGITAL, cropAspect = 4f / 3f, stillLongEdge = 1280, filePrefix = "HEAT", video = true, workLines = 240,
        pictureRate = 9,
    ),

    /** Broken digital video: torn lines, split colours and blocks of the wrong picture. */
    GLITCH(LookCategory.DIGITAL, cropAspect = null, stillLongEdge = 1920, filePrefix = "GLITCH", video = true, workLines = null),

    /** Circular fisheye: the whole scene bent into a round picture. */
    FISHEYE(LookCategory.LENS, cropAspect = 1f, stillLongEdge = 2048, filePrefix = "FISHEYE", video = true, workLines = null),

    /** Star filter: every light sends out rays. */
    STARBURST(LookCategory.LENS, cropAspect = null, stillLongEdge = 2400, filePrefix = "STAR", video = true, workLines = null),

    /** Multi-image prism filter: the picture repeated around itself, in rainbow edges. */
    PRISM(LookCategory.LENS, cropAspect = null, stillLongEdge = 2400, filePrefix = "PRISM", video = true, workLines = null),

    /** Kaleidoscope: one slice of the picture, mirrored round in a tube. */
    KALEIDOSCOPE(
        LookCategory.LENS, cropAspect = 1f, stillLongEdge = 2048, filePrefix = "KALEIDO", video = true, workLines = null,
    ),

    /** Red and cyan 3D, for paper glasses. */
    ANAGLYPH(LookCategory.LENS, cropAspect = null, stillLongEdge = 2400, filePrefix = "3D", video = true, workLines = null),

    /** A flash with a coloured gel over it: what it lights takes its colour, the rest falls dark. */
    COLOR_FLASH(
        LookCategory.LENS, cropAspect = null, stillLongEdge = 2400, filePrefix = "GELFLASH", video = false, workLines = null,
    ),
    ;

    companion object {
        val videoLooks: List<Look> = entries.filter { it.video }
    }
}

/** Aspect ratios offered for VHS photos and videos. */
enum class AspectSetting(val ratio: Float) {
    RATIO_4_3(4f / 3f),
    RATIO_16_9(16f / 9f),
}

/** VHS recording speed. EP squeezes the most tape out of a cassette and looks the worst. */
enum class TapeSpeed { SP, LP, EP }

/** The digital effects button of a 90s camcorder. Used with the VHS look. */
enum class CamcorderEffect(val holdFrames: Int = 1) {
    NONE,
    NIGHT_VISION,
    SEPIA,
    MONO,
    MOSAIC,

    /** Stepped motion, about 7 pictures a second. */
    STROBE(holdFrames = 4),

    /** Moving bright things leave a fading trail. */
    TRAIL,
}

/**
 * Each camcorder effect's own setting, a level from 0 to 1 where [DEFAULT_LEVEL] is the effect
 * as designed: night vision's gain, how deep the sepia goes, black and white's contrast, the
 * mosaic's block size, how fast the strobe steps and how long the trail lasts.
 */
object CamcorderEffects {
    const val DEFAULT_LEVEL = 0.5f

    private fun Float.level() = coerceIn(0f, 1f)

    /** Night vision: half to one and a half times the designed gain of 1.5. */
    fun nightGain(level: Float): Float = 1.5f * (0.5f + level.level())

    /** Sepia: 0 is plain grey, 1 the designed tone, 2 a deep old brown. */
    fun sepiaTone(level: Float): Float = 2f * level.level()

    /** Black and white contrast: 0.5 flat .. 1 designed .. 1.5 hard. */
    fun monoContrast(level: Float): Float = 0.5f + level.level()

    /** Mosaic block size, as a multiple of the designed 1/40 of the picture height. */
    fun mosaicScale(level: Float): Float = 0.4f + 1.2f * level.level()

    /** Strobe: camera frames each picture is held for, from 6 (5 a second) to 2 (15 a second). */
    fun strobeHold(level: Float): Int = (6f - 4f * level.level()).roundToInt().coerceIn(2, 6)

    /** Strobe pictures a second, at a 30 fps camera. */
    fun strobeRate(level: Float): Float = 30f / strobeHold(level)

    /** Trail: how much of the previous frames survives each frame. */
    fun trail(level: Float): Float = (0.82f + (level.level() - 0.5f) * 0.5f).coerceIn(0.5f, 0.95f)

    /** Effects that have a setting: all but [CamcorderEffect.NONE]. */
    fun hasLevel(effect: CamcorderEffect): Boolean = effect != CamcorderEffect.NONE
}

/** Colour the camcorder fader fades to and from. */
enum class FadeColor { BLACK, WHITE }

/** Interval recording: one short snippet every [seconds]. */
enum class IntervalSetting(val seconds: Int) {
    OFF(0),
    S10(10),
    S30(30),
    M1(60),
}
