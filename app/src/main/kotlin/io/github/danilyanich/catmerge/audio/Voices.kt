package io.github.danilyanich.catmerge.audio

import io.github.danilyanich.catmerge.game.CatTier

internal enum class Meow {
  YellowKitten, PinkKitten, LavenderKitten, Ginger, Golden, GoldenPetting, Blue, Calico, Red, Swirl, Tiger, Lion
}

/** The voices follow the drawings. The tier names are also keys in saved games. */
internal val CatTier.voice: Meow
  get() = when (this) {
    CatTier.BLACK_KITTEN -> Meow.YellowKitten
    CatTier.WHITE_KITTEN -> Meow.PinkKitten
    CatTier.GRAY_TABBY -> Meow.LavenderKitten
    CatTier.GINGER_TABBY -> Meow.Ginger
    CatTier.SIAMESE -> Meow.Golden
    CatTier.TUXEDO -> Meow.Blue
    CatTier.CALICO -> Meow.Calico
    CatTier.SPHYNX -> Meow.Red
    CatTier.PERSIAN -> Meow.Swirl
    CatTier.TIGER -> Meow.Tiger
    CatTier.LION -> Meow.Lion
  }
