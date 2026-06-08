package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

// --- Theme Mode Enum ---
enum class ThemeMode {
    LIGHT, DARK, SYSTEM
}

// --- Theme Style Enum ---
enum class ThemeStyle(val displayName: String) {
    COPPER("Invense Copper"),
    OCEAN("Ocean Breeze"),
    EMERALD("Emerald Mint"),
    LAVENDER("Plum Lavender");

    fun getColorScheme(darkTheme: Boolean) = if (darkTheme) {
        when (this) {
            COPPER -> DarkColorScheme
            OCEAN -> OceanDarkColorScheme
            EMERALD -> EmeraldDarkColorScheme
            LAVENDER -> LavenderDarkColorScheme
        }
    } else {
        when (this) {
            COPPER -> LightColorScheme
            OCEAN -> OceanLightColorScheme
            EMERALD -> EmeraldLightColorScheme
            LAVENDER -> LavenderLightColorScheme
        }
    }
}

// 1. COPPER (Invense Copper and Teal Theme)
private val DarkColorScheme =
  darkColorScheme(
    primary = InvenseDarkPrimary,
    onPrimary = InvenseDarkOnPrimary,
    primaryContainer = InvenseDarkPrimaryContainer,
    onPrimaryContainer = InvenseDarkOnPrimaryContainer,
    secondary = InvenseDarkSecondary,
    onSecondary = InvenseDarkOnSecondary,
    secondaryContainer = InvenseDarkSecondaryContainer,
    onSecondaryContainer = InvenseDarkOnSecondaryContainer,
    tertiary = InvenseDarkTertiary,
    onTertiary = InvenseDarkOnTertiaryContainer,
    background = InvenseDarkBackground,
    onBackground = InvenseDarkOnBackground,
    surface = InvenseDarkSurface,
    onSurface = InvenseDarkOnSurface,
    surfaceVariant = InvenseDarkSurfaceVariant,
    onSurfaceVariant = InvenseDarkOnSurfaceVariant,
    outline = InvenseDarkOutline,
    outlineVariant = InvenseDarkOutlineVariant
  )

private val LightColorScheme =
  lightColorScheme(
    primary = InvensePrimary,
    onPrimary = InvenseOnPrimary,
    primaryContainer = InvensePrimaryContainer,
    onPrimaryContainer = InvenseOnPrimaryContainer,
    secondary = InvenseSecondary,
    onSecondary = InvenseOnSecondary,
    secondaryContainer = InvenseSecondaryContainer,
    onSecondaryContainer = InvenseOnSecondaryContainer,
    tertiary = InvenseTertiary,
    onTertiary = InvenseOnPrimary,
    background = InvenseBackground,
    onBackground = InvenseOnBackground,
    surface = InvenseSurface,
    onSurface = InvenseOnSurface,
    surfaceVariant = InvenseSurfaceVariant,
    onSurfaceVariant = InvenseOnSurfaceVariant,
    outline = InvenseOutline,
    outlineVariant = InvenseOutlineVariant
  )

// 2. OCEAN (Ocean Breeze Theme)
private val OceanLightColorScheme = lightColorScheme(
    primary = Color(0xFF00668B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC4E7FF),
    onPrimaryContainer = Color(0xFF001E2D),
    secondary = Color(0xFF4C6172),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE5F9),
    onSecondaryContainer = Color(0xFF071E2D),
    tertiary = Color(0xFF006A6A),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F6F9),
    onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF4F6F9),
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFDDE3EA),
    onSurfaceVariant = Color(0xFF41474D),
    outline = Color(0xFF71787E),
    outlineVariant = Color(0xFFC1C7CE)
)

private val OceanDarkColorScheme = darkColorScheme(
    primary = Color(0xFF7FD0FF),
    onPrimary = Color(0xFF00344A),
    primaryContainer = Color(0xFF004C6A),
    onPrimaryContainer = Color(0xFF7FD0FF), // Soft Teal-Blue Contrast
    secondary = Color(0xFFB3C9DC),
    onSecondary = Color(0xFF1D3243),
    secondaryContainer = Color(0xFF34495A),
    onSecondaryContainer = Color(0xFFCFE5F9),
    tertiary = Color(0xFF84D3D3),
    onTertiary = Color(0xFF003737),
    background = Color(0xFF0F1416),
    onBackground = Color(0xFFE2E2E5),
    surface = Color(0xFF0F1416),
    onSurface = Color(0xFFE2E2E5),
    surfaceVariant = Color(0xFF41474D),
    onSurfaceVariant = Color(0xFFC1C7CE),
    outline = Color(0xFF8B9198),
    outlineVariant = Color(0xFF41474D)
)

