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
import io.github.danilyanich.catmerge.ui.gallery.drawPetPose
import io.github.danilyanich.catmerge.ui.gallery.petPose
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
        val center = Offset((column + 0.5f) * cell, (row + 0.53f) * cell)
        drawCat(
          sprites, tier, center, radius = cell * 0.295f, face = face,
          leftEar = if (face == CatFace.Expectant) 1f else 0f,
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
    val totalWidth = CatTier.entries.sumOf { (it.radius * 2 * 1.25f).toDouble() }.toFloat()
    val scale = size.width / totalWidth
    val baseline = size.height * 0.85f
    var x = 0f
    for (tier in CatTier.entries) {
      val radius = tier.radius * scale
      x += radius * 1.25f
      drawCat(sprites, tier, Offset(x, baseline - radius), radius)
      x += radius * 1.25f
    }
  }
}

private const val GRID_RADIUS = 0.31f

private fun CatTier.gridY(study: Boolean) = when (this) {
  CatTier.TIGER -> 0.58f
  CatTier.SPHYNX -> if (study) 0.425f else 0.51f
  CatTier.PERSIAN -> if (study) 0.48f else 0.535f
  else -> 0.54f
}

/** Equal-size portraits, and a second pass with space for the outlying marks on the sheets. */
@Composable
private fun CatGrid(study: Boolean) {
  val sprites = remember { CatSprites(unfolded = study) }
  Canvas(Modifier.fillMaxSize().background(RoomWall)) {
    val cell = minOf(size.width / 4, size.height / 3)
    CatTier.entries.forEachIndexed { index, tier ->
      val row = index / 4
      val column = index % 4
      val x = column + when {
        row == 2 -> 1f
        study && tier == CatTier.SPHYNX -> 0.465f
        else -> 0.5f
      }
      val y = row + tier.gridY(study)
      val radius = when {
        study && tier == CatTier.SPHYNX -> 0.2f
        study && tier == CatTier.SIAMESE -> 0.30f
        study && tier == CatTier.TUXEDO -> 0.292f
        study && tier == CatTier.PERSIAN -> 0.30f
        else -> GRID_RADIUS
      }
      drawCat(sprites, tier, Offset(x * cell, y * cell), radius * cell)
    }
  }
}

@Preview(name = "Grid", device = "spec:width=3200px,height=2400px,dpi=320")
@Composable
internal fun CatGridPreview() = CatGrid(study = false)

@Preview(name = "Study", device = "spec:width=3200px,height=2400px,dpi=320")
@Composable
internal fun CatStudyPreview() = CatGrid(study = true)

/** One row per cat: 16 frames at 40 ms, then the resting pose. Leave headroom for the tiger's hop. */
@Preview(name = "Motion", device = "spec:width=4080px,height=2970px,dpi=320")
@Composable
internal fun CatMotionPreview() {
  val sprites = remember { CatSprites() }
  Canvas(Modifier.fillMaxSize().background(RoomWall)) {
    val side = size.width / 17
    val height = size.height / CatTier.entries.size
    CatTier.entries.forEachIndexed { index, tier ->
      val y = (index + 1) * height - (1f - tier.gridY(false)) * side
      repeat(16) { frame ->
        val point = Offset((frame + 0.5f) * side, y)
        drawPetPose(sprites, tier, point, side, side * GRID_RADIUS, petPose(tier, frame * 0.04f))
      }
      drawCat(sprites, tier, Offset(16.5f * side, y), side * GRID_RADIUS)
    }
  }
}

@Preview(name = "Gallery", device = "spec:width=2560px,height=3520px,dpi=320")
@Composable
internal fun CatGalleryPreview() {
  CatGallery()
}

@Preview(name = "Lineup", widthDp = 1500, heightDp = 420)
@Composable
internal fun CatLineupPreview() {
  CatLineup()
}
