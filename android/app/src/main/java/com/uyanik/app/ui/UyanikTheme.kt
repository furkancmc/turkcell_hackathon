package com.uyanik.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** 65+ yas erisilebilirlik renk sistemi (WCAG AAA yuksek kontrast, sicak krem zemin). */
object UyanikColors {
    val WarmCream = Color(0xFFFAF8F5)
    val CardWhite = Color(0xFFFFFFFF)
    val CardBorder = Color(0xFFE2E8F0)
    val DeepInk = Color(0xFF111827)
    val MutedSlate = Color(0xFF475569)

    val TrustNavy = Color(0xFF0F4C81)
    val TrustNavySoft = Color(0xFFE0F2FE)

    val SafeGreen = Color(0xFF1B5E20)
    val SafeGreenSoft = Color(0xFFE8F5E9)
    val SafeGreenBorder = Color(0xFF81C784)
    val SafeGreenInk = Color(0xFF14532D)

    val CautionAmber = Color(0xFFD97706)
    val CautionAmberDark = Color(0xFF92400E)
    val CautionAmberSoft = Color(0xFFFEF3C7)
    val CautionAmberBorder = Color(0xFFF59E0B)

    val DangerRed = Color(0xFF991B1B)
    val DangerRedDarkOverlay = Color(0x47000000)
    val AlertYellowBadge = Color(0xFFFDE047)
}

private val UyanikColorScheme = lightColorScheme(
    primary = UyanikColors.TrustNavy,
    onPrimary = Color.White,
    background = UyanikColors.WarmCream,
    onBackground = UyanikColors.DeepInk,
    surface = UyanikColors.CardWhite,
    onSurface = UyanikColors.DeepInk,
    outline = UyanikColors.CardBorder,
)

@Composable
fun UyanikTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UyanikColorScheme,
        content = content,
    )
}
