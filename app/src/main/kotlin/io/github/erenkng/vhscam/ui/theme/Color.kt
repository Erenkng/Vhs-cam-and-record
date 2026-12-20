package io.github.erenkng.vhscam.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Neutral greys with one blue accent, like a phone's own camera and settings: the picture and
// the looks bring the colour, not the frame around them. Light is near-white with white cards,
// dark is true black with dark grey cards. The wallpaper colours replace these when turned on
// (Android 12+).

/** The app's brand colour, for the launcher icon and anything else branded. */
val Jade = Color(0xFF00A86B)

/** The accent: buttons, switches and the chosen option. */
private val AccentLight = Color(0xFF0A62D9)
private val AccentDark = Color(0xFF5EA2FF)

val BrandLightColors = lightColorScheme(
    primary = AccentLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E6FB),
    onPrimaryContainer = Color(0xFF062B5E),
    inversePrimary = AccentDark,
    secondary = Color(0xFF4A4A4F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E4E8),
    onSecondaryContainer = Color(0xFF1C1C1F),
    tertiary = Color(0xFF5B5B61),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8E8EC),
    onTertiaryContainer = Color(0xFF1C1C1F),
    background = Color(0xFFF4F4F6),
    onBackground = Color(0xFF111113),
    surface = Color(0xFFF4F4F6),
    onSurface = Color(0xFF111113),
    surfaceVariant = Color(0xFFE2E2E6),
    onSurfaceVariant = Color(0xFF5C5C63),
    surfaceTint = Color(0x00000000),
    inverseSurface = Color(0xFF2A2A2E),
    inverseOnSurface = Color(0xFFF2F2F4),
    error = Color(0xFFD32F2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    outline = Color(0xFF8E8E95),
    outlineVariant = Color(0xFFD3D3D8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFEDEDF0),
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCDCE0),
)

val BrandDarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF00214D),
    primaryContainer = Color(0xFF173A6B),
    onPrimaryContainer = Color(0xFFD9E6FB),
    inversePrimary = AccentLight,
    secondary = Color(0xFFC6C6CC),
    onSecondary = Color(0xFF1C1C1F),
    secondaryContainer = Color(0xFF2C2C30),
    onSecondaryContainer = Color(0xFFE4E4E8),
    tertiary = Color(0xFFB9B9C0),
    onTertiary = Color(0xFF1C1C1F),
    tertiaryContainer = Color(0xFF333338),
    onTertiaryContainer = Color(0xFFE8E8EC),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F2F4),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F2F4),
    surfaceVariant = Color(0xFF2C2C30),
    onSurfaceVariant = Color(0xFFA9A9B0),
    surfaceTint = Color(0x00000000),
    inverseSurface = Color(0xFFF2F2F4),
    inverseOnSurface = Color(0xFF1C1C1F),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF77777E),
    outlineVariant = Color(0xFF38383D),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2C2C30),
    surfaceContainer = Color(0xFF1A1A1C),
    surfaceContainerHigh = Color(0xFF1F1F22),
    surfaceContainerHighest = Color(0xFF2A2A2E),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceDim = Color(0xFF000000),
)

/** Fixed colours that must not follow the wallpaper: recording red and the OSD amber. */
object CameraColors {
    val Record = Color(0xFFFF3B30)
    val RecordContainer = Color(0xFF5C0B07)
    val OnRecord = Color.White
    val Scrim = Color(0x99000000)
    val ControlSurface = Color(0x66000000)
    val Amber = Color(0xFFFFB238)

    /** A phone camera's yellow: the chosen look, zoom and mode on the camera screen. */
    val Accent = Color(0xFFFFD60A)

    /** The VCR's blue screen; matches VCR_BLUE in present.frag. */
    val VcrBlue = Color(0xFF0D1FB8)
}
