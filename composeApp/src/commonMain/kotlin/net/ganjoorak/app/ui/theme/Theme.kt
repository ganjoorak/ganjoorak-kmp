package net.ganjoorak.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.ganjoorak.app.data.local.AppSettings
import net.ganjoorak.app.data.local.CoupletLayout
import net.ganjoorak.app.data.local.PoemFont
import net.ganjoorak.app.data.local.ThemeMode
import net.ganjoorak.app.resources.Res
import net.ganjoorak.app.resources.gandom
import net.ganjoorak.app.resources.irannastaliq
import net.ganjoorak.app.resources.nahid
import net.ganjoorak.app.resources.parastoo
import net.ganjoorak.app.resources.sahel
import net.ganjoorak.app.resources.samim
import net.ganjoorak.app.resources.shabnam
import net.ganjoorak.app.resources.tanha
import net.ganjoorak.app.resources.vazirmatn
import org.jetbrains.compose.resources.Font

// Tonal Material 3 schemes seeded from Persian turquoise (firouzeh), with a saffron tertiary
// for the occasional warm accent.
private val LightColors = lightColorScheme(
    primary = Color(0xFF006A6A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF9CF1F0),
    onPrimaryContainer = Color(0xFF004F4F),
    inversePrimary = Color(0xFF80D5D4),
    secondary = Color(0xFF4A6363),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E7),
    onSecondaryContainer = Color(0xFF324B4B),
    tertiary = Color(0xFF745B0C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDF93),
    onTertiaryContainer = Color(0xFF584400),
    background = Color(0xFFF4FBFA),
    onBackground = Color(0xFF161D1D),
    surface = Color(0xFFF4FBFA),
    onSurface = Color(0xFF161D1D),
    surfaceVariant = Color(0xFFDAE5E4),
    onSurfaceVariant = Color(0xFF3F4948),
    surfaceTint = Color(0xFF006A6A),
    inverseSurface = Color(0xFF2B3231),
    inverseOnSurface = Color(0xFFECF2F1),
    surfaceBright = Color(0xFFF4FBFA),
    surfaceDim = Color(0xFFD5DBDB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFF5F4),
    surfaceContainer = Color(0xFFE9EFEE),
    surfaceContainerHigh = Color(0xFFE3E9E9),
    surfaceContainerHighest = Color(0xFFDDE4E3),
    outline = Color(0xFF6F7979),
    outlineVariant = Color(0xFFBEC9C8),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF80D5D4),
    onPrimary = Color(0xFF003737),
    primaryContainer = Color(0xFF004F4F),
    onPrimaryContainer = Color(0xFF9CF1F0),
    inversePrimary = Color(0xFF006A6A),
    secondary = Color(0xFFB0CCCB),
    onSecondary = Color(0xFF1B3534),
    secondaryContainer = Color(0xFF324B4B),
    onSecondaryContainer = Color(0xFFCCE8E7),
    tertiary = Color(0xFFE4C36C),
    onTertiary = Color(0xFF3D2E00),
    tertiaryContainer = Color(0xFF584400),
    onTertiaryContainer = Color(0xFFFFDF93),
    background = Color(0xFF0E1514),
    onBackground = Color(0xFFDDE4E3),
    surface = Color(0xFF0E1514),
    onSurface = Color(0xFFDDE4E3),
    surfaceVariant = Color(0xFF3F4948),
    onSurfaceVariant = Color(0xFFBEC9C8),
    surfaceTint = Color(0xFF80D5D4),
    inverseSurface = Color(0xFFDDE4E3),
    inverseOnSurface = Color(0xFF2B3231),
    surfaceBright = Color(0xFF343A3A),
    surfaceDim = Color(0xFF0E1514),
    surfaceContainerLowest = Color(0xFF090F0F),
    surfaceContainerLow = Color(0xFF161D1D),
    surfaceContainer = Color(0xFF1A2121),
    surfaceContainerHigh = Color(0xFF252B2B),
    surfaceContainerHighest = Color(0xFF303636),
    outline = Color(0xFF889392),
    outlineVariant = Color(0xFF3F4948),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

// Sepia ink on cream paper, with an olive tertiary.
private val PaperColors = lightColorScheme(
    primary = Color(0xFF785A32),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF6DDB8),
    onPrimaryContainer = Color(0xFF5D431D),
    inversePrimary = Color(0xFFE9C08F),
    secondary = Color(0xFF6F5B40),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEDFC6),
    onSecondaryContainer = Color(0xFF56442B),
    tertiary = Color(0xFF50643F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD3EABB),
    onTertiaryContainer = Color(0xFF394C29),
    background = Color(0xFFF4F0E5),
    onBackground = Color(0xFF3A2F23),
    surface = Color(0xFFF4F0E5),
    onSurface = Color(0xFF3A2F23),
    surfaceVariant = Color(0xFFEEE1CF),
    onSurfaceVariant = Color(0xFF6E604E),
    surfaceTint = Color(0xFF785A32),
    inverseSurface = Color(0xFF3A2F23),
    inverseOnSurface = Color(0xFFF7EEE2),
    surfaceBright = Color(0xFFF4F0E5),
    surfaceDim = Color(0xFFDCD5C4),
    surfaceContainerLowest = Color(0xFFFBF8F0),
    surfaceContainerLow = Color(0xFFF0EBDE),
    surfaceContainer = Color(0xFFEBE5D6),
    surfaceContainerHigh = Color(0xFFE5DECD),
    surfaceContainerHighest = Color(0xFFDFD7C4),
    outline = Color(0xFF85735C),
    outlineVariant = Color(0xFFD6CCB7),
    error = Color(0xFFB04428),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD2),
    onErrorContainer = Color(0xFF8A2B13),
)

