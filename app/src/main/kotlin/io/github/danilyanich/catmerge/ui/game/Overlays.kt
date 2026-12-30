package io.github.danilyanich.catmerge.ui.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.theme.ButtonCardboard
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.Sizes
import io.github.danilyanich.catmerge.ui.theme.numberHeight
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.WarningRed
import io.github.danilyanich.catmerge.ui.theme.Yarn
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.TimeSource

/**
 * The pause screen has a play button, the best score, and smaller controls. A restart
 * needs a second tap, so a stray tap never throws a pile away. The card sits in [area].
 */
@Composable
internal fun PauseOverlay(
  area: PixelRect,
  bestScore: Int,
  soundOn: Boolean,
  musicOn: Boolean,
  canRestart: Boolean,
  onPlay: () -> Unit,
  onHome: () -> Unit,
  onRestart: () -> Unit,
  onToggleSound: () -> Unit,
  onToggleMusic: () -> Unit,
) {
  val buttons = if (canRestart) 4 else 3
  val sizes = fitCard(area) { pauseCardSize(it, buttons) }
  Card(sizes) {
    BestScore(bestScore, size = sizes.cardCrown)
    RoundIconButton(GameIcon.Play, onPlay, size = sizes.primaryButton, background = Yarn, tint = Color.White)
    Row(horizontalArrangement = Arrangement.spacedBy(sizes.buttonGap), verticalAlignment = Alignment.CenterVertically) {
      val small = sizes.secondaryButton
      RoundIconButton(GameIcon.Home, onHome, small, ButtonCardboard, Color.White)
      if (canRestart) ConfirmRestartButton(onRestart, small)
      MusicButton(musicOn, onToggleMusic, small)
      RoundIconButton(
        icon = if (soundOn) GameIcon.SoundOn else GameIcon.SoundOff,
        onClick = onToggleSound,
        size = small,
        background = ButtonCardboard,
        tint = Color.White,
      )
    }
  }
}

/** The pause card with [buttons] small buttons below the play button. */
internal fun pauseCardSize(sizes: Sizes, buttons: Int): DpSize =
  with(sizes) {
    val row = secondaryButton * buttons + buttonGap * (buttons - 1)
    DpSize(
      width = maxOf(row, primaryButton) + cardPaddingX * 2,
      height = cardPaddingY * 2 + cardCrown + primaryButton + secondaryButton + cardGap * 2,
    )
  }

/** The game-over card, with or without the biggest cat at the top. */
internal fun gameOverCardSize(sizes: Sizes, portrait: Boolean): DpSize =
  with(sizes) {
    val rows = numberHeight(finalScore) + finalCrown + primaryButton + cardGap * 2
    DpSize(
      width = gameOverButtonsWidth(sizes) + cardPaddingX * 2,
      height = cardPaddingY * 2 + rows + if (portrait) this.portrait + cardGap else 0.dp,
    )
  }

private fun gameOverButtonsWidth(sizes: Sizes): Dp = sizes.secondaryButton + sizes.buttonGap + sizes.primaryButton

/**
 * The sizes for a card in [area]: the biggest blend of [Sizes.Compact] and [Sizes.Regular] whose card
 * fits. Every size of a card grows evenly with the blend, so one division per side finds it.
 */
@Composable
private fun fitCard(area: PixelRect, card: (Sizes) -> DpSize): Sizes {
  val room = with(LocalDensity.current) { DpSize(area.width.toDp(), area.height.toDp()) }
  return fitCard(room, card)
}

internal fun fitCard(room: DpSize, card: (Sizes) -> DpSize): Sizes {
  val small = card(Sizes.Compact)
  val large = card(Sizes.Regular)
  fun fraction(room: Dp, small: Dp, large: Dp) = if (large <= small) 1f else (room - small) / (large - small)
  return Sizes.lerp(minOf(fraction(room.width, small.width, large.width), fraction(room.height, small.height, large.height)))
}

@Composable
internal fun MusicButton(on: Boolean, toggle: () -> Unit, size: Dp) {
  RoundIconButton(if (on) GameIcon.MusicOn else GameIcon.MusicOff, toggle, size,
    if (on) Color(0xFF9276B6) else Color(0xFF756D79), Color.White)
}

