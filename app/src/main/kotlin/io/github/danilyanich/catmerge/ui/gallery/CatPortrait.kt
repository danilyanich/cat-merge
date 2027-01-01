package io.github.danilyanich.catmerge.ui.gallery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.art.CatFace
import io.github.danilyanich.catmerge.ui.art.CatSprites
import io.github.danilyanich.catmerge.ui.art.GRAPHITE
import io.github.danilyanich.catmerge.ui.art.LocalFirstCats
import io.github.danilyanich.catmerge.ui.art.Sprite
import io.github.danilyanich.catmerge.ui.art.drawCat
import io.github.danilyanich.catmerge.ui.art.drawing
import io.github.danilyanich.catmerge.ui.drawing.LOCKED_PAPER
import io.github.danilyanich.catmerge.ui.drawing.PencilSketch
import io.github.danilyanich.catmerge.ui.drawing.Print
import io.github.danilyanich.catmerge.ui.drawing.drawPrint
import io.github.danilyanich.catmerge.ui.drawing.printDispatcher
import io.github.danilyanich.catmerge.ui.drawing.printSheet
import io.github.danilyanich.catmerge.ui.game.drawPetHeart
import io.github.danilyanich.catmerge.ui.game.isBlinking
import io.github.danilyanich.catmerge.ui.game.nextBlinkAt
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.TimeSource

/** Leave room inside the card for the long ears and the yellow curl. */
internal fun CatTier.portraitRadius(side: Float) = side * when (this) {
  CatTier.TUXEDO, CatTier.SPHYNX, CatTier.TIGER -> 0.285f
  else -> 0.32f
}

private val petFaces = listOf(CatFace.Idle, CatFace.Blink, CatFace.Happy, CatFace.Expectant)

private val CatTier.drop: Float
  get() = when (this) {
    CatTier.TIGER -> 0.065f
    CatTier.TUXEDO -> 0.04f
    CatTier.SPHYNX -> 0.02f
    else -> 0f
  }

/** A locked cat never moves. Flatten its mask and graphite onto the sheet, so each tile
 * keeps just one bitmap. Only the worker sees the temporary parts. */
private fun CatTier.lockedSheet(size: IntSize, portrait: IntSize, top: Int): Print {
  val sheet = printSheet(size, ordinal, LOCKED_PAPER)
  val d = portrait.toSize().minDimension
  val image = ImageBitmap(portrait.width, portrait.height)
  val radius = portraitRadius(d)
  val parts = mutableListOf<ImageBitmap>()
  val mask = Sprite(drawing, radius, faces = emptyList()) { origin, sketch ->
    sketch().print(origin, radius / drawing.radius).also { parts += it.image }
  }
  val tint = ColorFilter.tint(Color(0xFFD4C8BF))
  val patch = PencilSketch(grain = 0.9f) {
    shade(GRAPHITE, "M0 0 H180 V180 H0 Z", -37 + ordinal * 9, 5.2f, 0.97f)
  }.printSurface(d / 180f)
  CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), portrait.toSize()) {
    translate(center.x, center.y + d * drop) {
      mask.drawBack(this, 0f, 0f, tint)
      mask.drawFront(this, CatFace.Idle, Offset.Zero, tint)
    }
    drawImage(patch.image, patch.offset, blendMode = BlendMode.SrcAtop)
  }
  for (part in parts) part.asAndroidBitmap().recycle()
  patch.image.asAndroidBitmap().recycle()
  val at = Offset(((size.width - portrait.width + 1) / 2).toFloat(), top.toFloat())
  Canvas(sheet.image).drawImage(image, at - sheet.offset, androidx.compose.ui.graphics.Paint())
  image.asAndroidBitmap().recycle()
  return sheet
}

/** Match padding(top).size(diameter). The parent can take a rounding pixel from just one axis. */
private fun IntSize.portrait(diameter: Int, top: Int) =
  IntSize(minOf(diameter, width), minOf(diameter, (height - top).coerceAtLeast(0)))

@Composable
internal fun Modifier.lockedPortrait(tier: CatTier, sprites: CatSprites, diameter: Int, top: Int): Modifier {
  val preview = LocalFirstCats.current == null
  var measured by remember { mutableStateOf(IntSize.Zero) }
  var ready by remember(tier, measured, diameter, top) { mutableStateOf<Print?>(null) }
  LaunchedEffect(tier, measured, diameter, top) {
    val size = measured
    val portrait = size.portrait(diameter, top)
    if (portrait.width > 0 && portrait.height > 0) ready = withContext(printDispatcher) {
      tier.lockedSheet(size, portrait, top).also { it.image.prepareToDraw() }
    }
  }
  val tile = if (preview) this else onSizeChanged { measured = it }
  return tile.drawWithCache {
    val bounds = IntSize(size.width.toInt(), size.height.toInt())
    val portrait = bounds.portrait(diameter, top)
    val side = portrait.toSize().minDimension
    if (side <= 0) return@drawWithCache onDrawBehind {}
    val sheet = if (preview) tier.lockedSheet(bounds, portrait, top) else ready
    val tint = ColorFilter.tint(Color(0xFF675957))
    val at = Offset((bounds.width - portrait.width + 1) / 2 + portrait.width / 2f, top + portrait.height / 2f + side * tier.drop)
    onDrawBehind {
      if (sheet != null) drawPrint(sheet)
      else {
        drawRoundRect(Color(0xFF000000.toInt() or LOCKED_PAPER), cornerRadius = CornerRadius(size.width / 12))
        drawCat(sprites, tier, at, tier.portraitRadius(side), silhouette = tint)
      }
    }
  }
}

@Composable
internal fun CatPortrait(
  tier: CatTier,
  modifier: Modifier,
  onPet: (CatTier) -> Unit,
  onPoke: (CatTier) -> Unit,
  sprites: CatSprites,
  onImpact: () -> Unit = {},
) {
  val preview = LocalFirstCats.current == null
  var side by remember { mutableIntStateOf(0) }
  val measured = if (preview) modifier else modifier.onSizeChanged { side = minOf(it.width, it.height) }
  LaunchedEffect(sprites, tier, side) {
    sprites.prepare(tier, tier.portraitRadius(side.toFloat()), petFaces)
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
    measured.pointerInput(pet) {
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
    drawPetPose(sprites, tier, center + Offset(0f, d * tier.drop), d, tier.portraitRadius(d), pose, face, pet.lean, pet.squash)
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
