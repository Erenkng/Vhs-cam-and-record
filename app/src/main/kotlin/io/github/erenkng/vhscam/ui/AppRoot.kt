package io.github.erenkng.vhscam.ui

import kotlinx.coroutines.flow.first
import io.github.erenkng.vhscam.update.Updater
import io.github.erenkng.vhscam.update.UpdatePrompt
import io.github.erenkng.vhscam.update.Release
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation.NavDestination.Companion.hasRoute
import io.github.erenkng.vhscam.ui.components.LocalNavAnimatedVisibilityScope
import io.github.erenkng.vhscam.ui.components.LocalSharedTransitionScope
import android.Manifest
import android.content.ContentUris
import android.content.pm.PackageManager
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import io.github.erenkng.vhscam.VhsCamApp
import io.github.erenkng.vhscam.launch.LaunchDestination
import io.github.erenkng.vhscam.ui.camera.CameraScreen
import io.github.erenkng.vhscam.ui.gallery.GalleryScreen
import io.github.erenkng.vhscam.ui.gallery.GalleryViewModel
import io.github.erenkng.vhscam.ui.gallery.ViewerScreen
import io.github.erenkng.vhscam.ui.launch.CrtPowerOn
import io.github.erenkng.vhscam.ui.onboarding.OnboardingScreen
import io.github.erenkng.vhscam.ui.permission.PermissionScreen
import io.github.erenkng.vhscam.ui.restyle.RestyleScreen
import io.github.erenkng.vhscam.ui.restyle.RestyleViewModel
import io.github.erenkng.vhscam.ui.settings.LicensesScreen
import io.github.erenkng.vhscam.ui.settings.SettingsScreen
import io.github.erenkng.vhscam.ui.theme.VhsCamTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object CameraRoute

@Serializable
data object GalleryRoute

@Serializable
data class ViewerRoute(val index: Int)

@Serializable
data class RestyleRoute(val mediaId: Long)

@Serializable
data object SettingsRoute

@Serializable
data object LicensesRoute

