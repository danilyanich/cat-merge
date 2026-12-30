package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier
import kotlin.random.Random

/** Each breed favors its first recording. The last call stays out of the next draw, even across breeds. */
internal enum class Meow { Soft, Young, Bright, Chirp, Plea, Siamese }

internal class Voices(private val random: Random = Random.Default) {
  private var last: Meow? = null

  fun next(tier: CatTier): Meow {
    val profile = profiles.getValue(tier)
    val voice = profile.filterNot { it == last }.random(random)
    last = voice
    return voice
  }

  private companion object {
    fun profile(main: Meow, second: Meow, third: Meow) = listOf(main, main, second, third)

    val profiles = mapOf(
      CatTier.BLACK_KITTEN to profile(Meow.Chirp, Meow.Young, Meow.Soft),
      CatTier.WHITE_KITTEN to profile(Meow.Young, Meow.Soft, Meow.Bright),
      CatTier.GRAY_TABBY to profile(Meow.Soft, Meow.Young, Meow.Plea),
      CatTier.GINGER_TABBY to profile(Meow.Bright, Meow.Chirp, Meow.Young),
      CatTier.SIAMESE to profile(Meow.Siamese, Meow.Plea, Meow.Bright),
      CatTier.TUXEDO to profile(Meow.Chirp, Meow.Soft, Meow.Siamese),
      CatTier.CALICO to profile(Meow.Young, Meow.Siamese, Meow.Chirp),
      CatTier.SPHYNX to profile(Meow.Plea, Meow.Chirp, Meow.Bright),
      CatTier.PERSIAN to profile(Meow.Soft, Meow.Plea, Meow.Chirp),
      CatTier.TIGER to profile(Meow.Bright, Meow.Plea, Meow.Soft),
      CatTier.LION to profile(Meow.Plea, Meow.Siamese, Meow.Soft),
    )
  }
}
