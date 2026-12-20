package io.github.erenkng.vhscam.ui

import io.github.erenkng.vhscam.ui.camera.QuickControls
import androidx.compose.ui.Alignment
import io.github.erenkng.vhscam.ui.camera.ZoomRuler
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.camera.CameraCapabilities
import io.github.erenkng.vhscam.camera.LookFactory
import io.github.erenkng.vhscam.camera.ExposureInfo
import io.github.erenkng.vhscam.camera.ZoomInfo
import io.github.erenkng.vhscam.core.exposure.Exposure
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CaptureMode
import io.github.erenkng.vhscam.core.look.IntervalSetting
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.LookCategory
import io.github.erenkng.vhscam.core.look.LookSetting
import io.github.erenkng.vhscam.core.look.ShotKind
import io.github.erenkng.vhscam.core.osd.ClockStyle
import io.github.erenkng.vhscam.core.osd.DateOrder
import io.github.erenkng.vhscam.core.osd.DateStamp
import io.github.erenkng.vhscam.core.osd.StampColor
import io.github.erenkng.vhscam.gl.OsdPainter
import io.github.erenkng.vhscam.media.CapturedMedia
import io.github.erenkng.vhscam.media.LabRoll
import io.github.erenkng.vhscam.media.ReelState
import io.github.erenkng.vhscam.media.RollState
import io.github.erenkng.vhscam.settings.AppSettings
import io.github.erenkng.vhscam.ui.camera.BoothUi
import io.github.erenkng.vhscam.ui.camera.CameraActions
import io.github.erenkng.vhscam.ui.camera.CameraContent
import io.github.erenkng.vhscam.ui.camera.CameraUiState
import io.github.erenkng.vhscam.ui.camera.EffectsSheetContent
import io.github.erenkng.vhscam.ui.camera.FocusStatus
import io.github.erenkng.vhscam.ui.camera.FocusUi
import io.github.erenkng.vhscam.ui.camera.IntervalUi
import io.github.erenkng.vhscam.ui.camera.LookBrowserContent
import io.github.erenkng.vhscam.ui.camera.LookBrowserExtra
import io.github.erenkng.vhscam.ui.camera.LookSettingsControls
import io.github.erenkng.vhscam.ui.camera.ProSetting
import io.github.erenkng.vhscam.ui.camera.RecordingUi
import io.github.erenkng.vhscam.ui.camera.RollContent
import io.github.erenkng.vhscam.ui.gallery.GalleryContent
import io.github.erenkng.vhscam.ui.onboarding.OnboardingContent
import io.github.erenkng.vhscam.ui.permission.PermissionContent
import io.github.erenkng.vhscam.ui.restyle.RestyleContent
import io.github.erenkng.vhscam.ui.restyle.RestyleUiState
import io.github.erenkng.vhscam.ui.settings.SettingsContent
import io.github.erenkng.vhscam.ui.theme.VhsCamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the screens on the JVM with Robolectric. `./gradlew :app:recordRoborazziDebug`
 * writes the PNGs to app/build/outputs/roborazzi.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val settings = AppSettings(dynamicColor = false)

    private fun capture(name: String, content: @Composable () -> Unit) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent(content)
        composeRule.mainClock.advanceTimeBy(1_200)
        composeRule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test
    fun onboardingTape() = capture("12_onboarding_1") { Onboarding(page = 0) }

    @Test
    fun onboardingLooks() = capture("13_onboarding_2") { Onboarding(page = 1) }

    @Test
    fun onboardingEffects() = capture("14_onboarding_3") { Onboarding(page = 2) }

    @Test
    fun onboardingShare() = capture("15_onboarding_4") { Onboarding(page = 3) }

    @Composable
    private fun Onboarding(page: Int) {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            OnboardingContent(onDone = {}, initialPage = page)
        }
    }

    @Test
    fun permission() = capture("01_permission") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            PermissionContent(denied = false, onRequest = {}, onOpenSettings = {})
        }
    }

    @Test
    fun cameraRecordingVhs() = capture("02_camera_vhs_recording") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.VIDEO, grid = true),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 1f, min = 0.6f, max = 10f),
                exposure = ExposureInfo(index = 2, min = -12, max = 12, step = 1f / 6f),
                capabilities = CameraCapabilities(hasFlash = true, minFocusDiopters = 10f),
                recording = RecordingUi.Active(elapsedMillis = 83_000, paused = false),
                focus = FocusUi(x = 420f, y = 760f, status = FocusStatus.FOCUSED, locked = true, id = 1),
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraPhotoFilm() = capture("03_camera_photo_film") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.FILM),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 2f, min = 1f, max = 8f),
                capabilities = CameraCapabilities(hasFlash = true),
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraEffects() = capture("07_camera_vhs_effects") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(
                    mode = CaptureMode.VIDEO,
                    effect = CamcorderEffect.NIGHT_VISION,
                    fade = true,
                    interval = IntervalSetting.S10,
                ),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 5f, min = 1f, max = 5f),
                digitalZoom = 3f,
                capabilities = CameraCapabilities(hasFlash = true, dualCamera = true),
                recording = RecordingUi.Active(elapsedMillis = 14_000, paused = true),
                interval = IntervalUi(nextInSeconds = 7),
            ),
            actions = CameraActions(),
            effectRowOpen = true,
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraPro() = capture("11_camera_pro") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PRO, photoLook = Look.FILM),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 1f, min = 0.6f, max = 10f),
                exposure = ExposureInfo(index = 0, min = -12, max = 12, step = 1f / 6f),
                capabilities = CameraCapabilities(
                    hasFlash = true,
                    minFocusDiopters = 10f,
                    isoRange = 50..3200,
                    exposureTimeRange = 100_000L..1_000_000_000L,
                ),
                iso = 400,
                meter = Exposure(iso = 320, timeNanos = 16_666_666L),
                manualFocus = 1f,
            ),
            actions = CameraActions(),
            proSetting = ProSetting.ISO,
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraBooth() = capture("08_camera_booth") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.GAMEBOY, shot = ShotKind.BOOTH),
                settingsLoaded = true,
                signal = true,
                capabilities = CameraCapabilities(hasFlash = true),
                booth = BoothUi(shot = 2, total = 4),
                countdown = 2,
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraNoSignal() = capture("09_camera_no_signal") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.VIDEO, videoLook = Look.CCTV),
                settingsLoaded = true,
                signal = false,
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun effectsSheet() = capture("06_effects_sheet") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                EffectsSheetContent(
                    state = CameraUiState(
                        settings = settings.copy(mode = CaptureMode.VIDEO, playOsd = true),
                        settingsLoaded = true,
                        capabilities = CameraCapabilities(hasFlash = true, minFocusDiopters = 10f),
                        manualFocus = 2.5f,
                    ),
                    actions = CameraActions(),
                )
            }
        }
    }

    /** The whole sheet, so the on-screen display section with the user's own words shows too. */
    @Test
    @Config(qualifiers = "w411dp-h2600dp-xxhdpi")
    fun effectsSheetStamp() = capture("26_effects_sheet_stamp") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                EffectsSheetContent(
                    state = CameraUiState(
                        settings = settings.copy(mode = CaptureMode.VIDEO, stampText = "YAZ TATİLİ '98", stampColor = StampColor.YELLOW),
                        settingsLoaded = true,
                        capabilities = CameraCapabilities(hasFlash = true, minFocusDiopters = 10f),
                    ),
                    actions = CameraActions(),
                )
            }
        }
    }

    /** Each look's date stamp with the user's own words, as the OSD painter draws them. */
    @Test
    @Config(qualifiers = "w411dp-h1500dp-xxhdpi")
    fun stamps() = capture("27_stamps") {
        val frames = remember { stampFrames() }
        Column(
            modifier = Modifier.background(Color.Black).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            frames.forEach { frame ->
                Image(frame.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    @Test
    fun lookSettingsSuper8() = capture("22_look_settings_super8") {
        LookSettingsSheet(
            Look.SUPER8,
            settings
                .let { LookFactory.withTuning(it, Look.SUPER8, LookSetting.SUPER8_SPEED, 1f) }
                .let { LookFactory.withTuning(it, Look.SUPER8, LookSetting.DUST, 0.8f) },
        )
    }

    @Test
    fun lookSettingsGameBoy() = capture("23_look_settings_8bit") {
        LookSettingsSheet(Look.GAMEBOY, LookFactory.withTuning(settings, Look.GAMEBOY, LookSetting.PALETTE, 1f))
    }

    @Test
    fun lookSettingsSilver() = capture("24_look_settings_silver") {
        LookSettingsSheet(Look.SILVER, LookFactory.withTuning(settings, Look.SILVER, LookSetting.BW_FILTER, 2f))
    }

    @Test
    fun lookSettingsHeat() = capture("29_look_settings_heat") {
        LookSettingsSheet(Look.HEAT, LookFactory.withTuning(settings, Look.HEAT, LookSetting.HEAT_PALETTE, 1f))
    }

    @Test
    fun lookSettingsColorFlash() = capture("30_look_settings_color_flash") {
        LookSettingsSheet(Look.COLOR_FLASH, LookFactory.withTuning(settings, Look.COLOR_FLASH, LookSetting.GEL, 2f))
    }

    @Test
    fun lookSettingsAnaglyph() = capture("31_look_settings_3d") {
        LookSettingsSheet(
            Look.ANAGLYPH,
            settings
                .let { LookFactory.withTuning(it, Look.ANAGLYPH, LookSetting.GLASSES, 2f) }
                .let { LookFactory.withTuning(it, Look.ANAGLYPH, LookSetting.HALFTONE, 1f) },
        )
    }

    @Test
    fun zoomRuler() = capture("32_zoom_ruler") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Box(Modifier.fillMaxSize().background(Color(0xFF203020)), contentAlignment = Alignment.Center) {
                ZoomRuler(
                    ratio = 2.4f,
                    min = 0.6f,
                    max = 20f,
                    marks = listOf(0.6f, 1f, 2f, 5f),
                    rotation = 0f,
                    onZoom = {},
                    onClose = {},
                )
            }
        }
    }

    @Test
    fun quickControls() = capture("33_quick_controls") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Box(Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
                QuickControls(
                    state = CameraUiState(
                        settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.VHS, shot = ShotKind.DOUBLE),
                        settingsLoaded = true,
                    ),
                    actions = CameraActions(),
                    rotation = 0f,
                    effectRowOpen = false,
                    onToggleEffectRow = {},
                    onOpenLookSettings = {},
                )
            }
        }
    }

    @Composable
    private fun LookSettingsSheet(look: Look, settings: AppSettings) {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                LookSettingsControls(
                    look = look,
                    settings = settings,
                    onChange = {},
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                )
            }
        }
    }

    @Test
    fun lookBrowser() = capture("16_look_browser") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                LookBrowserContent(
                    options = Look.entries,
                    selected = Look.RED_GRAIN,
                    onSelect = {},
                    extras = listOf(
                        LookBrowserExtra(
                            category = LookCategory.FILM,
                            image = R.drawable.onboarding_double,
                            label = R.string.shot_double,
                            description = R.string.look_desc_double,
                            icon = R.drawable.ic_join,
                        ) {},
                    ),
                )
            }
        }
    }

    @Test
    fun lookBrowserLenses() = capture("28_look_browser_lenses") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                LookBrowserContent(
                    options = Look.entries.filter { it.category == LookCategory.LENS },
                    selected = Look.STARBURST,
                    onSelect = {},
                )
            }
        }
    }

    @Test
    fun cameraFilmStock() = capture("17_camera_film_stock") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.CINE),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 10f, min = 0.6f, max = 10f),
                // Digital zoom works in every look now, with a chip to undo it.
                digitalZoom = 2.4f,
                capabilities = CameraCapabilities(hasFlash = true),
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun rollSheet() = capture("18_roll_sheet") {
        val now = 1_793_000_000_000L
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
                RollContent(
                    roll = RollState(inCamera = 12, atLab = listOf(LabRoll("roll_1", 27, now + 86_400_000L))),
                    nextMorning = true,
                    onSend = {},
                    onDevelopNow = {},
                    onNextMorning = {},
                    nowMillis = now,
                )
            }
        }
    }

    @Test
    fun cameraDisposableRoll() = capture("19_camera_disposable_roll") {
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.DISPOSABLE),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 1f, min = 1f, max = 8f),
                capabilities = CameraCapabilities(hasFlash = true),
                roll = RollState(inCamera = 3),
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraDoubleExposure() = capture("20_camera_double_exposure") {
        val first = remember { fakePortrait() }
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.FILM, shot = ShotKind.DOUBLE),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 1f, min = 0.6f, max = 8f),
                capabilities = CameraCapabilities(hasFlash = true),
                ghost = first,
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun cameraStopMotion() = capture("21_camera_stop_motion") {
        val last = remember { fakeEarlierScene() }
        CameraContent(
            state = CameraUiState(
                settings = settings.copy(mode = CaptureMode.PHOTO, photoLook = Look.SUPER8, shot = ShotKind.STOP_MOTION),
                settingsLoaded = true,
                signal = true,
                zoom = ZoomInfo(ratio = 1f, min = 0.6f, max = 8f),
                capabilities = CameraCapabilities(hasFlash = true),
                reel = ReelState(frames = 18, onion = last),
            ),
            actions = CameraActions(),
            viewfinder = { FakeScene(it) },
        )
    }

    @Test
    fun gallery() = capture("04_gallery") {
        VhsCamTheme(darkTheme = false, dynamicColor = false) {
            GalleryContent(
                items = List(9) { i ->
                    CapturedMedia(
                        uri = Uri.parse("content://media/external/$i"),
                        isVideo = i % 3 == 0,
                        displayName = "VHS_$i",
                        dateTakenMillis = 0L,
                        durationMillis = 12_000L * (i + 1),
                        width = 640,
                        height = 480,
                    )
                },
                onBack = {},
                onOpen = {},
                thumbnail = { item, modifier ->
                    val hue = (item.displayName.hashCode() and 0xff) / 255f
                    Box(modifier.background(Brush.linearGradient(listOf(Color.hsv(hue * 360f, 0.5f, 0.8f), Color(0xFF331A00)))))
                },
            )
        }
    }

    @Test
    fun gallerySelecting() = capture("25_gallery_selecting") {
        VhsCamTheme(darkTheme = true, dynamicColor = false) {
            GalleryContent(
                items = List(16) { i ->
                    CapturedMedia(
                        uri = Uri.parse("content://media/external/$i"),
                        isVideo = i % 4 == 0,
                        displayName = "VHS_$i",
                        dateTakenMillis = 0L,
                        durationMillis = 9_000L * (i + 1),
                        width = 640,
                        height = 480,
                    )
                },
                onBack = {},
                onOpen = {},
                columns = 4,
                initialSelection = setOf("content://media/external/1", "content://media/external/4", "content://media/external/6"),
                thumbnail = { item, modifier ->
                    val hue = (item.displayName.hashCode() and 0xff) / 255f
                    Box(modifier.background(Brush.linearGradient(listOf(Color.hsv(hue * 360f, 0.5f, 0.8f), Color(0xFF331A00)))))
                },
            )
        }
    }

    @Test
    fun restyle() = capture("10_restyle") {
        val preview = remember { fakeInstantPhoto() }
        RestyleContent(
            state = RestyleUiState(settings = settings, look = Look.POLAROID, preview = preview),
            onBack = {},
            onLook = {},
            onIntensity = {},
            onSave = {},
        )
    }

    @Test
    fun settingsScreen() = capture("05_settings") {
        VhsCamTheme(darkTheme = false, dynamicColor = false) {
            SettingsContent(
                settings = settings,
                versionName = "1.0",
                onChange = {},
                onBack = {},
                onOpenLicenses = {},
                originalsBytes = 18_400_000L,
            )
        }
    }
}

