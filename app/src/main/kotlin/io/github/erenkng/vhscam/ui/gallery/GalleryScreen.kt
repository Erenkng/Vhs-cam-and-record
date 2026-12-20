package io.github.erenkng.vhscam.ui.gallery

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import io.github.erenkng.vhscam.ui.components.OneUiTitleHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.graphics.Brush
import io.github.erenkng.vhscam.ui.components.sharedMedia
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ripple
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.media.CapturedMedia
import io.github.erenkng.vhscam.media.RollState
import io.github.erenkng.vhscam.settings.AppSettings
import io.github.erenkng.vhscam.ui.camera.readyLabel
import io.github.erenkng.vhscam.ui.components.formatElapsed
import kotlinx.coroutines.delay

@Composable
fun GalleryScreen(viewModel: GalleryViewModel, onBack: () -> Unit, onOpen: (Int) -> Unit) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val rolls by viewModel.rolls.collectAsStateWithLifecycle()
    val columns by viewModel.columns.collectAsStateWithLifecycle()
    val context = LocalContext.current
    GalleryContent(
        items = items,
        onBack = onBack,
        onOpen = onOpen,
        rolls = rolls,
        columns = columns,
        onColumns = viewModel::setColumns,
        onShare = { GalleryViewModel.share(context, it) },
        onDelete = viewModel::delete,
    )
}

/**
 * "Tapes": a grid of everything VHS Cam saved. Pinch to fit more or fewer shots across it;
 * long-press a shot to start choosing several, to share or delete them together.
 */
