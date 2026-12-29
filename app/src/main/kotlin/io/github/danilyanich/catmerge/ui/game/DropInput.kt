package io.github.danilyanich.catmerge.ui.game

/**
 * A new touch in [area] takes ownership. Older fingers never regain it on release. The game screen
 * passes [StageLayout.dropArea], so a touch anywhere below the top bar aims and drops.
 */
internal class DropInput(private val area: PixelRect) {
  private var owner: Long? = null

  fun down(id: Long, x: Float, y: Float) {
    if (x in area.left..area.right && y in area.top..area.bottom) owner = id
  }

  fun owns(id: Long) = owner == id

  fun release(id: Long, cancelled: Boolean): Boolean {
    if (!owns(id)) return false
    owner = null
    return !cancelled
  }
}
