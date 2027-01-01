package io.github.danilyanich.catmerge.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.GameConfig
import io.github.danilyanich.catmerge.game.GameState
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.FirstCats
import io.github.danilyanich.catmerge.ui.art.LocalFirstCats
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.drawing.printDispatcher
import io.github.danilyanich.catmerge.ui.gallery.GalleryScreen
import io.github.danilyanich.catmerge.ui.game.GameViewModel.Screen
import io.github.danilyanich.catmerge.ui.menu.MenuScreen
import io.github.danilyanich.catmerge.ui.theme.Sizes
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext

internal val LocalButtonSound = staticCompositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
fun GameScreen(viewModel: GameViewModel) {
  GameViewport(viewModel.state.config) { layout, sizes, _ ->
    val buttons = remember(layout) { ButtonPrints() }
    CompositionLocalProvider(LocalButtonSound provides viewModel::button, LocalButtonPrints provides buttons) {
      GameContent(viewModel, layout, sizes)
    }
  }
}

/** Each canvas uses a different radius. Keep its prints across visits, but never its animations. */
internal class PlayArt(config: GameConfig, layout: StageLayout, first: FirstCats? = null) {
  val stage = CatSprites(first)
  val bubble = CatSprites(first)
  var box by mutableStateOf<BoxPrints?>(null)
  val paths = StagePaths(config, layout)

  init {
    if (first == null && layout.scale >= 1f) {
      paths.prints = StagePrints(config, layout)
      box = BoxPrints(config, layout)
    }
  }
}

