package io.github.erenkng.vhscam.core.look

/**
 * A film stock for the film stock shader. Colours are r, g, b; [matrix] is row-major.
 * Distances are in pixels of a 1600 px high frame.
 */
data class FilmStockParams(
    /** Exposure in stops. */
    val exposure: Float = 0f,
    /** Strength of the print's S-curve; 1 leaves contrast alone. */
    val contrast: Float = 1f,
    /** Lifted blacks of a matte print. */
    val fade: Float = 0f,
    /** The stock's colour response in linear light. */
    val matrix: List<Float> = IDENTITY,
    val saturation: Float = 1f,
    val shadowTint: List<Float> = NEUTRAL,
    val highlightTint: List<Float> = NEUTRAL,
    /** Red glow around highlights, from light reflected off the film base. */
    val halation: Float = 0f,
    val halationTint: List<Float> = listOf(1f, 0.3f, 0.1f),
    val grain: Float = 0f,
    val grainSize: Float = 1.6f,
    /** 0 grey grain .. 1 grain in coloured, mostly red, dye clouds. */
    val redGrain: Float = 0f,
    val vignette: Float = 0f,
    /** A plastic lens's blur towards the corners. */
    val softness: Float = 0f,
    /** A slide's mount: a dark frame with rounded corners, 0..1. */
    val mount: Float = 0f,
    /** Black and white film: no colour at any strength. */
    val monochrome: Boolean = false,
) {
    companion object {
        val IDENTITY = listOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val NEUTRAL = listOf(1f, 1f, 1f)
    }
}

/** The film looks that share the film stock shader, with their character. */
object FilmStocks {

