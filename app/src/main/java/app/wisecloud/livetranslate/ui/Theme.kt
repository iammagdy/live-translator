package app.wisecloud.livetranslate.ui

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme

// Clean dark UI, one accent (teal) + one signal colour (gold) for the
// translation side. Big type and big targets: two people share one phone
// at arm's length, so nothing small or fiddly.
val Bg = Color(0xFF0B1417)
val Surface = Color(0xFF12262B)
val Surface2 = Color(0xFF1A343B)
val Teal = Color(0xFF2A9D8F)
val TealSoft = Color(0xFF1F6F65)
val Gold = Color(0xFFC8963E)
val Ink = Color(0xFFF2EFE9)
val InkDim = Color(0xFFA8B8B5)
val Danger = Color(0xFFE07856)

private val Scheme = darkColorScheme(
    background = Bg,
    surface = Surface,
    surfaceVariant = Surface2,
    primary = Teal,
    secondary = Gold,
    onBackground = Ink,
    onSurface = Ink,
    onPrimary = Color.White,
    error = Danger
)

private val Type = Typography(
    titleLarge = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 19.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
    labelLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
)

@Composable
fun LiveTranslatorTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
}
