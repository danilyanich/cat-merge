package io.github.danilyanich.catmerge.ui.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen

/** A settled pile with one cat of each of the levels 1 to 9. */
internal fun previewEngine(config: GameConfig = GameConfig()): GameEngine =
  GameEngine(config, seed = 4).apply {
    CatTier.entries.take(9).reversed().forEachIndexed { index, tier ->
      spawn(tier, x = 1.5f + (index * 3.1f) % 7f, y = 2f + index * 1.6f)
    }
    repeat(4 * 180) { step() }
    aim(6.5f)
  }

/** Three layers of big cats on each side. Both towers reach the real yarn line. */
internal fun fullBox(): GameEngine = GameEngine(seed = 4).apply {
  repeat(3) { row ->
    val left = if (row == 1) CatTier.PERSIAN else CatTier.TIGER
    val right = if (row == 1) CatTier.TIGER else CatTier.PERSIAN
    spawn(left, left.radius, 2.2f + row * 4.1f)
    spawn(right, config.boxWidth - right.radius, 2.2f + row * 4.1f)
  }
  var floor = 0f
  for (tier in listOf(CatTier.SIAMESE, CatTier.TUXEDO, CatTier.GINGER_TABBY, CatTier.SIAMESE,
    CatTier.GRAY_TABBY, CatTier.TUXEDO, CatTier.WHITE_KITTEN)) {
    spawn(tier, 5f, floor + tier.radius)
    floor += 2f * tier.radius
  }
  repeat(270) { step() }
  aim(3f)
}

internal fun previewGameOverEngine(): GameEngine = fullBox().apply { repeat(540) { step() } }

internal fun previewState(
  engine: GameEngine,
  screen: Screen,
  score: Int = 1230,
  isNewBest: Boolean = false,
  hasProgress: Boolean = true,
  bestScore: Int = if (isNewBest) score else 4560,
) =
  HudState(
    screen = screen,
    score = score,
    bestScore = bestScore,
    nextTier = engine.nextTier,
    biggestTier = engine.cats.maxOfOrNull { it.tier },
    soundOn = true,
    isNewBest = isNewBest,
    hasProgress = hasProgress,
  )

@Composable
internal fun PreviewScreen(
  engine: GameEngine,
  animations: CatAnimations = remember { CatAnimations() },
  state: HudState,
  victoryPreview: Float = 1f,
  cardPreview: Float = 1f,
) {
  printPreviewEffects()
  animations.update(0f, engine)
  GameViewport(engine.config) { layout, sizes, _ ->
    GameScreenContent(layout, sizes, engine, animations, { 0L }, state, GameActions(), victoryPreview, cardPreview)
  }
}

// The sizes match the Lenovo Idea Tab Plus in portrait with its display-size setting (about 941 x 1506 dp).
@Preview(name = "Tablet", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameScreenPreview() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Playing))
}

@Preview(name = "Paused", widthDp = 941, heightDp = 1506)
@Composable
internal fun PausedPreview() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused))
}

@Preview(name = "Game over with a new best", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameOverPreview() {
  val engine = remember { previewGameOverEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver, score = 5210, isNewBest = true))
}

internal fun previewWarningScene(): Pair<GameEngine, CatAnimations> {
  val engine = fullBox()
  val animations = CatAnimations()
  animations.onEvent(GameEvent.Merged(catId = -1, tier = CatTier.CALICO, x = 5f, y = 7f, points = 210), engine)
  animations.update(0.25f, engine)
  return engine to animations
}

@Preview(name = "Warning and effects", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameScreenWarningPreview() {
  val (engine, animations) = remember { previewWarningScene() }
  PreviewScreen(engine, animations, previewState(engine, Screen.Playing, score = 2450))
}