@Composable
fun GalleryContent(
    items: List<CapturedMedia>?,
    onBack: () -> Unit,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    rolls: RollState = RollState(),
    columns: Int = AppSettings.GALLERY_COLUMNS_DEFAULT,
    onColumns: (Int) -> Unit = {},
    onShare: (List<CapturedMedia>) -> Unit = {},
    onDelete: (List<CapturedMedia>) -> Unit = {},
    initialSelection: Set<String> = emptySet(),
    thumbnail: @Composable (CapturedMedia, Modifier) -> Unit = { item, m ->
        AsyncImage(model = item.uri, contentDescription = item.displayName, contentScale = ContentScale.Crop, modifier = m)
    },
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val haptics = LocalHapticFeedback.current
    // The chosen shots, by their URIs, which survive the list reloading.
    var selection by rememberSaveable(stateSaver = SelectionSaver) { mutableStateOf(initialSelection) }
    val selecting = selection.isNotEmpty()
    val chosen = items.orEmpty().filter { it.uri.toString() in selection }
    var confirmDelete by remember { mutableStateOf(false) }
    // Shots deleted elsewhere drop out of the choice.
    LaunchedEffect(items) {
        val present = items.orEmpty().mapTo(HashSet()) { it.uri.toString() }
        if (!present.containsAll(selection)) selection = selection.intersect(present)
    }
    BackHandler(enabled = selecting) { selection = emptySet() }
    // Read when a pinch starts, so a pinch carries on across the change it makes.
    val currentColumns by rememberUpdatedState(columns)
    val currentOnColumns by rememberUpdatedState(onColumns)

    fun toggle(item: CapturedMedia) {
        val key = item.uri.toString()
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        selection = if (key in selection) selection - key else selection + key
    }

    val barColors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (selecting) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
        scrolledContainerColor = if (selecting) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
    )
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    AnimatedContent(
                        targetState = selecting,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "title",
                    ) { choosing ->
                        if (choosing) {
                            Text(pluralStringResource(R.plurals.gallery_selected, selection.size, selection.size))
                        } else {
                            Text(stringResource(R.string.gallery_title))
                        }
                    }
                },
                subtitle = {
                    val count = items?.size ?: 0
                    Text(pluralStringResource(R.plurals.gallery_count, count, count))
                },
                navigationIcon = {
                    if (selecting) {
                        IconButton(onClick = { selection = emptySet() }, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.gallery_clear_selection))
                        }
                    } else {
                        IconButton(onClick = onBack, shapes = IconButtonDefaults.shapes()) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                        }
                    }
                },
                actions = {
                    // Choosing: "All" up top, as in a phone's own gallery; the actions are at the bottom.
                    if (selecting) {
                        val all = items.orEmpty().size
                        TextButton(onClick = {
                            selection = if (selection.size == all) emptySet() else items.orEmpty().mapTo(HashSet()) { it.uri.toString() }
                        }) {
                            Text(stringResource(if (selection.size == all) R.string.gallery_select_none else R.string.gallery_select_all))
                        }
                    }
                },
                colors = barColors,
                titleHorizontalAlignment = Alignment.CenterHorizontally,
                // One UI's tall title area: the title sits low, within reach, until the list scrolls.
                expandedHeight = OneUiTitleHeight,
                scrollBehavior = scrollBehavior,
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = selecting,
                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
            ) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        SelectionAction(R.drawable.ic_share, stringResource(R.string.share)) { onShare(chosen) }
                        SelectionAction(R.drawable.ic_delete, stringResource(R.string.delete)) { confirmDelete = true }
                    }
                }
            }
        },
    ) { padding ->
        when {
            items == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.size(64.dp))
            }
            items.isEmpty() -> Column(Modifier.fillMaxSize().padding(padding)) {
                if (rolls.hasFilm) RollsCard(rolls, Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                EmptyTapes(Modifier.fillMaxWidth().weight(1f))
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(columns.coerceIn(AppSettings.GALLERY_COLUMNS)),
                // Edge to edge with hairline gaps, like the phone's own gallery.
                contentPadding = PaddingValues(
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 24.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.pinchToChange(
                    value = { currentColumns },
                    range = AppSettings.GALLERY_COLUMNS,
                    onChange = { next ->
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        currentOnColumns(next)
                    },
                ),
            ) {
                if (rolls.hasFilm) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "rolls") {
                        RollsCard(rolls, Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }
                // Shots grouped by the day they were taken, newest first.
                val days = items.withIndex().groupBy { dayOf(it.value.dateTakenMillis) }
                days.forEach { (day, shots) ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "day-$day", contentType = "day") {
                        DayHeader(day, Modifier.animateItem())
                    }
                    items(shots, key = { it.value.uri.toString() }, contentType = { "shot" }) { (index, item) ->
                    Thumbnail(
                        item = item,
                        image = thumbnail,
                        selecting = selecting,
                        selected = item.uri.toString() in selection,
                        modifier = Modifier.animateItem(),
                        onClick = { if (selecting) toggle(item) else onOpen(index) },
                        // The long press itself buzzes.
                        onLongClick = {
                            val key = item.uri.toString()
                            selection = if (key in selection) selection - key else selection + key
                        },
                    )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        val count = chosen.size
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            icon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
            title = { Text(pluralStringResource(R.plurals.delete_items_title, count, count)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(chosen)
                    selection = emptySet()
                    confirmDelete = false
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private val SelectionSaver = listSaver<Set<String>, String>(save = { it.toList() }, restore = { it.toSet() })

/**
 * Two fingers pinching in or out step [value] up or down through [range]: spreading them makes
 * the shots bigger, so fewer fit across. The grid underneath doesn't scroll while they do.
 */
private fun Modifier.pinchToChange(value: () -> Int, range: IntRange, onChange: (Int) -> Unit): Modifier =
    pointerInput(range) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var zoom = 1f
            var current = value()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } > 1) {
                    zoom *= event.calculateZoom()
                    event.changes.forEach { it.consume() }
                    val next = when {
                        zoom > PINCH_STEP -> current - 1
                        zoom < 1f / PINCH_STEP -> current + 1
                        else -> current
                    }
                    if (next != current) {
                        zoom = 1f
                        if (next in range) {
                            current = next
                            onChange(next)
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }

/** How far fingers pinch, as a scale, to change the column count by one. */
private const val PINCH_STEP = 1.3f

/**
 * A shot in the grid. It rises into place as it comes on screen (the first screenful one
 * after another), and gives under the finger, its corners rounding further. While choosing,
 * a chosen shot draws in and gets a tick.
 */
@Composable
private fun Thumbnail(
    item: CapturedMedia,
    image: @Composable (CapturedMedia, Modifier) -> Unit,
    selecting: Boolean,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.96f else 1f, motion.fastSpatialSpec(), label = "press")
    val inset by animateFloatAsState(if (selected) 0.86f else 1f, motion.fastSpatialSpec(), label = "inset")
    val corner by animateDpAsState(if (selected) 12.dp else 0.dp, motion.fastSpatialSpec(), label = "corner")
    Box(
        modifier
            .aspectRatio(1f)
            .background(if (selected) colors.secondaryContainer else Color.Transparent)
            .semantics { if (selecting) this.selected = selected }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = if (selecting) null else item.displayName,
                onLongClickLabel = stringResource(R.string.gallery_select),
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val scale = press * inset
                    scaleX = scale
                    scaleY = scale
                }
                // The spring overshoots; a corner can't go below square.
                .clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
                .background(colors.surfaceContainerHigh)
                .indication(interaction, ripple()),
        ) {
            image(item, Modifier.fillMaxSize().sharedMedia(item.uri.toString()))
            if (item.isVideo) {
                // The length in the top corner, over a faint shade so it reads on any picture.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))),
                )
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        formatElapsed(item.durationMillis),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    )
                    Icon(
                        painterResource(R.drawable.ic_play_arrow),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
        // While choosing, every shot shows whether it is in: an empty ring or a tick.
        androidx.compose.animation.AnimatedVisibility(
            visible = selecting,
            enter = fadeIn() + scaleIn(initialScale = 0.6f),
            exit = fadeOut() + scaleOut(targetScale = 0.6f),
            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .background(if (selected) colors.primary else Color.Black.copy(alpha = 0.3f), CircleShape)
                    .border(2.dp, if (selected) colors.primary else Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** Single-use camera prints still at the lab, and shots still on the roll in the camera. */
@Composable
private fun RollsCard(rolls: RollState, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_camera_roll), contentDescription = null, modifier = Modifier.size(28.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val atLab = rolls.atLab.sumOf { it.shots }
                val first = rolls.atLab.firstOrNull()
                if (first != null) {
                    Text(
                        pluralStringResource(R.plurals.gallery_at_lab, atLab, atLab),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                    Text(readyLabel(first.readyAtMillis), style = MaterialTheme.typography.bodyMedium)
                }
                if (rolls.inCamera > 0) {
                    Text(
                        pluralStringResource(R.plurals.gallery_in_camera, rolls.inCamera, rolls.inCamera),
                        style = if (first == null) MaterialTheme.typography.titleSmallEmphasized else MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyTapes(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Box(
            Modifier
                .size(140.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, MaterialShapes.Cookie12Sided.toShape()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_video_library),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(56.dp),
            )
        }
        Text(
            stringResource(R.string.gallery_empty),
            style = MaterialTheme.typography.titleLargeEmphasized,
            textAlign = TextAlign.Center,
        )
    }
}

/** The day a shot was taken, as days since 1970 in this time zone. */
private fun dayOf(millis: Long): Long =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

/** "Today", "Yesterday", or the date, over each day's shots. */
@Composable
private fun DayHeader(day: Long, modifier: Modifier = Modifier) {
    val today = LocalDate.now().toEpochDay()
    val text = when (day) {
        today -> stringResource(R.string.gallery_today)
        today - 1 -> stringResource(R.string.gallery_yesterday)
        else -> {
            val date = LocalDate.ofEpochDay(day)
            val pattern = if (date.year == LocalDate.now().year) "EEE, d MMMM" else "d MMMM yyyy"
            date.format(DateTimeFormatter.ofPattern(pattern, LocalConfiguration.current.locales[0]))
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}

/** An action at the bottom while choosing shots: its icon with its name under it. */
@Composable
private fun SelectionAction(icon: Int, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .widthIn(min = 88.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        // Read out once, by the icon; the name under it is for the eye.
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.clearAndSetSemantics {})
    }
}