/** The fake scene with a date stamp and the words "YAZ TATİLİ '98", the way each kind of camera prints them. */
private fun stampFrames(): List<Bitmap> {
    val painter = OsdPainter(ApplicationProvider.getApplicationContext())
    val title = "YAZ TATİLİ '98"
    val time = java.time.LocalDateTime.of(1998, 7, 14, 15, 42, 7)
    val order = DateOrder.DAY_MONTH_YEAR
    val draws: List<(android.graphics.Canvas, Int, Int) -> Unit> = listOf(
        { c, w, h -> painter.camcorderStamp(c, w, h, title, DateStamp.vhsTime(time, ClockStyle.H12), DateStamp.vhsDate(time, order)) },
        { c, w, h -> painter.filmStamp(c, w, h, title, DateStamp.filmDate(time, order)) },
        { c, w, h -> painter.digitalStamp(c, w, h, title, DateStamp.ccdDate(time, order)) },
        { c, w, h -> painter.cctvOverlay(c, w, h, title, DateStamp.cctvStamp(time, order), StampColor.YELLOW.argb) },
        { c, w, h -> painter.dvOverlay(c, w, h, DateStamp.timecode(65_400L), title, DateStamp.vhsTime(time, ClockStyle.H24), DateStamp.vhsDate(time, order)) },
    )
    return draws.map { draw ->
        val bitmap = Bitmap.createBitmap(720, 405, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, 0f, 405f,
            intArrayOf(0xFF3A6EA5.toInt(), 0xFFF2B880.toInt(), 0xFF2F4F3A.toInt()),
            null,
            android.graphics.Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, 720f, 405f, paint)
        draw(canvas, 720, 405)
        bitmap
    }
}

