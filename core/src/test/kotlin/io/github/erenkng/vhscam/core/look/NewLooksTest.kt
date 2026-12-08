package io.github.erenkng.vhscam.core.look

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The looks of 1.4: their own settings do what their labels say. */
class NewLooksTest {

    private fun tuned(setting: LookSetting, value: Float) = Tuning().with(setting, value)

    @Test
    fun starFilterHasTheChosenNumberOfPoints() {
        assertEquals(6, LensPresets.starburst().points)
        assertEquals(
            listOf(4, 6, 8),
            (0..2).map { LensPresets.starburst(tuning = tuned(LookSetting.STAR_POINTS, it.toFloat())).points },
        )
        assertEquals(listOf(4, 6, 8), LookTunings.counts(LookSetting.STAR_POINTS))
        // More sparkle lets dimmer lights star.
        val sparkle = LensPresets.starburst(tuning = tuned(LookSetting.SPARKLE, 1f))
        assertTrue(sparkle.threshold < LensPresets.starburst().threshold)
        assertEquals(1f, LensPresets.starburst(tuning = tuned(LookSetting.RAINBOW, 1f)).rainbow)
    }

    @Test
    fun kaleidoscopeHasTheChosenMirrorsAndSpinsOnlyWhenAsked() {
        assertEquals(
            listOf(4, 6, 8, 12),
            (0..3).map { LensPresets.kaleidoscope(tuning = tuned(LookSetting.MIRRORS, it.toFloat())).segments },
        )
        assertEquals(0f, LensPresets.kaleidoscope().spin)
        assertTrue(LensPresets.kaleidoscope(tuning = tuned(LookSetting.SPIN, 1f)).spin > 0f)
        assertFalse(LensPresets.kaleidoscope(tuning = tuned(LookSetting.TUBE, 0f)).tube)
    }

    @Test
    fun fisheyeFillsTheFrameWhenAsked() {
        assertTrue(LensPresets.fisheye().circle)
        assertFalse(LensPresets.fisheye(tuning = tuned(LookSetting.FISHEYE_FRAME, 1f)).circle)
    }

    @Test
    fun colourFlashUsesTheChosenGel() {
        for (i in ColorFlashParams.GELS.indices) {
            assertEquals(ColorFlashParams.GELS[i], LensPresets.colorFlash(tuning = tuned(LookSetting.GEL, i.toFloat())).gel)
        }
        assertEquals(LookSetting.GEL.options, ColorFlashParams.GELS.size)
        // At full strength the scene around the flash still shows a little.
        assertTrue(LensPresets.colorFlash(intensity = 1f).ambient > 0f)
    }

    @Test
    fun anaglyphNeverOverdoesPopOutOrColour() {
        val most = Tuning().with(LookSetting.POP_OUT, 1f).with(LookSetting.SATURATION, 1f)
        val p = LensPresets.anaglyph(intensity = 1f, tuning = most)
        assertTrue(p.pop <= 1f && p.saturation <= 1f)
        assertEquals(2, LensPresets.anaglyph(tuning = tuned(LookSetting.GLASSES, 2f)).glasses)
    }

    @Test
    fun heatCameraShowsItsRateReadoutAndPalette() {
        assertEquals(9, PhotoLookPresets.heat().fps)
        assertEquals(30, PhotoLookPresets.heat(tuning = tuned(LookSetting.HEAT_RATE, 1f)).fps)
        assertEquals(listOf(9, 30), LookTunings.frameRates(LookSetting.HEAT_RATE))
        assertTrue(PhotoLookPresets.heat().hud)
        assertFalse(PhotoLookPresets.heat(tuning = tuned(LookSetting.HUD, 0f)).hud)
        for (i in HeatParams.PALETTES.indices) {
            val palette = PhotoLookPresets.heat(tuning = tuned(LookSetting.HEAT_PALETTE, i.toFloat())).palette
            assertEquals(HeatParams.PALETTES[i], palette)
            // Five RGB stops, coldest first.
            assertEquals(15, palette.size)
        }
        // White hot runs from black to white, black hot the other way round.
        assertTrue(HeatParams.PALETTES[2].first() < HeatParams.PALETTES[2].last())
        assertTrue(HeatParams.PALETTES[3].first() > HeatParams.PALETTES[3].last())
    }

    @Test
    fun toyCameraBlackAndWhiteFilmStaysGrey() {
        val mono = Tuning().with(LookSetting.TOY_FILM, 2f)
        for (intensity in listOf(0f, 0.25f, 0.5f, 1f)) {
            assertEquals(0f, PhotoLookPresets.toy(intensity, mono).saturation)
        }
        assertEquals(0f, PhotoLookPresets.toy(tuning = tuned(LookSetting.FILM_BORDER, 0f)).border)
        assertTrue(PhotoLookPresets.toy(tuning = tuned(LookSetting.TOY_FILM, 1f)).cross > 0f)
    }

    @Test
    fun tintypePlatesHaveTheirOwnTones() {
        val plates = (0..2).map { PhotoLookPresets.tintype(tuning = tuned(LookSetting.PLATE, it.toFloat())) }
        assertEquals(3, plates.map { it.mid }.toSet().size)
        // Only the silvered daguerreotype tarnishes.
        assertEquals(listOf(false, false, true), plates.map { it.tarnish > 0f })
    }

    @Test
    fun glitchStaysWithinItsRange() {
        val most = LookTunings.settings(Look.GLITCH).fold(Tuning()) { t, s -> t.with(s, 1f) }
        val p = PhotoLookPresets.glitch(intensity = 1f, tuning = most)
        assertTrue(p.blocks <= 1f && p.crush <= 1f)
        // The speed slider runs from a quarter to four times as many breaks a second.
        val slow = PhotoLookPresets.glitch(tuning = tuned(LookSetting.GLITCH_RATE, 0f)).rate
        val fast = PhotoLookPresets.glitch(tuning = tuned(LookSetting.GLITCH_RATE, 1f)).rate
        assertEquals(16f, fast / slow, 0.01f)
    }

    @Test
    fun newLooksHaveTheirOwnFramesAndFiles() {
        assertEquals(LookCategory.LENS, Look.FISHEYE.category)
        assertEquals(1f, Look.TOY.cropAspect)
        assertEquals(5f / 4f, Look.TINTYPE.cropAspect)
        // A heat camera's sensor is tiny and slow.
        assertEquals(240, Look.HEAT.workLines)
        assertFalse(Look.COLOR_FLASH.video)
        assertEquals("3D", Look.ANAGLYPH.filePrefix)
    }
}
