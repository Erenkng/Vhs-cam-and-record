package io.github.erenkng.vhscam.ui.camera

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.camera.LookFactory
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CamcorderEffects
import io.github.erenkng.vhscam.core.look.FadeColor
import io.github.erenkng.vhscam.core.look.IntervalSetting
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.osd.CamcorderClock
import io.github.erenkng.vhscam.core.osd.ClockStyle
import io.github.erenkng.vhscam.core.osd.DateOrder
import io.github.erenkng.vhscam.core.osd.DateStamp
import io.github.erenkng.vhscam.core.osd.StampColor
import io.github.erenkng.vhscam.core.osd.StampText
import io.github.erenkng.vhscam.settings.WhiteBalance
import io.github.erenkng.vhscam.ui.components.AppSlider
import io.github.erenkng.vhscam.ui.components.ConnectedToggleGroup
import io.github.erenkng.vhscam.ui.components.groupToggleColors
import io.github.erenkng.vhscam.ui.components.groupedRowColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Bottom sheet with everything about the look and the recording: tape, intensity, fader,
 * interval REC, OSD, camcorder clock, grid and pro controls.
 */
@Composable
fun EffectsSheet(state: CameraUiState, actions: CameraActions, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        EffectsSheetContent(state, actions)
    }
}

/** The sheet's content, separate from the sheet so it can be screenshot-tested. */
@Composable
fun EffectsSheetContent(state: CameraUiState, actions: CameraActions, modifier: Modifier = Modifier) {
    val settings = state.settings
    val look = state.activeLook
    val change = actions.onSettingsChange
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf<LocalDate?>(null) }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            LookSettingsControls(look, settings, change, modifier = Modifier.padding(top = 8.dp))
        }
        if (look == Look.VHS) {
            // The camcorder's digital effect button, and the chosen effect's own setting.
            section(R.string.sheet_camera_effect)
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CamcorderEffect.entries.forEach { effect ->
                        FilterChip(
                            selected = effect == settings.effect,
                            onClick = { actions.onEffect(effect) },
                            label = { Text(stringResource(effect.label())) },
                        )
                    }
                }
            }
            item {
                AnimatedVisibility(visible = CamcorderEffects.hasLevel(settings.effect)) {
                    if (CamcorderEffects.hasLevel(settings.effect)) {
                        EffectLevelSlider(
                            effect = settings.effect,
                            level = settings.effectLevel(settings.effect),
                            onChange = { v -> change { it.copy(effectLevels = it.effectLevels + (it.effect to v)) } },
                        )
                    }
                }
            }
        }
        if (look == Look.DISPOSABLE && state.settings.mode.takesPhotos) {
            // The single-use camera's own habit: its roll waits for the lab.
            switchGroup(
                listOf(
                    SwitchRow(R.string.roll_next_morning, settings.disposableNextMorning, help = R.string.roll_next_morning_help) { v ->
                        change { it.copy(disposableNextMorning = v) }
                    },
                ),
            )
        }

        if (state.isFilming) {
            section(R.string.sheet_recording)
            switchGroup(
                buildList {
                    add(SwitchRow(R.string.fade, settings.fade, help = R.string.fade_help) { v -> change { it.copy(fade = v) } })
                    if (look == Look.VHS) {
                        add(
                            SwitchRow(R.string.blue_intro, settings.blueIntro, help = R.string.blue_intro_help) { v ->
                                change { it.copy(blueIntro = v) }
                            },
                        )
                    }
                },
            )
            item {
                AnimatedVisibility(visible = settings.fade) {
                    ChoiceRow(
                        title = R.string.fade_color,
                        options = FadeColor.entries,
                        selected = settings.fadeColor,
                        onSelect = { color -> change { it.copy(fadeColor = color) } },
                    ) { color -> Text(stringResource(if (color == FadeColor.WHITE) R.string.fade_white else R.string.fade_black)) }
                }
            }
            item {
                // The interval loop is set up when recording starts.
                ChoiceRow(
                    title = R.string.interval_rec,
                    help = R.string.interval_help,
                    options = IntervalSetting.entries,
                    selected = settings.interval,
                    onSelect = { interval -> change { it.copy(interval = interval) } },
                    enabled = !state.isRecording,
                ) { interval -> Text(stringResource(interval.label()), maxLines = 1) }
            }
        }

        if (look in LookFactory.stampLooks) {
            section(R.string.sheet_osd)
            switchGroup(
                buildList {
                    add(SwitchRow(R.string.date_stamp, settings.dateStamp) { v -> change { it.copy(dateStamp = v) } })
                    if (look in CAMCORDER_LOOKS) {
                        add(
                            SwitchRow(R.string.time_stamp, settings.timeStamp, enabled = settings.dateStamp) { v ->
                                change { it.copy(timeStamp = v) }
                            },
                        )
                    }
                    if (look == Look.VHS) {
                        add(SwitchRow(R.string.play_osd, settings.playOsd) { v -> change { it.copy(playOsd = v) } })
                        add(SwitchRow(R.string.counter_osd, settings.counterOsd) { v -> change { it.copy(counterOsd = v) } })
                    }
                    add(
                        SwitchRow(R.string.clock_24h, settings.clockStyle == ClockStyle.H24) { v ->
                            change { it.copy(clockStyle = if (v) ClockStyle.H24 else ClockStyle.H12) }
                        },
                    )
                },
            )
            // The user's own words, above the date or in its place, in the look's own lettering.
            item {
                StampTextField(settings.stampText) { text -> change { it.copy(stampText = text) } }
            }
            item {
                ChoiceRow(
                    title = R.string.stamp_color,
                    options = StampColor.entries,
                    selected = settings.stampColor,
                    onSelect = { color -> change { it.copy(stampColor = color) } },
                ) { color -> StampColorSwatch(color) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.date_format), style = MaterialTheme.typography.titleSmallEmphasized)
                    val sample = LookFactory.clockTime(settings)
                    ConnectedToggleGroup(
                        options = DateOrder.entries,
                        selected = settings.dateOrder,
                        onSelect = { order -> change { it.copy(dateOrder = order) } },
                        colors = groupToggleColors(),
                        buttonSize = ToggleButtonSize.ExtraSmall,
                        fill = true,
                        modifier = Modifier.fillMaxWidth(),
                    ) { order -> Text(DateStamp.vhsDate(sample, order), maxLines = 1) }
                }
            }
            item {
                val clockText = if (settings.clockOffsetMillis == null) {
                    stringResource(R.string.camcorder_clock_real)
                } else {
                    stringResource(R.string.camcorder_clock_custom, DateStamp.vhsDate(LookFactory.clockTime(settings), settings.dateOrder))
                }
                ListItem(
                    onClick = { pickDate = true },
                    colors = groupedRowColors(),
                    leadingContent = { Icon(painterResource(R.drawable.ic_calendar_month), contentDescription = null) },
                    supportingContent = { Text(clockText) },
                    trailingContent = if (settings.clockOffsetMillis != null) {
                        {
                            TextButton(onClick = { change { it.copy(clockOffsetMillis = null) } }) {
                                Text(stringResource(R.string.use_real_time))
                            }
                        }
                    } else {
                        null
                    },
                ) {
                    Text(stringResource(R.string.camcorder_clock))
                }
            }
        }

        section(R.string.sheet_viewfinder)
        switchGroup(listOf(SwitchRow(R.string.grid, settings.grid) { v -> change { it.copy(grid = v) } }))

        section(R.string.sheet_pro)
        item { ManualFocusControl(state, actions) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.white_balance), style = MaterialTheme.typography.titleSmallEmphasized)
                ConnectedToggleGroup(
                    options = WhiteBalance.entries,
                    selected = state.whiteBalance,
                    onSelect = actions.onWhiteBalance,
                    colors = groupToggleColors(),
                    buttonSize = ToggleButtonSize.ExtraSmall,
                    fill = true,
                    modifier = Modifier.fillMaxWidth(),
                ) { wb -> Icon(painterResource(wb.icon()), contentDescription = stringResource(wb.label())) }
            }
        }
    }

    if (pickDate) {
        val current = LookFactory.clockTime(settings)
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = current.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis
                    pickDate = false
                    if (millis != null) pickTime = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickDate = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = dateState)
        }
    }

    pickTime?.let { date ->
        val current = LookFactory.clockTime(settings)
        val timeState = rememberTimePickerState(
            initialHour = current.hour,
            initialMinute = current.minute,
            is24Hour = settings.clockStyle == ClockStyle.H24,
        )
        AlertDialog(
            onDismissRequest = { pickTime = null },
            confirmButton = {
                TextButton(onClick = {
                    val target = LocalDateTime.of(date, LocalTime.of(timeState.hour, timeState.minute))
                    val clock = CamcorderClock.settingTo(target, System.currentTimeMillis(), ZoneId.systemDefault())
                    change { it.copy(clockOffsetMillis = clock.offsetMillis) }
                    pickTime = null
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickTime = null }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = timeState) },
        )
    }
}

