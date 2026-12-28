package com.evenro.eventbooking.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 设计 token，取值与 design/event-booking/styles/tokens.css 保持一致。 */
object EvenroColors {
    val Primary = Color(0xFFF76C11)
    val PrimaryStrong = Color(0xFFE25F0B)
    val PrimarySoft = Color(0xFFFBE1D2)
    val PrimaryWash = Color(0xFFFFF4ED)
    val Ink = Color(0xFF20232C)
    val InkSoft = Color(0xFF2C303B)
    val InkMuted = Color(0xFF4A4D56)
    val TextSecondary = Color(0xFF626671)
    val TextMuted = Color(0xFF8A8D96)
    val Bg = Color(0xFFFBFBFB)
    val BgAlt = Color(0xFFF6F6F6)
    val Surface = Color(0xFFFFFFFF)
    val Line = Color(0xFFECEDEF)
    val LineStrong = Color(0xFFDFE1E5)
    val Success = Color(0xFF1F9D6B)
    val SuccessWash = Color(0xFFE9F7F1)
    val Warning = Color(0xFFB7791F)
    val WarningWash = Color(0xFFFFF7E8)
    val Danger = Color(0xFFE5484D)
    val DangerWash = Color(0xFFFDECEC)
    val Star = Color(0xFFF5A524)
    val StarMuted = Color(0xFFD9DBE0)
    val OnDarkMuted = Color(0xFFB9BCC5)
    val OnDarkChip = Color(0x29FFFFFF)
    val OnDarkLine = Color(0x24FFFFFF)
    val Glass = Color(0xEBFFFFFF)
    val Skeleton = Color(0xFFE9EAEE)
    val SkeletonShine = Color(0xFFF4F5F7)
    val Overlay = Color(0x85101218)
    val Transparent = Color(0x00000000)
}

object EvenroType {
    val AuthTitle = TextStyle(
        fontSize = 28.sp,
        lineHeight = 35.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp,
        color = EvenroColors.Ink,
    )
    val PageTitle = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.4).sp,
        color = EvenroColors.Ink,
    )
    val OnboardingTitle = TextStyle(
        fontSize = 26.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.8).sp,
        color = EvenroColors.Ink,
    )
    val SectionTitle = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        color = EvenroColors.Ink,
    )
    val CardTitle = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.ExtraBold,
        color = EvenroColors.Ink,
    )
    val Body = TextStyle(
        fontSize = 14.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
        color = EvenroColors.TextSecondary,
    )
    val BodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
        color = EvenroColors.TextSecondary,
    )
    val Label = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        color = EvenroColors.Ink,
    )
    val Hint = TextStyle(
        fontSize = 11.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
        color = EvenroColors.TextMuted,
    )
    val Meta = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        color = EvenroColors.TextSecondary,
    )
    val Micro = TextStyle(
        fontSize = 10.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
    )
    val Kicker = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.9.sp,
        color = EvenroColors.Primary,
    )
    val Price = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        color = EvenroColors.Ink,
    )
}

object EvenroShapes {
    val Small = RoundedCornerShape(8.dp)
    val Field = RoundedCornerShape(14.dp)
    val Chip = RoundedCornerShape(999.dp)
    val Card = RoundedCornerShape(16.dp)
    val CardLarge = RoundedCornerShape(20.dp)
    val Sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

private val EvenroLightColorScheme = lightColorScheme(
    primary = EvenroColors.Primary,
    onPrimary = EvenroColors.Surface,
    primaryContainer = EvenroColors.PrimarySoft,
    onPrimaryContainer = EvenroColors.PrimaryStrong,
    secondary = EvenroColors.Ink,
    onSecondary = EvenroColors.Surface,
    background = EvenroColors.Bg,
    onBackground = EvenroColors.Ink,
    surface = EvenroColors.Surface,
    onSurface = EvenroColors.Ink,
    surfaceVariant = EvenroColors.BgAlt,
    onSurfaceVariant = EvenroColors.TextSecondary,
    outline = EvenroColors.LineStrong,
    outlineVariant = EvenroColors.Line,
    error = EvenroColors.Danger,
    onError = EvenroColors.Surface,
    errorContainer = EvenroColors.DangerWash,
    onErrorContainer = EvenroColors.Danger,
    scrim = EvenroColors.Overlay,
)

private val EvenroMaterialShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
)

private val EvenroMaterialTypography = Typography(
    titleLarge = EvenroType.PageTitle,
    titleMedium = EvenroType.SectionTitle,
    bodyLarge = EvenroType.Body,
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, color = EvenroColors.TextSecondary),
    bodySmall = EvenroType.BodySmall,
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EvenroColors.Surface),
    labelMedium = EvenroType.Label,
    labelSmall = EvenroType.Micro,
)

@Composable
fun EvenroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EvenroLightColorScheme,
        typography = EvenroMaterialTypography,
        shapes = EvenroMaterialShapes,
        content = content,
    )
}