// The Material 3 Expressive corner scale: rounder containers, pill controls.
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** How poem text is rendered; derived from [AppSettings]. */
@Immutable
data class PoemStyle(
    val fontFamily: FontFamily,
    val fontSize: TextUnit,
    val layout: CoupletLayout,
    val showVerseNumbers: Boolean,
    val autoScroll: Boolean,
    /** IranNastaliq glyphs span about 2.4 em, so verses need looser lines than the other fonts. */
    val lineHeightMultiplier: Float = 1.9f,
)

val LocalPoemStyle = staticCompositionLocalOf {
    PoemStyle(FontFamily.Default, 18.sp, CoupletLayout.Auto, showVerseNumbers = false, autoScroll = true)
}

fun fontLabel(font: PoemFont): String = when (font) {
    PoemFont.Vazirmatn -> "وزیرمتن"
    PoemFont.Samim -> "صمیم"
    PoemFont.Tanha -> "تنها"
    PoemFont.Shabnam -> "شبنم"
    PoemFont.Gandom -> "گندم"
    PoemFont.Parastoo -> "پرستو"
    PoemFont.Sahel -> "ساحل"
    PoemFont.Nahid -> "ناهید"
    PoemFont.IranNastaliq -> "ایران نستعلیق"
}

@Composable
fun fontFamilyFor(font: PoemFont): FontFamily = FontFamily(
    Font(
        when (font) {
            PoemFont.Vazirmatn -> Res.font.vazirmatn
            PoemFont.Samim -> Res.font.samim
            PoemFont.Tanha -> Res.font.tanha
            PoemFont.Shabnam -> Res.font.shabnam
            PoemFont.Gandom -> Res.font.gandom
            PoemFont.Parastoo -> Res.font.parastoo
            PoemFont.Sahel -> Res.font.sahel
            PoemFont.Nahid -> Res.font.nahid
            PoemFont.IranNastaliq -> Res.font.irannastaliq
        },
    ),
)

// Headlines and titles take the emphasized (bold) weight, so page titles carry the hierarchy.
private fun Typography.withFont(font: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = font),
    displayMedium = displayMedium.copy(fontFamily = font),
    displaySmall = displaySmall.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    headlineLarge = headlineLarge.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    headlineMedium = headlineMedium.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    headlineSmall = headlineSmall.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    titleLarge = titleLarge.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    titleMedium = titleMedium.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    titleSmall = titleSmall.copy(fontFamily = font, fontWeight = FontWeight.Bold),
    bodyLarge = bodyLarge.copy(fontFamily = font),
    bodyMedium = bodyMedium.copy(fontFamily = font),
    bodySmall = bodySmall.copy(fontFamily = font),
    labelLarge = labelLarge.copy(fontFamily = font),
    labelMedium = labelMedium.copy(fontFamily = font),
    labelSmall = labelSmall.copy(fontFamily = font),
)

@Composable
fun GanjoorakTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val dark = when (settings.theme) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Dark -> true
        ThemeMode.Light, ThemeMode.Paper -> false
    }
    val colors: ColorScheme = when {
        settings.theme == ThemeMode.Paper -> PaperColors
        dark -> DarkColors
        else -> LightColors
    }
    val uiFont = fontFamilyFor(PoemFont.Vazirmatn)
    val poemStyle = PoemStyle(
        fontFamily = fontFamilyFor(settings.poemFont),
        fontSize = 18.sp * settings.fontScale,
        layout = settings.coupletLayout,
        showVerseNumbers = settings.showVerseNumbers,
        autoScroll = settings.autoScrollWithAudio,
        lineHeightMultiplier = if (settings.poemFont == PoemFont.IranNastaliq) 2.4f else 1.9f,
    )

    SystemBarsEffect(lightBackground = !dark)
    MaterialTheme(colorScheme = colors, typography = Typography().withFont(uiFont), shapes = AppShapes) {
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalPoemStyle provides poemStyle,
        ) {
            content()
        }
    }
}

/** Keeps status/navigation bar icons legible against the app background. */
@Composable
expect fun SystemBarsEffect(lightBackground: Boolean)
