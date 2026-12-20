package io.github.erenkng.vhscam.ui.camera

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
 * Quick controls, as on a phone's own camera: the less used switches, as big round buttons in
 * a grid that drops down from the top bar. Photos offer the shooting modes (one photo,
 * photobooth, double exposure, stop-motion); video the fader; the camcorder look its effect
 * buttons; and every look its own settings.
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
        shape = RoundedCornerShape(28.dp),
        color = Color(0xE6161616),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            maxItemsInEachRow = 4,
        ) {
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
        }
    }
}

/** A round button with its name under it; filled white while it is on. */
@Composable
private fun QuickButton(
    icon: Int,
    label: String,
    checked: Boolean,
    rotation: Float,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(76.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
            .padding(vertical = 4.dp),
    ) {
        Box(
            Modifier
                .size(52.dp)
                .background(if (checked) Color.White else Color.White.copy(alpha = 0.12f), CircleShape)
                .border(1.dp, Color.White.copy(alpha = if (checked) 0f else 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = if (checked) Color.Black else Color.White,
                modifier = Modifier.size(24.dp).rotate(rotation),
            )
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
