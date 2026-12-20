package io.github.erenkng.vhscam.settings

import io.github.erenkng.vhscam.core.look.AspectSetting
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CamcorderEffects
import io.github.erenkng.vhscam.core.look.CaptureMode
import io.github.erenkng.vhscam.core.look.FadeColor
import io.github.erenkng.vhscam.core.look.IntervalSetting
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.ShotKind
import io.github.erenkng.vhscam.core.look.TapeSpeed
import io.github.erenkng.vhscam.core.look.Tuning
import io.github.erenkng.vhscam.core.look.VhsAdjustments
import io.github.erenkng.vhscam.core.media.StopMotion
import io.github.erenkng.vhscam.core.osd.ClockStyle
import io.github.erenkng.vhscam.core.osd.DateOrder
import io.github.erenkng.vhscam.core.osd.StampColor

enum class FlashSetting { OFF, AUTO, ON }

enum class TimerSetting(val seconds: Int) { OFF(0), THREE(3), TEN(10) }

enum class VideoQuality { SD, HD, FHD }

enum class WhiteBalance { AUTO, DAYLIGHT, CLOUDY, INCANDESCENT, FLUORESCENT }

/** Everything the user can change. Defaults are the out-of-the-box experience. */
data class AppSettings(
    val mode: CaptureMode = CaptureMode.VIDEO,
    val frontCamera: Boolean = false,
    val photoLook: Look = Look.VHS,
    /** Look of videos; only looks with [Look.video]. */
    val videoLook: Look = Look.VHS,
    val tapeSpeed: TapeSpeed = TapeSpeed.SP,
    val vhs: VhsAdjustments = VhsAdjustments(),
    /** Strength of each look, 0..1, where 0.5 is the look as designed. VHS uses [vhs] wear. */
    val intensities: Map<Look, Float> = emptyMap(),
    /** Each look's own settings (see LookTunings); looks missing here are as designed. */
    val tunings: Map<Look, Tuning> = emptyMap(),
    /** Camcorder digital effect, used with the VHS look. */
    val effect: CamcorderEffect = CamcorderEffect.NONE,
    /** Each camcorder effect's own setting, 0..1 (see CamcorderEffects); missing ones are as designed. */
    val effectLevels: Map<CamcorderEffect, Float> = emptyMap(),
    /** Fade in when recording starts or resumes, fade out before it stops or pauses. */
    val fade: Boolean = false,
    val fadeColor: FadeColor = FadeColor.BLACK,
    /** Tapes start with a second of the VCR's blue screen. */
    val blueIntro: Boolean = true,
    val interval: IntervalSetting = IntervalSetting.OFF,
    /** What the shutter does in photo mode: one shot, a photobooth strip, a double exposure... */
    val shot: ShotKind = ShotKind.SINGLE,
    /** Stop-motion pictures a second, one of [StopMotion.RATES]. */
    val stopMotionRate: Int = StopMotion.DEFAULT_RATE,
    /** Keep the untouched photo so its look can be changed later. */
    val keepOriginals: Boolean = true,
    /** Single-use camera shots wait for the roll to be developed the next morning. */
    val disposableNextMorning: Boolean = true,
    val onboardingDone: Boolean = false,
    /** The newest release the "update ready" screen was shown for, so it shows once per release. */
    val updatePrompted: String = "",
    val aspect: AspectSetting = AspectSetting.RATIO_4_3,
    val videoQuality: VideoQuality = VideoQuality.HD,
    val flash: FlashSetting = FlashSetting.OFF,
    val timer: TimerSetting = TimerSetting.OFF,
    val grid: Boolean = false,
    val dateStamp: Boolean = true,
    val timeStamp: Boolean = true,
    val dateOrder: DateOrder = DateOrder.MONTH_DAY_YEAR,
    val clockStyle: ClockStyle = ClockStyle.H12,
    /** Offset of the camcorder clock from real time, or null to show the real date. */
    val clockOffsetMillis: Long? = null,
    /** The user's own words on the date stamp, e.g. "YAZ TATİLİ" (see StampText); empty for none. */
    val stampText: String = "",
    val stampColor: StampColor = StampColor.LOOK,
    val playOsd: Boolean = false,
    val counterOsd: Boolean = false,
    val microphone: Boolean = true,
    val tapeAudio: Boolean = true,
    val mirrorSelfies: Boolean = true,
    val shutterSound: Boolean = true,
    val haptics: Boolean = true,
    /** Wallpaper colours (Android 12+) instead of the app's jade. */
    val dynamicColor: Boolean = false,
    /** How many shots fit across the gallery; pinching changes it. */
    val galleryColumns: Int = GALLERY_COLUMNS_DEFAULT,
) {
    fun intensity(look: Look): Float = intensities[look] ?: DEFAULT_INTENSITY

    fun tuning(look: Look): Tuning = tunings[look] ?: Tuning()

    fun effectLevel(effect: CamcorderEffect): Float = effectLevels[effect] ?: CamcorderEffects.DEFAULT_LEVEL

    companion object {
        const val DEFAULT_INTENSITY = 0.5f
        const val GALLERY_COLUMNS_DEFAULT = 3
        val GALLERY_COLUMNS = 3..5
    }
}
