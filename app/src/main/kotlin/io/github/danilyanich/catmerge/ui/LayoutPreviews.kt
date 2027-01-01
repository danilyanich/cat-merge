package io.github.danilyanich.catmerge.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danilyanich.catmerge.game.CatCollection
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.art.CatGallery
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.LauncherIconPreview
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.drawing.paperSheet
import io.github.danilyanich.catmerge.ui.drawing.wallpaper
import io.github.danilyanich.catmerge.ui.gallery.GalleryPreview
import io.github.danilyanich.catmerge.ui.gallery.GalleryScreen
import io.github.danilyanich.catmerge.ui.gallery.drawPetPose
import io.github.danilyanich.catmerge.ui.gallery.petPose
import io.github.danilyanich.catmerge.ui.game.BestScore
import io.github.danilyanich.catmerge.ui.game.CatAnimations
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.GameOverPreview
import io.github.danilyanich.catmerge.ui.game.GameScreenPreview
import io.github.danilyanich.catmerge.ui.game.GameScreenWarningPreview
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import io.github.danilyanich.catmerge.ui.game.Handwriting
import io.github.danilyanich.catmerge.ui.game.PRESSED_SCALE
import io.github.danilyanich.catmerge.ui.game.PausedPreview
import io.github.danilyanich.catmerge.ui.game.PreviewScreen
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.game.ScoreNumber
import io.github.danilyanich.catmerge.ui.game.drawPetHeart
import io.github.danilyanich.catmerge.ui.game.previewEngine
import io.github.danilyanich.catmerge.ui.game.previewGameOverEngine
import io.github.danilyanich.catmerge.ui.game.previewState
import io.github.danilyanich.catmerge.ui.game.printPreviewEffects
import io.github.danilyanich.catmerge.ui.menu.MenuPreview
import io.github.danilyanich.catmerge.ui.menu.MenuScreen

// Every screen at every size, for the layout renders (scripts/render-layouts.py).
// Each function whose name starts with "Layout" is one screen. The renders keep the order of this
// file, and they name each screen after the rest of the function name: LayoutGameOverBest is game-over-best.

/**
 * The sizes of the layout renders: two real devices and common sizes, all in portrait, because the
 * game runs in portrait only. Every name ends with the size in dp, so the render script and the
 * viewer need no list of their own. The phone keeps its real pixels and has a camera hole at the
 * top, like the real phone. The renderer knows only standard densities and would round the 272 dpi
 * of the tablet to 280 dpi, so the tablet keeps its real size in dp at 280 dpi instead. Every other
 * size has 2 pixels per dp.
 */
@Preview(name = "Small phone 320x568", device = "spec:width=320dp,height=568dp,dpi=320")
@Preview(name = "Compact phone 360x640", device = "spec:width=360dp,height=640dp,dpi=320")
@Preview(name = "Galaxy S25 360x780", device = "spec:width=1080px,height=2340px,dpi=480,cutout=punch_hole")
@Preview(name = "Large phone 412x915", device = "spec:width=412dp,height=915dp,dpi=320")
@Preview(name = "Small tablet 600x960", device = "spec:width=600dp,height=960dp,dpi=320")
@Preview(name = "Foldable 750x832", device = "spec:width=750dp,height=832dp,dpi=320")
@Preview(name = "Idea Tab Plus 941x1506", device = "spec:width=941dp,height=1506dp,dpi=280")
internal annotation class LayoutSizes

@LayoutSizes
@Composable
internal fun LayoutMenu() = MenuPreview()

@LayoutSizes
@Composable
internal fun LayoutMenuJump() = MenuScreen(
  CatTier.GINGER_TABBY, 1270, CatTier.WHITE_KITTEN, true, true, {}, {}, {}, {}, {}, {}, previewMillis = 310,
)

@LayoutSizes
@Composable
internal fun LayoutCushion() = MenuScreen(
  CatTier.GINGER_TABBY, 1270, CatTier.WHITE_KITTEN, true, true, {}, {}, {}, {}, {}, {}, previewMillis = 770,
)

@LayoutSizes
@Composable
internal fun LayoutGallery() = GalleryPreview()

@LayoutSizes
@Composable
internal fun LayoutExpressions() = CatGallery()

@LayoutSizes
@Composable
internal fun LayoutGame() = GameScreenPreview()

