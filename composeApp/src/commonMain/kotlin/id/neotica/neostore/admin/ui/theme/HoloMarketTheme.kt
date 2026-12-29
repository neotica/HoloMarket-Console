package id.neotica.neostore.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import id.neotica.neostore.admin.platform.platformFontFamily
import id.neotica.neostore.admin.ui.components.DarkBackground
import id.neotica.neostore.admin.ui.components.DarkPrimary
import id.neotica.neostore.admin.ui.components.DarkPrimaryCard
import id.neotica.neostore.admin.ui.components.NegativePrimary
import id.neotica.neostore.admin.ui.components.TransparentText40

private val HoloColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color.White,
    primaryContainer = DarkPrimaryCard,
    onPrimaryContainer = Color.White,
    inversePrimary = Color(0xFFB8C2FF),
    secondary = Color(0xFF8C9BFF),
    onSecondary = Color(0xFF10163A),
    secondaryContainer = DarkPrimaryCard,
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFF8C9BFF),
    onTertiary = Color(0xFF10163A),
    tertiaryContainer = DarkPrimaryCard,
    onTertiaryContainer = Color.White,
    background = DarkBackground,
    onBackground = Color.White,
    surface = DarkPrimaryCard,
    onSurface = Color.White,
    surfaceVariant = DarkBackground,
    onSurfaceVariant = TransparentText40,
    surfaceTint = DarkPrimary,
    inverseSurface = Color(0xFFEEF1FF),
    inverseOnSurface = DarkBackground,
    error = NegativePrimary,
    onError = Color.White,
    errorContainer = Color(0xFF5C1F1F),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0x66FFFFFF),
    outlineVariant = Color(0x33FFFFFF),
    scrim = Color(0xCC000000),
    surfaceBright = Color(0xFF424D98),
    surfaceDim = DarkBackground,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkBackground,
    surfaceContainer = DarkPrimaryCard,
    surfaceContainerHigh = DarkPrimaryCard,
    surfaceContainerHighest = Color(0xFF424D98)
)

private val HoloShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private fun TextStyle.withFamily(fontFamily: FontFamily): TextStyle = copy(fontFamily = fontFamily)

@Composable
fun HoloMarketTheme(content: @Composable () -> Unit) {
    val family = remember { platformFontFamily() }
    val base = Typography()
    val typography = remember(family) {
        Typography(
            displayLarge = base.displayLarge.withFamily(family),
            displayMedium = base.displayMedium.withFamily(family),
            displaySmall = base.displaySmall.withFamily(family),
            headlineLarge = base.headlineLarge.withFamily(family),
            headlineMedium = base.headlineMedium.withFamily(family),
            headlineSmall = base.headlineSmall.withFamily(family),
            titleLarge = base.titleLarge.withFamily(family),
            titleMedium = base.titleMedium.withFamily(family),
            titleSmall = base.titleSmall.withFamily(family),
            bodyLarge = base.bodyLarge.withFamily(family),
            bodyMedium = base.bodyMedium.withFamily(family),
            bodySmall = base.bodySmall.withFamily(family),
            labelLarge = base.labelLarge.withFamily(family),
            labelMedium = base.labelMedium.withFamily(family),
            labelSmall = base.labelSmall.withFamily(family)
        )
    }
    MaterialTheme(
        colorScheme = HoloColorScheme,
        typography = typography,
        shapes = HoloShapes,
        content = content
    )
}