/**
 * The game-over screen: the cats sleep in the box behind it. It shows the biggest cat, the score,
 * and the best score. The play-again button appears after a moment, so frantic tapping at the end
 * of a game does not start the next one by accident. The card sits in [area].
 */
@Composable
internal fun GameOverOverlay(
  area: PixelRect,
  score: Int,
  bestScore: Int,
  isNewBest: Boolean,
  biggestTier: CatTier?,
  onPlayAgain: () -> Unit,
  onHome: () -> Unit,
  victoryPreview: Float,
) {
  // During the victory animation the buttons have not appeared yet.
  val preview = LocalInspectionMode.current
  var ready by remember { mutableStateOf(preview && victoryPreview >= 1f) }
  LaunchedEffect(Unit) {
    if (!preview) {
      delay(PLAY_AGAIN_DELAY_MILLIS)
      ready = true
    }
  }
  val sizes = fitCard(area) { gameOverCardSize(it, portrait = biggestTier != null) }
  Card(sizes) {
    if (biggestTier != null) {
      VictoryPortrait(biggestTier, sizes.portrait, if (preview) victoryPreview else null)
    }
    ScoreNumber(score, sizes.finalScore)
    // The rays of a new best score draw behind the whole card and take no room of their own.
    Box(Modifier.zIndex(-1f), contentAlignment = Alignment.Center) {
      if (isNewBest) SunBurst(Modifier.matchParentSize().requiredSize(sizes.finalCrown * SUN_BURST_SCALE))
      BestScore(bestScore, size = sizes.finalCrown)
    }
    // The buttons appear later, but their room is there from the start, so nothing jumps.
    Box(Modifier.size(gameOverButtonsWidth(sizes), sizes.primaryButton), contentAlignment = Alignment.Center) {
      AnimatedVisibility(visible = ready, enter = fadeIn() + scaleIn(initialScale = 0.6f)) {
        Row(horizontalArrangement = Arrangement.spacedBy(sizes.buttonGap), verticalAlignment = Alignment.CenterVertically) {
          RoundIconButton(GameIcon.Home, onHome, sizes.secondaryButton, ButtonCardboard, Color.White)
          RoundIconButton(GameIcon.Restart, onPlayAgain, sizes.primaryButton, Yarn, Color.White)
        }
      }
    }
  }
}

@Composable
private fun VictoryPortrait(tier: CatTier, diameter: Dp, preview: Float?) {
  val sprites = remember { CatSprites() }
  val progress = remember { Animatable(preview ?: 0f) }
  LaunchedEffect(tier) {
    if (preview == null) progress.animateTo(1f, tween(900, easing = LinearEasing))
  }
  Canvas(Modifier.size(diameter)) {
    val t = progress.value
    val wave = sin(PI * t).toFloat()
    val bounce = sin(PI * 2 * t).toFloat()
    val d = size.minDimension
    val lift = 0.095f * wave * wave
    drawCat(
      sprites, tier, center - Offset(0f, d * lift), d * 0.33f, face = CatFace.Happy,
      angle = 0.23f * bounce, scaleX = 1f + lift, scaleY = 1f + lift,
      leftEar = wave, rightEar = wave,
    )
    if (t in 0.1f..0.9f) {
      repeat(6) { index ->
        val angle = (index * PI / 3 + t * 0.65).toFloat()
        val position = center + Offset(cos(angle), sin(angle)) * (d * (0.36f + t * 0.23f))
        val ray = d * 0.055f * wave
        val color = CrownGold.copy(alpha = wave)
        drawLine(color, position - Offset(ray, 0f), position + Offset(ray, 0f), ray * 0.4f)
        drawLine(color, position - Offset(0f, ray), position + Offset(0f, ray), ray * 0.4f)
      }
    }
  }
}

/**
 * A number on one line. It takes [size] if its space allows, and it shrinks to fit otherwise, so a long
 * number or a large system font never wraps or spills. It is never taller than one line of [size]
 * at the normal font size, so a layout can reserve [numberHeight] for it.
 */
