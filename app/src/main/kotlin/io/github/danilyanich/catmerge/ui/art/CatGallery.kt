package io.github.danilyanich.catmerge.ui.art

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.theme.RoomWall

/** Every cat level in a row, with every face side by side. For reviewing the art. */
@Composable
internal fun CatGallery(modifier: Modifier = Modifier) {
  val sprites = remember { CatSprites() }
  Canvas(modifier.fillMaxSize().background(RoomWall)) {
    val faces = CatFace.entries
    val cell = minOf(size.width / faces.size, size.height / CatTier.entries.size)
    CatTier.entries.forEachIndexed { row, tier ->
      faces.forEachIndexed { column, face ->
        val center = Offset((column + 0.5f) * cell, (row + 0.5f) * cell)
        drawCat(
          sprites, tier, center, radius = cell * 0.3f, face = face,
          gaze = Offset(0.25f, -0.16f), leftEar = if (face == CatFace.Idle) 1f else 0f,
        )
      }
    }
  }
}

/** All cats at their real sizes relative to each other, as they appear in the box. */
@Composable
internal fun CatLineup(modifier: Modifier = Modifier) {
  val sprites = remember { CatSprites() }
  Canvas(modifier.fillMaxSize().background(RoomWall)) {
    val totalWidth = CatTier.entries.sumOf { (it.radius * 2 * 1.15f).toDouble() }.toFloat()
    val scale = size.width / totalWidth
    var x = 0f
    for (tier in CatTier.entries) {
      val radius = tier.radius * scale
      x += radius * 1.15f
      drawCat(sprites, tier, Offset(x, size.height - radius * CAT_DRAWING_EXTENT), radius)
      x += radius * 1.15f
    }
  }
}

@Preview(name = "Gallery", widthDp = 900, heightDp = 1650)
@Composable
internal fun CatGalleryPreview() {
  CatGallery()
}

@Preview(name = "Lineup", widthDp = 1500, heightDp = 420)
@Composable
internal fun CatLineupPreview() {
  CatLineup()
}
