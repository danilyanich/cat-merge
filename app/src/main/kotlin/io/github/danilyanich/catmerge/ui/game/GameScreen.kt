package io.github.danilyanich.catmerge.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalView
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
import io.github.danilyanich.catmerge.data.PreferencesGameStore
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameEngine
import io.github.danilyanich.catmerge.game.GameEvent
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import io.github.danilyanich.catmerge.ui.theme.CatMergeTheme
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import kotlin.math.roundToInt

@Composable
fun GameScreen(
  viewModel: GameViewModel = run {
    val context = LocalContext.current.applicationContext
    viewModel { GameViewModel(sounds = SoundPlayer(context), store = PreferencesGameStore(context)) }
  }
) {
  LaunchedEffect(viewModel) {
    while (true) withFrameNanos(viewModel::onFrame)
  }
  // Leaving the app pauses and saves the game.
  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onAppHidden() }
  // During play, the back button pauses instead of leaving the app.
  BackHandler(enabled = viewModel.screen == Screen.Playing) { viewModel.pause() }
  // The screen stays on only during play, so a forgotten tablet still goes to sleep.
  val view = LocalView.current
  DisposableEffect(viewModel.screen) {
    view.keepScreenOn = viewModel.screen == Screen.Playing
    onDispose { view.keepScreenOn = false }
  }

  GameScreenContent(
    engine = viewModel.engine,
    effects = viewModel.effects,
    frame = { viewModel.frame },
    state =
      HudState(
        screen = viewModel.screen,
        score = viewModel.score,
        bestScore = viewModel.bestScore,
        nextTier = viewModel.nextTier,
        biggestTier = viewModel.biggestTier,
        soundOn = viewModel.soundOn,
        isNewBest = viewModel.isNewBest,
        hasProgress = viewModel.hasProgress,
      ),
    actions =
      GameActions(
        onAim = viewModel::aim,
        onDrop = viewModel::drop,
        onPlay = viewModel::play,
        onPause = viewModel::pause,
        onRestart = viewModel::restart,
        onToggleSound = viewModel::toggleSound,
      ),
  )
}

/** Everything the HUD and the overlays show. */
internal data class HudState(
  val screen: Screen,
  val score: Int,
  val bestScore: Int,
  val nextTier: CatTier,
  val biggestTier: CatTier?,
  val soundOn: Boolean,
  val isNewBest: Boolean,
  val hasProgress: Boolean,
)

internal class GameActions(
  val onAim: (worldX: Float) -> Unit = {},
  val onDrop: () -> Unit = {},
  val onPlay: () -> Unit = {},
  val onPause: () -> Unit = {},
  val onRestart: () -> Unit = {},
  val onToggleSound: () -> Unit = {},
)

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
  state: HudState,
  actions: GameActions,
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
    val playing by rememberUpdatedState(state.screen == Screen.Playing)
    val sprites = remember { CatSprites() }
    val textMeasurer = rememberTextMeasurer()

    // The room and the box never move, so this layer does not redraw with every frame.
    Canvas(Modifier.fillMaxSize()) { drawRoomAndBox(engine.config, layout) }

    Canvas(
      Modifier.fillMaxSize().pointerInput(layout) {
        awaitEachGesture {
          val down = awaitFirstDown()
          if (!playing) return@awaitEachGesture
          // The cat follows the finger; lifting the finger drops it.
          actions.onAim(layout.toWorldX(down.position.x))
          while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
              actions.onDrop()
              break
            }
            actions.onAim(layout.toWorldX(change.position.x))
            change.consume()
          }
        }
      }
    ) {
      frame()
      drawStage(engine, layout, sprites, effects, textMeasurer)
    }

    Hud(layout, state, actions)

    when (state.screen) {
      Screen.Paused ->
        PauseOverlay(
          // Like the HUD: a running game that beats the record already counts.
          bestScore = maxOf(state.bestScore, state.score),
          soundOn = state.soundOn,
          canRestart = state.hasProgress,
          onPlay = actions.onPlay,
          onRestart = actions.onRestart,
          onToggleSound = actions.onToggleSound,
        )
      Screen.GameOver ->
        GameOverOverlay(
          score = state.score,
          bestScore = state.bestScore,
          isNewBest = state.isNewBest,
          biggestTier = state.biggestTier,
          onPlayAgain = actions.onRestart,
        )
      Screen.Playing -> Unit
    }
  }
}