@LayoutSizes
@Composable
internal fun LayoutRefill() {
  val engine = remember {
    previewEngine().apply {
      drop()
      aim(1.5f)
      repeat(45) { step() }
    }
  }
  PreviewScreen(engine, state = previewState(engine, Screen.Playing))
}

@LayoutSizes
@Composable
internal fun LayoutAnticipation() {
  val engine = remember {
    GameEngine(seed = 4).apply {
      val tier = checkNotNull(heldTier)
      spawn(tier, 5f, tier.radius)
      spawn(CatTier.PERSIAN, 2f, 2f)
      spawn(CatTier.TUXEDO, 8f, 2f)
      repeat(360) { step() }
      drop()
      repeat(105) { step() }
    }
  }
  PreviewScreen(engine, state = previewState(engine, Screen.Playing))
}

@LayoutSizes
@Composable
internal fun LayoutWarning() = GameScreenWarningPreview()

@LayoutSizes
@Composable
internal fun LayoutRecovery() {
  val engine = remember { previewEngine() }
  val effects = remember { CatAnimations().apply { onEvent(GameEvent.WarningEnded, engine) } }
  PreviewScreen(engine, effects, previewState(engine, Screen.Playing))
}

@LayoutSizes
@Composable
internal fun LayoutChain() {
  val engine = remember { previewEngine() }
  val effects = remember {
    CatAnimations().apply {
      engine.cats.take(3).forEachIndexed { index, cat ->
        onEvent(GameEvent.Merged(cat.id, cat.tier, cat.x, cat.y, cat.tier.points), engine, intensity = index + 3)
        update(0.1f, engine)
      }
    }
  }
  PreviewScreen(engine, effects, previewState(engine, Screen.Playing))
}

/** A fixed frame after the flash. The bonus, hearts, and confetti use the live particle system. */
@LayoutSizes
@Composable
internal fun LayoutLionPair() {
  val engine = remember { previewEngine() }
  val effects = remember {
    CatAnimations().apply {
      onEvent(GameEvent.LionsVanished(5f, 6f, engine.config.lionPairBonus), engine)
      repeat(30) { update(1f / 60, engine) }
    }
  }
  PreviewScreen(engine, effects, previewState(engine, Screen.Playing, score = 24380))
}

@LayoutSizes
@Composable
internal fun LayoutPaused() = PausedPreview()

@LayoutSizes
@Composable
internal fun LayoutPauseTransition() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused), cardPreview = 0.65f)
}

/** A fresh round: the box is empty, so the pause card has no restart button. */
@LayoutSizes
@Composable
internal fun LayoutPausedEmpty() {
  val engine = remember { GameEngine(seed = 4) }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused, score = 0, hasProgress = false))
}

/** A real end of round below the best score. */
@LayoutSizes
@Composable
internal fun LayoutGameOver() {
  val engine = remember { previewGameOverEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver))
}

@LayoutSizes
@Composable
internal fun LayoutGameOverBest() = GameOverPreview()

@LayoutSizes
@Composable
internal fun LayoutGameOverTransition() {
  val engine = remember { previewGameOverEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver), victoryPreview = 0.12f, cardPreview = 0.65f)
}

@LayoutSizes
@Composable
internal fun LayoutVictory() {
  val engine = remember { previewGameOverEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver, isNewBest = true), victoryPreview = 0.38f)
}

// The screens below show the longest numbers at twice the font size. Every number must still fit
// on one line in its place.

/** The pause card over a round with a 6-digit score and a 6-digit best score. */
@LayoutSizes
@Composable
internal fun LayoutBigNumbers() = LargeFont {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused, score = 123456, bestScore = 234567))
}

/** A real end of round with a new 6-digit best score. */
@LayoutSizes
@Composable
internal fun LayoutBigNumbersOver() = LargeFont {
  val engine = remember { previewGameOverEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver, score = 987654, isNewBest = true))
}

@LayoutSizes
@Composable
internal fun LayoutBigNumbersMenu() = LargeFont {
  MenuScreen(CatTier.LION, 987654, CatTier.LION, true, true, {}, {}, {}, {}, {}, {})
}

/** Every cat with a 3-digit count. */
@LayoutSizes
@Composable
internal fun LayoutBigNumbersGallery() = LargeFont {
  GalleryScreen(CatCollection(CatTier.entries.associateWith { 999 - 37 * it.ordinal }), {}, {}, {})
}

