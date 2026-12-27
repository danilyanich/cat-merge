package io.github.danilyanich.catmerge.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.gallery.GalleryScreen
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import io.github.danilyanich.catmerge.ui.menu.MenuScreen
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun GameScreen(viewModel: GameViewModel) {
  // Leaving the app pauses and saves the game.
  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onAppHidden() }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onAppVisible() }
  // During play, the back button pauses instead of leaving the app.
  BackHandler(enabled = viewModel.screen != Screen.Menu) {
    if (viewModel.screen == Screen.Playing) viewModel.pause() else viewModel.home()
  }
  // The screen stays on only during play, so a forgotten tablet still goes to sleep.
  val view = LocalView.current
  DisposableEffect(viewModel.screen) {
    view.keepScreenOn = viewModel.screen == Screen.Playing
    onDispose { view.keepScreenOn = false }
  }

  if (viewModel.screen == Screen.Gallery) {
    GalleryScreen(viewModel.collection, viewModel::home, viewModel::pet, viewModel::poke)
    return
  }
  if (viewModel.screen == Screen.Menu) {
    MenuScreen(
      tier = viewModel.collection.counts.keys.maxOrNull() ?: CatTier.GINGER_TABBY,
      best = maxOf(viewModel.bestScore, viewModel.score),
      unseen = viewModel.collection.unseen,
      soundOn = viewModel.soundOn,
      musicOn = viewModel.musicOn,
      onToggleMusic = viewModel::toggleMusic,
      onPlay = viewModel::play,
      onGallery = viewModel::openGallery,
      onPet = viewModel::pet,
      onPoke = viewModel::poke,
      onToggleSound = viewModel::toggleSound,
    )
    return
  }
  LaunchedEffect(viewModel, viewModel.screen) {
    while (true) {
      withFrameNanos(viewModel::onFrame)
      if (viewModel.screen != Screen.Playing) delay(25)
    }
  }
  GameScreenContent(
    engine = viewModel.state,
    animations = viewModel.animations,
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
        crownPop = viewModel.crownPop,
        musicOn = viewModel.musicOn,
      ),
    actions =
      GameActions(
        onAim = viewModel::aim,
        onDrop = viewModel::drop,
        onPlay = viewModel::play,
        onHome = viewModel::home,
        onPause = viewModel::pause,
        onRestart = viewModel::restart,
        onToggleSound = viewModel::toggleSound,
        onToggleMusic = viewModel::toggleMusic,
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
  val crownPop: Int = 0,
  val musicOn: Boolean = true,
)

internal class GameActions(
  val onAim: (worldX: Float) -> Unit = {},
  val onDrop: () -> Unit = {},
  val onPlay: () -> Unit = {},
  val onHome: () -> Unit = {},
  val onPause: () -> Unit = {},
  val onRestart: () -> Unit = {},
  val onToggleSound: () -> Unit = {},
  val onToggleMusic: () -> Unit = {},
)

/**
 * The whole game screen without state of its own, so previews can show any scene.
 *
 * @param frame read while drawing, so the stage redraws whenever it changes.
 */
@Composable
internal fun GameScreenContent(
  engine: GameState,
  animations: CatAnimations,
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
    val sprites = remember { CatSprites() }
    val textMeasurer = rememberTextMeasurer()
    val paths = remember(layout) { StagePaths(engine.config, layout) }

    // The room and the box never move, so this layer does not redraw with every frame.
    Canvas(Modifier.fillMaxSize()) { drawRoomAndBox(engine.config, layout) }

    Canvas(
      Modifier.fillMaxSize().pointerInput(layout, state.screen) {
        if (state.screen != Screen.Playing) return@pointerInput
        val input = DropInput(layout.stage)
        awaitPointerEventScope {
          while (true) {
            val changes = awaitPointerEvent().changes
            for (change in changes) {
              if (change.changedToDown()) input.down(change.id.value, change.position.x, change.position.y)
            }
            for (change in changes) {
              val id = change.id.value
              if (!input.owns(id)) continue
              if (!change.isConsumed) actions.onAim(layout.toWorldX(change.position.x))
              if (!change.pressed && input.release(id, cancelled = !change.changedToUp())) actions.onDrop()
              change.consume()
            }
          }
        }
      }
    ) {
      frame()
      drawStage(engine, layout, sprites, animations, textMeasurer, paths)
    }

    Hud(layout, state, actions)

    when (state.screen) {
      Screen.Paused ->
        PauseOverlay(
          // Like the HUD: a running game that beats the record already counts.
          bestScore = maxOf(state.bestScore, state.score),
          soundOn = state.soundOn,
          musicOn = state.musicOn,
          onToggleMusic = actions.onToggleMusic,
          canRestart = state.hasProgress,
          onPlay = actions.onPlay,
          onHome = actions.onHome,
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
          onHome = actions.onHome,
        )
      Screen.Playing, Screen.Menu, Screen.Gallery -> Unit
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
        BestScore(best, size = 40.dp, pop = state.crownPop)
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
          BestScore(best, size = 40.dp, pop = state.crownPop)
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
  ScoreNumber(score, 72.sp)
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
