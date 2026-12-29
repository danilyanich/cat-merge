package io.github.danilyanich.catmerge.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danilyanich.catmerge.game.CatCollection
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.game.ScoreNumber
import io.github.danilyanich.catmerge.ui.menu.Wallpaper
import io.github.danilyanich.catmerge.ui.theme.Sizes
import io.github.danilyanich.catmerge.ui.theme.Yarn

@Composable
internal fun GalleryScreen(
  collection: CatCollection,
  onHome: () -> Unit,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
) {
  Box(Modifier.fillMaxSize()) {
    Wallpaper()
    // The wallpaper fills the whole screen, but the back button and the grid keep clear of a camera cutout.
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout)) {
      val sizes = Sizes.of(maxWidth, maxHeight)
      Column(Modifier.fillMaxSize().padding(sizes.margin)) {
        RoundIconButton(GameIcon.Back, onHome, sizes.pauseButton, Yarn, Color.White)
        Spacer(Modifier.height(12.dp))
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          val layout = GalleryLayout.fit(maxWidth.value, maxHeight.value)
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            for (row in CatTier.entries.chunked(layout.columns)) {
              Row {
                for (tier in row) Tile(tier, collection.counts[tier], layout, onPet, onPoke)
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
private fun Tile(tier: CatTier, count: Int?, layout: GalleryLayout, onPet: (CatTier) -> Unit, onPoke: (CatTier) -> Unit) {
  val side = layout.side.dp
  val surface = if (count == null) Color(0x44D9A066) else Color(0xFFFFFBF4)
  Box(
    Modifier.size(side, side * layout.aspect).padding(side * 0.04f).background(surface, RoundedCornerShape(22)),
    contentAlignment = Alignment.TopCenter,
  ) {
    // A taller tile moves the cat down to the middle of the room above the count. The portrait stays
    // square, because petting measures the finger in fractions of its width and height.
    val extra = side * (layout.aspect - GalleryLayout.ASPECT)
    CatPortrait(tier, Modifier.padding(top = extra / 2).size(side * 0.92f), count == null, onPet, onPoke)
    if (count != null) {
      Box(
        Modifier.align(Alignment.BottomCenter).padding(bottom = side * 0.035f)
          .background(Color(0xFFFFDFE5), CircleShape)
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
