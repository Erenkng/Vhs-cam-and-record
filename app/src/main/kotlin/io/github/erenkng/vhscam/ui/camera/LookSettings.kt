package io.github.erenkng.vhscam.ui.camera

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.camera.LookFactory
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.CamcorderEffects
import io.github.erenkng.vhscam.core.look.ColorFlashParams
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.LookSetting
import io.github.erenkng.vhscam.core.look.LookTunings
import io.github.erenkng.vhscam.core.look.TapeSpeed
import io.github.erenkng.vhscam.core.look.VhsAdjustments
import io.github.erenkng.vhscam.settings.AppSettings
import io.github.erenkng.vhscam.ui.components.AppSlider
import io.github.erenkng.vhscam.ui.components.ConnectedToggleGroup
import io.github.erenkng.vhscam.ui.components.groupToggleColors
import io.github.erenkng.vhscam.ui.components.groupedRowColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Everything that shapes [look]: its strength and the settings made for it (a Super 8's
 * projector speed, black and white film's lens filter, the 8-bit camera's screen...). VHS has
 * its tape speed, tape wear and fine tuning instead.
 *
 * @param onChange gets a transform of the settings, as the camera's settings are changed.
 */
@Composable
fun LookSettingsControls(
    look: Look,
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(look.label()),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onChange { LookFactory.reset(it, look) } },
                enabled = enabled && !LookFactory.isDefault(settings, look),
                shapes = ButtonDefaults.shapes(),
            ) {
                Icon(painterResource(R.drawable.ic_restart_alt), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.look_settings_reset))
            }
        }
        if (look == Look.VHS) {
            VhsControls(settings, onChange, enabled)
        } else {
            SettingSlider(
                title = R.string.intensity,
                value = settings.intensity(look),
                valueText = percent(settings.intensity(look)),
                enabled = enabled,
                onChange = { v -> onChange { LookFactory.withIntensity(it, look, v) } },
            )
            TunedControls(look, settings, onChange, enabled)
        }
    }
}

@Composable
private fun TunedControls(
    look: Look,
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    enabled: Boolean,
) {
    val tuning = settings.tuning(look)
    fun set(setting: LookSetting, value: Float) = onChange { LookFactory.withTuning(it, look, setting, value) }
    for (setting in LookTunings.settings(look)) {
        when (setting.kind) {
            LookSetting.Kind.SLIDER -> SettingSlider(
                title = setting.label(),
                help = setting.help(),
                value = tuning[setting],
                valueText = setting.valueText(tuning[setting]),
                enabled = enabled,
                onChange = { v -> set(setting, v) },
            )
            LookSetting.Kind.SWITCH -> SettingSwitch(
                title = setting.label(),
                help = setting.help(),
                checked = tuning.on(setting),
                enabled = enabled,
                onChange = { on -> set(setting, if (on) 1f else 0f) },
            )
            LookSetting.Kind.CHOICE -> SettingChoice(
                title = setting.label(),
                help = setting.help(),
                options = (0 until setting.options).toList(),
                selected = tuning.choice(setting),
                enabled = enabled,
                onSelect = { index -> set(setting, index.toFloat()) },
            ) { index -> ChoiceLabel(setting, index) }
        }
    }
}

@Composable
private fun VhsControls(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, enabled: Boolean) {
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    SettingChoice(
        title = R.string.tape_speed,
        help = R.string.tape_speed_help,
        options = TapeSpeed.entries,
        selected = settings.tapeSpeed,
        enabled = enabled,
        onSelect = { speed -> onChange { it.copy(tapeSpeed = speed) } },
    ) { speed -> Text(stringResource(speed.label())) }
    SettingSlider(
        title = R.string.wear,
        value = settings.vhs.wear,
        valueText = percent(settings.vhs.wear),
        enabled = enabled,
        onChange = { v -> onChange { it.copy(vhs = it.vhs.copy(wear = v)) } },
    )
    val arrow by animateFloatAsState(if (showAdvanced) 90f else 0f, label = "arrow")
    ListItem(
        onClick = { showAdvanced = !showAdvanced },
        colors = groupedRowColors(),
        trailingContent = {
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.rotate(arrow))
        },
    ) {
        Text(stringResource(R.string.advanced))
    }
    AnimatedVisibility(visible = showAdvanced) {
        VhsFineTuning(settings.vhs, enabled) { transform -> onChange { it.copy(vhs = transform(it.vhs)) } }
    }
}

