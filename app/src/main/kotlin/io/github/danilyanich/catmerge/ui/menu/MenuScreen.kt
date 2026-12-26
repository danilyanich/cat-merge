package io.github.danilyanich.catmerge.ui.menu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.game.BestScore
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.Yarn

@Composable
internal fun Wallpaper() {
  Canvas(Modifier.fillMaxSize().background(RoomWall)) {
    val gap = 64.dp.toPx()
    for (row in 0..(size.height / gap).toInt()) {
      for (column in 0..(size.width / gap).toInt()) {
        val x = (column + (row % 2) * 0.5f) * gap
        drawCircle(Cardboard.copy(alpha = 0.2f), gap * 0.065f, Offset(x, (row + 0.5f) * gap))
      }
    }
  }
}

@Composable
internal fun MenuScreen(
  tier: CatTier,
  best: Int,
  soundOn: Boolean,
  onPlay: () -> Unit,
  onToggleSound: () -> Unit,
  onGallery: () -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Wallpaper()
    val side = minOf(maxWidth, maxHeight, 940.dp, maxOf(maxWidth, maxHeight) / 1.25f)
    val portrait = maxWidth < maxHeight
    val hero: @Composable () -> Unit = {
      Box(Modifier.size(side * 0.68f)) {
        Canvas(Modifier.fillMaxSize()) {
          val d = size.width
          drawOval(Color(0xFFBD5069), Offset(d * 0.05f, d * 0.74f), Size(d * 0.9f, d * 0.21f))
          drawOval(Color(0xFFFF99AD), Offset(d * 0.05f, d * 0.69f), Size(d * 0.9f, d * 0.22f))
          drawOval(Yarn, Offset(d * 0.19f, d * 0.75f), Size(d * 0.62f, d * 0.1f))
        }
        CatPortrait(tier, Modifier.fillMaxSize())
      }
    }
    val controls: @Composable () -> Unit = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(side * 0.04f),
      ) {
        BestScore(best, side * 0.072f)
        RoundIconButton(GameIcon.Play, onPlay, side * 0.25f, Yarn, Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(side * 0.045f)) {
          RoundIconButton(GameIcon.Gallery, onGallery, side * 0.12f, Color(0xFF728FA6), Color.White)
          RoundIconButton(
            if (soundOn) GameIcon.SoundOn else GameIcon.SoundOff,
            onToggleSound, side * 0.12f, Cardboard, Color.White,
          )
        }
      }
    }
    if (portrait) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        hero()
        controls()
      }
    } else {
      Row(horizontalArrangement = Arrangement.spacedBy(side * 0.12f), verticalAlignment = Alignment.CenterVertically) {
        hero()
        controls()
      }
    }
  }
}

@Composable
internal fun CatPortrait(tier: CatTier, modifier: Modifier, locked: Boolean = false) {
  val sprites = remember { CatSprites() }
  Canvas(modifier) {
    val radius = size.minDimension * 0.32f
    if (locked) {
      val body = sprites.body(tier, radius)
      drawImage(
        body,
        topLeft = center - Offset(body.width / 2f, body.height / 2f),
        colorFilter = ColorFilter.tint(Color(0xFF766259)),
      )
    } else {
      drawCat(sprites, tier, center, radius)
    }
  }
}

@Preview(widthDp = 1280, heightDp = 800)
@Preview(widthDp = 800, heightDp = 1280)
@Composable
internal fun MenuPreview() = MenuScreen(CatTier.GINGER_TABBY, 1270, true, {}, {}, {})
