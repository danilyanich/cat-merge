package io.github.danilyanich.catmerge.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.danilyanich.catmerge.audio.SoundPlayer
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.theme.CatMergeTheme
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import kotlin.math.roundToInt

@Composable
fun GameScreen(
  viewModel: GameViewModel = run {
    val context = LocalContext.current.applicationContext
    viewModel { GameViewModel(sounds = SoundPlayer(context)) }
  }
) {
  LaunchedEffect(viewModel) {
    while (true) withFrameNanos(viewModel::onFrame)
  }
  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onLoopPaused() }

  GameScreenContent(
    engine = viewModel.engine,
    effects = viewModel.effects,
    frame = { viewModel.frame },
    score = viewModel.score,
    nextTier = viewModel.nextTier,
    phase = viewModel.phase,
    onAim = viewModel::aim,
    onDrop = viewModel::drop,
    onRestart = viewModel::restart,
  )
}

/**
 * The whole game screen without state of its own, so previews can show any scene.
 *
 * @param frame read while drawing, so the stage redraws whenever it changes.
 */
@Composable
internal fun GameScreenContent(
  engine: GameEngine,
  effects: Effects,
  frame: () -> Long,
  score: Int,
  nextTier: CatTier,
  phase: GameEngine.Phase,
  onAim: (worldX: Float) -> Unit,
  onDrop: () -> Unit,
  onRestart: () -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize().background(RoomWall)) {
    val density = LocalDensity.current
    val width = constraints.maxWidth.toFloat()
    val height = constraints.maxHeight.toFloat()
    val layout =
      remember(width, height, density, engine.config) {
        with(density) {
          StageLayout.compute(
            width = width,
            height = height,
            frame = WorldFrame.of(engine.config),
            padding = 16.dp.toPx(),
            minSidePanel = 200.dp.toPx(),
            minTopPanel = 150.dp.toPx(),
          )
        }
      }
    val currentPhase by rememberUpdatedState(phase)
    val sprites = remember { CatSprites() }
    val textMeasurer = rememberTextMeasurer()

    // The room and the box never move, so this layer does not redraw with every frame.
    Canvas(Modifier.fillMaxSize()) { drawRoomAndBox(engine.config, layout) }

    Canvas(
      Modifier.fillMaxSize().pointerInput(layout) {
        awaitEachGesture {
          val down = awaitFirstDown()
          if (currentPhase == GameEngine.Phase.GameOver) {
            if (waitForUpOrCancellation() != null) onRestart()
            return@awaitEachGesture
          }
          // The cat follows the finger; lifting the finger drops it.
          onAim(layout.toWorldX(down.position.x))
          while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              onDrop()
              break
            }
            onAim(layout.toWorldX(change.position.x))
            change.consume()
          }
        }
      }
    ) {
      frame()
      drawStage(engine, layout, sprites, effects, textMeasurer)
    }

    Hud(layout, score, nextTier)

    if (phase == GameEngine.Phase.GameOver) {
      // A temporary game-over screen: a tap anywhere starts a new game.
      Box(Modifier.fillMaxSize().background(Ink.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
        Text(text = "↻", fontSize = 160.sp, color = Color.White)
      }
    }
  }
}

@Composable
private fun Hud(layout: StageLayout, score: Int, nextTier: CatTier) {
  when (layout.hud) {
    HudPlacement.Sides -> {
      val (left, right) = layout.hudAreas
      Column(Modifier.place(left), horizontalAlignment = Alignment.CenterHorizontally) { ScoreText(score) }
      Column(Modifier.place(right), horizontalAlignment = Alignment.CenterHorizontally) { NextBubble(nextTier) }
    }
    HudPlacement.Top -> {
      Row(
        Modifier.place(layout.hudAreas.single()),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ScoreText(score)
        NextBubble(nextTier)
      }
    }
  }
}

@Composable
private fun ScoreText(score: Int) {
  Text(text = score.toString(), fontSize = 72.sp, fontWeight = FontWeight.Black, color = Ink)
}

/** A round window that shows the cat that comes after the held cat. */
@Composable
private fun NextBubble(tier: CatTier) {
  val sprites = remember { CatSprites() }
  Canvas(Modifier.size(120.dp).background(Color.White.copy(alpha = 0.6f), CircleShape)) {
    // Every cat stays big enough to recognize; bigger levels still look a bit bigger.
    val growth = (tier.level - 1f) / (CatTier.SPAWNABLE.size - 1)
    val radius = size.minDimension * 0.27f * (0.78f + 0.22f * growth)
    drawCat(sprites, tier, Offset(size.width / 2, size.height * 0.55f), radius)
  }
}

/** Places a composable exactly on a rectangle in screen pixels. */
@Composable
private fun Modifier.place(rect: PixelRect): Modifier {
  val density = LocalDensity.current
  return with(density) {
    offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
      .size(rect.width.coerceAtLeast(0f).toDp(), rect.height.coerceAtLeast(0f).toDp())
  }
}

/** A settled pile with one cat of each of the levels 1 to 9. */
internal fun previewEngine(): GameEngine =
  GameEngine(GameConfig(), seed = 4).apply {
    CatTier.entries.take(9).reversed().forEachIndexed { index, tier ->
      spawn(tier, x = 1.5f + (index * 3.1f) % 7f, y = 2f + index * 1.6f)
    }
    repeat(4 * 180) { step() }
    aim(6.5f)
  }

/**
 * The same pile under a low yarn line, so the cats worry and the yarn turns red, plus a merge burst
 * in mid-flight. The long warning time keeps the game going during the setup.
 */
internal fun previewWarningScene(): Pair<GameEngine, Effects> {
  val engine =
    GameEngine(GameConfig(dangerLineY = 4.3f, warningSeconds = 6f), seed = 4).apply {
      CatTier.entries.take(9).reversed().forEachIndexed { index, tier ->
        spawn(tier, x = 1.5f + (index * 3.1f) % 7f, y = 2f + index * 1.6f)
      }
      repeat(4 * 180) { step() }
      aim(3f)
    }
  val effects = Effects()
  effects.onEvent(GameEvent.Merged(catId = -1, tier = CatTier.CALICO, x = 5f, y = 7f, points = 210), engine)
  effects.update(0.25f, engine)
  return engine to effects
}

// The sizes match the Lenovo Idea Tab Plus with its display-size setting (about 1506 x 941 dp).
@Preview(name = "Tablet landscape", widthDp = 1506, heightDp = 941)
@Preview(name = "Tablet portrait", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameScreenPreview() {
  val engine = remember { previewEngine() }
  CatMergeTheme {
    GameScreenContent(
      engine = engine,
      effects = remember { Effects() },
      frame = { 0L },
      score = 1230,
      nextTier = engine.nextTier,
      phase = engine.phase,
      onAim = {},
      onDrop = {},
      onRestart = {},
    )
  }
}

@Preview(name = "Warning and effects", widthDp = 1506, heightDp = 941)
@Composable
internal fun GameScreenWarningPreview() {
  val (engine, effects) = remember { previewWarningScene() }
  CatMergeTheme {
    GameScreenContent(
      engine = engine,
      effects = effects,
      frame = { 0L },
      score = 2450,
      nextTier = engine.nextTier,
      phase = engine.phase,
      onAim = {},
      onDrop = {},
      onRestart = {},
    )
  }
}
