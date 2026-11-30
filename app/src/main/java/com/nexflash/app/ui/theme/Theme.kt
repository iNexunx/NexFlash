package com.nexflash.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Palette(
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightSurface: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkSurface: Color,
)

enum class Accent(val label: String, val palette: Palette) {
    System("Predeterminado del sistema", Palette(
        Color(0xFF6750A4), Color(0xFFEADDFF), Color(0xFFFEF7FF),
        Color(0xFFD0BCFF), Color(0xFF4F378B), Color(0xFF141218)
    )),
    Purple("Violeta", Palette(
        Color(0xFF6750A4), Color(0xFFEADDFF), Color(0xFFFEF7FF),
        Color(0xFFD0BCFF), Color(0xFF4F378B), Color(0xFF141218)
    )),
    Blue("Azul", Palette(
        Color(0xFF0B57D0), Color(0xFFCFE5FF), Color(0xFFF7F9FF),
        Color(0xFFA8C7FA), Color(0xFF0842A0), Color(0xFF111318)
    )),
    LightBlue("Azul claro", Palette(
        Color(0xFF00639B), Color(0xFFCFE5FF), Color(0xFFF7F9FF),
        Color(0xFFA8C7FA), Color(0xFF0842A0), Color(0xFF111318)
    )),
    Cyan("Cian", Palette(
        Color(0xFF006874), Color(0xFF97F0FF), Color(0xFFF5FAFB),
        Color(0xFF82D3E0), Color(0xFF004F58), Color(0xFF0E1415)
    )),
    Teal("Verde azulado", Palette(
        Color(0xFF006A6A), Color(0xFF9CF1F0), Color(0xFFF4FBFA),
        Color(0xFF80D5D4), Color(0xFF004F4F), Color(0xFF0E1514)
    )),
    Green("Verde", Palette(
        Color(0xFF1B6C33), Color(0xFFA6F7AD), Color(0xFFF7FBF2),
        Color(0xFF8AD893), Color(0xFF005322), Color(0xFF101510)
    )),
    Yellow("Amarillo", Palette(
        Color(0xFF6D5E00), Color(0xFFF8E467), Color(0xFFFFF9EC),
        Color(0xFFDBC84E), Color(0xFF524600), Color(0xFF15130C)
    )),
    Amber("Ámbar", Palette(
        Color(0xFF815600), Color(0xFFFFDDB1), Color(0xFFFFF8F3),
        Color(0xFFF5BD6F), Color(0xFF633F00), Color(0xFF17130B)
    )),
    Orange("Naranja", Palette(
        Color(0xFFA14000), Color(0xFFFFDBCC), Color(0xFFFFF8F6),
        Color(0xFFFFB693), Color(0xFF7A2E00), Color(0xFF181210)
    )),
    Red("Rojo", Palette(
        Color(0xFFB3261E), Color(0xFFFFDAD6), Color(0xFFFFF8F7),
        Color(0xFFFFB4AB), Color(0xFF93000A), Color(0xFF181211)
    )),
    Pink("Rosa", Palette(
        Color(0xFFBC004B), Color(0xFFFFD9DF), Color(0xFFFFF8F7),
        Color(0xFFFFB1C0), Color(0xFF900038), Color(0xFF181213)
    )),
    Lavender("Lavanda", Palette(
        Color(0xFF7D4EAC), Color(0xFFF0DBFF), Color(0xFFFFF7FE),
        Color(0xFFDCB8FF), Color(0xFF5F358F), Color(0xFF151218)
    )),
    Indigo("Índigo", Palette(
        Color(0xFF4E5FC1), Color(0xFFDEE0FF), Color(0xFFFBF8FF),
        Color(0xFFBAC3FF), Color(0xFF3546A8), Color(0xFF131318)
    )),
    Brown("Marrón", Palette(
        Color(0xFF8D4E2C), Color(0xFFFFDBCB), Color(0xFFFFF8F6),
        Color(0xFFFFB692), Color(0xFF70370A), Color(0xFF181210)
    )),
    Gray("Gris", Palette(
        Color(0xFF5D5E62), Color(0xFFE2E2E6), Color(0xFFFCF8F8),
        Color(0xFFC5C6D0), Color(0xFF45474C), Color(0xFF131313)
    )),
}

private fun contrastOn(color: Color): Color {
    val r = color.red
    val g = color.green
    val b = color.blue
    val luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b
    return if (luminance > 0.42f) Color(0xFF1D1B20) else Color(0xFFFFFFFF)
}

private fun scheme(p: Palette, dark: Boolean) = if (dark) darkColorScheme(
    primary = p.darkPrimary,
    onPrimary = contrastOn(p.darkPrimary),
    primaryContainer = p.darkContainer,
    onPrimaryContainer = Color(0xFFE6E0E9),
    secondary = p.darkPrimary,
    onSecondary = contrastOn(p.darkPrimary),
    secondaryContainer = p.darkContainer,
    onSecondaryContainer = Color(0xFFE6E0E9),
    tertiary = p.darkPrimary,
    onTertiary = contrastOn(p.darkPrimary),
    tertiaryContainer = p.darkContainer,
    onTertiaryContainer = Color(0xFFE6E0E9),
    surface = p.darkSurface,
    onSurface = Color(0xFFE6E0E9),
    surfaceVariant = p.darkContainer,
    onSurfaceVariant = Color(0xFFCAC4D0),
    surfaceContainerLowest = Color(0xFF09080B),
    surfaceContainerLow = p.darkSurface,
    surfaceContainer = p.darkContainer,
    surfaceContainerHigh = p.darkContainer,
    surfaceContainerHighest = p.darkContainer,
    outline = Color(0xFF938F99),
    outlineVariant = Color(0xFF49454F),
) else lightColorScheme(
    primary = p.lightPrimary,
    onPrimary = contrastOn(p.lightPrimary),
    primaryContainer = p.lightContainer,
    onPrimaryContainer = Color(0xFF1D1B20),
    secondary = p.lightPrimary,
    onSecondary = contrastOn(p.lightPrimary),
    secondaryContainer = p.lightContainer,
    onSecondaryContainer = Color(0xFF1D1B20),
    tertiary = p.lightPrimary,
    onTertiary = contrastOn(p.lightPrimary),
    tertiaryContainer = p.lightContainer,
    onTertiaryContainer = Color(0xFF1D1B20),
    surface = p.lightSurface,
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = p.lightContainer,
    onSurfaceVariant = Color(0xFF49454F),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = p.lightSurface,
    surfaceContainer = p.lightContainer,
    surfaceContainerHigh = p.lightContainer,
    surfaceContainerHighest = p.lightContainer,
    outline = Color(0xFF79747E),
    outlineVariant = Color(0xFFCAC4D0),
)

@Composable
fun NexFlashTheme(accent: Accent = Accent.System, dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        accent == Accent.System && dynamic -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        accent == Accent.System -> scheme(Accent.Purple.palette, dark)
        else -> scheme(accent.palette, dark)
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(
            bodyLarge = TextStyle(fontSize = 16.sp),
            bodyMedium = TextStyle(fontSize = 14.sp),
            bodySmall = TextStyle(fontSize = 12.sp),
            labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
            labelMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
            labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
        ),
        shapes = Shapes(
            extraSmall = RoundedCornerShape(12.dp),
            small = RoundedCornerShape(16.dp),
            medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(28.dp),
            extraLarge = RoundedCornerShape(32.dp),
        ),
        content = content
    )
}
