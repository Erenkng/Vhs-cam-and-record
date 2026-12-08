package io.github.erenkng.vhscam.core.look

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LookTuningTest {

    /** What the renderer gets for [look], as LookFactory builds it. */
    private fun params(look: Look, tuning: Tuning = Tuning(), intensity: Float = 0.5f): Any = when (look) {
        Look.VHS -> VhsPresets.params(TapeSpeed.SP)
        Look.SUPER8 -> PhotoLookPresets.super8(intensity, tuning)
        Look.MINIDV -> PhotoLookPresets.miniDv(intensity, tuning)
        Look.NIGHTSHOT -> PhotoLookPresets.nightShot(intensity, tuning)
        Look.CRT -> PhotoLookPresets.crt(intensity, tuning)
        Look.FILM -> PhotoLookPresets.film(intensity, tuning)
        Look.DISPOSABLE -> PhotoLookPresets.disposable(intensity, tuning)
        Look.POLAROID -> PhotoLookPresets.polaroid(intensity, tuning)
        Look.CCD -> PhotoLookPresets.ccd(intensity, tuning)
        Look.MAVICA -> PhotoLookPresets.mavica(intensity, tuning)
        Look.GAMEBOY -> PhotoLookPresets.gameBoy(intensity, tuning)
        Look.WEBCAM -> PhotoLookPresets.webcam(intensity, tuning)
        Look.FLIP -> PhotoLookPresets.flipPhone(intensity, tuning)
        Look.THERMAL -> PhotoLookPresets.thermal(intensity, tuning)
        Look.CCTV -> PhotoLookPresets.cctv(intensity, tuning)
        Look.TOY -> PhotoLookPresets.toy(intensity, tuning)
        Look.TINTYPE -> PhotoLookPresets.tintype(intensity, tuning)
        Look.HEAT -> PhotoLookPresets.heat(intensity, tuning)
        Look.GLITCH -> PhotoLookPresets.glitch(intensity, tuning)
        Look.FISHEYE -> LensPresets.fisheye(intensity, tuning)
        Look.STARBURST -> LensPresets.starburst(intensity, tuning)
        Look.PRISM -> LensPresets.prism(intensity, tuning)
        Look.KALEIDOSCOPE -> LensPresets.kaleidoscope(intensity, tuning)
        Look.ANAGLYPH -> LensPresets.anaglyph(intensity, tuning)
        Look.COLOR_FLASH -> LensPresets.colorFlash(intensity, tuning)
        Look.GOLD, Look.PORTRAIT, Look.CINE, Look.RED_GRAIN, Look.REDSCALE, Look.SILVER, Look.AEROCHROME, Look.CROSS,
        Look.SLIDE,
        -> FilmStocks.params(look, intensity, tuning)
    }

    /** Values other than the default that [setting] can take. */
    private fun otherValues(setting: LookSetting): List<Float> = when (setting.kind) {
        LookSetting.Kind.SLIDER -> listOf(0f, 1f)
        LookSetting.Kind.SWITCH -> listOf(1f - setting.default)
        LookSetting.Kind.CHOICE -> (0 until setting.options).map { it.toFloat() } - setting.default
    }

    @Test
    fun everyLookHasItsOwnSettings() {
        for (look in Look.entries - Look.VHS) {
            val settings = LookTunings.settings(look)
            assertTrue(settings.size >= 4, "$look has ${settings.size} settings")
            assertEquals(settings.size, settings.toSet().size, "$look repeats a setting")
        }
        // No two looks are set up with exactly the same controls.
        val lists = (Look.entries - Look.VHS).map { LookTunings.settings(it) }
        assertEquals(lists.size, lists.toSet().size)
    }

    @Test
    fun defaultsLeaveEveryLookAsDesigned() {
        for (look in Look.entries) {
            val stored = Tuning(LookTunings.settings(look).associateWith { it.default })
            assertEquals(params(look), params(look, stored), "$look")
            assertTrue(stored.isDefault)
        }
        assertEquals(Super8Params(), PhotoLookPresets.super8(0.5f, Tuning()))
        assertEquals(CctvParams(), PhotoLookPresets.cctv(0.5f, Tuning()))
        assertEquals(WebcamParams(), PhotoLookPresets.webcam(0.5f, Tuning()))
    }

    /** Every setting of every look changes what the renderer is given: none of them is dead. */
    @Test
    fun everySettingDoesSomething() {
        for (look in Look.entries) {
            val designed = params(look)
            for (setting in LookTunings.settings(look)) {
                for (value in otherValues(setting)) {
                    val tuned = params(look, Tuning().with(setting, value))
                    assertNotEquals(designed, tuned, "$look $setting = $value")
                }
            }
        }
    }

    @Test
    fun storedValuesAreKeptInRange() {
        assertEquals(1f, LookSetting.GRAIN.valid(3f))
        assertEquals(0f, LookSetting.GRAIN.valid(-1f))
        assertEquals(1f, LookSetting.MOUNT.valid(0.7f))
        assertEquals(3f, LookSetting.PALETTE.valid(9f))
        assertEquals(2f, LookSetting.CCTV_RATE.valid(1.6f))
        assertEquals(2, Tuning().with(LookSetting.CCTV_RATE, 7f).choice(LookSetting.CCTV_RATE))
        assertEquals(0f, Tuning().with(LookSetting.GRAIN, 0f).factor(LookSetting.GRAIN))
        assertEquals(2f, Tuning().with(LookSetting.GRAIN, 1f).factor(LookSetting.GRAIN))
        assertEquals(-1f, Tuning().with(LookSetting.EXPOSURE, 0f).offset(LookSetting.EXPOSURE))
    }

    @Test
    fun frameRatesReachTheRenderer() {
        assertEquals(24, PhotoLookPresets.super8(tuning = Tuning().with(LookSetting.SUPER8_SPEED, 1f)).fps)
        assertEquals(1, PhotoLookPresets.webcam(tuning = Tuning().with(LookSetting.WEBCAM_RATE, 1f)).holdFrames)
        assertEquals(
            listOf(6, 3, 1),
            (0..2).map { PhotoLookPresets.cctv(tuning = Tuning().with(LookSetting.CCTV_RATE, it.toFloat())).holdFrames },
        )
    }

    @Test
    fun blackAndWhiteFiltersChangeHowColoursTurnGrey() {
        fun weights(filter: Int) = FilmStocks.params(Look.SILVER, tuning = Tuning().with(LookSetting.BW_FILTER, filter.toFloat())).matrix
        val none = weights(0)
        val red = weights(2)
        val green = weights(3)
        // Red darkens blue skies and lightens reds; green lightens leaves.
        assertTrue(red[8] < none[8] && red[0] > none[0])
        assertTrue(green[4] > none[4])
        for (filter in 0..3) assertEquals(0f, FilmStocks.params(Look.SILVER, tuning = Tuning().with(LookSetting.BW_FILTER, filter.toFloat())).saturation)
    }

    @Test
    fun lookSpecificChoices() {
        val mono = PhotoLookPresets.polaroid(tuning = Tuning().with(LookSetting.INSTANT_FILM, 1f))
        assertEquals(0f, mono.saturation)
        val palettes = (0..3).map { PhotoLookPresets.gameBoy(tuning = Tuning().with(LookSetting.PALETTE, it.toFloat())).shades }
        assertEquals(4, palettes.toSet().size)
        assertEquals(0f, PhotoLookPresets.gameBoy(tuning = Tuning().with(LookSetting.DITHER, 0f)).dither)
        assertEquals(0f, FilmStocks.params(Look.SLIDE, tuning = Tuning().with(LookSetting.MOUNT, 0f)).mount)
        assertEquals(0f, PhotoLookPresets.super8(tuning = Tuning().with(LookSetting.GATE_EDGE, 0f)).gate)
        // A hotter print head prints darker; a cleaner JPEG keeps more quality.
        assertTrue(PhotoLookPresets.thermal(tuning = Tuning().with(LookSetting.PRINT_DARKNESS, 1f)).brightness < ThermalParams().brightness)
        assertTrue(PhotoLookPresets.ccd(tuning = Tuning().with(LookSetting.JPEG, 0f)).jpegQuality > CcdParams().jpegQuality)
        // Push a stop, pull a stop.
        assertEquals(FilmStocks.params(Look.GOLD).exposure + 1f, FilmStocks.params(Look.GOLD, tuning = Tuning().with(LookSetting.EXPOSURE, 1f)).exposure, 1e-5f)
    }

    @Test
    fun strengthStillScalesATunedLook() {
        val tuning = Tuning().with(LookSetting.GRAIN, 1f)
        assertEquals(0f, PhotoLookPresets.film(0f, tuning).grain)
        assertTrue(PhotoLookPresets.film(1f, tuning).grain > PhotoLookPresets.film(0.5f, tuning).grain)
    }

    @Test
    fun camcorderEffectsHaveTheirOwnSettings() {
        val d = CamcorderEffects.DEFAULT_LEVEL
        // As designed in the middle.
        assertEquals(1.5f, CamcorderEffects.nightGain(d), 1e-6f)
        assertEquals(1f, CamcorderEffects.sepiaTone(d), 1e-6f)
        assertEquals(1f, CamcorderEffects.monoContrast(d), 1e-6f)
        assertEquals(1f, CamcorderEffects.mosaicScale(d), 1e-6f)
        assertEquals(CamcorderEffect.STROBE.holdFrames, CamcorderEffects.strobeHold(d))
        assertEquals(0.82f, CamcorderEffects.trail(d), 1e-6f)
        // And each one moves.
        assertTrue(CamcorderEffects.nightGain(1f) > CamcorderEffects.nightGain(0f))
        assertEquals(0f, CamcorderEffects.sepiaTone(0f))
        assertTrue(CamcorderEffects.monoContrast(1f) > CamcorderEffects.monoContrast(0f))
        assertTrue(CamcorderEffects.mosaicScale(1f) > CamcorderEffects.mosaicScale(0f))
        assertEquals(listOf(6, 5, 4, 3, 2), listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map { CamcorderEffects.strobeHold(it) })
        assertEquals(15f, CamcorderEffects.strobeRate(1f), 1e-6f)
        assertTrue(CamcorderEffects.trail(1f) > CamcorderEffects.trail(0f) && CamcorderEffects.trail(1f) < 1f)
        assertTrue(CamcorderEffect.entries.filter { CamcorderEffects.hasLevel(it) }.size == CamcorderEffect.entries.size - 1)
    }
}