/** Every picture button at rest, then pressed. The hit areas keep their full size. */
@LayoutSizes
@Composable
internal fun LayoutControls() {
  val rows = listOf(
    listOf(GameIcon.Play, GameIcon.Pause, GameIcon.Restart, GameIcon.PlayAgain),
    listOf(GameIcon.Home, GameIcon.Back, GameIcon.Gallery, GameIcon.Check),
    listOf(GameIcon.MusicOn, GameIcon.MusicOff, GameIcon.SoundOn, GameIcon.SoundOff),
  )
  BoxWithConstraints(
    Modifier.fillMaxSize().wallpaper().windowInsetsPadding(WindowInsets.displayCutout).padding(12.dp),
    contentAlignment = Alignment.Center,
  ) {
    val side = minOf(maxWidth / 5, maxHeight / 8, 144.dp)
    Column(verticalArrangement = Arrangement.spacedBy(side / 3)) {
      for (scale in listOf(1f, PRESSED_SCALE)) {
        Column(Modifier.paperSheet().padding(side / 5), verticalArrangement = Arrangement.spacedBy(side / 6)) {
          for (row in rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(side / 6)) {
              for (icon in row) {
                RoundIconButton(icon, {}, side, Modifier.graphicsLayer(scaleX = scale, scaleY = scale))
              }
            }
          }
        }
      }
    }
  }
}

/** Both weights, both signs, ten digits under a width constraint, and floating points over fur. */
@LayoutSizes
@Composable
internal fun LayoutHandwriting() {
  val sprites = remember { CatSprites() }
  BoxWithConstraints(
    Modifier.fillMaxSize().wallpaper().windowInsetsPadding(WindowInsets.displayCutout).padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    val unit = minOf(maxWidth / 4, maxHeight / 6.4f, 148.dp)
    Column(
      Modifier.paperSheet(doubleEdge = true).padding(unit / 4),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(unit / 5),
    ) {
      Canvas(Modifier.size(unit * 3.5f, unit * 2.2f)) {
        val height = unit.toPx()
        val writing = Handwriting(height)
        writing.draw(this, "01234", center.copy(y = height / 2), size.width, height)
        writing.draw(this, "56789", center.copy(y = height * 1.7f), size.width, height)
      }
      BestScore(1234567890, size = unit / 2)
      ScoreNumber(Int.MIN_VALUE, unit.value.sp)
      Canvas(Modifier.size(unit * 3.5f, unit * 1.2f)) {
        val points = Handwriting(unit.toPx() / 3, halo = true)
        val step = size.width / 3
        val samples = listOf(CatTier.WHITE_KITTEN to "+10", CatTier.TUXEDO to "+150", CatTier.LION to "+1000")
        samples.forEachIndexed { index, (tier, value) ->
          val at = center.copy(x = (index + 0.5f) * step)
          drawCat(sprites, tier, at, step * 0.34f)
          points.draw(this, value, at + Offset(0f, step * 0.3f), step * 0.95f, step / 3)
        }
      }
    }
  }
}

/** Five instants of each reaction, from the first touch to the return to rest. */
@LayoutSizes
@Composable
internal fun LayoutPetting() {
  printPreviewEffects()
  val sprites = remember { CatSprites() }
  Canvas(Modifier.fillMaxSize().wallpaper().windowInsetsPadding(WindowInsets.displayCutout).padding(8.dp)) {
    val row = size.height / CatTier.entries.size
    val side = minOf(size.width / 5, row * 0.91f)
    CatTier.entries.forEachIndexed { index, tier ->
      val y = (index + 0.58f) * row
      repeat(5) { frame ->
        val point = Offset(center.x + (frame - 2) * side, y)
        val radius = side * 0.29f
        if (frame == 4) {
          drawCat(sprites, tier, point, radius)
        } else {
          val time = frame * 0.15f
          drawPetPose(sprites, tier, point, side, radius, petPose(tier, time))
          drawPetHeart(point + Offset(0.33f, -0.29f - time * 0.52f) * side, side * 0.13f, 1f - time)
        }
      }
    }
  }
}

@LayoutSizes
@Composable
internal fun LayoutLauncher() = LauncherIconPreview()

/** Twice the font size of the device: the largest setting of Android 14 and newer. */
@Composable
private fun LargeFont(content: @Composable () -> Unit) {
  val density = LocalDensity.current
  CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f), content = content)
}