/** An instant photo of the fake scene, for the restyle preview. */
private fun fakeInstantPhoto(): Bitmap {
    val bitmap = Bitmap.createBitmap(880, 1070, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(0xFFF3F0E8.toInt())
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(
        0f, 50f, 0f, 840f, 0xFF6A8CAF.toInt(), 0xFFE8A87C.toInt(), android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawRect(50f, 66f, 830f, 846f, paint)
    paint.shader = null
    paint.color = 0xFFFFE8A3.toInt()
    canvas.drawCircle(560f, 400f, 90f, paint)
    paint.color = 0xFF3E6B48.toInt()
    canvas.drawRect(50f, 600f, 830f, 846f, paint)
    return bitmap
}

/** A dark profile against a pale sky: the first shot of a double exposure. */
private fun fakePortrait(): Bitmap {
    val bitmap = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(0xFFE9EEF2.toInt())
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E2430.toInt() }
    canvas.drawCircle(450f, 470f, 190f, paint)
    canvas.drawRect(380f, 600f, 520f, 820f, paint)
    canvas.drawOval(110f, 780f, 790f, 1440f, paint)
    return bitmap
}

/** The fake scene a moment earlier, the sun still lower: the last stop-motion frame. */
private fun fakeEarlierScene(): Bitmap {
    val bitmap = Bitmap.createBitmap(900, 1200, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(
        0f, 0f, 0f, 1200f,
        intArrayOf(0xFF3A6EA5.toInt(), 0xFFF2B880.toInt(), 0xFFE07A5F.toInt()),
        null,
        android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, 900f, 1200f, paint)
    paint.shader = null
    paint.color = 0xFFFFE8A3.toInt()
    canvas.drawCircle(470f, 640f, 108f, paint)
    paint.color = 0xFF2F4F3A.toInt()
    canvas.drawRect(0f, 744f, 900f, 1200f, paint)
    paint.color = 0xFF3E6B48.toInt()
    canvas.drawCircle(180f, 936f, 450f, paint)
    return bitmap
}

/** A stand-in for the camera feed: a warm sky, a sun and some hills. */
@Composable
private fun FakeScene(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF3A6EA5), Color(0xFFF2B880), Color(0xFFE07A5F))))
        drawCircle(Color(0xFFFFE8A3), radius = size.minDimension * 0.12f, center = Offset(size.width * 0.68f, size.height * 0.42f))
        drawRect(Color(0xFF2F4F3A), topLeft = Offset(0f, size.height * 0.62f))
        drawCircle(Color(0xFF3E6B48), radius = size.width * 0.5f, center = Offset(size.width * 0.2f, size.height * 0.78f))
    }
}