@Composable
fun AppRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as VhsCamApp
    // Null until the settings are read, so returning users never see the onboarding flash by.
    val settings by app.container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    fun cameraGranted() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    var hasCamera by remember { mutableStateOf(cameraGranted()) }
    // The user may grant the permission from system settings and come back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { hasCamera = cameraGranted() }
    val scope = rememberCoroutineScope()
    // The screen powers on at launch, and again when the onboarding hands over to the camera.
    var powerOns by rememberSaveable { mutableIntStateOf(1) }
    var poweringOn by rememberSaveable { mutableStateOf(true) }

    val loaded = settings
    VhsCamTheme(dynamicColor = loaded?.dynamicColor ?: false) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            when {
                loaded == null -> Unit
                !loaded.onboardingDone -> OnboardingScreen(
                    dynamicColor = loaded.dynamicColor,
                    onDone = {
                        powerOns++
                        poweringOn = true
                        scope.launch { app.container.settings.update { it.copy(onboardingDone = true) } }
                    },
                )
                !hasCamera -> PermissionScreen(onGranted = { hasCamera = true })
                else -> AppNavigation(app)
            }
            if (poweringOn) {
                key(powerOns) { CrtPowerOn(onFinished = { poweringOn = false }) }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppNavigation(app: VhsCamApp) {
    val nav = rememberNavController()
    // A launch from outside the app (the widget, the lock screen) may ask for a screen.
    val destination by app.container.launchDestination.collectAsStateWithLifecycle()
    LaunchedEffect(destination) {
        val target = destination ?: return@LaunchedEffect
        app.container.launchDestination.value = null
        nav.popBackStack(CameraRoute, inclusive = false)
        when (target) {
            LaunchDestination.CAMERA -> Unit
            LaunchDestination.GALLERY -> nav.navigate(GalleryRoute)
            LaunchDestination.SETTINGS -> nav.navigate(SettingsRoute)
        }
    }
    // A new release is offered once, in a sheet over whatever is on screen; after that it is
    // only in Settings → Check for updates.
    var offered by remember { mutableStateOf<Release?>(null) }
    LaunchedEffect(Unit) {
        val release = runCatching { Updater.check(Updater.installedVersion(app)) }.getOrNull() ?: return@LaunchedEffect
        if (release.version != app.container.settings.settings.first().updatePrompted) {
            offered = release
            app.container.settings.update { it.copy(updatePrompted = release.version) }
        }
    }
    offered?.let { release -> UpdatePrompt(release, onDismiss = { offered = null }) }

    SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
    NavHost(
        navController = nav,
        startDestination = CameraRoute,
        // Screens slide in over the one they open from, which eases back and dims. Going back,
        // the screen shrinks a little and drifts aside as it fades, revealing the one under it,
        // the way Android's back gesture does; it follows the gesture as it is dragged.
        enterTransition = { slideInHorizontally(navSpatial()) { it } },
        exitTransition = { coveredExit() },
        popEnterTransition = { revealedEnter() },
        popExitTransition = { backExit() },
    ) {
        // The camera's picture stays where it is underneath; it only dims.
        composable<CameraRoute>(
            exitTransition = { fadeOut(navEffects(), targetAlpha = DIMMED) },
            popEnterTransition = { fadeIn(navEffects(), initialAlpha = DIMMED) },
        ) {
            CameraScreen(
                onOpenGallery = { nav.navigate(GalleryRoute) },
                onOpenSettings = { nav.navigate(SettingsRoute) },
            )
        }
        // Under an open shot the grid stays where it is, so the shot can shrink back into it.
        composable<GalleryRoute>(
            exitTransition = {
                if (targetState.destination.hasRoute<ViewerRoute>()) {
                    ExitTransition.KeepUntilTransitionsFinished
                } else {
                    coveredExit()
                }
            },
            popEnterTransition = {
                if (initialState.destination.hasRoute<ViewerRoute>()) {
                    EnterTransition.None
                } else {
                    revealedEnter()
                }
            },
        ) {
            val gallery: GalleryViewModel = viewModel(factory = GalleryViewModel.factory(app.container))
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                GalleryScreen(
                    viewModel = gallery,
                    onBack = { nav.popBackStack() },
                    onOpen = { index -> nav.navigate(ViewerRoute(index)) },
                )
            }
        }
        // A shot opens by growing out of its square in the grid and closes by shrinking back
        // into it; the black behind it fades.
        composable<ViewerRoute>(
            enterTransition = { fadeIn(navEffects()) },
            popExitTransition = { fadeOut(navEffects()) },
        ) { entry ->
            val route = entry.toRoute<ViewerRoute>()
            val galleryEntry = remember(entry) { nav.getBackStackEntry<GalleryRoute>() }
            val gallery: GalleryViewModel = viewModel(
                viewModelStoreOwner = galleryEntry,
                factory = GalleryViewModel.factory(app.container),
            )
            CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                ViewerScreen(
                    viewModel = gallery,
                    startIndex = route.index,
                    onBack = { nav.popBackStack() },
                    onRestyle = { item -> nav.navigate(RestyleRoute(ContentUris.parseId(item.uri))) },
                )
            }
        }
        composable<RestyleRoute> { entry ->
            val route = entry.toRoute<RestyleRoute>()
            val restyle: RestyleViewModel = viewModel(factory = RestyleViewModel.factory(app.container, route.mediaId))
            RestyleScreen(viewModel = restyle, onBack = { nav.popBackStack() })
        }
        composable<SettingsRoute> {
            SettingsScreen(onBack = { nav.popBackStack() }, onOpenLicenses = { nav.navigate(LicensesRoute) })
        }
        composable<LicensesRoute> {
            LicensesScreen(onBack = { nav.popBackStack() })
        }
    }
    }
    }
}

/** A screen being covered by a new one: it eases back a little and dims. */
private fun coveredExit(): ExitTransition =
    slideOutHorizontally(navSpatial()) { -it / 5 } + fadeOut(navEffects(), targetAlpha = DIMMED)

/** The screen under one going back: it comes forward out of the dimness. */
private fun revealedEnter(): EnterTransition =
    slideInHorizontally(navSpatial()) { -it / 10 } +
        scaleIn(navSpatial(), initialScale = 0.96f) +
        fadeIn(navEffects(), initialAlpha = DIMMED)

/** The screen going back: it shrinks, drifts towards the edge and fades away. */
private fun backExit(): ExitTransition =
    scaleOut(navSpatial(), targetScale = 0.88f) +
        slideOutHorizontally(navSpatial()) { it / 6 } +
        fadeOut(navEffects())

/** How far a screen dims while another one covers it. */
private const val DIMMED = 0.55f

/** Material's emphasized easing: quick off the mark, a long gentle landing. */
private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun <T> navSpatial() = tween<T>(NAV_MILLIS, easing = Emphasized)

private fun <T> navEffects() = tween<T>(NAV_MILLIS * 2 / 3, easing = Emphasized)

private const val NAV_MILLIS = 420
