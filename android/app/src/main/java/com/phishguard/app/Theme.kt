package com.phishguard.app

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Dark Cyber-Security Inspector palette
val Paper = Color(0xFF0A0E17)        // Deep Obsidian screen canvas
val SurfaceCard = Color(0xFF121826)  // Elevated Dark Slate card surface
val SurfaceInset = Color(0xFF0D1320) // Deep Void inset / input surface
val Ink = Color(0xFFF1F5F9)          // Crisp light slate primary foreground
val Muted = Color(0xFF94A3B8)        // Cool slate secondary text
val Hairline = Color(0xFF1E293B)     // Subtle cyan-tinted card border
val CyanAccent = Color(0xFF00E5FF)   // Electric Cyan primary scanner accent
val CyanSoft = Color(0xFF38BDF8)     // Sky Cyan secondary accent
val Danger = Color(0xFFEF4444)       // Malicious Crimson
val Caution = Color(0xFFF59E0B)      // Caution Amber
val Safe = Color(0xFF10B981)         // Safe Emerald

// Consistent inspector surface radii
val CardShape = RoundedCornerShape(16.dp)
val ControlShape = RoundedCornerShape(12.dp)
val PillShape = RoundedCornerShape(999.dp)

val Mono = FontFamily.Monospace

private val Colors = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF04121B),
    secondary = CyanSoft,
    onSecondary = Color(0xFF04121B),
    background = Paper,
    onBackground = Ink,
    surface = SurfaceCard,
    onSurface = Ink,
    surfaceVariant = SurfaceInset,
    onSurfaceVariant = Muted,
    outline = Hairline,
    error = Danger,
    onError = Color.White,
)

private val DefaultShape = RoundedCornerShape(12.dp)

@Composable
fun PhishGuardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Colors,
        shapes = Shapes(DefaultShape, DefaultShape, CardShape, CardShape, CardShape),
        // No colors in text styles so LocalContentColor governs button/text contrast cleanly.
        typography = Typography(
            bodyLarge = TextStyle(fontSize = 16.sp),
            bodyMedium = TextStyle(fontSize = 14.sp),
            labelSmall = TextStyle(
                fontFamily = Mono,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Medium,
            ),
        ),
        content = content,
    )
}
