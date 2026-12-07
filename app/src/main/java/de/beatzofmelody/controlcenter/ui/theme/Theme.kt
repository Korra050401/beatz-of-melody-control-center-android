package de.beatzofmelody.controlcenter.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BomColors {
    val Background = Color(0xFF080910)
    val BackgroundDeep = Color(0xFF05060B)
    val SurfacePanel = Color(0xFF111321)
    val SurfacePanelLight = Color(0xFF171A2E)
    val SurfaceGlass = Color(0xD9121526)
    val SurfaceCard = Color(0xE614182B)
    val Border = Color(0xFF282B42)
    val BorderGlow = Color(0x55A78BFA)

    val TextPrimary = Color(0xFFF5F3FF)
    val TextSecondary = Color(0xFFAAAAC2)
    val TextMuted = Color(0xFF7B7D99)

    val ElectricViolet = Color(0xFFA78BFA)
    val DeepViolet = Color(0xFF7955E9)
    val NeonCyan = Color(0xFF5DE1E8)
    val LiveMint = Color(0xFF5DE1B1)
    val MagentaPink = Color(0xFFF17AD6)
    val CoralError = Color(0xFFFF6B8A)
    val AmberWarn = Color(0xFFFFC46B)
    val InfoBlue = Color(0xFF60A5FA)

    val PrimaryGradient = Brush.linearGradient(
        colors = listOf(DeepViolet, ElectricViolet, NeonCyan)
    )

    val AccentGradient = Brush.horizontalGradient(
        colors = listOf(DeepViolet, MagentaPink)
    )

    val CyanVioletGradient = Brush.horizontalGradient(
        colors = listOf(NeonCyan, ElectricViolet, DeepViolet)
    )

    val GlassBorderGradient = Brush.linearGradient(
        colors = listOf(
            Color(0x66A78BFA),
            Color(0x285DE1E8),
            Color(0x44F17AD6)
        )
    )
}

private val BomDarkColorScheme = darkColorScheme(
    primary = BomColors.ElectricViolet,
    onPrimary = BomColors.BackgroundDeep,
    primaryContainer = BomColors.DeepViolet,
    onPrimaryContainer = BomColors.TextPrimary,
    secondary = BomColors.NeonCyan,
    onSecondary = BomColors.BackgroundDeep,
    secondaryContainer = Color(0xFF182A38),
    onSecondaryContainer = BomColors.NeonCyan,
    tertiary = BomColors.MagentaPink,
    onTertiary = BomColors.BackgroundDeep,
    background = BomColors.Background,
    onBackground = BomColors.TextPrimary,
    surface = BomColors.SurfacePanel,
    onSurface = BomColors.TextPrimary,
    surfaceVariant = BomColors.SurfacePanelLight,
    onSurfaceVariant = BomColors.TextSecondary,
    outline = BomColors.Border,
    outlineVariant = Color(0xFF1E2136),
    error = BomColors.CoralError,
    onError = BomColors.BackgroundDeep
)

private val BomTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 23.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun BeatzOfMelodyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BomDarkColorScheme,
        typography = BomTypography,
        content = content
    )
}
