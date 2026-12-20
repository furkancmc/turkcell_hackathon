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

object UyanikColors {
    val TrustNavyDark = Color(0xFF0F2957)
    val BrandAmber = Color(0xFFD97706)
    val BrandAmberBright = Color(0xFFF59E0B)
    val CanvasIce = Color(0xFFF5F7FB)
    val WarmCream = Color(0xFFF5F7FB)
    val CardWhite = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFD8E1F0)
    val DeepInk = Color(0xFF0F172A)
    val MutedSlate = Color(0xFF475569)

    val TrustNavy = Color(0xFF163A7A)
    val TrustNavySoft = Color(0xFFE8EFFC)

    val SafeGreen = Color(0xFF157347)
    val SafeGreenSoft = Color(0xFFE8F6EE)
    val SafeGreenBorder = Color(0xFF97D5B2)
    val SafeGreenInk = Color(0xFF0F5132)

    val CautionAmber = Color(0xFFD97706)
    val CautionAmberDark = Color(0xFFB45309)
    val CautionAmberSoft = Color(0xFFFEF3C7)
    val CautionAmberBorder = Color(0xFFF59E0B)

    val DangerRed = Color(0xFFB91C1C)
    val DangerRedSoft = Color(0xFFFEE2E2)
    val DangerRedBorder = Color(0xFFF87171)
    val DangerRedDarkOverlay = Color(0x33000000)
    val AlertYellowBadge = Color(0xFFF59E0B)

    val NeutralSlateSoft = Color(0xFFEEF2F7)
    val NeutralSlateBorder = Color(0xFFCBD5E1)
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
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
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
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp),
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
