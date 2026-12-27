package io.github.danilyanich.catmerge.ui.game

/** A new stage touch takes ownership. Older fingers never regain it on release. */
internal class DropInput(private val stage: PixelRect) {
  private var owner: Long? = null

  fun down(id: Long, x: Float, y: Float) {
    if (x in stage.left..stage.right && y in stage.top..stage.bottom) owner = id
  }

  fun owns(id: Long) = owner == id

  fun release(id: Long, cancelled: Boolean): Boolean {
    if (!owns(id)) return false
    owner = null
    return !cancelled
  }
}
