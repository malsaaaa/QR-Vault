package com.qrvault.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/*
 * QR Vault palette — "Modern Premium Vault".
 *
 * Ink navy carries the brand, a restrained teal is the single accent, and brass is used
 * very sparingly. Everything is consumed through MaterialTheme.colorScheme (plus the small
 * ExtendedColors set below); screens should never reference these raw values directly.
 */

// ---- Light ----------------------------------------------------------------------------
internal val LightPrimary = Color(0xFF0B1F3A)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFDDE6F4)
internal val LightOnPrimaryContainer = Color(0xFF0B1F3A)
internal val LightSecondary = Color(0xFF0B7A75)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFD3F0EC)
internal val LightOnSecondaryContainer = Color(0xFF00302D)
internal val LightTertiary = Color(0xFF7A5C12)
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = Color(0xFFF5E6BC)
internal val LightOnTertiaryContainer = Color(0xFF2A1D00)
internal val LightBackground = Color(0xFFF5F6F8)
internal val LightOnBackground = Color(0xFF0F172A)
internal val LightSurfaceVariant = Color(0xFFE4E8EE)
internal val LightOnSurfaceVariant = Color(0xFF4A5565)
internal val LightOutline = Color(0xFF6B7686)
internal val LightOutlineVariant = Color(0xFFD3D9E1)
internal val LightError = Color(0xFFB3261E)
internal val LightOnError = Color(0xFFFFFFFF)
internal val LightErrorContainer = Color(0xFFFBDAD6)
internal val LightOnErrorContainer = Color(0xFF410002)

// ---- Dark -----------------------------------------------------------------------------
internal val DarkPrimary = Color(0xFFB9CCEB)
internal val DarkOnPrimary = Color(0xFF0B1F3A)
internal val DarkPrimaryContainer = Color(0xFF16263F)
internal val DarkOnPrimaryContainer = Color(0xFFD9E5F8)
internal val DarkSecondary = Color(0xFF5ED3CB)
internal val DarkOnSecondary = Color(0xFF00302D)
internal val DarkSecondaryContainer = Color(0xFF0A3331)
internal val DarkOnSecondaryContainer = Color(0xFFB6F0EA)
internal val DarkTertiary = Color(0xFFE5C56E)
internal val DarkOnTertiary = Color(0xFF3A2A00)
internal val DarkTertiaryContainer = Color(0xFF574000)
internal val DarkOnTertiaryContainer = Color(0xFFFFE9A8)
// OLED: true black background so pixels switch off; depth comes from near-black steps and borders.
// Text stays slightly off-white (no halation on black).
internal val DarkBackground = Color(0xFF000000)
internal val DarkOnBackground = Color(0xFFE7EBF3)
internal val DarkSurfaceVariant = Color(0xFF1A202C)
internal val DarkOnSurfaceVariant = Color(0xFFA3AEC2)
internal val DarkOutline = Color(0xFF76829A)
internal val DarkOutlineVariant = Color(0xFF252D3D)
internal val DarkError = Color(0xFFFFB4AB)
internal val DarkOnError = Color(0xFF690005)
internal val DarkErrorContainer = Color(0xFF93000A)
internal val DarkOnErrorContainer = Color(0xFFFFDAD6)

/**
 * QR codes are always shown on a white "paper" tile so that scanners get the contrast they
 * expect, regardless of the app theme (and so transparent PNGs stay readable in dark mode).
 */
val QrPaper = Color(0xFFFFFFFF)

/** Immersive surfaces (fullscreen viewer, camera) are intentionally theme independent. */
val ImmersiveBlack = Color(0xFF000000)
val ImmersiveOnBlack = Color(0xFFFFFFFF)

/** Semantic colors that Material 3's scheme has no slot for. */
@Immutable
data class ExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

internal val LightExtendedColors = ExtendedColors(
    success = Color(0xFF1B7F4B),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD5F2E1),
    onSuccessContainer = Color(0xFF062E1A),
    warning = Color(0xFF8A5A00),
    warningContainer = Color(0xFFFFE8BF),
    onWarningContainer = Color(0xFF2C1B00),
)

internal val DarkExtendedColors = ExtendedColors(
    success = Color(0xFF6FD9A0),
    onSuccess = Color(0xFF00391F),
    successContainer = Color(0xFF0B3A23),
    onSuccessContainer = Color(0xFFBDF0D2),
    warning = Color(0xFFF2C46B),
    warningContainer = Color(0xFF3A2900),
    onWarningContainer = Color(0xFFFFE3A8),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
