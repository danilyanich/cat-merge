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
    Column(Modifier.fillMaxSize().padding(20.dp)) {
      RoundIconButton(GameIcon.Back, onHome, 72.dp, Yarn, Color.White)
      BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val layout = GalleryLayout.fit(maxWidth.value, maxHeight.value)
        val side = layout.side.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          for (row in CatTier.entries.chunked(layout.columns)) {
            Row {
              for (tier in row) {
                val count = collection.counts[tier]
                val surface = if (count == null) Color(0x44D9A066) else Color(0xFFFFFBF4)
                Box(
                  Modifier.size(side, side * GalleryLayout.ASPECT).padding(side * 0.04f)
                    .background(surface, RoundedCornerShape(22)),
                  contentAlignment = Alignment.TopCenter,
                ) {
                  CatPortrait(tier, Modifier.size(side * 0.92f), count == null, onPet, onPoke)
                  if (count != null) {
                    Box(
                      Modifier.align(Alignment.BottomCenter).padding(bottom = side * 0.035f)
                        .background(Color(0xFFFFDFE5), CircleShape)
                        .padding(horizontal = side * 0.1f, vertical = side * 0.01f),
                    ) {
                      ScoreNumber(count, minOf(32f, layout.side * 0.14f).sp)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Preview(widthDp = 1280, heightDp = 800)
@Preview(widthDp = 800, heightDp = 1280)
@Composable
internal fun GalleryPreview() {
  GalleryScreen(CatCollection(CatTier.entries.take(7).associateWith { 7 - it.level }), {}, {}, {})
}