private fun LazyListScope.section(title: Int) {
    item {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
    }
}

/** Camcorders show the time above the date. */
private val CAMCORDER_LOOKS = setOf(Look.VHS, Look.MINIDV, Look.NIGHTSHOT)

private class SwitchRow(
    val title: Int,
    val checked: Boolean,
    val enabled: Boolean = true,
    val help: Int? = null,
    val onChange: (Boolean) -> Unit,
)

/** Switch rows drawn as one rounded M3E segmented group. */
private fun LazyListScope.switchGroup(rows: List<SwitchRow>) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            rows.forEachIndexed { index, row ->
                SegmentedListItem(
                    checked = row.checked,
                    onCheckedChange = row.onChange,
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size),
                    enabled = row.enabled,
                    colors = groupedRowColors(),
                    supportingContent = if (row.help != null) {
                        { Text(stringResource(row.help)) }
                    } else {
                        null
                    },
                    trailingContent = { Switch(checked = row.checked, onCheckedChange = null, enabled = row.enabled) },
                ) {
                    Text(stringResource(row.title))
                }
            }
        }
    }
}

/** A titled single-choice button group. */
@Composable
private fun <T> ChoiceRow(
    title: Int,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    help: Int? = null,
    enabled: Boolean = true,
    label: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmallEmphasized)
        if (help != null) {
            Text(
                stringResource(help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ConnectedToggleGroup(
            options = options,
            selected = selected,
            onSelect = onSelect,
            colors = groupToggleColors(),
            buttonSize = ToggleButtonSize.ExtraSmall,
            enabled = enabled,
            fill = true,
            modifier = Modifier.fillMaxWidth(),
            label = label,
        )
    }
}

/**
 * The user's own words on the stamp. It keeps what is typed itself: the settings come back
 * from storage a moment later, and must not move the cursor.
 */
@Composable
private fun StampTextField(text: String, onChange: (String) -> Unit) {
    var value by rememberSaveable { mutableStateOf(text) }
    OutlinedTextField(
        value = value,
        onValueChange = { typed ->
            value = StampText.typed(typed)
            onChange(value)
        },
        label = { Text(stringResource(R.string.stamp_text)) },
        placeholder = { Text(stringResource(R.string.stamp_text_placeholder)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_text_fields), contentDescription = null) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = {
                        value = ""
                        onChange("")
                    },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.stamp_text_clear))
                }
            }
        } else {
            null
        },
        supportingText = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.stamp_text_help), modifier = Modifier.weight(1f))
                Text("${value.length}/${StampText.MAX_LENGTH}")
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    )
}

