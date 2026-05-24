package com.rangeiq.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val ElectricCyan = Color(0xFF16E7FF)
private val ArcBlue = Color(0xFF168BFF)
private val DeepSpace = Color(0xFF03070B)
private val Panel = Color(0xFF081018)

private val DarkColors = darkColorScheme(
    primary = ElectricCyan,
    secondary = ArcBlue,
    tertiary = Color(0xFFFFFFFF),
    background = DeepSpace,
    surface = DeepSpace,
    surfaceContainer = Panel,
    surfaceContainerHigh = Color(0xFF101A24),
    onPrimary = Color(0xFF00151E),
    onBackground = Color(0xFFF8FCFF),
    onSurface = Color(0xFFF8FCFF),
    outline = Color(0xFF1C4052),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF007EA3),
    secondary = Color(0xFF007C64),
    tertiary = Color(0xFF8A6200),
)

private val RangeIqShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp),
    extraLarge = RoundedCornerShape(38.dp),
)

@Composable
fun RangeIqTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        shapes = RangeIqShapes,
        content = content,
    )
}
