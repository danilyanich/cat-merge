package io.github.danilyanich.catmerge.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The game has one fixed look: no dark mode and no dynamic wallpaper colors. */
private val GameColorScheme =
  lightColorScheme(
    primary = Yarn,
    onPrimary = Color.White,
    secondary = Cardboard,
    onSecondary = Ink,
    background = RoomWall,
    onBackground = Ink,
    surface = RoomWall,
    onSurface = Ink,
  )

@Composable
fun CatMergeTheme(content: @Composable () -> Unit) {
  MaterialTheme(colorScheme = GameColorScheme, content = content)
}