@Composable
internal fun ScoreNumber(score: Int, size: TextUnit, modifier: Modifier = Modifier, best: Boolean = false) {
  BasicText(
    text = score.toString(),
    modifier = modifier.heightIn(max = numberHeight(size)),
    style = TextStyle(
      fontWeight = if (best) FontWeight.Bold else FontWeight.Black,
      color = if (best) Ink.copy(alpha = 0.85f) else Ink,
      letterSpacing = 0.5.sp,
    ),
    maxLines = 1,
    softWrap = false,
    autoSize = TextAutoSize.StepBased(minFontSize = MIN_NUMBER_SIZE, maxFontSize = size, stepSize = 0.5.sp),
  )
}

/** A crown with the best score next to it. */
@Composable
internal fun BestScore(bestScore: Int, size: Dp, modifier: Modifier = Modifier, pop: Int = 0) {
  val scale = remember { Animatable(1f) }
  var previous by remember { mutableIntStateOf(pop) }
  LaunchedEffect(pop) {
    if (previous != pop) {
      previous = pop
      scale.animateTo(1.45f, tween(120))
      scale.animateTo(1f, tween(240))
    }
  }
  Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(size * 0.2f)) {
    GameIconView(GameIcon.Crown, CrownGold, Modifier.size(size).graphicsLayer {
      scaleX = scale.value
      scaleY = scale.value
    })
    ScoreNumber(bestScore, (size.value * 0.8f).sp, best = true)
  }
}

/**
 * A round button that shrinks a little while pressed. Its size is also its touch area. If the parent
 * offers less room than [size], then the button gets smaller but stays round.
 */
@Composable
internal fun RoundIconButton(
  icon: GameIcon,
  onClick: () -> Unit,
  size: Dp,
  background: Color,
  tint: Color,
  modifier: Modifier = Modifier,
  portrait: CatTier? = null,
) {
  val interaction = remember { MutableInteractionSource() }
  val sound = LocalButtonSound.current
  val scale = remember { Animatable(1f) }
  LaunchedEffect(interaction) {
    interaction.interactions.collectLatest { event ->
      when (event) {
        is PressInteraction.Press -> scale.animateTo(0.88f, tween(80))
        is PressInteraction.Release, is PressInteraction.Cancel -> {
          // A short tap can begin and end between two frames.
          if (event is PressInteraction.Release && scale.value > 0.94f) scale.snapTo(0.94f)
          scale.animateTo(1f, tween(180))
        }
      }
    }
  }
  Box(
    modifier
      .square(size)
      .clickable(interactionSource = interaction, indication = null) {
        onClick()
        sound(icon == GameIcon.Home || icon == GameIcon.Back || icon == GameIcon.Pause)
      }
      .graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
      }
      .clip(CircleShape)
      .background(background),
    contentAlignment = Alignment.Center,
  ) {
    if (portrait == null) {
      GameIconView(icon, tint, Modifier.fillMaxSize(0.62f))
    } else {
      val sprites = remember { CatSprites() }
      Canvas(Modifier.fillMaxSize()) {
        drawCat(sprites, portrait, center, this.size.minDimension * 0.32f, face = CatFace.Happy)
      }
    }
  }
}

/** A square of [size], or a smaller square if the parent offers less room. */
private fun Modifier.square(size: Dp) = layout { measurable, constraints ->
  val side = minOf(size.roundToPx(), constraints.maxWidth, constraints.maxHeight)
  val placeable = measurable.measure(Constraints.fixed(side, side))
  layout(side, side) { placeable.place(0, 0) }
}

/** The first tap arms the button (it turns red, shows a check, and wiggles); the second tap restarts. */
@Composable
private fun ConfirmRestartButton(onRestart: () -> Unit, size: Dp) {
  var armed by remember { mutableStateOf(false) }
  LaunchedEffect(armed) {
    if (armed) {
      delay(CONFIRM_WINDOW_MILLIS)
      armed = false
    }
  }
  val angle = if (armed) {
    rememberInfiniteTransition(label = "wiggle").animateFloat(
      initialValue = -8f,
      targetValue = 8f,
      animationSpec = infiniteRepeatable(tween(140, easing = LinearEasing), RepeatMode.Reverse),
      label = "angle",
    )
  } else null
  RoundIconButton(
    icon = if (armed) GameIcon.Check else GameIcon.Restart,
    onClick = { if (armed) onRestart() else armed = true },
    size = size,
    background = if (armed) WarningRed else ButtonCardboard,
    tint = Color.White,
    modifier = Modifier.graphicsLayer { rotationZ = angle?.value ?: 0f },
  )
}