/** The VHS fine-tuning multipliers, 0..2 with 1 as the tape speed's preset. */
@Composable
private fun VhsFineTuning(vhs: VhsAdjustments, enabled: Boolean, onChange: ((VhsAdjustments) -> VhsAdjustments) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
        @Composable
        fun row(title: Int, value: Float, update: VhsAdjustments.(Float) -> VhsAdjustments) = SettingSlider(
            title = title,
            value = value / 2f,
            valueText = percent(value / 2f, designed = 0.5f),
            enabled = enabled,
            onChange = { v -> onChange { it.update(v * 2f) } },
        )
        row(R.string.color_bleed, vhs.colorBleed) { copy(colorBleed = it) }
        row(R.string.noise, vhs.noise) { copy(noise = it) }
        row(R.string.tracking, vhs.tracking) { copy(tracking = it) }
        row(R.string.jitter, vhs.jitter) { copy(jitter = it) }
        row(R.string.sharpen, vhs.sharpen) { copy(sharpen = it) }
        row(R.string.head_switch, vhs.headSwitch) { copy(headSwitch = it) }
        row(R.string.scanlines, vhs.scanlines) { copy(scanlines = it) }
        row(R.string.vignette, vhs.vignette) { copy(vignette = it) }
    }
}

/**
 * A titled slider over 0..1 whose middle is the look as designed: it clicks into the middle
 * when dragged close to it, so the designed value is easy to get back to.
 */
