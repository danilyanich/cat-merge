package io.github.danilyanich.catmerge.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.theme.ButtonCardboard
import io.github.danilyanich.catmerge.ui.theme.Cardboard
import io.github.danilyanich.catmerge.ui.theme.Ink
import io.github.danilyanich.catmerge.ui.theme.RoomWall
import io.github.danilyanich.catmerge.ui.theme.WarningRed
import io.github.danilyanich.catmerge.ui.theme.Yarn
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.time.TimeSource

/**
 * The pause screen has a play button, the best score, and smaller controls. A restart
 * needs a second tap, so a stray tap never throws a pile away.
 */
@Composable
internal fun PauseOverlay(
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
  Scrim {
    Card {
      BestScore(bestScore, size = 44.dp)
      RoundIconButton(GameIcon.Play, onPlay, size = 168.dp, background = Yarn, tint = Color.White)
      Row(horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(GameIcon.Home, onHome, 88.dp, ButtonCardboard, Color.White)
        if (canRestart) ConfirmRestartButton(onRestart)
        MusicButton(musicOn, onToggleMusic, 88.dp)
        RoundIconButton(
          icon = if (soundOn) GameIcon.SoundOn else GameIcon.SoundOff,
          onClick = onToggleSound,
          size = 88.dp,
          background = ButtonCardboard,
          tint = Color.White,
        )
      }
    }
  }
}

@Composable
internal fun MusicButton(on: Boolean, toggle: () -> Unit, size: Dp) {
  RoundIconButton(if (on) GameIcon.MusicOn else GameIcon.MusicOff, toggle, size,
    if (on) Color(0xFF9276B6) else Color(0xFF756D79), Color.White)
}

/**
 * The game-over screen: the cats sleep in the box behind it. It shows the biggest cat, the score,
 * and the best score. The play-again button appears after a moment, so frantic tapping at the end
 * of a game does not start the next one by accident.
 */
@Composable
internal fun GameOverOverlay(
  score: Int,
  bestScore: Int,
  isNewBest: Boolean,
  biggestTier: CatTier?,
  onPlayAgain: () -> Unit,
  onHome: () -> Unit,
) {
  // A preview is one still frame, so it shows the buttons at once.
  val preview = LocalInspectionMode.current
  var ready by remember { mutableStateOf(preview) }
  LaunchedEffect(Unit) {
    delay(PLAY_AGAIN_DELAY_MILLIS)
    ready = true
  }
  Scrim {
    Card {
      if (biggestTier != null) {
        Canvas(Modifier.size(150.dp)) {
          drawCat(sprites = null, tier = biggestTier, center = center, radius = size.minDimension * 0.33f, face = CatFace.Happy)
        }
      }
      ScoreNumber(score, 96.sp)
      Box(contentAlignment = Alignment.Center) {
        if (isNewBest) SunBurst(Modifier.size(150.dp))
        BestScore(bestScore, size = 52.dp)
      }
      Box(Modifier.size(292.dp, 168.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = ready, enter = fadeIn() + scaleIn(initialScale = 0.6f)) {
          Row(horizontalArrangement = Arrangement.spacedBy(36.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundIconButton(GameIcon.Home, onHome, 88.dp, ButtonCardboard, Color.White)
            RoundIconButton(GameIcon.Restart, onPlayAgain, 168.dp, Yarn, Color.White)
          }
        }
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

/** The height of one line of digits of [size] at the normal font size, with a little room to spare. */
internal fun numberHeight(size: TextUnit): Dp = (size.value * NUMBER_LINE_HEIGHT).dp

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
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val scale by animateFloatAsState(if (pressed) 0.88f else 1f, label = "press")
  Box(
    modifier
      .square(size)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(CircleShape)
      .background(background)
      .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    GameIconView(icon, tint, Modifier.fillMaxSize(0.62f))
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
private fun ConfirmRestartButton(onRestart: () -> Unit) {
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
    size = 88.dp,
    background = if (armed) WarningRed else ButtonCardboard,
    tint = Color.White,
    modifier = Modifier.graphicsLayer { rotationZ = angle?.value ?: 0f },
  )
}

/** Slowly turning rays behind the crown of a new best score. */
@Composable
private fun SunBurst(modifier: Modifier) {
  var turn by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(Unit) {
    val start = TimeSource.Monotonic.markNow()
    while (true) {
      delay(33)
      turn = (start.elapsedNow().inWholeMilliseconds % 8000) * 0.045f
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

/** Dims the game and swallows every touch, so nothing reaches the box underneath. */
@Composable
private fun Scrim(content: @Composable () -> Unit) {
  Box(
    Modifier.fillMaxSize()
      .background(Ink.copy(alpha = 0.35f))
      .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@Composable
private fun Card(content: @Composable () -> Unit) {
  val shape = RoundedCornerShape(40.dp)
  Column(
    Modifier.background(RoomWall, shape).border(6.dp, Cardboard, shape).padding(horizontal = 56.dp, vertical = 40.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(28.dp),
  ) {
    content()
  }
}

private const val PLAY_AGAIN_DELAY_MILLIS = 1200L
private const val CONFIRM_WINDOW_MILLIS = 3000L

/** One line of digits is about 1.17 times as tall as the font size. */
private const val NUMBER_LINE_HEIGHT = 1.2f

/** A number never shrinks below this size; at this size even 9 digits fit on the smallest phone. */
private val MIN_NUMBER_SIZE = 6.sp