/** A stamp colour as a dot of that colour; the look's own as its style icon. */
@Composable
private fun StampColorSwatch(color: StampColor) {
    val name = stringResource(color.label())
    val argb = color.argb
    if (argb == null) {
        Icon(painterResource(R.drawable.ic_style), contentDescription = name, modifier = Modifier.size(18.dp))
    } else {
        Box(
            Modifier
                .size(18.dp)
                .semantics { contentDescription = name }
                .background(Color(argb), CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
        )
    }
}

private fun StampColor.label(): Int = when (this) {
    StampColor.LOOK -> R.string.stamp_color_look
    StampColor.WHITE -> R.string.stamp_color_white
    StampColor.YELLOW -> R.string.stamp_color_yellow
    StampColor.ORANGE -> R.string.stamp_color_orange
    StampColor.RED -> R.string.stamp_color_red
    StampColor.GREEN -> R.string.stamp_color_green
}

private fun IntervalSetting.label(): Int = when (this) {
    IntervalSetting.OFF -> R.string.interval_off
    IntervalSetting.S10 -> R.string.interval_10s
    IntervalSetting.S30 -> R.string.interval_30s
    IntervalSetting.M1 -> R.string.interval_1m
}

@Composable
private fun ManualFocusControl(state: CameraUiState, actions: CameraActions) {
    val capabilities = state.capabilities
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ListItem(
            checked = state.manualFocus != null,
            onCheckedChange = { on -> actions.onManualFocus(if (on) capabilities.minFocusDiopters / 4f else null) },
            enabled = capabilities.manualFocus,
            colors = groupedRowColors(),
            supportingContent = if (!capabilities.manualFocus) {
                { Text(stringResource(R.string.manual_focus_unavailable)) }
            } else {
                null
            },
            trailingContent = {
                Switch(checked = state.manualFocus != null, onCheckedChange = null, enabled = capabilities.manualFocus)
            },
        ) {
            Text(stringResource(R.string.manual_focus))
        }
        val focus = state.manualFocus
        if (focus != null && capabilities.manualFocus) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_filter_hdr), contentDescription = stringResource(R.string.focus_far))
                // Diopters: 0 is infinity, larger is closer. Show far on the left like a lens barrel.
                AppSlider(
                    value = focus,
                    onValueChange = { actions.onManualFocus(it) },
                    valueRange = 0f..capabilities.minFocusDiopters,
                    modifier = Modifier.weight(1f),
                )
                Icon(painterResource(R.drawable.ic_local_florist), contentDescription = stringResource(R.string.focus_near))
            }
        }
    }
}

private fun WhiteBalance.icon(): Int = when (this) {
    WhiteBalance.AUTO -> R.drawable.ic_wb_auto
    WhiteBalance.DAYLIGHT -> R.drawable.ic_wb_sunny
    WhiteBalance.CLOUDY -> R.drawable.ic_wb_cloudy
    WhiteBalance.INCANDESCENT -> R.drawable.ic_wb_incandescent
    WhiteBalance.FLUORESCENT -> R.drawable.ic_wb_iridescent
}

private fun WhiteBalance.label(): Int = when (this) {
    WhiteBalance.AUTO -> R.string.wb_auto
    WhiteBalance.DAYLIGHT -> R.string.wb_daylight
    WhiteBalance.CLOUDY -> R.string.wb_cloudy
    WhiteBalance.INCANDESCENT -> R.string.wb_incandescent
    WhiteBalance.FLUORESCENT -> R.string.wb_fluorescent
}
