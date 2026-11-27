package ai.venice.goldeneyes.ui

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Gold = Color(0xFFD4AF37)
val GoldBright = Color(0xFFFFD75E)
val GreyBg = Color(0xFF262626)
val GreyPanel = Color(0xFF333333)
val GreyCard = Color(0xFF3A3A3A)
val TextMain = Color(0xFFEDEDED)
val TextDim = Color(0xFFA0A0A0)

private val Scheme = darkColorScheme(
    primary = Gold,
    onPrimary = Color.Black,
    secondary = GoldBright,
    background = GreyBg,
    onBackground = TextMain,
    surface = GreyPanel,
    onSurface = TextMain,
    surfaceVariant = GreyCard,
    onSurfaceVariant = TextDim
)

@Composable
fun GoldenEyesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