@Composable
private fun Hud(layout: StageLayout, state: HudState, actions: GameActions) {
  val best = maxOf(state.bestScore, state.score)
  val showPause = state.screen == Screen.Playing
  when (layout.hud) {
    HudPlacement.Sides -> {
      val (left, right) = layout.hudAreas
      Column(Modifier.place(left), horizontalAlignment = Alignment.CenterHorizontally) {
        ScoreText(state.score)
        BestScore(best, size = 40.dp)
      }
      Box(Modifier.place(right)) {
        NextBubble(state.nextTier, Modifier.align(Alignment.TopCenter))
        if (showPause) PauseButton(actions.onPause, Modifier.align(Alignment.BottomEnd))
      }
    }
    HudPlacement.Top -> {
      Row(Modifier.place(layout.hudAreas.single()), verticalAlignment = Alignment.CenterVertically) {
        Column {
          ScoreText(state.score)
          BestScore(best, size = 40.dp)
        }
        Spacer(Modifier.weight(1f))
        NextBubble(state.nextTier)
        Spacer(Modifier.width(24.dp))
        if (showPause) PauseButton(actions.onPause) else Spacer(Modifier.size(PauseButtonSize))
      }
    }
  }
}

@Composable
private fun ScoreText(score: Int) {
  Text(text = score.toString(), fontSize = 72.sp, fontWeight = FontWeight.Black, color = Ink)
}

@Composable
private fun PauseButton(onPause: () -> Unit, modifier: Modifier = Modifier) {
  RoundIconButton(GameIcon.Pause, onPause, size = PauseButtonSize, background = Ink.copy(alpha = 0.7f), tint = Color.White, modifier = modifier)
}

private val PauseButtonSize = 72.dp

/** A round window that shows the cat that comes after the held cat. */
@Composable
private fun NextBubble(tier: CatTier, modifier: Modifier = Modifier) {
  val sprites = remember { CatSprites() }
  Canvas(modifier.size(120.dp).background(Color.White.copy(alpha = 0.6f), CircleShape)) {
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

// ---------------------------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------------------------

/** A settled pile with one cat of each of the levels 1 to 9. */
internal fun previewEngine(config: GameConfig = GameConfig()): GameEngine =
  GameEngine(config, seed = 4).apply {
    CatTier.entries.take(9).reversed().forEachIndexed { index, tier ->
      spawn(tier, x = 1.5f + (index * 3.1f) % 7f, y = 2f + index * 1.6f)
    }
    repeat(4 * 180) { step() }
    aim(6.5f)
  }

private fun previewState(engine: GameEngine, screen: Screen, score: Int = 1230, isNewBest: Boolean = false) =
  HudState(
    screen = screen,
    score = score,
    bestScore = if (isNewBest) score else 4560,
    nextTier = engine.nextTier,
    biggestTier = CatTier.PERSIAN,
    soundOn = true,
    isNewBest = isNewBest,
    hasProgress = true,
  )

@Composable
private fun PreviewScreen(engine: GameEngine, effects: Effects = remember { Effects() }, state: HudState) {
  CatMergeTheme { GameScreenContent(engine, effects, { 0L }, state, GameActions()) }
}

// The sizes match the Lenovo Idea Tab Plus with its display-size setting (about 1506 x 941 dp).
@Preview(name = "Tablet landscape", widthDp = 1506, heightDp = 941)
@Preview(name = "Tablet portrait", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameScreenPreview() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Playing))
}

@Preview(name = "Paused", widthDp = 1506, heightDp = 941)
@Composable
internal fun PausedPreview() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.Paused))
}

@Preview(name = "Game over with a new best", widthDp = 941, heightDp = 1506)
@Composable
internal fun GameOverPreview() {
  val engine = remember { previewEngine() }
  PreviewScreen(engine, state = previewState(engine, Screen.GameOver, score = 5210, isNewBest = true))
}

/**
 * The same pile under a low yarn line, so the cats worry and the yarn turns red, plus a merge burst
 * in mid-flight. The long warning time keeps the game going during the setup.
 */
internal fun previewWarningScene(): Pair<GameEngine, Effects> {
  val engine = previewEngine(GameConfig(dangerLineY = 4.3f, warningSeconds = 6f)).apply { aim(3f) }
  val effects = Effects()
  effects.onEvent(GameEvent.Merged(catId = -1, tier = CatTier.CALICO, x = 5f, y = 7f, points = 210), engine)
  effects.update(0.25f, engine)
  return engine to effects
}

@Preview(name = "Warning and effects", widthDp = 1506, heightDp = 941)
@Composable
internal fun GameScreenWarningPreview() {
  val (engine, effects) = remember { previewWarningScene() }
  PreviewScreen(engine, effects, previewState(engine, Screen.Playing, score = 2450))
}
