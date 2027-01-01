package io.github.danilyanich.catmerge.ui.art

import android.app.Activity
import android.app.Instrumentation
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.danilyanich.catmerge.game.CatTier
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File

/** Rebuild the first-frame art with Android's own path effects and WebP encoder. See MANUAL.md. */
class PrintCats : Instrumentation() {
  override fun onCreate(arguments: Bundle?) {
    super.onCreate(arguments)
    start()
  }

  @RequiresApi(Build.VERSION_CODES.R)
  override fun onStart() {
    val radius = 48
    val file = File(targetContext.cacheDir, "cats.bin")
    var pixels = 0
    DataOutputStream(file.outputStream().buffered()).use { out ->
      out.writeInt(radius)
      val buffer = ByteArrayOutputStream()
      for (tier in CatTier.entries) {
        val cat = tier.drawing
        out.writeUTF(tier.name)
        Sprite(cat, radius.toFloat()) { origin, sketch ->
          val print = sketch().print(origin, radius.toFloat() / cat.radius)
          val bitmap = print.image.asAndroidBitmap()
          pixels += bitmap.allocationByteCount
          buffer.reset()
          // Keep the canvas's premultiplied bytes intact. Converting to straight alpha and
          // back would round the color at the edges of each pencil mark.
          bitmap.setPremultiplied(false)
          check(bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, buffer))
          bitmap.setPremultiplied(true)
          out.writeShort(print.offset.x.toInt())
          out.writeShort(print.offset.y.toInt())
          out.writeInt(buffer.size())
          buffer.writeTo(out)
          print
        }
      }
    }
    val first = file.inputStream().use { FirstCats.read(it) }
    verifyExpressions(first, radius)
    finish(Activity.RESULT_OK, Bundle().apply {
      putString(file.name, "${file.length()} bytes, $pixels decoded")
      putInt("expressions", CatTier.entries.size * CatFace.entries.size)
    })
  }

  /** Draw the decoded layers and the source paths on identical canvases. This also checks the
   * offsets and the eyes and mouths that several expressions share. */
  private fun verifyExpressions(first: FirstCats, radius: Int) {
    val side = 4 * radius
    val size = Size(side.toFloat(), side.toFloat())
    val originals = CatSprites()
    val decoded = CatSprites(first)
    val expected = ImageBitmap(side, side)
    val actual = ImageBitmap(side, side)
    fun render(image: ImageBitmap, sprites: CatSprites, tier: CatTier, face: CatFace) {
      image.asAndroidBitmap().eraseColor(0)
      CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), size) {
        drawCat(sprites, tier, center, radius.toFloat(), face = face)
      }
    }
    for (tier in CatTier.entries) {
      for (face in CatFace.entries) {
        render(expected, originals, tier, face)
        render(actual, decoded, tier, face)
        check(expected.asAndroidBitmap().sameAs(actual.asAndroidBitmap())) { "Round trip changed $tier $face" }
      }
    }
  }
}
