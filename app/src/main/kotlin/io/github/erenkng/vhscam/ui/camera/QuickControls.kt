package io.github.erenkng.vhscam.ui.camera

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.BorderStroke
import io.github.erenkng.vhscam.core.look.AspectSetting
import io.github.erenkng.vhscam.settings.TimerSetting
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.erenkng.vhscam.R
import io.github.erenkng.vhscam.core.look.CamcorderEffect
import io.github.erenkng.vhscam.core.look.Look
import io.github.erenkng.vhscam.core.look.ShotKind

/**
 * Quick controls, as on a Galaxy's own camera (One UI 9): everything but the shutter, zoom and
 * flash, as round buttons in a narrow frosted strip that rises from the four-dot button beside
 * the zoom and leaves the picture in view; it scrolls sideways when they don't all fit. The timer and the
 * frame come first; then photos offer the shooting modes (one photo, photobooth, double
 * exposure, stop-motion) and video the fader; the camcorder look its effect buttons; every
 * look its own settings; and the app's settings last.
 */
@Composable
fun QuickControls(
    state: CameraUiState,
    actions: CameraActions,
    rotation: Float,
    effectRowOpen: Boolean,
    onToggleEffectRow: () -> Unit,
    onOpenLookSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    Surface(
        shape = RoundedCornerShape(32.dp),
        // Frosted rather than solid, so the picture stays in view behind it.
        color = Color(0x8C202022),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val timerLabel = stringResource(R.string.quick_timer)
            QuickButton(
                icon = when (settings.timer) {
                    TimerSetting.OFF -> R.drawable.ic_timer_off
                    TimerSetting.THREE -> R.drawable.ic_timer_3_alt_1
                    TimerSetting.TEN -> R.drawable.ic_timer_10_alt_1
                },
                label = timerLabel,
                checked = settings.timer != TimerSetting.OFF,
                rotation = rotation,
                // The photobooth runs its own countdown.
                enabled = settings.shot != ShotKind.BOOTH || state.isFilming,
                onClick = {
                    val next = TimerSetting.entries[(settings.timer.ordinal + 1) % TimerSetting.entries.size]
                    actions.onSettingsChange { it.copy(timer = next) }
                },
            )
            // Video, and looks without a frame of their own, let you pick the frame; other looks
            // have their own (3:2 film, square instant).
            val aspectChoice = state.isFilming || state.activeLook.cropAspect == null
            QuickButton(
                icon = null,
                text = if (aspectChoice) {
                    stringResource(if (settings.aspect == AspectSetting.RATIO_4_3) R.string.aspect_4_3 else R.string.aspect_16_9)
                } else {
                    frameLabel(state.activeLook.cropAspect)
                },
                label = stringResource(R.string.quick_aspect),
                checked = false,
                rotation = rotation,
                enabled = aspectChoice,
                onClick = {
                    val next = if (settings.aspect == AspectSetting.RATIO_4_3) AspectSetting.RATIO_16_9 else AspectSetting.RATIO_4_3
                    actions.onSettingsChange { it.copy(aspect = next) }
                },
            )
            if (state.isFilming) {
                QuickButton(
                    icon = R.drawable.ic_gradient,
                    label = stringResource(R.string.quick_fader),
                    checked = settings.fade,
                    rotation = rotation,
                    onClick = { actions.onSettingsChange { it.copy(fade = !it.fade) } },
                )
            } else {
                // Pro mode takes single photos only.
                ShotKind.entries.forEach { kind ->
                    val shot = if (state.isPro) ShotKind.SINGLE else settings.shot
                    QuickButton(
                        icon = kind.icon(),
                        label = stringResource(kind.label()),
                        checked = shot == kind,
                        rotation = rotation,
                        enabled = !state.isPro || kind == ShotKind.SINGLE,
                        onClick = { actions.onSettingsChange { it.copy(shot = kind) } },
                    )
                }
            }
            if (state.activeLook == Look.VHS) {
                QuickButton(
                    icon = R.drawable.ic_auto_awesome,
                    label = stringResource(R.string.effects_button),
                    checked = effectRowOpen || settings.effect != CamcorderEffect.NONE,
                    rotation = rotation,
                    onClick = onToggleEffectRow,
                )
            }
            QuickButton(
                icon = R.drawable.ic_tune,
                label = stringResource(R.string.look_settings_tune),
                checked = false,
                rotation = rotation,
                onClick = onOpenLookSettings,
            )
            QuickButton(
                icon = R.drawable.ic_settings,
                label = stringResource(R.string.settings),
                checked = false,
                rotation = rotation,
                onClick = actions.onOpenSettings,
            )
        }
    }
}

/** A round button with its name under it; filled white while it is on. */
@Composable
private fun QuickButton(
    icon: Int?,
    label: String,
    checked: Boolean,
    rotation: Float,
    onClick: () -> Unit,
    enabled: Boolean = true,
    text: String? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(72.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
            .padding(vertical = 4.dp),
    ) {
        Box(
            Modifier
                .size(46.dp)
                .background(if (checked) Color.White else Color.White.copy(alpha = 0.12f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = if (checked) 0f else 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = if (checked) Color.Black else Color.White,
                    modifier = Modifier.size(24.dp).rotate(rotation),
                )
            } else if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = if (checked) Color.Black else Color.White,
                    modifier = Modifier.rotate(rotation),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** "3:2" for a look's own frame. */
private fun frameLabel(aspect: Float?): String {
    val ratio = aspect ?: (4f / 3f)
    val known = listOf(4 to 3, 16 to 9, 3 to 2, 1 to 1, 8 to 7, 5 to 4)
    val (w, h) = known.minBy { (w, h) -> kotlin.math.abs(w.toFloat() / h - ratio) }
    return "$w:$h"
}
