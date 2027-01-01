package io.github.danilyanich.catmerge.ui.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.ROSE
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.SurfacePrint
import io.github.danilyanich.catmerge.ui.drawing.surface
import io.github.danilyanich.catmerge.ui.drawing.wallpaper
import io.github.danilyanich.catmerge.ui.gallery.CatPortrait
import io.github.danilyanich.catmerge.ui.game.BestScore
import io.github.danilyanich.catmerge.ui.game.GameIcon
import io.github.danilyanich.catmerge.ui.game.LocalButtonPrints
import io.github.danilyanich.catmerge.ui.game.MusicButton
import io.github.danilyanich.catmerge.ui.game.RoundIconButton
import io.github.danilyanich.catmerge.ui.game.discoveryDot
import io.github.danilyanich.catmerge.ui.theme.RASPBERRY
import io.github.danilyanich.catmerge.ui.theme.UMBER
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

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
  sprites: CatSprites = remember { CatSprites() },
) {
  val preview = LocalInspectionMode.current
  var showDiscovery by remember(discovery) { mutableStateOf(!preview || previewMillis < 1500) }
  LaunchedEffect(discovery) {
    if (!preview && discovery != null) {
      delay(1500)
      showDiscovery = false
    }
  }
  Box(remember { Modifier.fillMaxSize().wallpaper() }) {
    // The wallpaper fills the whole screen, but the menu keeps clear of a camera cutout.
    BoxWithConstraints(
      Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout),
      contentAlignment = Alignment.Center,
    ) {
      val menu = MenuLayout.fit(maxWidth, maxHeight)
      val buttons = LocalButtonPrints.current
      val side = with(LocalDensity.current) { menu.small.roundToPx() }
      LaunchedEffect(buttons, side, discovery) {
        // The portrait turns back into the gallery symbol after the discovery animation.
        if (discovery != null) buttons?.prepare(GameIcon.Gallery, side)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Hero(tier, menu.hero, sprites, onPet, onPoke, if (preview) previewMillis else null)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(menu.gap),
        ) {
          BestScore(best, menu.crown)
          RoundIconButton(GameIcon.Play, onPlay, menu.play)
          Row(horizontalArrangement = Arrangement.spacedBy(menu.smallGap)) {
            Box {
              RoundIconButton(
                GameIcon.Gallery, onGallery, menu.small,
                portrait = discovery.takeIf { showDiscovery },
              )
              if (discovery != null) {
                Box(Modifier.align(Alignment.TopEnd).size(menu.dot).discoveryDot())
              }
            }
            MusicButton(musicOn, onToggleMusic, menu.small)
            RoundIconButton(
              if (soundOn) GameIcon.SoundOn else GameIcon.SoundOff,
              onToggleSound, menu.small,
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
  side: Dp,
  sprites: CatSprites,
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
  val pixels = with(LocalDensity.current) { side.roundToPx() }
  val pillow = remember(pixels) { SurfacePrint(pixels, 480f, ::pillow) }
  Box(Modifier.size(side)) {
    Box(Modifier.fillMaxSize().graphicsLayer {
      transformOrigin = TransformOrigin(0.5f, 0.95f)
      scaleX = 1f + 0.075f * cushion.value
      scaleY = 1f - 0.32f * cushion.value
    }.surface(pillow))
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
      onPet, onPoke, sprites, onImpact = { impacts++ },
    )
  }
}

/** A stuffed pillow with the left corner tucked in. The dashed seam follows the curved front. */
private fun pillow() = PencilSketch(grain = 0.73f) {
  val plum = 0x983554
  val shadow = "M33 438 Q66 425 236 433 Q371 421 446 437 Q431 461 253 462 Q78 461 33 438 Z"
  shade(UMBER, shadow, -4, 5f, 0.32f)
  val pillow = "M37 393 Q12 373 33 348 Q37 341 69 354 Q111 329 202 333 " +
    "Q319 322 397 347 Q438 330 453 351 Q465 366 444 391 Q462 406 448 427 " +
    "Q432 448 407 436 Q370 453 272 454 Q141 461 73 441 Q37 454 27 430 Q19 414 37 393 Z"
  fill(0xFFE1E2, pillow)
  shade(ROSE, pillow, -16, 8f, 0.97f)
  val fold = "M35 392 Q61 405 100 407 Q265 440 409 398 L444 390 Q462 406 448 427 " +
    "Q432 448 407 436 Q370 453 272 454 Q141 461 73 441 Q37 454 27 430 Q19 414 35 392 Z"
  shade(RASPBERRY, fold, 12, 6f, 0.84f)
  shade(plum, "M53 432 Q241 465 424 426 Q386 452 253 455 Q98 456 53 432 Z", -6, 5f, 0.46f)
  shade(plum, "M77 382 Q210 337 401 376 Q372 401 240 404 Q93 399 77 382 Z", 7, 4f, 0.54f)
  line(plum, 3f, "$pillow M36 392 Q54 400 72 399 M417 395 L444 390", 0.91f)
  line(plum, 2.2f, "M69 354 L88 370 M77 366 L55 359 M395 347 L377 364 M416 352 L390 364 " +
    "M29 426 L48 409 M67 439 L89 430 M408 436 L398 424 M433 410 L449 418", 0.78f)
  line(0xFFF0E6, 3.2f, "M69 400 L79 402 M92 404 L106 407 M120 410 L133 412 M146 413 L162 415 " +
    "M177 416 L187 417 M202 418 L217 419 M231 419 L243 420 M258 419 L270 419 M285 418 L297 417 " +
    "M313 416 L326 414 M343 412 L354 410 M370 407 L383 404 M396 401 L408 398", 0.92f)
  line(ROSE, 4f, "M16 389 L83 362 M26 400 L96 382 M374 349 L437 335 M388 386 L461 360 " +
    "M105 452 L237 435 M282 454 L408 427", 0.68f)
}

@Preview(widthDp = 800, heightDp = 1280)
@Composable
internal fun MenuPreview() = MenuScreen(CatTier.GINGER_TABBY, 1270, CatTier.WHITE_KITTEN, true, true, {}, {}, {}, {}, {}, {})
