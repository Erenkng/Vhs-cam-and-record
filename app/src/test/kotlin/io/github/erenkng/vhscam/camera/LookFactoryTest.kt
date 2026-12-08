package io.github.erenkng.vhscam.camera

import io.github.erenkng.vhscam.core.look.AspectSetting
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CaptureMode
import io.github.erenkng.vhscam.core.look.HeatParams
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.LookSetting
import io.github.erenkng.vhscam.core.look.VhsAdjustments
import io.github.erenkng.vhscam.core.osd.StampColor
import io.github.erenkng.vhscam.gl.LookSpec
import io.github.erenkng.vhscam.gl.VhsSurfaceProcessor
import io.github.erenkng.vhscam.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class LookFactoryTest {

    @Test
    fun filmingUsesTheVideoLook() {
        val settings = AppSettings(mode = CaptureMode.VIDEO, photoLook = Look.FILM)
        assertEquals(Look.VHS, LookFactory.activeLook(settings))
        assertTrue(LookFactory.spec(settings, LookFactory.activeLook(settings), 0.5f) is LookSpec.Vhs)
        assertNull(LookFactory.lookAspect(settings))

        val cctv = settings.copy(mode = CaptureMode.DUAL, videoLook = Look.CCTV)
        assertEquals(Look.CCTV, LookFactory.activeLook(cctv))
        // A look that can't record falls back to VHS.
        assertEquals(Look.VHS, LookFactory.activeLook(settings.copy(videoLook = Look.POLAROID)))
    }

    @Test
    fun intensityRoundTrips() {
        Look.entries.forEach { look ->
            val changed = LookFactory.withIntensity(AppSettings(), look, 0.8f)
            assertEquals(0.8f, LookFactory.intensity(changed, look), 1e-6f)
        }
    }

    @Test
    fun eachLooksOwnSettingsReachTheRenderer() {
        val super8 = LookFactory.withTuning(AppSettings(), Look.SUPER8, LookSetting.SUPER8_SPEED, 1f)
        assertEquals(24, LookFactory.spec(super8, Look.SUPER8, 0.5f).pictureRate)
        assertEquals(18, LookFactory.spec(AppSettings(), Look.SUPER8, 0.5f).pictureRate)

        val cctv = LookFactory.withTuning(AppSettings(), Look.CCTV, LookSetting.CCTV_RATE, 2f)
        assertEquals(1, LookFactory.spec(cctv, Look.CCTV, 0.5f).holdFrames)
        assertEquals(6, LookFactory.spec(AppSettings(), Look.CCTV, 0.5f).holdFrames)
        val webcam = LookFactory.withTuning(AppSettings(), Look.WEBCAM, LookSetting.WEBCAM_RATE, 1f)
        assertEquals(1, LookFactory.spec(webcam, Look.WEBCAM, 0.5f).holdFrames)

        val redFilter = LookFactory.withTuning(AppSettings(), Look.SILVER, LookSetting.BW_FILTER, 2f)
        val silver = LookFactory.spec(redFilter, Look.SILVER, 0.5f) as LookSpec.FilmStock
        assertNotEquals((LookFactory.spec(AppSettings(), Look.SILVER, 0.5f) as LookSpec.FilmStock).params.matrix, silver.params.matrix)

        // Settings stay with their look.
        assertEquals(18, LookFactory.spec(cctv, Look.SUPER8, 0.5f).pictureRate)
    }

    @Test
    fun camcorderEffectSettingsReachTheRenderer() {
        val strobe = AppSettings(effect = CamcorderEffect.STROBE, effectLevels = mapOf(CamcorderEffect.STROBE to 1f))
        val spec = LookFactory.spec(strobe, Look.VHS, 0.5f) as LookSpec.Vhs
        assertEquals(1f, spec.effectLevel)
        // 15 pictures a second instead of the designed 7.5.
        assertEquals(2, spec.holdFrames)
        assertEquals(4, LookFactory.spec(AppSettings(effect = CamcorderEffect.STROBE), Look.VHS, 0.5f).holdFrames)
        // Each effect keeps its own setting.
        val mosaic = strobe.copy(effect = CamcorderEffect.MOSAIC)
        assertEquals(0.5f, (LookFactory.spec(mosaic, Look.VHS, 0.5f) as LookSpec.Vhs).effectLevel)
    }

    @Test
    fun resetBringsTheLookBackAsDesigned() {
        val tuned = LookFactory.withIntensity(
            LookFactory.withTuning(AppSettings(), Look.GAMEBOY, LookSetting.PALETTE, 2f),
            Look.GAMEBOY,
            0.9f,
        )
        assertFalse(LookFactory.isDefault(tuned, Look.GAMEBOY))
        assertTrue(LookFactory.isDefault(tuned, Look.FILM))
        val reset = LookFactory.reset(tuned, Look.GAMEBOY)
        assertTrue(LookFactory.isDefault(reset, Look.GAMEBOY))
        assertEquals(AppSettings.DEFAULT_INTENSITY, reset.intensity(Look.GAMEBOY))

        val worn = AppSettings().copy(vhs = VhsAdjustments(wear = 0.9f, tracking = 2f))
        assertFalse(LookFactory.isDefault(worn, Look.VHS))
        assertEquals(VhsAdjustments(), LookFactory.reset(worn, Look.VHS).vhs)
    }

    @Test
    fun photoLooksBringTheirOwnAspect() {
        assertEquals(1.5f, LookFactory.lookAspect(AppSettings(mode = CaptureMode.PHOTO, photoLook = Look.FILM)))
        assertEquals(1f, LookFactory.lookAspect(AppSettings(mode = CaptureMode.PHOTO, photoLook = Look.POLAROID)))
        val vhsWide = AppSettings(mode = CaptureMode.PHOTO, photoLook = Look.VHS, aspect = AspectSetting.RATIO_16_9)
        assertEquals(16f / 9f, LookFactory.lookAspect(vhsWide)!!, 1e-4f)
    }

    @Test
    fun osdFollowsTheToggles() {
        val time = LocalDateTime.of(1997, 1, 1, 0, 5)
        val dateOnly = LookFactory.osd(AppSettings(timeStamp = false), Look.VHS, time, 0L)
        assertNull(dateOnly.camcorderTime)
        assertEquals("JAN.01 1997", dateOnly.camcorderDate)

        val off = LookFactory.osd(AppSettings(dateStamp = false), Look.FILM, time, 0L)
        assertNull(off.filmStamp)

        val counter = LookFactory.osd(AppSettings(counterOsd = true), Look.VHS, time, 65_000L)
        assertEquals("0:01:05", counter.counter)

        val cctv = LookFactory.osd(AppSettings(), Look.CCTV, time, 0L)
        assertEquals("01-01-1997 00:05:00", cctv.cctvStamp)
    }

    @Test
    fun ownWordsGoWithTheDateStamp() {
        val time = LocalDateTime.of(1998, 6, 14, 15, 42)
        val words = AppSettings(stampText = "  YAZ  TATİLİ ", stampColor = StampColor.YELLOW)
        val vhs = LookFactory.osd(words, Look.VHS, time, 0L)
        assertEquals("YAZ TATİLİ", vhs.title)
        assertEquals(StampColor.YELLOW.argb, vhs.stampColor)
        assertNotNull(vhs.camcorderDate)

        // With the date stamp off, the words stand alone.
        val alone = LookFactory.osd(words.copy(dateStamp = false), Look.FILM, time, 0L)
        assertEquals("YAZ TATİLİ", alone.title)
        assertNull(alone.filmStamp)

        // Looks whose cameras printed nothing print no words either.
        assertNull(LookFactory.osd(words, Look.POLAROID, time, 0L).title)
        assertTrue(LookFactory.stampLooks.none { it == Look.SUPER8 || it == Look.THERMAL })
        // Each look's own colour unless one is picked; nothing typed, no title.
        assertNull(LookFactory.osd(AppSettings(), Look.CCD, time, 0L).stampColor)
        assertNull(LookFactory.osd(AppSettings(stampText = "   "), Look.CCTV, time, 0L).title)
    }

    @Test
    fun wordsPrintOnExactlyTheStampLooks() {
        val time = LocalDateTime.of(1998, 6, 14, 15, 42)
        val words = AppSettings(stampText = "YAZ")
        for (look in Look.entries) {
            assertEquals("$look", look in LookFactory.stampLooks, LookFactory.osd(words, look, time, 0L).title != null)
        }
        // The gel flash was shot on a film camera with a data back.
        assertNotNull(LookFactory.osd(AppSettings(), Look.COLOR_FLASH, time, 0L).filmStamp)
    }

    @Test
    fun heatCameraSettingsReachTheRendererAndReadout() {
        val time = LocalDateTime.of(1998, 6, 14, 15, 42)
        assertEquals(9, LookFactory.spec(AppSettings(), Look.HEAT, 0.5f).pictureRate)
        val smooth = LookFactory.withTuning(AppSettings(), Look.HEAT, LookSetting.HEAT_RATE, 1f)
        assertEquals(30, LookFactory.spec(smooth, Look.HEAT, 0.5f).pictureRate)

        val rainbow = LookFactory.withTuning(AppSettings(), Look.HEAT, LookSetting.HEAT_PALETTE, 1f)
        assertEquals(HeatParams.PALETTES[1], LookFactory.osd(rainbow, Look.HEAT, time, 0L).heatScale)
        val noReadout = LookFactory.withTuning(AppSettings(), Look.HEAT, LookSetting.HUD, 0f)
        assertNull(LookFactory.osd(noReadout, Look.HEAT, time, 0L).heatScale)
        assertNull(LookFactory.osd(AppSettings(), Look.FISHEYE, time, 0L).heatScale)
    }

    @Test
    fun filmLooksGetTheirShotsSeed() {
        assertEquals(0.3f, (LookFactory.spec(AppSettings(), Look.TOY, 0.3f) as LookSpec.Toy).seed, 0f)
        assertEquals(0.7f, (LookFactory.spec(AppSettings(), Look.TINTYPE, 0.7f) as LookSpec.Tintype).seed, 0f)
        val eight = LookFactory.withTuning(AppSettings(), Look.STARBURST, LookSetting.STAR_POINTS, 2f)
        assertEquals(8, (LookFactory.spec(eight, Look.STARBURST, 0.5f) as LookSpec.Starburst).params.points)
    }

    @Test
    fun centreCropKeepsTheMiddle() {
        // 3:2 is wider than 4:3: full width, 8/9 of the height.
        val wide = VhsSurfaceProcessor.centreCrop(4f / 3f, 3f / 2f)!!
        assertEquals(1f, wide.a, 1e-4f)
        assertEquals(0f, wide.e, 1e-4f)
        assertEquals(8f / 9f, wide.d, 1e-4f)
        assertEquals((1f - 8f / 9f) / 2f, wide.f, 1e-4f)

        // A square out of 4:3: full height, the middle 3/4 of the width.
        val square = VhsSurfaceProcessor.centreCrop(4f / 3f, 1f)!!
        assertEquals(0.75f, square.a, 1e-4f)
        assertEquals(0.125f, square.e, 1e-4f)
        assertEquals(1f, square.d, 1e-4f)
        assertEquals(0f, square.f, 1e-4f)

        assertNull(VhsSurfaceProcessor.centreCrop(1f, 1f))
    }
}
