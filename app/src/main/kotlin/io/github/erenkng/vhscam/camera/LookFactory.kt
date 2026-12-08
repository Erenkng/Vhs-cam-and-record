package io.github.erenkng.vhscam.camera

import io.github.erenkng.vhscam.core.look.FilmStocks
import io.github.erenkng.vhscam.core.look.LensPresets
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.LookSetting
import io.github.erenkng.vhscam.core.look.PhotoLookPresets
import io.github.erenkng.vhscam.core.look.VhsAdjustments
import io.github.erenkng.vhscam.core.look.VhsPresets
import io.github.erenkng.vhscam.core.osd.CamcorderClock
import io.github.erenkng.vhscam.core.osd.DateStamp
import io.github.erenkng.vhscam.core.osd.StampText
import io.github.erenkng.vhscam.gl.LookSpec
import io.github.erenkng.vhscam.gl.OsdContent
import io.github.erenkng.vhscam.settings.AppSettings
import java.time.LocalDateTime
import java.time.ZoneId

/** Builds what the renderer needs from the user's settings. */
object LookFactory {

    /** The look in use: the photo look for photos (Pro too), the video look when filming. */
    fun activeLook(settings: AppSettings): Look =
        if (settings.mode.takesPhotos) settings.photoLook else settings.videoLook.takeIf { it.video } ?: Look.VHS

    fun spec(settings: AppSettings, look: Look, seed: Float): LookSpec {
        val intensity = settings.intensity(look)
        val tuning = settings.tuning(look)
        return when (look) {
            Look.VHS -> LookSpec.Vhs(
                params = VhsPresets.params(settings.tapeSpeed, settings.vhs),
                speed = settings.tapeSpeed,
                effect = settings.effect,
                effectLevel = settings.effectLevel(settings.effect),
            )
            Look.SUPER8 -> LookSpec.Super8(PhotoLookPresets.super8(intensity, tuning))
            Look.MINIDV -> LookSpec.MiniDv(PhotoLookPresets.miniDv(intensity, tuning))
            Look.NIGHTSHOT -> LookSpec.NightShot(PhotoLookPresets.nightShot(intensity, tuning))
            Look.CRT -> LookSpec.Crt(PhotoLookPresets.crt(intensity, tuning))
            Look.FILM -> LookSpec.Film(PhotoLookPresets.film(intensity, tuning), seed)
            Look.GOLD, Look.PORTRAIT, Look.CINE, Look.RED_GRAIN, Look.REDSCALE,
            Look.SILVER, Look.AEROCHROME, Look.CROSS, Look.SLIDE,
            ->
                LookSpec.FilmStock(look, FilmStocks.params(look, intensity, tuning))
            Look.DISPOSABLE -> LookSpec.Disposable(PhotoLookPresets.disposable(intensity, tuning))
            Look.POLAROID -> LookSpec.Polaroid(PhotoLookPresets.polaroid(intensity, tuning), seed)
            Look.CCD -> LookSpec.Ccd(PhotoLookPresets.ccd(intensity, tuning))
            Look.MAVICA -> LookSpec.Mavica(PhotoLookPresets.mavica(intensity, tuning))
            Look.GAMEBOY -> LookSpec.GameBoy(PhotoLookPresets.gameBoy(intensity, tuning))
            Look.WEBCAM -> LookSpec.Webcam(PhotoLookPresets.webcam(intensity, tuning))
            Look.FLIP -> LookSpec.FlipPhone(PhotoLookPresets.flipPhone(intensity, tuning))
            Look.THERMAL -> LookSpec.Thermal(PhotoLookPresets.thermal(intensity, tuning))
            Look.CCTV -> LookSpec.Cctv(PhotoLookPresets.cctv(intensity, tuning))
            Look.TOY -> LookSpec.Toy(PhotoLookPresets.toy(intensity, tuning), seed)
            Look.TINTYPE -> LookSpec.Tintype(PhotoLookPresets.tintype(intensity, tuning), seed)
            Look.HEAT -> LookSpec.Heat(PhotoLookPresets.heat(intensity, tuning))
            Look.GLITCH -> LookSpec.Glitch(PhotoLookPresets.glitch(intensity, tuning))
            Look.FISHEYE -> LookSpec.Fisheye(LensPresets.fisheye(intensity, tuning))
            Look.STARBURST -> LookSpec.Starburst(LensPresets.starburst(intensity, tuning))
            Look.PRISM -> LookSpec.Prism(LensPresets.prism(intensity, tuning))
            Look.KALEIDOSCOPE -> LookSpec.Kaleidoscope(LensPresets.kaleidoscope(intensity, tuning))
            Look.ANAGLYPH -> LookSpec.Anaglyph(LensPresets.anaglyph(intensity, tuning))
            Look.COLOR_FLASH -> LookSpec.ColorFlash(LensPresets.colorFlash(intensity, tuning))
        }
    }

    fun withTuning(settings: AppSettings, look: Look, setting: LookSetting, value: Float): AppSettings =
        settings.copy(tunings = settings.tunings + (look to settings.tuning(look).with(setting, value)))

    /** [look] as designed again: its strength, and its own settings (VHS: tape wear and fine tuning). */
    fun reset(settings: AppSettings, look: Look): AppSettings =
        if (look == Look.VHS) {
            settings.copy(vhs = VhsAdjustments())
        } else {
            settings.copy(
                intensities = settings.intensities + (look to AppSettings.DEFAULT_INTENSITY),
                tunings = settings.tunings - look,
            )
        }