@Composable
private fun SettingSlider(
    @StringRes title: Int,
    value: Float,
    valueText: String,
    onChange: (Float) -> Unit,
    @StringRes help: Int? = null,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (help != null) {
            Text(
                stringResource(help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AppSlider(
            value = value,
            onValueChange = { v ->
                val snapped = if (abs(v - MIDDLE) < SNAP) MIDDLE else v
                if (snapped == MIDDLE && value != MIDDLE) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onChange(snapped)
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SettingSwitch(
    @StringRes title: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    @StringRes help: Int? = null,
    enabled: Boolean = true,
) {
    SegmentedListItem(
        checked = checked,
        onCheckedChange = onChange,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        enabled = enabled,
        colors = groupedRowColors(),
        supportingContent = if (help != null) {
            { Text(stringResource(help)) }
        } else {
            null
        },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    ) {
        Text(stringResource(title))
    }
}

@Composable
private fun <T> SettingChoice(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    @StringRes help: Int? = null,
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
        Spacer(Modifier.height(2.dp))
    }
}

private const val MIDDLE = 0.5f
private const val SNAP = 0.03f

/** A 0..1 slider as a percentage of the look as designed, which sits at [designed]. */
private fun percent(value: Float, designed: Float = 0.5f): String = "${(value / designed * 100f).roundToInt()}%"

/** Sliders that move the look either way from its design, shown as -100..+100. */
private val SIGNED = setOf(
    LookSetting.CONTRAST, LookSetting.SATURATION, LookSetting.GRAIN_SIZE, LookSetting.GAIN, LookSetting.BRIGHTNESS,
    LookSetting.PRINT_DARKNESS, LookSetting.ANGLE, LookSetting.ZOOM, LookSetting.GLITCH_RATE,
)

private fun LookSetting.valueText(value: Float): String {
    val offset = 2f * value - 1f
    return when (this) {
        // A stop either way.
        LookSetting.EXPOSURE -> if (abs(offset) < 0.05f) "0 EV" else String.format(Locale.ROOT, "%+.1f EV", offset).replace('-', '−')
        in SIGNED -> (offset * 100f).roundToInt().let { if (it > 0) "+$it" else if (it < 0) "−${-it}" else "0" }
        else -> percent(value)
    }
}

@StringRes
private fun LookSetting.label(): Int = when (this) {
    LookSetting.EXPOSURE -> R.string.tune_exposure
    LookSetting.CONTRAST -> R.string.tune_contrast
    LookSetting.SATURATION -> R.string.tune_saturation
    LookSetting.WARMTH -> R.string.tune_warmth
    LookSetting.FADE -> R.string.tune_fade
    LookSetting.GRAIN -> R.string.tune_grain
    LookSetting.GRAIN_SIZE -> R.string.tune_grain_size
    LookSetting.HALATION -> R.string.tune_halation
    LookSetting.LIGHT_LEAK -> R.string.tune_light_leak
    LookSetting.VIGNETTE -> R.string.tune_vignette
    LookSetting.TEAL_SHADOWS -> R.string.tune_teal_shadows
    LookSetting.COLOR_SHIFT -> R.string.tune_color_shift
    LookSetting.INFRARED -> R.string.tune_infrared
    LookSetting.CORNER_BLUR -> R.string.tune_corner_blur
    LookSetting.BW_FILTER -> R.string.tune_bw_filter
    LookSetting.MOUNT -> R.string.tune_mount
    LookSetting.FLASH -> R.string.tune_flash
    LookSetting.PLASTIC_LENS -> R.string.tune_plastic_lens
    LookSetting.INSTANT_FILM -> R.string.tune_instant_film
    LookSetting.CHEMISTRY -> R.string.tune_chemistry
    LookSetting.SOFTNESS -> R.string.tune_softness
    LookSetting.GLOW -> R.string.tune_glow
    LookSetting.SUPER8_SPEED -> R.string.tune_super8_speed
    LookSetting.FLICKER -> R.string.tune_flicker
    LookSetting.GATE_WEAVE -> R.string.tune_gate_weave
    LookSetting.DUST -> R.string.tune_dust
    LookSetting.GATE_EDGE -> R.string.tune_gate_edge
    LookSetting.FISHEYE -> R.string.tune_fisheye
    LookSetting.LENS_HOOD -> R.string.tune_lens_hood
    LookSetting.INTERLACE -> R.string.tune_interlace
    LookSetting.SHARPEN -> R.string.tune_sharpen
    LookSetting.GAIN -> R.string.tune_gain
    LookSetting.IR_LAMP -> R.string.tune_ir_lamp
    LookSetting.GHOSTING -> R.string.tune_ghosting
    LookSetting.NOISE -> R.string.tune_noise
    LookSetting.CURVATURE -> R.string.tune_curvature
    LookSetting.PHOSPHOR_MASK -> R.string.tune_phosphor_mask
    LookSetting.SCANLINES -> R.string.tune_scanlines
    LookSetting.GLARE -> R.string.tune_glare
    LookSetting.FRINGING -> R.string.tune_fringing
    LookSetting.HIGHLIGHT_CLIP -> R.string.tune_highlight_clip
    LookSetting.JPEG -> R.string.tune_jpeg
    LookSetting.SMEAR -> R.string.tune_smear
    LookSetting.PALETTE -> R.string.tune_palette
    LookSetting.BRIGHTNESS -> R.string.tune_brightness
    LookSetting.EDGE -> R.string.tune_edge
    LookSetting.DITHER -> R.string.tune_dither
    LookSetting.WEBCAM_RATE -> R.string.tune_webcam_rate
    LookSetting.AUTO_EXPOSURE -> R.string.tune_auto_exposure
    LookSetting.COLOR_CAST -> R.string.tune_color_cast
    LookSetting.COMPRESSION -> R.string.tune_compression
    LookSetting.PRINT_DARKNESS -> R.string.tune_print_darkness
    LookSetting.PAPER -> R.string.tune_paper
    LookSetting.CCTV_RATE -> R.string.tune_cctv_rate
    LookSetting.WIDE_ANGLE -> R.string.tune_wide_angle
    LookSetting.HUM -> R.string.tune_hum
    LookSetting.HEAT_PALETTE -> R.string.tune_heat_palette
    LookSetting.BODY_HEAT -> R.string.tune_body_heat
    LookSetting.HEAT_RATE -> R.string.tune_webcam_rate
    LookSetting.HUD -> R.string.tune_hud
    LookSetting.RGB_SPLIT -> R.string.tune_rgb_split
    LookSetting.TEARING -> R.string.tune_tearing
    LookSetting.BLOCKS -> R.string.tune_blocks
    LookSetting.BIT_CRUSH -> R.string.tune_bit_crush
    LookSetting.GLITCH_RATE -> R.string.tune_glitch_rate
    LookSetting.TOY_FILM -> R.string.tune_toy_film
    LookSetting.FILM_BORDER -> R.string.tune_film_border
    LookSetting.PLATE -> R.string.tune_plate
    LookSetting.PLATE_EDGE -> R.string.tune_plate_edge
    LookSetting.FISHEYE_FRAME -> R.string.tune_fisheye_frame
    LookSetting.STAR_POINTS -> R.string.tune_star_points
    LookSetting.RAY_LENGTH -> R.string.tune_ray_length
    LookSetting.SPARKLE -> R.string.tune_sparkle
    LookSetting.ANGLE -> R.string.tune_angle
    LookSetting.RAINBOW -> R.string.tune_rainbow
    LookSetting.PRISM_SHAPE -> R.string.tune_prism_shape
    LookSetting.SPREAD -> R.string.tune_spread
    LookSetting.COPIES -> R.string.tune_copies
    LookSetting.DISPERSION -> R.string.tune_dispersion
    LookSetting.MIRRORS -> R.string.tune_mirrors
    LookSetting.ZOOM -> R.string.tune_zoom
    LookSetting.TUBE -> R.string.tune_tube
    LookSetting.SPIN -> R.string.tune_spin
    LookSetting.GLASSES -> R.string.tune_glasses
    LookSetting.DEPTH -> R.string.tune_depth
    LookSetting.POP_OUT -> R.string.tune_pop_out
    LookSetting.HALFTONE -> R.string.tune_halftone
    LookSetting.GEL -> R.string.tune_gel
    LookSetting.FLASH_REACH -> R.string.tune_flash_reach
}

@StringRes
private fun LookSetting.help(): Int? = when (this) {
    LookSetting.EXPOSURE -> R.string.tune_exposure_help
    LookSetting.HALATION -> R.string.tune_halation_help
    LookSetting.INFRARED -> R.string.tune_infrared_help
    LookSetting.BW_FILTER -> R.string.tune_bw_filter_help
    LookSetting.FLASH -> R.string.tune_flash_help
    LookSetting.SUPER8_SPEED -> R.string.tune_super8_speed_help
    LookSetting.GATE_EDGE -> R.string.tune_gate_edge_help
    LookSetting.IR_LAMP -> R.string.tune_ir_lamp_help
    LookSetting.GHOSTING -> R.string.tune_ghosting_help
    LookSetting.JPEG -> R.string.tune_jpeg_help
    LookSetting.DITHER -> R.string.tune_dither_help
    LookSetting.PRINT_DARKNESS -> R.string.tune_print_darkness_help
    LookSetting.CCTV_RATE -> R.string.tune_cctv_rate_help
    LookSetting.HEAT_PALETTE -> R.string.tune_heat_palette_help
    LookSetting.BODY_HEAT -> R.string.tune_body_heat_help
    LookSetting.HEAT_RATE -> R.string.tune_heat_rate_help
    LookSetting.HUD -> R.string.tune_hud_help
    LookSetting.BLOCKS -> R.string.tune_blocks_help
    LookSetting.BIT_CRUSH -> R.string.tune_bit_crush_help
    LookSetting.GLITCH_RATE -> R.string.tune_glitch_rate_help
    LookSetting.TOY_FILM -> R.string.tune_toy_film_help
    LookSetting.FILM_BORDER -> R.string.tune_film_border_help
    LookSetting.PLATE -> R.string.tune_plate_help
    LookSetting.SPARKLE -> R.string.tune_sparkle_help
    LookSetting.RAINBOW -> R.string.tune_rainbow_help
    LookSetting.PRISM_SHAPE -> R.string.tune_prism_shape_help
    LookSetting.TUBE -> R.string.tune_tube_help
    LookSetting.SPIN -> R.string.tune_spin_help
    LookSetting.POP_OUT -> R.string.tune_pop_out_help
    LookSetting.HALFTONE -> R.string.tune_halftone_help
    LookSetting.GEL -> R.string.tune_gel_help
    else -> null
}

/** A choice's label: its name, or for colours (a flash gel, 3D glasses) the colours themselves. */
@Composable
private fun ChoiceLabel(setting: LookSetting, index: Int) {
    val swatches = when (setting) {
        LookSetting.GEL -> ColorFlashParams.GELS[index].let { (r, g, b) -> listOf(Color(r, g, b)) }
        LookSetting.GLASSES -> GLASSES[index]
        else -> null
    }
    if (swatches == null) {
        Text(setting.choiceLabel(index), maxLines = 1)
        return
    }
    val description = setting.choiceLabel(index)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        for (color in swatches) {
            Box(
                Modifier
                    .size(16.dp)
                    .background(color, CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
            )
        }
    }
}

/** The lenses of the 3D glasses, left and right: red and cyan, red and blue, green and magenta. */
private val GLASSES = listOf(
    listOf(Color(0xFFE53935), Color(0xFF00BCD4)),
    listOf(Color(0xFFE53935), Color(0xFF1E5BFF)),
    listOf(Color(0xFF2EBD3A), Color(0xFFD81B9F)),
)

@Composable
private fun LookSetting.choiceLabel(index: Int): String {
    val rates = LookTunings.frameRates(this)
    if (rates.isNotEmpty()) return stringResource(R.string.fps_value, rates[index])
    val counts = LookTunings.counts(this)
    if (counts.isNotEmpty()) return counts[index].toString()
    return stringResource(
        when (this) {
            LookSetting.BW_FILTER -> listOf(
                R.string.tune_bw_filter_none, R.string.tune_bw_filter_yellow, R.string.tune_bw_filter_red,
                R.string.tune_bw_filter_green,
            )[index]
            LookSetting.INSTANT_FILM -> listOf(R.string.tune_instant_color, R.string.tune_instant_mono)[index]
            LookSetting.PALETTE -> listOf(
                R.string.tune_palette_green, R.string.tune_palette_pocket, R.string.tune_palette_light,
                R.string.tune_palette_printer,
            )[index]
            LookSetting.HEAT_PALETTE -> listOf(
                R.string.tune_heat_iron, R.string.tune_heat_rainbow, R.string.tune_heat_white, R.string.tune_heat_black,
            )[index]
            LookSetting.TOY_FILM -> listOf(R.string.tune_instant_color, R.string.tune_toy_cross, R.string.tune_instant_mono)[index]
            LookSetting.PLATE -> listOf(R.string.tune_plate_tin, R.string.tune_plate_glass, R.string.tune_plate_silver)[index]
            LookSetting.FISHEYE_FRAME -> listOf(R.string.tune_fisheye_circle, R.string.tune_fisheye_full)[index]
            LookSetting.PRISM_SHAPE -> listOf(R.string.tune_prism_row, R.string.tune_prism_ring, R.string.tune_prism_mirror)[index]
            LookSetting.GLASSES -> listOf(
                R.string.tune_glasses_red_cyan, R.string.tune_glasses_red_blue, R.string.tune_glasses_green_magenta,
            )[index]
            LookSetting.GEL -> listOf(
                R.string.tune_gel_red, R.string.tune_gel_pink, R.string.tune_gel_blue, R.string.tune_gel_green,
                R.string.tune_gel_yellow,
            )[index]
            else -> error("$this has no choices")
        },
    )
}

/**
 * The camcorder effect's own setting: night vision's gain, the sepia's depth, black and white's
 * contrast, the mosaic's blocks, the strobe's speed or the trail's length.
 *
 * @param compact a single row (label, slider, value) to float over the picture.
 */
@Composable
fun EffectLevelSlider(
    effect: CamcorderEffect,
    level: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    // The strobe steps through whole frames: 5, 6, 7.5, 10 or 15 pictures a second.
    val steps = if (effect == CamcorderEffect.STROBE) 3 else 0
    val onValue: (Float) -> Unit = { v ->
        val snapped = if (steps == 0 && abs(v - MIDDLE) < SNAP) MIDDLE else v
        if (snapped == MIDDLE && level != MIDDLE) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onChange(snapped)
    }
    val label = stringResource(effect.levelLabel())
    val value = effect.levelText(level)
    if (compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            AppSlider(value = level, onValueChange = onValue, steps = steps, modifier = Modifier.weight(1f))
            Text(
                value,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                modifier = Modifier.width(56.dp),
            )
        }
    } else {
        Column(modifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    value,
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                stringResource(effect.levelHelp()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppSlider(value = level, onValueChange = onValue, steps = steps, modifier = Modifier.fillMaxWidth())
        }
    }
}

@StringRes
private fun CamcorderEffect.levelLabel(): Int = when (this) {
    CamcorderEffect.NONE, CamcorderEffect.NIGHT_VISION -> R.string.effect_level_night
    CamcorderEffect.SEPIA -> R.string.effect_level_sepia
    CamcorderEffect.MONO -> R.string.effect_level_mono
    CamcorderEffect.MOSAIC -> R.string.effect_level_mosaic
    CamcorderEffect.STROBE -> R.string.effect_level_strobe
    CamcorderEffect.TRAIL -> R.string.effect_level_trail
}

@StringRes
private fun CamcorderEffect.levelHelp(): Int = when (this) {
    CamcorderEffect.NONE, CamcorderEffect.NIGHT_VISION -> R.string.effect_help_night
    CamcorderEffect.SEPIA -> R.string.effect_help_sepia
    CamcorderEffect.MONO -> R.string.effect_help_mono
    CamcorderEffect.MOSAIC -> R.string.effect_help_mosaic
    CamcorderEffect.STROBE -> R.string.effect_help_strobe
    CamcorderEffect.TRAIL -> R.string.effect_help_trail
}

@Composable
private fun CamcorderEffect.levelText(level: Float): String = when (this) {
    CamcorderEffect.STROBE -> {
        val rate = CamcorderEffects.strobeRate(level)
        stringResource(R.string.fps_value_decimal, if (rate % 1f == 0f) rate.toInt().toString() else String.format(Locale.ROOT, "%.1f", rate))
    }
    CamcorderEffect.MONO -> ((2f * level - 1f) * 100f).roundToInt().let { if (it > 0) "+$it" else if (it < 0) "−${-it}" else "0" }
    else -> percent(level)
}