    private val stocks: Map<Look, FilmStockParams> = mapOf(
        // Warm consumer film: golden light, rich reds, a little brown in the shadows.
        Look.GOLD to FilmStockParams(
            exposure = 0.1f, contrast = 1.12f, fade = 0.02f,
            matrix = listOf(1.06f, 0.02f, -0.02f, 0.02f, 1f, -0.02f, -0.04f, 0f, 0.86f),
            saturation = 1.18f,
            shadowTint = listOf(1f, 0.97f, 0.92f), highlightTint = listOf(1.06f, 1f, 0.86f),
            halation = 0.3f, halationTint = listOf(1f, 0.35f, 0.12f),
            grain = 0.07f, grainSize = 1.7f, redGrain = 0.55f, vignette = 0.22f,
        ),
        // Professional portrait film: soft contrast, pastel colour, kind to skin.
        Look.PORTRAIT to FilmStockParams(
            exposure = 0.15f, contrast = 0.9f, fade = 0.03f,
            matrix = listOf(1.03f, 0f, -0.01f, 0.02f, 0.97f, 0.02f, 0f, 0.04f, 0.95f),
            saturation = 0.92f,
            shadowTint = listOf(0.97f, 1f, 1.03f), highlightTint = listOf(1.04f, 1f, 0.95f),
            halation = 0.15f,
            grain = 0.045f, grainSize = 1.4f, redGrain = 0.35f, vignette = 0.12f,
        ),
        // Tungsten cinema film: teal shadows, warm light and a strong red glow around it.
        Look.CINE to FilmStockParams(
            contrast = 1.08f, fade = 0.025f,
            matrix = listOf(0.92f, 0.04f, 0f, 0f, 1f, 0.02f, 0.02f, 0.06f, 1.1f),
            saturation = 1.05f,
            shadowTint = listOf(0.88f, 1f, 1.06f), highlightTint = listOf(1.06f, 1f, 0.92f),
            halation = 0.95f, halationTint = listOf(1f, 0.18f, 0.06f),
            grain = 0.085f, grainSize = 1.9f, redGrain = 0.6f, vignette = 0.25f,
        ),
        // Faded, warm and red, with heavy grain in red dye clouds.
        Look.RED_GRAIN to FilmStockParams(
            exposure = 0.05f, contrast = 1.05f, fade = 0.07f,
            matrix = listOf(1.08f, 0.04f, 0f, 0.02f, 0.97f, 0f, 0f, 0.04f, 0.86f),
            saturation = 1.08f,
            shadowTint = listOf(1.08f, 0.94f, 0.92f), highlightTint = listOf(1.04f, 0.99f, 0.9f),
            halation = 0.4f,
            grain = 0.14f, grainSize = 2f, redGrain = 1f, vignette = 0.3f,
        ),
        // Film exposed through its base: everything in reds, oranges and yellows.
        Look.REDSCALE to FilmStockParams(
            exposure = 0.15f, contrast = 1.15f, fade = 0.02f,
            matrix = listOf(0.85f, 0.55f, 0.25f, 0.25f, 0.45f, 0.12f, 0.05f, 0.07f, 0.04f),
            shadowTint = listOf(1.05f, 0.82f, 0.75f), highlightTint = listOf(1f, 0.97f, 0.82f),
            halation = 0.3f,
            grain = 0.11f, grainSize = 1.9f, redGrain = 0.8f, vignette = 0.35f,
        ),
        // Black and white darkroom film: blue held back like through a yellow filter, so skies
        // go dark; deep contrast, coarse silver grain and a hard vignette.
        Look.SILVER to FilmStockParams(
            exposure = 0.05f, contrast = 1.35f,
            matrix = listOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0.6f),
            saturation = 0f, monochrome = true,
            grain = 0.16f, grainSize = 2.2f, vignette = 0.7f,
        ),
        // Infrared colour film: the infrared record (high for leaves, low for sky) comes out red,
        // red comes out green and green blue - leaves turn pink, skies go deep teal.
        Look.AEROCHROME to FilmStockParams(
            exposure = 0.1f, contrast = 1.12f, fade = 0.02f,
            matrix = listOf(0.3f, 1.1f, -0.6f, 1f, 0f, 0f, 0f, 0.6f, 0.1f),
            saturation = 1.15f,
            shadowTint = listOf(1f, 0.96f, 1.02f), highlightTint = listOf(1.02f, 1f, 0.96f),
            halation = 0.5f, halationTint = listOf(1f, 0.35f, 0.5f),
            grain = 0.07f, grainSize = 1.8f, redGrain = 0.3f, vignette = 0.25f,
        ),
        // Slide film developed as a negative, through a toy camera's plastic lens: hard contrast,
        // green shadows, magenta flares and blurred corners.
        Look.CROSS to FilmStockParams(
            exposure = 0.1f, contrast = 1.35f, fade = 0.03f,
            matrix = listOf(1.1f, -0.05f, -0.05f, 0.05f, 1.1f, -0.05f, -0.1f, 0.1f, 0.85f),
            saturation = 1.35f,
            shadowTint = listOf(0.74f, 1.16f, 0.86f), highlightTint = listOf(1.14f, 0.9f, 1.12f),
            halation = 1f, halationTint = listOf(1f, 0.2f, 0.8f),
            grain = 0.08f, grainSize = 1.9f, redGrain = 0.4f, vignette = 0.65f, softness = 1.3f,
        ),
        // Fine-grained slide film, projected: very saturated colour, deep blacks, in its mount.
        Look.SLIDE to FilmStockParams(
            exposure = -0.15f, contrast = 1.32f,
            matrix = listOf(1.04f, -0.02f, 0f, -0.02f, 1.03f, 0f, 0f, -0.02f, 1.06f),
            saturation = 1.45f,
            shadowTint = listOf(0.97f, 0.95f, 1.04f), highlightTint = listOf(1.02f, 1f, 0.98f),
            halation = 0.1f,
            grain = 0.035f, grainSize = 1.3f, redGrain = 0.2f, vignette = 0.18f, mount = 1f,
        ),
    )

    /** Looks drawn by the film stock shader. */
    val looks: Set<Look> get() = stocks.keys

    /** Lens filters for black and white film, as each colour's weight; see [LookSetting.BW_FILTER]. */
    private val bwFilters: List<List<Float>> = listOf(
        // None: the film's own response.
        FilmStockParams.IDENTITY,
        // Yellow: holds back blue, so skies go a little darker and clouds stand out.
        listOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0.6f),
        // Red: dramatic dark skies, light skin and leaves gone dark.
        listOf(2.2f, 0f, 0f, 0f, 0.55f, 0f, 0f, 0f, 0.1f),
        // Green: bright leaves and darker, tanned-looking skin.
        listOf(0.7f, 0f, 0f, 0f, 1.25f, 0f, 0f, 0f, 0.55f),
    )

    /**
     * [look]'s stock at [intensity] (0 is neutral, 0.5 the stock as designed, 1 twice as strong),
     * with its own settings in [tuning].
     */
    fun params(look: Look, intensity: Float = 0.5f, tuning: Tuning = Tuning()): FilmStockParams {
        val designed = stocks.getValue(look)
        val d = if (look == Look.SILVER) designed.copy(matrix = bwFilters[tuning.choice(LookSetting.BW_FILTER)]) else designed
        val k = 2f * intensity.coerceIn(0f, 1f)
        fun scaled(neutral: Float, value: Float, by: Float = k) = neutral + (value - neutral) * by
        fun scaled(neutral: List<Float>, value: List<Float>, by: Float = k) = neutral.zip(value) { n, v -> scaled(n, v, by) }
        val p = d.copy(
            exposure = scaled(0f, d.exposure),
            contrast = scaled(1f, d.contrast),
            fade = scaled(0f, d.fade),
            matrix = scaled(FilmStockParams.IDENTITY, d.matrix),
            saturation = if (d.monochrome) 0f else scaled(1f, d.saturation),
            shadowTint = scaled(FilmStockParams.NEUTRAL, d.shadowTint),
            highlightTint = scaled(FilmStockParams.NEUTRAL, d.highlightTint),
            halation = scaled(0f, d.halation),
            grain = scaled(0f, d.grain),
            vignette = scaled(0f, d.vignette),
            softness = scaled(0f, d.softness),
            mount = scaled(0f, d.mount).coerceAtMost(1f),
        )
        val warmth = tuning.factor(LookSetting.WARMTH)
        val shift = tuning.factor(LookSetting.COLOR_SHIFT)
        // Infrared: from a hint of false colour (left) to well past the film's own (right).
        val infrared = tuning[LookSetting.INFRARED].let { if (it <= 0.5f) 0.2f + 1.6f * it else 0.5f + it }
        return p.copy(
            // Push or pull a stop either way.
            exposure = p.exposure + tuning.offset(LookSetting.EXPOSURE),
            contrast = p.contrast * (1f + 0.3f * tuning.offset(LookSetting.CONTRAST)),
            saturation = p.saturation * (1f + 0.5f * tuning.offset(LookSetting.SATURATION)),
            matrix = scaled(FilmStockParams.IDENTITY, p.matrix, infrared),
            shadowTint = scaled(
                FilmStockParams.NEUTRAL, p.shadowTint, warmth * shift * tuning.factor(LookSetting.TEAL_SHADOWS),
            ),
            highlightTint = scaled(FilmStockParams.NEUTRAL, p.highlightTint, warmth * shift),
            fade = p.fade * tuning.factor(LookSetting.FADE),
            grain = p.grain * tuning.factor(LookSetting.GRAIN),
            grainSize = p.grainSize * (1f + 0.5f * tuning.offset(LookSetting.GRAIN_SIZE)),
            halation = p.halation * tuning.factor(LookSetting.HALATION),
            vignette = p.vignette * tuning.factor(LookSetting.VIGNETTE),
            softness = p.softness * tuning.factor(LookSetting.CORNER_BLUR),
            mount = if (tuning.on(LookSetting.MOUNT)) p.mount else 0f,
        )
    }
}
