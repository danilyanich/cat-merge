package io.github.danilyanich.catmerge.data

import android.content.Context
import androidx.core.content.edit
import io.github.danilyanich.catmerge.game.SavedGame
import kotlinx.serialization.json.Json

/** What the game remembers between starts. */
interface GameStore {
  var bestScore: Int
  var soundOn: Boolean
  /** The running game, or null when there is nothing to continue. */
  var savedGame: SavedGame?
}

/** Forgets everything when the app closes. For previews and tests. */
class InMemoryGameStore : GameStore {
  override var bestScore: Int = 0
  override var soundOn: Boolean = true
  override var savedGame: SavedGame? = null
}

/**
 * Keeps the data in SharedPreferences. Reads are synchronous, so a saved pile shows up at once at
 * start; writes happen in the background.
 */
class PreferencesGameStore(context: Context) : GameStore {

  private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

  override var bestScore: Int
    get() = preferences.getInt(KEY_BEST_SCORE, 0)
    set(value) = preferences.edit { putInt(KEY_BEST_SCORE, value) }

  override var soundOn: Boolean
    get() = preferences.getBoolean(KEY_SOUND_ON, true)
    set(value) = preferences.edit { putBoolean(KEY_SOUND_ON, value) }

  override var savedGame: SavedGame?
    get() = preferences.getString(KEY_SAVED_GAME, null)?.let(::decodeSavedGame)
    set(value) =
      preferences.edit {
        if (value == null) remove(KEY_SAVED_GAME) else putString(KEY_SAVED_GAME, encodeSavedGame(value))
      }

  private companion object {
    const val FILE_NAME = "cat_merge"
    const val KEY_BEST_SCORE = "best_score"
    const val KEY_SOUND_ON = "sound_on"
    const val KEY_SAVED_GAME = "saved_game"
  }
}

private val SaveJson = Json { ignoreUnknownKeys = true }

internal fun encodeSavedGame(saved: SavedGame): String = SaveJson.encodeToString(SavedGame.serializer(), saved)

/** A damaged or outdated save starts a fresh game instead of crashing. */
internal fun decodeSavedGame(text: String): SavedGame? =
  runCatching { SaveJson.decodeFromString(SavedGame.serializer(), text) }
    .getOrNull()
    ?.takeIf { it.version == SavedGame.CURRENT_VERSION }
