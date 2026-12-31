package io.github.danilyanich.catmerge.ui.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danilyanich.catmerge.game.CatCollection
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.drawing.paperSheet
import io.github.danilyanich.catmerge.ui.drawing.sketch
import io.github.danilyanich.catmerge.ui.drawing.wallpaper
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.game.ScoreNumber
import io.github.danilyanich.catmerge.ui.theme.Sizes

private val topGap = 12.dp
private val GalleryLayout.portraitSide get() = side.dp * 0.92f

/** Match the rounding of the column's padding, button and spacer, even at fractional density. */
private fun Density.grid(width: Int, height: Int, sizes: Sizes): GalleryLayout {
  val margins = 2 * sizes.margin.roundToPx()
  val bar = sizes.pauseButton.roundToPx() + topGap.roundToPx()
  if (width <= margins || height <= margins + bar) return GalleryLayout(1, 0f)
  return GalleryLayout.fit((width - margins).toDp().value, (height - margins - bar).toDp().value)
}

internal suspend fun CatSprites.prepareGallery(width: Int, height: Int, sizes: Sizes, density: Density) {
  val side = with(density) { grid(width, height, sizes).portraitSide.roundToPx().toFloat() }
  if (side > 0) for (tier in CatTier.entries) prepare(tier, tier.portraitRadius(side))
}

@Composable
internal fun GalleryScreen(
  collection: CatCollection,
  onHome: () -> Unit,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
  sprites: CatSprites = remember { CatSprites() },
) {
  Box(Modifier.fillMaxSize().wallpaper()) {
    // The wallpaper fills the whole screen, but the back button and the grid keep clear of a camera cutout.
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
      val sizes = Sizes.of(maxWidth, maxHeight)
      val layout = with(LocalDensity.current) { grid(constraints.maxWidth, constraints.maxHeight, sizes) }
      Column(Modifier.fillMaxSize().padding(sizes.margin)) {
        RoundIconButton(GameIcon.Back, onHome, sizes.pauseButton)
        Spacer(Modifier.height(topGap))
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            for (row in CatTier.entries.chunked(layout.columns)) {
              Row {
                for (tier in row) Tile(tier, collection.counts[tier], layout, sprites, onPet, onPoke)
              }
            }
          }
        }
      }
    }
  }
}

/** One cat with the number of its merges, or a silhouette while the cat is still locked. */
@Composable
private fun Tile(
  tier: CatTier,
  count: Int?,
  layout: GalleryLayout,
  sprites: CatSprites,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
) {
  val side = layout.side.dp
  Box(
    Modifier.size(side, side * layout.aspect).padding(side * 0.04f).paperSheet(tier.ordinal, count == null),
    contentAlignment = Alignment.TopCenter,
  ) {
    // A taller tile moves the cat down to the middle of the room above the count. The portrait stays
    // square, because petting measures the finger in fractions of its width and height.
    val extra = side * (layout.aspect - GalleryLayout.ASPECT)
    CatPortrait(tier, Modifier.padding(top = extra / 2).size(layout.portraitSide), count == null, onPet, onPoke, sprites)
    if (count != null) {
      Box(
        Modifier.align(Alignment.BottomCenter).padding(bottom = side * 0.035f)
          .sketch(100f) { h ->
            val patch = "M4 5 L94 2 L99 ${h * 0.65f} L95 ${h - 3} L9 ${h - 1} L1 ${h * 0.49f} Z"
            shade(ROSE, patch, -16, 5f, 0.63f)
            line(ROSE, 3f, "M3 9 L93 2 M8 ${h - 2} L97 ${h - 9}", 0.55f)
          }
          .padding(horizontal = side * 0.1f, vertical = side * 0.01f),
      ) {
        ScoreNumber(count, (layout.side * 0.16f).coerceIn(16f, 32f).sp)
      }
    }
  }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
internal fun GalleryPreview() {
  GalleryScreen(CatCollection(CatTier.entries.take(7).associateWith { 7 - it.level }), {}, {}, {})
}
