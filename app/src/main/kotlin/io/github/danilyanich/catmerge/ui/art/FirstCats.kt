package io.github.danilyanich.catmerge.ui.art

import android.graphics.BitmapFactory
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.ui.drawing.Print
import java.io.DataInputStream
import java.io.InputStream

/** Every live canvas shares these small prints. The standalone artwork previews use the paths. */
internal val LocalFirstCats = staticCompositionLocalOf<FirstCats?> { null }

internal class FirstCats private constructor(private val sprites: Array<Sprite>) {
  operator fun get(tier: CatTier) = sprites[tier.ordinal]

  companion object {
    /** PrintCats writes the cropped layers in Sprite construction order. Reuse a single decode
     * buffer and keep only the pixels. The caller opens the APK asset on a worker. */
    fun read(stream: InputStream): FirstCats {
      val input = DataInputStream(stream.buffered())
      val radius = input.readInt().toFloat()
      // PrintCats stores the canvas's premultiplied bytes directly in the lossless WebP.
      val options = BitmapFactory.Options().apply { inPremultiplied = false }
      var buffer = ByteArray(0)
      val printer = CatPrinter { _, _ ->
        val offset = Offset(input.readShort().toFloat(), input.readShort().toFloat())
        val length = input.readInt()
        if (length > buffer.size) buffer = ByteArray(length)
        input.readFully(buffer, 0, length)
        val bitmap = checkNotNull(BitmapFactory.decodeByteArray(buffer, 0, length, options))
        bitmap.setPremultiplied(true)
        Print(bitmap.asImageBitmap(), offset)
      }
      val sprites = Array(CatTier.entries.size) { index ->
        val tier = CatTier.entries[index]
        check(input.readUTF() == tier.name)
        Sprite(tier.drawing, radius, printer = printer)
      }
      check(input.read() == -1)
      return FirstCats(sprites)
    }
  }
}