    /** [look] is as designed: nothing to reset. */
    fun isDefault(settings: AppSettings, look: Look): Boolean =
        if (look == Look.VHS) {
            settings.vhs == VhsAdjustments()
        } else {
            settings.intensity(look) == AppSettings.DEFAULT_INTENSITY && settings.tuning(look).isDefault
        }

    /** Intensity slider value of a look; VHS uses tape wear instead. */
    fun intensity(settings: AppSettings, look: Look): Float =
        if (look == Look.VHS) settings.vhs.wear else settings.intensity(look)

    fun withIntensity(settings: AppSettings, look: Look, value: Float): AppSettings =
        if (look == Look.VHS) {
            settings.copy(vhs = settings.vhs.copy(wear = value))
        } else {
            settings.copy(intensities = settings.intensities + (look to value))
        }

    /** Landscape aspect of the photo look's crop. Video crops through the camera view port. */
    fun lookAspect(settings: AppSettings): Float? =
        if (settings.mode.takesPhotos) photoAspect(settings, settings.photoLook) else null

    fun photoAspect(settings: AppSettings, look: Look): Float = look.cropAspect ?: settings.aspect.ratio

    /** The camcorder clock: the real time or the date the user set it to. */
    fun clockTime(settings: AppSettings, nowMillis: Long = System.currentTimeMillis()): LocalDateTime =
        CamcorderClock(settings.clockOffsetMillis ?: 0L).now(nowMillis, ZoneId.systemDefault())

    /**
     * The on-screen displays of [look]: its date stamp, with the user's own words above it
     * (or alone, with the date stamp off), and a camcorder's or VCR's readouts.
     */
    fun osd(settings: AppSettings, look: Look, time: LocalDateTime, counterMillis: Long): OsdContent {
        val title = StampText.printed(settings.stampText)
        val color = settings.stampColor.argb
        val camcorderTime = if (settings.dateStamp && settings.timeStamp) DateStamp.vhsTime(time, settings.clockStyle) else null
        val camcorderDate = if (settings.dateStamp) DateStamp.vhsDate(time, settings.dateOrder) else null
        return when (look) {
            Look.VHS -> OsdContent(
                camcorderTime = camcorderTime,
                camcorderDate = camcorderDate,
                playIndicator = settings.playOsd,
                speedLabel = settings.tapeSpeed.name,
                counter = if (settings.counterOsd) DateStamp.tapeCounter(counterMillis) else null,
                title = title,
                stampColor = color,
            )
            // A camcorder burns its date in, like the VHS one.
            Look.NIGHTSHOT -> OsdContent(camcorderTime = camcorderTime, camcorderDate = camcorderDate, title = title, stampColor = color)
            // DV shows the tape's timecode while filming, and its data code (time, date) crisp on top.
            Look.MINIDV -> OsdContent(
                camcorderTime = camcorderTime,
                camcorderDate = camcorderDate,
                timecode = if (settings.mode.films) DateStamp.timecode(counterMillis) else null,
                title = title,
                stampColor = color,
            )
            Look.CCD -> OsdContent(
                digitalStamp = if (settings.dateStamp) DateStamp.ccdDate(time, settings.dateOrder) else null,
                title = title,
                stampColor = color,
            )
            // Film cameras of the time printed the date with an orange data back.
            Look.FILM, Look.GOLD, Look.PORTRAIT, Look.CINE, Look.RED_GRAIN, Look.REDSCALE, Look.DISPOSABLE,
            Look.SILVER, Look.AEROCHROME, Look.CROSS, Look.SLIDE, Look.COLOR_FLASH,
            -> OsdContent(
                filmStamp = if (settings.dateStamp) DateStamp.filmDate(time, settings.dateOrder) else null,
                title = title,
                stampColor = color,
            )
            // A security camera always stamps the time; the toggle only hides it. The title names the camera.
            Look.CCTV -> OsdContent(
                cctvStamp = if (settings.dateStamp) DateStamp.cctvStamp(time, settings.dateOrder) else null,
                title = title,
                stampColor = color,
            )
            // A heat camera shows its crosshair and its colour scale over the picture.
            Look.HEAT -> OsdContent(
                heatScale = PhotoLookPresets.heat(settings.intensity(look), settings.tuning(look))
                    .takeIf { it.hud }?.palette,
            )
            Look.SUPER8, Look.CRT, Look.POLAROID, Look.MAVICA, Look.GAMEBOY, Look.WEBCAM, Look.FLIP, Look.THERMAL,
            Look.TOY, Look.TINTYPE, Look.GLITCH, Look.FISHEYE, Look.STARBURST, Look.PRISM, Look.KALEIDOSCOPE,
            Look.ANAGLYPH,
            -> OsdContent()
        }
    }

    /** Looks that print a date stamp, and so the user's own words with it. */
    val stampLooks: Set<Look> = setOf(
        Look.VHS, Look.NIGHTSHOT, Look.MINIDV, Look.CCD, Look.CCTV, Look.FILM, Look.GOLD, Look.PORTRAIT, Look.CINE,
        Look.RED_GRAIN, Look.REDSCALE, Look.DISPOSABLE, Look.SILVER, Look.AEROCHROME, Look.CROSS, Look.SLIDE,
        Look.COLOR_FLASH,
    )
}
