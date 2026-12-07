package io.github.erenkng.vhscam.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.erenkng.vhscam.camera.CameraCapabilities
import io.github.erenkng.vhscam.camera.ZoomInfo
import io.github.erenkng.vhscam.core.look.CaptureMode
import io.github.erenkng.vhscam.media.CapturedMedia
import io.github.erenkng.vhscam.settings.AppSettings
import io.github.erenkng.vhscam.ui.camera.BoothUi
import io.github.erenkng.vhscam.ui.camera.CameraActions
import io.github.erenkng.vhscam.ui.camera.CameraContent
import io.github.erenkng.vhscam.ui.camera.CameraUiState
import io.github.erenkng.vhscam.ui.camera.RecordingUi
import io.github.erenkng.vhscam.ui.components.LookDial
import io.github.erenkng.vhscam.ui.gallery.GalleryContent
import io.github.erenkng.vhscam.ui.gallery.GalleryViewModel
import io.github.erenkng.vhscam.ui.theme.VhsCamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The swipes, taps and long presses the screens promise, done the way a finger would. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class TouchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun modeSwitcherShowsEveryModeWhole() {
        var mode by mutableStateOf("Photo")
        composeRule.setContent {
            VhsCamTheme(darkTheme = true, dynamicColor = false) {
                LookDial(options = listOf("Pro", "Photo", "Video"), selected = mode, onSelect = { mode = it }, label = { it })
            }
        }
        val screen = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        for (name in listOf("Pro", "Photo", "Video")) {
            val bounds = composeRule.onNodeWithText(name).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$name is cut off: $bounds", bounds.left >= screen.left && bounds.right <= screen.right)
        }
    }

    @Test
    fun modeSwitcherSwipesAndTaps() {
        var mode by mutableStateOf("Photo")
        composeRule.setContent {
            VhsCamTheme(darkTheme = true, dynamicColor = false) {
                LookDial(options = listOf("Pro", "Photo", "Video"), selected = mode, onSelect = { mode = it }, label = { it })
            }
        }
        // A swipe to the left brings in the mode on the right.
        composeRule.onNodeWithText("Photo").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 60.dp.toPx()) }
        composeRule.runOnIdle { assertEquals("Video", mode) }
        composeRule.onNodeWithText("Video").performTouchInput { swipeRight(startX = centerX, endX = centerX + 60.dp.toPx()) }
        composeRule.runOnIdle { assertEquals("Photo", mode) }
        composeRule.onNodeWithText("Pro").performClick()
        composeRule.runOnIdle { assertEquals("Pro", mode) }
        // Nothing past the ends.
        composeRule.onNodeWithText("Pro").performTouchInput { swipeRight(startX = centerX, endX = centerX + 60.dp.toPx()) }
        composeRule.runOnIdle { assertEquals("Pro", mode) }
    }

    private class Taps {
        val modes = mutableListOf<CaptureMode>()
        var flips = 0
        var focuses = 0
        var zooms = 0
        val actions = CameraActions(
            onModeChange = { modes += it },
            onFlip = { flips++ },
            onTapFocus = { _, _, _, _, _, _ -> focuses++ },
            onZoom = { zooms++ },
        )
    }

    private fun camera(taps: Taps, state: CameraUiState) {
        composeRule.setContent {
            CameraContent(state = state, actions = taps.actions, viewfinder = { Box(it.testTag("picture")) })
        }
    }

    private val photoState = CameraUiState(
        settings = AppSettings(mode = CaptureMode.PHOTO, dynamicColor = false),
        settingsLoaded = true,
        signal = true,
        zoom = ZoomInfo(ratio = 1f, min = 1f, max = 8f),
        capabilities = CameraCapabilities(hasFrontCamera = true),
    )

    @Test
    fun swipingThePictureChangesModeAndCamera() {
        val taps = Taps()
        camera(taps, photoState)
        val picture = composeRule.onNodeWithTag("picture")
        picture.performTouchInput { swipeLeft(startX = centerX + SWIPE.toPx(), endX = centerX - SWIPE.toPx()) }
        picture.performTouchInput { swipeRight(startX = centerX - SWIPE.toPx(), endX = centerX + SWIPE.toPx()) }
        picture.performTouchInput { swipeDown(startY = centerY - SWIPE.toPx(), endY = centerY + SWIPE.toPx()) }
        picture.performTouchInput { swipeUp(startY = centerY + SWIPE.toPx(), endY = centerY - SWIPE.toPx()) }
        composeRule.runOnIdle {
            assertEquals(listOf(CaptureMode.VIDEO, CaptureMode.PRO), taps.modes)
            assertEquals(2, taps.flips)
            // A swipe is not a tap: nothing got focused on the way.
            assertEquals(0, taps.focuses)
        }
        // A tap still focuses.
        picture.performTouchInput { click() }
        composeRule.runOnIdle { assertEquals(1, taps.focuses) }
    }

    @Test
    fun swipesDoNothingWhileRecording() {
        // The REC light blinks for ever, so time only moves when the test says.
        composeRule.mainClock.autoAdvance = false
        val taps = Taps()
        camera(
            taps,
            photoState.copy(
                settings = photoState.settings.copy(mode = CaptureMode.VIDEO),
                recording = RecordingUi.Active(elapsedMillis = 5_000, paused = false),
            ),
        )
        val picture = composeRule.onNodeWithTag("picture")
        picture.performTouchInput { swipeLeft(startX = centerX + SWIPE.toPx(), endX = centerX - SWIPE.toPx()) }
        picture.performTouchInput { swipeDown(startY = centerY - SWIPE.toPx(), endY = centerY + SWIPE.toPx()) }
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(emptyList<CaptureMode>(), taps.modes)
        assertEquals(0, taps.flips)
        // Nor does a swipe that goes nowhere focus where it ends.
        assertEquals(0, taps.focuses)
    }

    @Test
    fun swipesDoNothingWhileTheBoothShoots() {
        val taps = Taps()
        camera(taps, photoState.copy(booth = BoothUi(shot = 2, total = 4)))
        val picture = composeRule.onNodeWithTag("picture")
        picture.performTouchInput { swipeLeft(startX = centerX + SWIPE.toPx(), endX = centerX - SWIPE.toPx()) }
        picture.performTouchInput { swipeUp(startY = centerY + SWIPE.toPx(), endY = centerY - SWIPE.toPx()) }
        composeRule.runOnIdle {
            assertEquals(emptyList<CaptureMode>(), taps.modes)
            assertEquals(0, taps.flips)
        }
    }

    private val shots = List(6) { i ->
        CapturedMedia(
            uri = Uri.parse("content://media/external/$i"),
            isVideo = i == 0,
            displayName = "VHS_$i",
            dateTakenMillis = 0L,
            durationMillis = 12_000L,
            width = 640,
            height = 480,
        )
    }

    @Test
    fun longPressChoosesShotsToShareOrDelete() {
        val opened = mutableListOf<Int>()
        var shared: List<CapturedMedia>? = null
        var deleted: List<CapturedMedia>? = null
        composeRule.setContent {
            VhsCamTheme(darkTheme = false, dynamicColor = false) {
                GalleryContent(
                    items = shots,
                    onBack = {},
                    onOpen = { opened += it },
                    onShare = { shared = it },
                    onDelete = { deleted = it },
                    thumbnail = { item, modifier -> Box(modifier.testTag(item.displayName)) },
                )
            }
        }
        composeRule.onNodeWithTag("VHS_1", useUnmergedTree = true).performTouchInput { longClick() }
        composeRule.onNodeWithText("1 selected").assertIsDisplayed()
        // While choosing, a tap adds a shot instead of opening it.
        composeRule.onNodeWithTag("VHS_3", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Share").performClick()
        composeRule.runOnIdle {
            assertEquals(emptyList<Int>(), opened)
            assertEquals(listOf("VHS_1", "VHS_3"), shared?.map { it.displayName })
        }
        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNodeWithText("Delete 2 items?").assertIsDisplayed()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.runOnIdle { assertEquals(listOf("VHS_1", "VHS_3"), deleted?.map { it.displayName }) }
        // Done choosing: a tap opens a shot again.
        composeRule.onNodeWithTag("VHS_2", useUnmergedTree = true).performClick()
        composeRule.runOnIdle { assertEquals(listOf(2), opened) }
    }

    @Test
    fun theCrossLeavesChoosing() {
        composeRule.setContent {
            VhsCamTheme(darkTheme = false, dynamicColor = false) {
                GalleryContent(items = shots, onBack = {}, onOpen = {}, thumbnail = { item, modifier -> Box(modifier.testTag(item.displayName)) })
            }
        }
        composeRule.onNodeWithTag("VHS_4", useUnmergedTree = true).performTouchInput { longClick() }
        composeRule.onNodeWithContentDescription("Clear selection").performClick()
        composeRule.onNodeWithText("Tapes").assertIsDisplayed()
    }

    @Test
    fun pinchingTheGridFitsMoreOrFewerShots() {
        var columns by mutableStateOf(3)
        composeRule.setContent {
            VhsCamTheme(darkTheme = false, dynamicColor = false) {
                GalleryContent(
                    items = shots,
                    onBack = {},
                    onOpen = {},
                    columns = columns,
                    onColumns = { columns = it },
                    thumbnail = { item, modifier -> Box(modifier.testTag(item.displayName)) },
                )
            }
        }
        val grid = composeRule.onNodeWithTag("VHS_4", useUnmergedTree = true)
        // Fingers coming together: smaller shots, more of them.
        grid.performTouchInput {
            pinch(
                start0 = center - Offset(PINCH.toPx(), 0f),
                end0 = center - Offset(PINCH.toPx() / 3f, 0f),
                start1 = center + Offset(PINCH.toPx(), 0f),
                end1 = center + Offset(PINCH.toPx() / 3f, 0f),
            )
        }
        composeRule.runOnIdle { assertTrue("columns = $columns", columns > 3) }
        val more = columns
        // Spreading them: bigger shots again.
        composeRule.onNodeWithTag("VHS_4", useUnmergedTree = true).performTouchInput {
            pinch(
                start0 = center - Offset(PINCH.toPx() / 3f, 0f),
                end0 = center - Offset(PINCH.toPx(), 0f),
                start1 = center + Offset(PINCH.toPx() / 3f, 0f),
                end1 = center + Offset(PINCH.toPx(), 0f),
            )
        }
        composeRule.runOnIdle { assertTrue("columns = $columns", columns < more) }
        // And never past 3 to 5 across.
        composeRule.runOnIdle { assertTrue(columns in AppSettings.GALLERY_COLUMNS) }
    }

    private companion object {
        /** How far each finger starts from the middle of a pinch. */
        val PINCH = 60.dp

        /** Half a swipe across the picture: well past where one counts. */
        val SWIPE = 120.dp
    }

    @Test
    fun sharingSeveralShotsNamesWhatTheyAre() {
        assertEquals("image/jpeg", GalleryViewModel.sharedType(listOf("image/jpeg", "image/jpeg")))
        assertEquals("image/*", GalleryViewModel.sharedType(listOf("image/jpeg", "image/gif")))
        assertEquals("*/*", GalleryViewModel.sharedType(listOf("image/jpeg", "video/mp4")))
    }
}