/** Slowly turning rays behind the crown of a new best score. */
@Composable
private fun SunBurst(modifier: Modifier) {
  var turn by remember { mutableFloatStateOf(0f) }
  if (!LocalInspectionMode.current) {
    LaunchedEffect(Unit) {
      val start = TimeSource.Monotonic.markNow()
      while (true) {
        delay(33)
        turn = (start.elapsedNow().inWholeMilliseconds % 8000) * 0.045f
      }
    }
  }
  Canvas(modifier) {
    val rays = 12
    val outer = size.minDimension / 2
    rotate(turn) {
      for (index in 0 until rays) {
        val a = (index * 2 * PI / rays).toFloat()
        val b = a + (PI / rays).toFloat()
        drawPath(
          Path().apply {
            moveTo(center.x, center.y)
            lineTo(center.x + cos(a) * outer, center.y + sin(a) * outer)
            lineTo(center.x + cos(b) * outer, center.y + sin(b) * outer)
            close()
          },
          CrownGold.copy(alpha = 0.35f),
        )
      }
    }
  }
}

/**
 * The screen stays paused through the exit. Only the first navigation request wins.
 * Backgrounding the app cancels a pending resume or restart.
 */
@Composable
internal fun CardTransition(
  area: PixelRect,
  screen: GameViewModel.Screen,
  onHome: () -> Unit,
  cardPreview: Float,
  content: @Composable (close: (() -> Unit) -> Unit) -> Unit,
) {
  val preview = LocalInspectionMode.current
  val progress = remember(screen) { Animatable(if (preview) cardPreview else 0f) }
  var pending by remember(screen) { mutableStateOf<(() -> Unit)?>(null) }
  val close: (() -> Unit) -> Unit = { action -> if (pending == null) pending = action }
  if (!preview) {
    BackHandler { close(onHome) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { pending = null }
    LaunchedEffect(screen, pending) {
      val action = pending
      if (action == null) {
        progress.animateTo(1f, tween(250))
      } else {
        progress.animateTo(0f, tween(160))
        if (action === pending) action()
      }
    }
  }
  Box(
    Modifier.fillMaxSize()
      .drawBehind { drawRect(Ink.copy(alpha = 0.35f * progress.value)) }
      .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
  ) {
    // Scale only the drawing. The buttons keep their full touch areas throughout the transition.
    Box(
      Modifier.place(area).graphicsLayer { alpha = progress.value }.drawWithContent {
        scale(0.82f + 0.18f * progress.value) { this@drawWithContent.drawContent() }
      },
      contentAlignment = Alignment.Center,
    ) {
      content(close)
    }
    if (pending != null) {
      Box(Modifier.fillMaxSize().clickable(
        interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {},
      ))
    }
  }
}

@Composable
private fun Card(sizes: Sizes, content: @Composable () -> Unit) {
  val shape = RoundedCornerShape(sizes.cardCorner)
  Column(
    Modifier.background(RoomWall, shape)
      .border(sizes.cardBorder, Cardboard, shape)
      .padding(horizontal = sizes.cardPaddingX, vertical = sizes.cardPaddingY),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(sizes.cardGap),
  ) {
    content()
  }
}

private const val PLAY_AGAIN_DELAY_MILLIS = 1200L
private const val CONFIRM_WINDOW_MILLIS = 3000L

/** The rays of a new best score reach this far, in crowns: 150 dp around the 52 dp crown of the tablet. */
private const val SUN_BURST_SCALE = 150f / 52f

/** A number never shrinks below this size; at this size even 9 digits fit on the smallest phone. */
private val MIN_NUMBER_SIZE = 6.sp
