package br.com.grafsis.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val GrafsisNavy = Color(0xFF0B2545)
val GrafsisBlue = Color(0xFF2563EB)
val GrafsisEmerald = Color(0xFF059669)
val GrafsisViolet = Color(0xFF7C3AED)
val GrafsisAmber = Color(0xFFD97706)
val GrafsisSurface = Color(0xFFF8FAFC)

private val GrafsisColorScheme = lightColorScheme(
    primary = GrafsisBlue,
    onPrimary = Color.White,
    secondary = GrafsisNavy,
    onSecondary = Color.White,
    tertiary = GrafsisViolet,
    background = GrafsisSurface,
    surface = Color.White,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A)
)

@Composable
fun GrafsisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GrafsisColorScheme,
        content = content
    )
}
