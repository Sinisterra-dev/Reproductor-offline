package dev.sinisterra.reproductoroffline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumaColors = darkColorScheme(
    primary = Color(0xFF8EE6C4),
    onPrimary = Color(0xFF003829),
    secondary = Color(0xFFB8DCCB),
    background = Color(0xFF0B0D0C),
    surface = Color(0xFF151917),
    surfaceVariant = Color(0xFF202522),
    onBackground = Color(0xFFF2F5F3),
    onSurface = Color(0xFFF2F5F3),
    onSurfaceVariant = Color(0xFFB5C0BA),
)

@Composable
fun LumaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LumaColors,
        content = content,
    )
}
