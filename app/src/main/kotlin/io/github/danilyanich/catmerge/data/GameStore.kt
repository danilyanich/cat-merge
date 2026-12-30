package io.github.danilyanich.catmerge.data

import android.content.Context
import androidx.core.content.edit
import io.github.danilyanich.catmerge.game.CatCollection
import io.github.danilyanich.catmerge.game.CatTier
import io.github.danilyanich.catmerge.game.SavedGame
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** What the game remembers between starts. */
interface GameStore {
  var collection: CatCollection
  var bestScore: Int
  var soundOn: Boolean
  var musicOn: Boolean
  /** The running game, or null when there is nothing to continue. */
  var savedGame: SavedGame?
}

/**
 * Keeps the data in SharedPreferences. Reads are synchronous, so a saved pile shows up at once at
 * start; writes happen in the background.
 */
class PreferencesGameStore(context: Context) : GameStore {

  private val preferences = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

  override var collection: CatCollection
    get() = decodeCollection(
      preferences.getString("cat_counts", null),
      preferences.getBoolean("new_cats", false),
      preferences.getString("latest_cat", null),
    )
    set(value) = preferences.edit {
      putString("cat_counts", encodeCollection(value))
      putBoolean("new_cats", value.unseen)
      putString("latest_cat", value.latest?.name)
    }

  override var bestScore: Int
    get() = preferences.getInt(KEY_BEST_SCORE, 0)
    set(value) = preferences.edit { putInt(KEY_BEST_SCORE, value) }

  override var soundOn: Boolean
    get() = preferences.getBoolean(KEY_SOUND_ON, true)
    set(value) = preferences.edit { putBoolean(KEY_SOUND_ON, value) }

  override var musicOn: Boolean
    get() = preferences.getBoolean("music_on", soundOn)
    set(value) = preferences.edit { putBoolean("music_on", value) }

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

internal fun encodeCollection(value: CatCollection) = Json.encodeToString(value.counts.mapKeys { it.key.name })

internal fun decodeCollection(text: String?, unseen: Boolean, latest: String? = null): CatCollection {
  if (text == null) return CatCollection()
  val json = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return CatCollection()
  val counts = buildMap {
    for (tier in CatTier.entries) {
      val count = (json[tier.name] as? kotlinx.serialization.json.JsonPrimitive)?.intOrNull ?: continue
      if (count >= 0) put(tier, count)
    }
  }
  // Older saves have a dot but no discovery order. Show the largest unlocked cat in that case.
  val discovered = counts.keys.find { it.name == latest } ?: counts.keys.maxOrNull()
  return CatCollection(counts, unseen && counts.isNotEmpty(), discovered)
}

private val SaveJson = Json {
  ignoreUnknownKeys = true
  // Writes `version` even though it equals its default value. Without this setting, no save names
  // its version, and every save looks current to every later version of the app.
  encodeDefaults = true
}

internal fun encodeSavedGame(saved: SavedGame): String = SaveJson.encodeToString(SavedGame.serializer(), saved)

/**
 * Returns the saved game, or null when the save is damaged or comes from another version than
 * [currentVersion]; the game then starts fresh instead of crashing. The saves of the first builds
 * carry no version field, so a missing version counts as version 1.
 */
internal fun decodeSavedGame(text: String, currentVersion: Int = SavedGame.CURRENT_VERSION): SavedGame? =
  runCatching {
    val json = SaveJson.parseToJsonElement(text).jsonObject
    val version = json["version"]?.jsonPrimitive?.intOrNull ?: 1
    if (version == currentVersion) SaveJson.decodeFromJsonElement(SavedGame.serializer(), json) else null
  }.getOrNull()