// 3. EMERALD (Emerald Mint Theme)
private val EmeraldLightColorScheme = lightColorScheme(
    primary = Color(0xFF006C4E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8BF8C7),
    onPrimaryContainer = Color(0xFF002115),
    secondary = Color(0xFF4C6356),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCEE9D7),
    onSecondaryContainer = Color(0xFF092015),
    tertiary = Color(0xFF3B6470),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3FBF5),
    onBackground = Color(0xFF191C1A),
    surface = Color(0xFFF3FBF5),
    onSurface = Color(0xFF191C1A),
    surfaceVariant = Color(0xFFDBE5DC),
    onSurfaceVariant = Color(0xFF404943),
    outline = Color(0xFF707972),
    outlineVariant = Color(0xFFBFC9C0)
)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = Color(0xFF6EDBAB),
    onPrimary = Color(0xFF003827),
    primaryContainer = Color(0xFF005139),
    onPrimaryContainer = Color(0xFF8BF8C7),
    secondary = Color(0xFFB2CCBC),
    onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF354B3F),
    onSecondaryContainer = Color(0xFFCEE9D7),
    tertiary = Color(0xFFA2CEDC),
    onTertiary = Color(0xFF053540),
    background = Color(0xFF0E1210),
    onBackground = Color(0xFFE1E3DF),
    surface = Color(0xFF0E1210),
    onSurface = Color(0xFFE1E3DF),
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Color(0xFFBFC9C0),
    outline = Color(0xFF8A938C),
    outlineVariant = Color(0xFF404943)
)

// 4. LAVENDER (Plum Lavender Theme)
private val LavenderLightColorScheme = lightColorScheme(
    primary = Color(0xFF8E4A96),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD6FA),
    onPrimaryContainer = Color(0xFF36003D),
    secondary = Color(0xFF6B586B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4DCF2),
    onSecondaryContainer = Color(0xFF241626),
    tertiary = Color(0xFF7E525D),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFFAF4F9),
    onBackground = Color(0xFF1E1A1E),
    surface = Color(0xFFFAF4F9),
    onSurface = Color(0xFF1E1A1E),
    surfaceVariant = Color(0xFFECDCEB),
    onSurfaceVariant = Color(0xFF4D444C),
    outline = Color(0xFF80727F),
    outlineVariant = Color(0xFFD0C3CF)
)

private val LavenderDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFCACFF),
    onPrimary = Color(0xFF57195D),
    primaryContainer = Color(0xFF73317C),
    onPrimaryContainer = Color(0xFFFFD6FA),
    secondary = Color(0xFFD7BFD5),
    onSecondary = Color(0xFF3B2B3C),
    secondaryContainer = Color(0xFF524153),
    onSecondaryContainer = Color(0xFFF4DCF2),
    tertiary = Color(0xFFF0B8C4),
    onTertiary = Color(0xFF4A252F),
    background = Color(0xFF151015),
    onBackground = Color(0xFFE8E0E6),
    surface = Color(0xFF151015),
    onSurface = Color(0xFFE8E0E6),
    surfaceVariant = Color(0xFF4D444C),
    onSurfaceVariant = Color(0xFFD0C3CF),
    outline = Color(0xFF998D99),
    outlineVariant = Color(0xFF4D444C)
)

@Composable
fun MyApplicationTheme(
  themeStyle: ThemeStyle = ThemeStyle.COPPER,
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  fontScale: Float = 1.0f,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      else -> themeStyle.getColorScheme(darkTheme)
    }

  if (fontScale == 1.0f) {
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
  } else {
    val currentDensity = LocalDensity.current
    val customDensity = remember(currentDensity, fontScale) {
      CustomDensity(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScale
      )
    }
    CompositionLocalProvider(LocalDensity provides customDensity) {
      MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
  }
}

private class CustomDensity(
  override val density: Float,
  override val fontScale: Float
) : Density {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is Density) return false
    return density == other.density && fontScale == other.fontScale
  }

  override fun hashCode(): Int {
    var result = density.hashCode()
    result = 31 * result + fontScale.hashCode()
    return result
  }
}
