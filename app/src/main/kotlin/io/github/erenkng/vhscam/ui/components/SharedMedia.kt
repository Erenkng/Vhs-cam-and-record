package io.github.erenkng.vhscam.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** The app's shared-element scope, so a shot can fly between the gallery and the viewer. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The animation of the screen being shown, which shared elements follow. */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Marks this as the picture of the shot [key]: opening it grows the grid's square into the
 * viewer, and closing it shrinks it back into its square. Does nothing outside navigation
 * (previews, screenshot tests).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedMedia(key: String): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sharedMedia.sharedElement(
            sharedContentState = rememberSharedContentState("media-$key"),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ -> tween(SHARED_MILLIS, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)) },
        )
    }
}

private const val SHARED_MILLIS = 380
