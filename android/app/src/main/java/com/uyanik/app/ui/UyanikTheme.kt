package com.uyanik.app.ui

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

/**
 * Uyanık V2 "Sakin Güven" Editorial Personal Security Palette.
 *
 * Distinctive warm linen canvas (#F4F1EA) + deep maritime petroleum-teal (#0D3B46) + charcoal ink (#102027, >15:1 WCAG AAA).
 * All existing token names are preserved for 100% compatibility with AlertScreens and QuestionActivity.
 * Token architecture inspired by Now in Android (Apache-2.0) and Tamagui (MIT).
 */
object UyanikColors {
    val WarmCream = Color(0xFFF4F1EA)
    val CardWhite = Color(0xFFFCFBF8)
    val CardBorder = Color(0xFFDDD7CB)
    val DeepInk = Color(0xFF102027)
    val MutedSlate = Color(0xFF4B5B63)

    val TrustNavy = Color(0xFF0D3B46)
    val TrustNavySoft = Color(0xFFE4EFF2)

    val SafeGreen = Color(0xFF1D5C3A)
    val SafeGreenSoft = Color(0xFFE9F3EC)
    val SafeGreenBorder = Color(0xFFBBD7C4)
    val SafeGreenInk = Color(0xFF144229)

    val CautionAmber = Color(0xFFB7791F)
    val CautionAmberDark = Color(0xFF9A5B0A)
    val CautionAmberSoft = Color(0xFFFBF2DF)
    val CautionAmberBorder = Color(0xFFE7CC97)

    val DangerRed = Color(0xFF9E2A2B)
    val DangerRedSoft = Color(0xFFFCECEB)
    val DangerRedBorder = Color(0xFFE7B8B7)
    val DangerRedDarkOverlay = Color(0x47000000)
    val AlertYellowBadge = Color(0xFFFDE047)

    val NeutralSlateSoft = Color(0xFFEAE5DC)
    val NeutralSlateBorder = Color(0xFFD2CBC0)
}

/** Typed spacing scale inspired by Tamagui / Now in Android design tokens. */
object UyanikSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

/** Editorial 65+ readable typography scale (inherits LocalContentColor cleanly). */
val UyanikTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 31.sp,
        lineHeight = 39.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontSize = 23.sp,
        lineHeight = 31.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
    ),
    titleMedium = TextStyle(
        fontSize = 18.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontSize = 17.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.25.sp,
    ),
)

/** Restrained architectural radii — avoids generic oversized pill/bubble styling. */
val UyanikShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

private val UyanikColorScheme = lightColorScheme(
    primary = UyanikColors.TrustNavy,
    onPrimary = Color.White,
    secondary = UyanikColors.SafeGreen,
    onSecondary = Color.White,
    background = UyanikColors.WarmCream,
    onBackground = UyanikColors.DeepInk,
    surface = UyanikColors.CardWhite,
    onSurface = UyanikColors.DeepInk,
    surfaceVariant = UyanikColors.NeutralSlateSoft,
    onSurfaceVariant = UyanikColors.MutedSlate,
    outline = UyanikColors.CardBorder,
)

@Composable
fun UyanikTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UyanikColorScheme,
        typography = UyanikTypography,
        shapes = UyanikShapes,
        content = content,
    )
}
