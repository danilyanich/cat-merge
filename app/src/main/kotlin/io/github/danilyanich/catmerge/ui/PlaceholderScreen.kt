package io.github.danilyanich.catmerge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.CatMergeTheme
import io.github.danilyanich.catmerge.ui.theme.RoomWall

/**
 * Temporary screen until the game screen exists: the room color fills the whole display,
 * and one round shape sits in the middle, so fullscreen mode and rotation are easy to see.
 */
@Composable
fun PlaceholderScreen(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.fillMaxSize().background(RoomWall)) {
    drawCircle(color = Cardboard, radius = size.minDimension * 0.2f, center = center)
  }
}

// The sizes match the Lenovo Idea Tab Plus with its display-size setting (about 1506 x 941 dp).
@Preview(name = "Tablet landscape", widthDp = 1506, heightDp = 941)
@Preview(name = "Tablet portrait", widthDp = 941, heightDp = 1506)
@Composable
internal fun PlaceholderScreenPreview() {
  CatMergeTheme { PlaceholderScreen() }
}
