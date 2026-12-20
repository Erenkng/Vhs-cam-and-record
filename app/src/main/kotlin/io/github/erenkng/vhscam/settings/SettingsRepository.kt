package io.github.erenkng.vhscam.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.erenkng.vhscam.core.look.AspectSetting
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CaptureMode
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.LookSetting
import io.github.erenkng.vhscam.core.look.LookTunings
import io.github.erenkng.vhscam.core.look.ShotKind
import io.github.erenkng.vhscam.core.look.TapeSpeed
import io.github.erenkng.vhscam.core.look.Tuning
import io.github.erenkng.vhscam.core.look.VhsAdjustments
import io.github.erenkng.vhscam.core.media.StopMotion
import io.github.erenkng.vhscam.core.osd.ClockStyle
import io.github.erenkng.vhscam.core.osd.DateOrder
import io.github.erenkng.vhscam.core.osd.StampText
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.settingsStore

    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }.distinctUntilChanged()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private object Keys {
        val mode = stringPreferencesKey("mode")
        val frontCamera = booleanPreferencesKey("front_camera")
        val photoLook = stringPreferencesKey("photo_look")
        val videoLook = stringPreferencesKey("video_look")
        val effect = stringPreferencesKey("effect")
        val fade = booleanPreferencesKey("fade")
        val fadeColor = stringPreferencesKey("fade_color")
        val blueIntro = booleanPreferencesKey("blue_intro")
        val interval = stringPreferencesKey("interval")
        val shot = stringPreferencesKey("shot")
        val stopMotionRate = intPreferencesKey("stop_motion_rate")

        /** v1.0's photobooth switch, read once to carry it over to [shot]. */
        val booth = booleanPreferencesKey("booth")
        val keepOriginals = booleanPreferencesKey("keep_originals")
        val disposableNextMorning = booleanPreferencesKey("disposable_next_morning")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val updatePrompted = stringPreferencesKey("update_prompted")
        val tapeSpeed = stringPreferencesKey("tape_speed")
        val wear = floatPreferencesKey("vhs_wear")
        val colorBleed = floatPreferencesKey("vhs_color_bleed")
        val noise = floatPreferencesKey("vhs_noise")
        val tracking = floatPreferencesKey("vhs_tracking")
        val jitter = floatPreferencesKey("vhs_jitter")
        val sharpen = floatPreferencesKey("vhs_sharpen")
        val headSwitch = floatPreferencesKey("vhs_head_switch")
        val scanlines = floatPreferencesKey("vhs_scanlines")
        val vignette = floatPreferencesKey("vhs_vignette")
        val aspect = stringPreferencesKey("aspect")
        val videoQuality = stringPreferencesKey("video_quality")
        val flash = stringPreferencesKey("flash")
        val timer = stringPreferencesKey("timer")
        val grid = booleanPreferencesKey("grid")
        val dateStamp = booleanPreferencesKey("date_stamp")
        val timeStamp = booleanPreferencesKey("time_stamp")
        val dateOrder = stringPreferencesKey("date_order")
        val clockStyle = stringPreferencesKey("clock_style")
        val clockOffset = longPreferencesKey("clock_offset")
        val stampText = stringPreferencesKey("stamp_text")
        val stampColor = stringPreferencesKey("stamp_color")
        val playOsd = booleanPreferencesKey("play_osd")
        val counterOsd = booleanPreferencesKey("counter_osd")
        val microphone = booleanPreferencesKey("microphone")
        val tapeAudio = booleanPreferencesKey("tape_audio")
        val mirrorSelfies = booleanPreferencesKey("mirror_selfies")
        val shutterSound = booleanPreferencesKey("shutter_sound")
        val haptics = booleanPreferencesKey("haptics")
        // A new key in 1.3: the app turned jade, so the wallpaper colours left on by
        // default before are off again until turned on.
        val dynamicColor = booleanPreferencesKey("wallpaper_colors")
        val galleryColumns = intPreferencesKey("gallery_columns")

        /** Each look's strength, e.g. "film_intensity" (the names v1.0 already used). */
        fun intensity(look: Look) = floatPreferencesKey("${look.name.lowercase()}_intensity")

        /** A camcorder effect's own setting, e.g. "effect_level_mosaic". */
        fun effectLevel(effect: CamcorderEffect) = floatPreferencesKey("effect_level_${effect.name.lowercase()}")

        /** One of a look's own settings, e.g. "tune_silver_bw_filter". */
        fun tuning(look: Look, setting: LookSetting) =
            floatPreferencesKey("tune_${look.name.lowercase()}_${setting.name.lowercase()}")
    }

    private inline fun <reified E : Enum<E>> Preferences.enum(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        val dv = d.vhs
        return AppSettings(
            mode = enum(Keys.mode, d.mode),
            frontCamera = this[Keys.frontCamera] ?: d.frontCamera,
            photoLook = enum(Keys.photoLook, d.photoLook),
            videoLook = enum(Keys.videoLook, d.videoLook).takeIf { it.video } ?: d.videoLook,
            intensities = Look.entries.mapNotNull { look -> this[Keys.intensity(look)]?.let { look to it } }.toMap(),
            tunings = Look.entries.mapNotNull { look ->
                val values = LookTunings.settings(look).mapNotNull { setting ->
                    this[Keys.tuning(look, setting)]?.let { setting to setting.valid(it) }
                }.toMap()
                if (values.isEmpty()) null else look to Tuning(values)
            }.toMap(),
            effect = enum(Keys.effect, d.effect),
            effectLevels = CamcorderEffect.entries.mapNotNull { effect ->
                this[Keys.effectLevel(effect)]?.let { effect to it.coerceIn(0f, 1f) }
            }.toMap(),
            fade = this[Keys.fade] ?: d.fade,
            fadeColor = enum(Keys.fadeColor, d.fadeColor),
            blueIntro = this[Keys.blueIntro] ?: d.blueIntro,
            interval = enum(Keys.interval, d.interval),
            shot = this[Keys.shot]?.let { name -> ShotKind.entries.firstOrNull { it.name == name } }
                ?: if (this[Keys.booth] == true) ShotKind.BOOTH else d.shot,
            stopMotionRate = StopMotion.valid(this[Keys.stopMotionRate]),
            keepOriginals = this[Keys.keepOriginals] ?: d.keepOriginals,
            disposableNextMorning = this[Keys.disposableNextMorning] ?: d.disposableNextMorning,
            onboardingDone = this[Keys.onboardingDone] ?: d.onboardingDone,
            updatePrompted = this[Keys.updatePrompted] ?: d.updatePrompted,
            tapeSpeed = enum(Keys.tapeSpeed, d.tapeSpeed),
            vhs = VhsAdjustments(
                wear = this[Keys.wear] ?: dv.wear,
                colorBleed = this[Keys.colorBleed] ?: dv.colorBleed,
                noise = this[Keys.noise] ?: dv.noise,
                tracking = this[Keys.tracking] ?: dv.tracking,
                jitter = this[Keys.jitter] ?: dv.jitter,
                sharpen = this[Keys.sharpen] ?: dv.sharpen,
                headSwitch = this[Keys.headSwitch] ?: dv.headSwitch,
                scanlines = this[Keys.scanlines] ?: dv.scanlines,
                vignette = this[Keys.vignette] ?: dv.vignette,
            ),
            aspect = enum(Keys.aspect, d.aspect),
            videoQuality = enum(Keys.videoQuality, d.videoQuality),
            flash = enum(Keys.flash, d.flash),
            timer = enum(Keys.timer, d.timer),
            grid = this[Keys.grid] ?: d.grid,
            dateStamp = this[Keys.dateStamp] ?: d.dateStamp,
            timeStamp = this[Keys.timeStamp] ?: d.timeStamp,
            dateOrder = enum(Keys.dateOrder, d.dateOrder),
            clockStyle = enum(Keys.clockStyle, d.clockStyle),
            clockOffsetMillis = this[Keys.clockOffset],
            stampText = StampText.typed(this[Keys.stampText] ?: d.stampText),
            stampColor = enum(Keys.stampColor, d.stampColor),
            playOsd = this[Keys.playOsd] ?: d.playOsd,
            counterOsd = this[Keys.counterOsd] ?: d.counterOsd,
            microphone = this[Keys.microphone] ?: d.microphone,
            tapeAudio = this[Keys.tapeAudio] ?: d.tapeAudio,
            mirrorSelfies = this[Keys.mirrorSelfies] ?: d.mirrorSelfies,
            shutterSound = this[Keys.shutterSound] ?: d.shutterSound,
            haptics = this[Keys.haptics] ?: d.haptics,
            dynamicColor = this[Keys.dynamicColor] ?: d.dynamicColor,
            galleryColumns = (this[Keys.galleryColumns] ?: d.galleryColumns).coerceIn(AppSettings.GALLERY_COLUMNS),
        )
    }

    private fun MutablePreferences.write(s: AppSettings) {
        this[Keys.mode] = s.mode.name
        this[Keys.frontCamera] = s.frontCamera
        this[Keys.photoLook] = s.photoLook.name
        this[Keys.videoLook] = s.videoLook.name
        s.intensities.forEach { (look, value) -> this[Keys.intensity(look)] = value }
        for (look in Look.entries) {
            val values = s.tuning(look).values
            for (setting in LookTunings.settings(look)) {
                val key = Keys.tuning(look, setting)
                val value = values[setting]
                // Settings left at their default aren't stored, so a reset clears them.
                if (value != null && value != setting.default) this[key] = value else remove(key)
            }
        }
        this[Keys.effect] = s.effect.name
        for (effect in CamcorderEffect.entries) {
            val level = s.effectLevels[effect]
            if (level != null) this[Keys.effectLevel(effect)] = level else remove(Keys.effectLevel(effect))
        }
        this[Keys.fade] = s.fade
        this[Keys.fadeColor] = s.fadeColor.name
        this[Keys.blueIntro] = s.blueIntro
        this[Keys.interval] = s.interval.name
        this[Keys.shot] = s.shot.name
        this[Keys.stopMotionRate] = s.stopMotionRate
        remove(Keys.booth)
        this[Keys.keepOriginals] = s.keepOriginals
        this[Keys.disposableNextMorning] = s.disposableNextMorning
        this[Keys.onboardingDone] = s.onboardingDone
        this[Keys.updatePrompted] = s.updatePrompted
        this[Keys.tapeSpeed] = s.tapeSpeed.name
        this[Keys.wear] = s.vhs.wear
        this[Keys.colorBleed] = s.vhs.colorBleed
        this[Keys.noise] = s.vhs.noise
        this[Keys.tracking] = s.vhs.tracking
        this[Keys.jitter] = s.vhs.jitter
        this[Keys.sharpen] = s.vhs.sharpen
        this[Keys.headSwitch] = s.vhs.headSwitch
        this[Keys.scanlines] = s.vhs.scanlines
        this[Keys.vignette] = s.vhs.vignette
        this[Keys.aspect] = s.aspect.name
        this[Keys.videoQuality] = s.videoQuality.name
        this[Keys.flash] = s.flash.name
        this[Keys.timer] = s.timer.name
        this[Keys.grid] = s.grid
        this[Keys.dateStamp] = s.dateStamp
        this[Keys.timeStamp] = s.timeStamp
        this[Keys.dateOrder] = s.dateOrder.name
        this[Keys.clockStyle] = s.clockStyle.name
        val offset = s.clockOffsetMillis
        if (offset != null) this[Keys.clockOffset] = offset else remove(Keys.clockOffset)
        val stampText = StampText.typed(s.stampText)
        if (stampText.isNotEmpty()) this[Keys.stampText] = stampText else remove(Keys.stampText)
        this[Keys.stampColor] = s.stampColor.name
        this[Keys.playOsd] = s.playOsd
        this[Keys.counterOsd] = s.counterOsd
        this[Keys.microphone] = s.microphone
        this[Keys.tapeAudio] = s.tapeAudio
        this[Keys.mirrorSelfies] = s.mirrorSelfies
        this[Keys.shutterSound] = s.shutterSound
        this[Keys.haptics] = s.haptics
        this[Keys.dynamicColor] = s.dynamicColor
        this[Keys.galleryColumns] = s.galleryColumns.coerceIn(AppSettings.GALLERY_COLUMNS)
    }
}
