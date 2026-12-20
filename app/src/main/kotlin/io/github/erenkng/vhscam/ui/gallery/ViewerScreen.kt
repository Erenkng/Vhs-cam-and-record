package io.github.erenkng.vhscam.ui.gallery

import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.Instant
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import io.github.erenkng.vhscam.ui.components.sharedMedia
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.media.CapturedMedia
import io.github.erenkng.vhscam.ui.components.BusyPill
import kotlinx.coroutines.launch

@Composable
fun ViewerScreen(
    viewModel: GalleryViewModel,
    startIndex: Int,
    onBack: () -> Unit,
    onRestyle: (CapturedMedia) -> Unit,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val gifProgress by viewModel.gifProgress.collectAsStateWithLifecycle()
    val tvProgress by viewModel.tvProgress.collectAsStateWithLifecycle()
    val list = items
    if (list == null) {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    if (list.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, list.lastIndex)) { list.size }
    var confirmDelete by remember { mutableStateOf<CapturedMedia?>(null) }
    // The top and bottom bars; a tap on a photo hides or shows them.
    var chrome by rememberSaveable { mutableStateOf(true) }
    // Where the video on screen is, so a GIF starts there.
    var videoPosition by remember { mutableLongStateOf(0L) }
    val snackbar = remember { SnackbarHostState() }
    val messageTexts = mapOf(
        GalleryMessage.GIF_SAVED to stringResource(R.string.msg_gif_saved),
        GalleryMessage.GIF_FAILED to stringResource(R.string.msg_gif_failed),
        GalleryMessage.TV_SAVED to stringResource(R.string.msg_tv_saved),
        GalleryMessage.TV_FAILED to stringResource(R.string.msg_tv_failed),
    )
    val noOriginal = stringResource(R.string.restyle_no_original)
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(messageTexts.getValue(message))
        }
    }

    // Pulling the picture down takes it away, the way it came; let go early and it springs back.
    val density = LocalDensity.current
    val pull = remember { Animatable(0f) }
    val pullSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val closeDistance = with(density) { CLOSE_DISTANCE.toPx() }
    val pulled = { (pull.value / (closeDistance * 2f)).coerceIn(0f, 1f) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                val velocity = VelocityTracker()
                val flingSpeed = CLOSE_FLING_SPEED.toPx()
                detectVerticalDragGestures(
                    onDragStart = { velocity.resetTracking() },
                    onDragEnd = {
                        if (pull.value > closeDistance || (pull.value > 0f && velocity.calculateVelocity().y > flingSpeed)) {
                            onBack()
                        } else {
                            scope.launch { pull.animateTo(0f, pullSpec) }
                        }
                    },
                    onDragCancel = { scope.launch { pull.animateTo(0f, pullSpec) } },
                ) { change, amount ->
                    velocity.addPointerInputChange(change)
                    change.consume()
                    scope.launch { pull.snapTo((pull.value + amount).coerceAtLeast(0f)) }
                }
            },
    ) {
        HorizontalPager(
            state = pager,
            key = { list.getOrNull(it)?.uri?.toString() ?: it.toString() },
            modifier = Modifier.graphicsLayer {
                translationY = pull.value
                val scale = 1f - CLOSE_SHRINK * pulled()
                scaleX = scale
                scaleY = scale
            },
        ) { page ->
            val item = list.getOrNull(page) ?: return@HorizontalPager
            if (item.isVideo) {
                val active = pager.currentPage == page
                Box(Modifier.fillMaxSize().sharedMedia(item.uri.toString())) {
                    TapePlayer(item.uri, active = active, onPosition = { if (active) videoPosition = it })
                }
            } else {
                ZoomableImage(item, onTap = { chrome = !chrome })
            }
        }

        // As in a phone's own gallery: the back arrow and when the shot was taken up top, the
        // actions with their names along the bottom; a tap on a photo hides them both.
        val current = list.getOrNull(pager.currentPage)
        val chromeAlpha = { (1f - pulled() * 2f).coerceIn(0f, 1f) }
        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).graphicsLayer { alpha = chromeAlpha() },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
                    .safeDrawingPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back), tint = Color.White)
                }
                if (current != null) {
                    Column(Modifier.padding(start = 4.dp)) {
                        val zoned = Instant.ofEpochMilli(current.dateTakenMillis).atZone(ZoneId.systemDefault())
                        val locale = LocalConfiguration.current.locales[0]
                        Text(
                            zoned.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            zoned.format(DateTimeFormatter.ofPattern("EEEE HH:mm", locale)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = chrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = chromeAlpha() },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                    .safeDrawingPadding()
                    .padding(top = 24.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ViewerAction(R.drawable.ic_share, stringResource(R.string.share)) {
                    current?.let { GalleryViewModel.share(context, it) }
                }
                if (current?.isVideo == true) {
                    val free = gifProgress == null && tvProgress == null
                    ViewerAction(R.drawable.ic_gif_box, stringResource(R.string.viewer_gif), stringResource(R.string.make_gif), enabled = free) {
                        viewModel.makeGif(current, (videoPosition - GIF_LEAD_MILLIS).coerceAtLeast(0L))
                    }
                    ViewerAction(R.drawable.ic_live_tv, stringResource(R.string.viewer_tv), stringResource(R.string.make_tv_clip), enabled = free) {
                        viewModel.makeTvClip(current)
                    }
                } else if (current != null && !current.isGif) {
                    ViewerAction(R.drawable.ic_style, stringResource(R.string.viewer_restyle), stringResource(R.string.restyle)) {
                        scope.launch {
                            if (viewModel.hasOriginal(current)) {
                                onRestyle(current)
                            } else {
                                snackbar.currentSnackbarData?.dismiss()
                                snackbar.showSnackbar(noOriginal)
                            }
                        }
                    }
                }
                ViewerAction(R.drawable.ic_delete, stringResource(R.string.delete)) { confirmDelete = current }
            }
        }

        val busy = gifProgress?.let { R.string.gif_making to it } ?: tvProgress?.let { R.string.tv_making to it }
        AnimatedVisibility(
            visible = busy != null,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 16.dp),
        ) {
            // Keeps the last label and value while the pill animates away.
            var last by remember { mutableStateOf(R.string.gif_making to 0f) }
            SideEffect { busy?.let { last = it } }
            val (label, progress) = busy ?: last
            BusyPill(label = stringResource(label), progress = progress)
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 88.dp),
        )
    }

    confirmDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            icon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
            title = { Text(stringResource(if (item.isVideo) R.string.delete_video_title else R.string.delete_photo_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(item)
                    confirmDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Pinch or double-tap to zoom; single-finger drags pass through to the pager unless zoomed in. */
@Composable
private fun ZoomableImage(item: CapturedMedia, onTap: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transform = rememberTransformableState { _, zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }
    // Sized to the shot itself, so it grows out of its square in the grid without a jump.
    val aspect = if (item.width > 0 && item.height > 0) item.width.toFloat() / item.height else null
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    AsyncImage(
        model = item.uri,
        contentDescription = item.displayName,
        contentScale = if (aspect != null) ContentScale.Crop else ContentScale.Fit,
        modifier = Modifier
            .then(if (aspect != null) Modifier.aspectRatio(aspect) else Modifier.fillMaxSize())
            .sharedMedia(item.uri.toString())
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() }, onDoubleTap = {
                    scale = if (scale > 1f) 1f else 2.5f
                    offset = Offset.Zero
                })
            }
            .transformable(transform, canPan = { scale > 1f })
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
    )
    }
}

/** The GIF starts this much before the moment on screen, so it catches what the user saw. */
private const val GIF_LEAD_MILLIS = 1_000L

/** How far the picture is pulled down before letting go closes it. */
private val CLOSE_DISTANCE = 120.dp

/** A quick flick down closes it too, however short. */
private val CLOSE_FLING_SPEED = 1_000.dp

/** How much the picture shrinks as it is pulled away. */
private const val CLOSE_SHRINK = 0.2f

/** An action in the viewer's bottom bar: its icon with its name under it. */
@Composable
private fun ViewerAction(icon: Int, label: String, description: String = label, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .widthIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
