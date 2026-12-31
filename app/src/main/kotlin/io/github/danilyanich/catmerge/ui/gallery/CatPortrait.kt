package io.github.danilyanich.catmerge.ui.gallery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.game.drawPetHeart
import io.github.danilyanich.catmerge.ui.game.isBlinking
import io.github.danilyanich.catmerge.ui.game.nextBlinkAt
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

@Composable
internal fun CatPortrait(
  tier: CatTier,
  modifier: Modifier,
  locked: Boolean,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
  onImpact: () -> Unit = {},
) {
  val sprites = remember { CatSprites() }
  // Leave room inside the card for the long ears and the yellow curl.
  val scale = when (tier) {
    CatTier.TUXEDO, CatTier.SPHYNX, CatTier.TIGER -> 0.285f
    else -> 0.32f
  }
  val drop = when (tier) {
    CatTier.TIGER -> 0.065f
    CatTier.TUXEDO -> 0.04f
    CatTier.SPHYNX -> 0.02f
    else -> 0f
  }
  if (locked) {
    Canvas(modifier) {
      val d = size.minDimension
      drawCat(sprites, tier, center + Offset(0f, d * drop), d * scale, silhouette = ColorFilter.tint(Color(0xFF766259)))
    }
    return
  }

  val pet = remember(tier) { Petting() }
  var clock by remember(pet) { mutableDoubleStateOf(0.0) }
  var gesture by remember(pet) { mutableIntStateOf(0) }
  val impact by rememberUpdatedState(onImpact)
  if (!LocalInspectionMode.current) {
    val start = remember(pet) { TimeSource.Monotonic.markNow() }
    LaunchedEffect(pet, gesture) {
      var previous = start.elapsedNow().inWholeNanoseconds
      while (true) {
        if (pet.moving) {
          withFrameNanos { }
        } else {
          delay(((nextBlinkAt(tier.level, clock) - clock) * 1000).toLong() + 1)
        }
        val now = start.elapsedNow().inWholeNanoseconds
        val age = pet.reactionAge
        pet.advance(((now - previous) / 1e9).coerceIn(0.0, 0.1).toFloat())
        if (lands(tier, age, pet.reactionAge)) impact()
        previous = now
        clock = now / 1e9
      }
    }
  }
  Canvas(
    modifier.pointerInput(pet) {
      awaitEachGesture {
        val down = awaitFirstDown()
        if (down.position.y > size.height * 0.7f) impact()
        pet.begin()
        gesture++
        try {
          while (true) {
            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (change.isConsumed) break
            val p = change.position
            val delta = p - change.previousPosition
            if (pet.move(p.x / size.width, p.y / size.height, delta.x / size.width, delta.y / size.height)) {
              onPet(tier)
            }
            change.consume()
            if (!change.pressed) {
              if (pet.end(change.uptimeMillis - down.uptimeMillis)) onPoke(tier)
              break
            }
          }
        } finally {
          pet.cancel()
        }
      }
    }
  ) {
    val time = clock
    val d = size.minDimension
    val pose = petPose(tier, pet.reactionAge)
    val face = when {
      pet.happy -> pose.face
      isBlinking(tier.level, time) -> CatFace.Blink
      else -> CatFace.Idle
    }
    drawPetPose(sprites, tier, center + Offset(0f, d * drop), d, d * scale, pose, face, pet.lean, pet.squash)
    for (heart in pet.hearts) {
      val progress = heart.age / 0.8f
      val position = Offset(heart.x * d, (heart.y - 0.1f - progress * 0.42f) * d)
      drawPetHeart(position, d * (0.1f + 0.05f * progress), 1f - progress)
    }
  }
}

/** The live portraits and the artwork preview use the same motion and pivots. */
internal fun DrawScope.drawPetPose(
  sprites: CatSprites,
  tier: CatTier,
  origin: Offset,
  side: Float,
  radius: Float,
  pose: PetPose,
  face: CatFace = pose.face,
  lean: Float = 0f,
  pressed: Boolean = false,
) {
  val squash = pose.squash + if (pressed) 0.08f else 0f
  drawCat(
    sprites, tier, origin + Offset(lean * 0.05f + pose.sway, -pose.lift) * side, radius,
    angle = pose.angle - lean * 0.24f, face = face,
    scaleX = 1f + 0.75f * squash,
    scaleY = 1f - squash,
    pivotY = 1f,
    leftEar = pose.leftEar,
    rightEar = pose.rightEar,
  )
}