@Composable
private fun GameContent(viewModel: GameViewModel, layout: StageLayout, sizes: Sizes) {
  // Leaving the app pauses and saves the game.
  LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.onAppHidden() }
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onAppVisible() }
  // During play, the back button pauses instead of leaving the app.
  BackHandler(enabled = viewModel.screen == Screen.Playing || viewModel.screen == Screen.Gallery) {
    if (viewModel.screen == Screen.Playing) viewModel.pause() else viewModel.home()
  }
  // The screen stays on only during play, so a forgotten tablet still goes to sleep.
  val view = LocalView.current
  DisposableEffect(viewModel.screen) {
    view.keepScreenOn = viewModel.screen == Screen.Playing
    onDispose { view.keepScreenOn = false }
  }

  val density = LocalDensity.current
  val first = checkNotNull(LocalFirstCats.current)
  val buttons = LocalButtonPrints.current
  val side = with(density) { sizes.pauseButton.roundToPx() }
  // Queue both navigation buttons before the larger prints, even for an immediate tap.
  LaunchedEffect(buttons, side) { buttons?.prepare(GameIcon.Back, side) }
  LaunchedEffect(buttons, side) { buttons?.prepare(GameIcon.Pause, side) }
  LaunchedEffect(Unit) { prepareEffects() }
  if (viewModel.screen == Screen.Gallery) {
    GalleryScreen(viewModel.collection, viewModel::home, viewModel::pet, viewModel::poke)
    return
  }
  val config = viewModel.state.config
  val play = remember(layout, first) { PlayArt(config, layout, first) }
  LaunchedEffect(play) {
    // During a zero-height layout pass the screen can span millions of world units.
    if (layout.scale < 1f) return@LaunchedEffect
    play.paths.prints = withContext(printDispatcher) { StagePrints(config, layout) }
    play.box = withContext(printDispatcher) { BoxPrints(config, layout).also { it.prepareToDraw() } }
  }
  LaunchedEffect(play, viewModel.biggestTier) {
    if (layout.scale < 1f) return@LaunchedEffect
    // Snapshot the pile before suspending. Prepare through the next possible merge, so an
    // empty round does not allocate the largest bodies and manes in the game.
    val visible = listOfNotNull(viewModel.state.heldTier) + viewModel.state.cats.map { it.tier }
    // Two lions can leave a smaller pile without resetting the round's biggest tier.
    val spawn = CatTier.SPAWNABLE.last()
    val largest = maxOf(visible.maxOrNull() ?: spawn, viewModel.biggestTier ?: spawn, spawn)
    val last = largest.next ?: largest
    play.stage.releaseAbove(last)
    val next = viewModel.nextTier
    val diameter = with(density) { sizes.nextBubble.roundToPx().toFloat() }
    val idle = listOf(CatFace.Idle)
    play.bubble.prepare(next, next.bubbleRadius(diameter), idle)
    for (tier in (visible + CatTier.entries.take(last.level)).distinct()) {
      play.stage.prepare(tier, tier.radius * layout.scale)
      if (tier in CatTier.SPAWNABLE) play.bubble.prepare(tier, tier.bubbleRadius(diameter), idle)
    }
  }
  if (viewModel.screen == Screen.Menu) {
    val hero = viewModel.collection.counts.keys.maxOrNull() ?: CatTier.GINGER_TABBY
    MenuScreen(
      tier = hero,
      sprites = remember(hero, layout) { CatSprites(first) },
      best = maxOf(viewModel.bestScore, viewModel.score),
      discovery = viewModel.collection.latest.takeIf { viewModel.collection.unseen },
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
  if (viewModel.screen == Screen.Playing) {
    val pause = pauseSizes(layout.cardArea, viewModel.hasProgress)
    LaunchedEffect(buttons, pause) { buttons?.preparePause(pause, density) }
  }
  LaunchedEffect(viewModel, viewModel.screen, view) {
    while (true) {
      withFrameNanos { time ->
        viewModel.onFrame(time)
        viewModel.feedback.take(time)?.let { view.playPulse(it) }
      }
    }
  }
  GameScreenContent(
    layout = layout,
    sizes = sizes,
    art = play,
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

/** The menu can prepare the same size prints that the stage will use, including on a phone
 * with a camera cutout. Previews use this layout too, with synchronous printing. */
@Composable
internal fun GameViewport(
  config: GameConfig,
  content: @Composable (StageLayout, Sizes, PixelRect) -> Unit,
) {
  BoxWithConstraints(Modifier.fillMaxSize()) {
    val density = LocalDensity.current
    val width = constraints.maxWidth.toFloat()
    val height = constraints.maxHeight.toFloat()
    // The room fills the whole screen, but the top bar and the box keep clear of a camera cutout.
    val safe = safeArea(width, height)
    val sizes = with(density) { Sizes.of(safe.width.toDp(), safe.height.toDp()) }
    val layout =
      remember(width, height, safe, sizes, density, config) {
        with(density) {
          StageLayout.compute(
            width = width,
            height = height,
            safe = safe,
            frame = WorldFrame.of(config),
            margin = sizes.margin.toPx(),
            gap = sizes.gap.toPx(),
            hudHeight = sizes.hudHeight.toPx(),
          )
        }
      }
    content(layout, sizes, safe)
  }
}

/**
 * The whole game screen without state of its own, so previews can show any scene.
 *
 * @param frame read while drawing, so the stage redraws whenever it changes.
 */
@Composable
internal fun GameScreenContent(
  layout: StageLayout,
  sizes: Sizes,
  engine: GameState,
  animations: CatAnimations,
  frame: () -> Long,
  state: HudState,
  actions: GameActions,
  victoryPreview: Float = 1f,
  cardPreview: Float = 1f,
  art: PlayArt = remember(layout) { PlayArt(engine.config, layout) },
) {
  Box(Modifier.fillMaxSize()) {
    val points = remember(layout) { Handwriting(layout.scale, halo = true) }
    val config = engine.config
    val input = remember(layout, state.screen) { DropInput(layout.dropArea) }

    // The room and the box never move, so this layer does not redraw with every frame.
    Box(remember(layout, art) { Modifier.fillMaxSize().graphicsLayer().roomAndBox(config, layout) { art.box } })

    Canvas(
      Modifier.fillMaxSize().pointerInput(layout, state.screen) {
        if (state.screen != Screen.Playing) return@pointerInput
        awaitPointerEventScope {
          while (true) {
            val changes = awaitPointerEvent().changes
            for (change in changes) {
              if (change.changedToDown()) input.down(change.id.value, change.position.x, change.position.y)
            }
            for (change in changes) {
              val id = change.id.value
              if (!input.owns(id)) continue
              input.move(id, change.position.y)
              if (!change.isConsumed && !input.cancelling) actions.onAim(layout.toWorldX(change.position.x))
              if (!change.pressed && input.release(id, cancelled = !change.changedToUp())) actions.onDrop()
              change.consume()
            }
          }
        }
      }
    ) {
      val _ = frame()
      drawStage(engine, layout, art.stage, animations, points, art.paths, showGuide = !input.cancelling)
    }

    Hud(layout, sizes, state, actions) {
      NextBubble(state.nextTier, sizes.nextBubble, art.bubble, engine, layout, frame)
    }

    if (state.screen == Screen.Paused || state.screen == Screen.GameOver) {
      CardTransition(layout.cardArea, state.screen, actions.onHome, cardPreview) { close ->
        if (state.screen == Screen.Paused) {
          PauseOverlay(
            area = layout.cardArea,
            bestScore = maxOf(state.bestScore, state.score),
            soundOn = state.soundOn,
            musicOn = state.musicOn,
            onToggleMusic = actions.onToggleMusic,
            canRestart = state.hasProgress,
            onPlay = { close(actions.onPlay) },
            onHome = { close(actions.onHome) },
            onRestart = { close(actions.onRestart) },
            onToggleSound = actions.onToggleSound,
          )
        } else {
          GameOverOverlay(
            area = layout.cardArea,
            score = state.score,
            bestScore = state.bestScore,
            isNewBest = state.isNewBest,
            biggestTier = state.biggestTier,
            onPlayAgain = { close(actions.onRestart) },
            onHome = { close(actions.onHome) },
            victoryPreview = victoryPreview,
          )
        }
      }
    }
  }
}

/**
 * The top bar: the score with the best score below it, then the next cat and the pause button. The
 * next cat and the pause button keep their sizes, and the numbers shrink into the rest of the row.
 * The pause button shows only during play, and the next cat leaves at the end of a round; their
 * places stay, so nothing else moves.
 */
@Composable
private fun Hud(layout: StageLayout, sizes: Sizes, state: HudState, actions: GameActions, bubble: @Composable () -> Unit) {
  val best = maxOf(state.bestScore, state.score)
  Row(Modifier.place(layout.hud), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) {
      ScoreNumber(state.score, sizes.score)
      BestScore(best, size = sizes.crown, pop = state.crownPop)
    }
    Spacer(Modifier.width(sizes.hudGap))
    if (state.screen == Screen.GameOver) Spacer(Modifier.size(sizes.nextBubble)) else bubble()
    Spacer(Modifier.width(sizes.hudGap))
    if (state.screen == Screen.Playing) {
      RoundIconButton(GameIcon.Pause, actions.onPause, sizes.pauseButton)
    } else {
      Spacer(Modifier.size(sizes.pauseButton))
    }
  }
}

/** The window without the camera cutout, in pixels. */
@Composable
private fun safeArea(width: Float, height: Float): PixelRect {
  val density = LocalDensity.current
  val direction = LocalLayoutDirection.current
  val cutout = WindowInsets.displayCutout
  return PixelRect(
    left = cutout.getLeft(density, direction).toFloat(),
    top = cutout.getTop(density).toFloat(),
    right = width - cutout.getRight(density, direction),
    bottom = height - cutout.getBottom(density),
  )
}

/** Every cat stays big enough to recognize; bigger levels still look a bit bigger. */
private fun CatTier.bubbleRadius(diameter: Float): Float {
  val growth = (level - 1f) / (CatTier.SPAWNABLE.size - 1)
  return diameter * 0.27f * (0.78f + 0.22f * growth)
}

/** The bubble has a fixed place. Its canvas is not clipped, so the cat can jump out of it. */
@Composable
private fun NextBubble(
  tier: CatTier,
  diameter: Dp,
  sprites: CatSprites,
  engine: GameState,
  layout: StageLayout,
  frame: () -> Long,
) {
  var origin by remember { mutableStateOf(Offset.Zero) }
  Canvas(Modifier.size(diameter).onGloballyPositioned { origin = it.positionInRoot() }
    .then(remember { Modifier.nextBubble() })) {
    val _ = frame()
    val radius = tier.bubbleRadius(size.minDimension)
    val start = Offset(size.width / 2, size.height * 0.55f)
    if (engine.heldTier != null) {
      drawCat(sprites, tier, start, radius)
    } else {
      // Move down before crossing the score. Scale the bitmap rather than rebuilding it every frame.
      val t = engine.refillProgress
      val x = engine.aimX.coerceIn(tier.radius, engine.config.boxWidth - tier.radius)
      val end = Offset(layout.toScreenX(x), layout.toScreenY(engine.config.dropY)) - origin
      val bend = Offset(start.x, end.y - radius * 0.4f)
      val position = lerp(lerp(start, bend, t), lerp(bend, end, t), t)
      val scale = 1f + (tier.radius * layout.scale / radius - 1f) * t
      drawCat(sprites, tier, position, radius, angle = 0.65f * t * (1f - t), scaleX = scale, scaleY = scale)
    }
  }
}

/** Places a composable exactly on a rectangle in screen pixels. */
@Composable
internal fun Modifier.place(rect: PixelRect): Modifier {
  val density = LocalDensity.current
  return with(density) {
    offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
      .size(rect.width.coerceAtLeast(0f).toDp(), rect.height.coerceAtLeast(0f).toDp())
  }
}
