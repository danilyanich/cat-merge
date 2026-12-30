package io.github.danilyanich.catmerge.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.gallery.CatPortrait
import io.github.danilyanich.catmerge.ui.game.BestScore
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.MusicButton
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.theme.ButtonCardboard
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.Yarn
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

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
  discovery: CatTier?,
  soundOn: Boolean,
  musicOn: Boolean,
  onToggleMusic: () -> Unit,
  onPlay: () -> Unit,
  onToggleSound: () -> Unit,
  onGallery: () -> Unit,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
  previewMillis: Int = 1600,
) {
  val preview = LocalInspectionMode.current
  var showDiscovery by remember(discovery) { mutableStateOf(!preview || previewMillis < 1500) }
  LaunchedEffect(discovery) {
    if (!preview && discovery != null) {
      delay(1500)
      showDiscovery = false
    }
  }
  Box(Modifier.fillMaxSize()) {
    Wallpaper()
    // The wallpaper fills the whole screen, but the menu keeps clear of a camera cutout.
    BoxWithConstraints(
      Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout),
      contentAlignment = Alignment.Center,
    ) {
      val menu = MenuLayout.fit(maxWidth, maxHeight)
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Hero(tier, Modifier.size(menu.hero), onPet, onPoke, if (preview) previewMillis else null)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(menu.gap),
        ) {
          BestScore(best, menu.crown)
          RoundIconButton(GameIcon.Play, onPlay, menu.play, Yarn, Color.White)
          Row(horizontalArrangement = Arrangement.spacedBy(menu.smallGap)) {
            Box {
              RoundIconButton(
                GameIcon.Gallery, onGallery, menu.small, Color(0xFF728FA6), Color.White,
                portrait = discovery.takeIf { showDiscovery },
              )
              if (discovery != null) {
                Box(
                  Modifier.align(Alignment.TopEnd).size(menu.dot)
                    .background(Color.White, CircleShape).padding(3.dp).background(Yarn, CircleShape)
                )
              }
            }
            MusicButton(musicOn, onToggleMusic, menu.small)
            RoundIconButton(
              if (soundOn) GameIcon.SoundOn else GameIcon.SoundOff,
              onToggleSound, menu.small, ButtonCardboard, Color.White,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun Hero(
  tier: CatTier,
  modifier: Modifier,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
  previewMillis: Int?,
) {
  val jump = remember { Animatable(previewMillis?.let { (it / 650f).coerceAtMost(1f) } ?: 0f) }
  val cushion = remember {
    val elapsed = (previewMillis ?: 0) - 650
    val compression = if (elapsed < 120) {
      FastOutSlowInEasing.transform((elapsed / 120f).coerceAtLeast(0f))
    } else {
      1f - FastOutSlowInEasing.transform(((elapsed - 120) / 250f).coerceAtMost(1f))
    }
    Animatable(compression)
  }
  var impacts by remember { mutableIntStateOf(0) }
  LaunchedEffect(Unit) {
    if (previewMillis == null) {
      jump.animateTo(1f, tween(650, easing = LinearEasing))
      impacts++
    }
  }
  LaunchedEffect(impacts) {
    if (impacts > 0) {
      cushion.animateTo(1f, tween(120))
      cushion.animateTo(0f, tween(250))
    }
  }
  Box(modifier) {
    Canvas(Modifier.fillMaxSize()) {
      val d = size.width
      scale(1f + 0.075f * cushion.value, 1f - 0.32f * cushion.value, Offset(d * 0.5f, d * 0.95f)) {
        drawOval(Color(0xFFBD5069), Offset(d * 0.05f, d * 0.74f), Size(d * 0.9f, d * 0.21f))
        drawOval(Color(0xFFFF99AD), Offset(d * 0.05f, d * 0.69f), Size(d * 0.9f, d * 0.22f))
        drawOval(Yarn, Offset(d * 0.19f, d * 0.75f), Size(d * 0.62f, d * 0.1f))
      }
    }
    CatPortrait(
      tier,
      Modifier.fillMaxSize().graphicsLayer {
        val t = jump.value
        val press = cushion.value
        translationX = -size.width * 0.47f * (1f - t)
        translationY = size.height * (0.05f * press - 0.12f * sin(PI * t).toFloat())
        rotationZ = -18f * (1f - t)
        scaleX = 0.6f + 0.4f * t + 0.04f * press
        scaleY = 0.6f + 0.4f * t - 0.08f * press
        alpha = (t * 5).coerceAtMost(1f)
      },
      false, onPet, onPoke, onImpact = { impacts++ },
    )
  }
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
internal fun MenuPreview() = MenuScreen(CatTier.GINGER_TABBY, 1270, CatTier.WHITE_KITTEN, true, true, {}, {}, {}, {}, {}, {})
