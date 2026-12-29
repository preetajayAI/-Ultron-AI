package com.ultron.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val UltronRed = Color(0xFFFF1F2D)
val UltronDeepRed = Color(0xFF5C0710)
val UltronPanel = Color(0xFF14090B)

private val colors = darkColorScheme(
    primary = UltronRed,
    onPrimary = Color.White,
    secondary = Color(0xFFFF6B73),
    secondaryContainer = UltronDeepRed,
    onSecondaryContainer = Color.White,
    background = Color.Black,
    onBackground = Color(0xFFF5E9EA),
    surface = Color.Black,
    onSurface = Color(0xFFF5E9EA),
    surfaceVariant = UltronPanel,
    onSurfaceVariant = Color(0xFFCBB5B8),
    outline = Color(0xFF7A2830)
)

private val type = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 26.sp, letterSpacing = 6.sp
    ),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 2.sp)
)

@Composable
fun UltronTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = type, content = content)
