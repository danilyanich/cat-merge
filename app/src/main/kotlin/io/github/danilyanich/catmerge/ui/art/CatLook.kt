package io.github.danilyanich.catmerge.ui.art

import androidx.compose.ui.graphics.Color
import io.github.danilyanich.catmerge.game.CatTier

internal enum class EarShape {
  /** Classic pointed cat ears. */
  Pointy,
  /** Tall and wide, for the sphynx. */
  Big,
  /** Short ears that hide in fluff, for the persian. */
  Small,
  /** Rounded big-cat ears, for the tiger and the lion. */
  Round,
}

internal enum class FurPattern {
  None,
  Tabby,
  Tiger,
  SiamesePoints,
  Tuxedo,
  Calico,
  Wrinkles,
  Fluffy,
  Mane,
}

/** Everything that makes one cat level look different from the others. */
internal data class CatLook(
  val fur: Color,
  val outline: Color,
  val leftEar: Color = fur,
  val rightEar: Color = fur,
  val innerEar: Color,
  val earShape: EarShape = EarShape.Pointy,
  val pattern: FurPattern = FurPattern.None,
  val patternColor: Color = Color.Transparent,
  val patternColor2: Color = Color.Transparent,
  /** Lighter whisker pads around the nose, or null for none. */
  val muzzle: Color? = null,
  val eye: Color,
  val nose: Color,
  /** Whisker color, or null for no whiskers. */
  val whiskers: Color?,
  /** Color of the mouth, the closed eyes, and the brows. Light on dark fur, dark on light fur. */
  val featureLine: Color,
  /** Kittens have bigger eyes that sit lower. */
  val isKitten: Boolean = false,
  /** The lion's face is smaller than its body, because the mane surrounds it. */
  val faceScale: Float = 1f,
  val eyeScale: Float = 1f,
)

private val Pink = Color(0xFFF2A0AE)
private val NosePink = Color(0xFFE5808F)
private val DarkLine = Color(0xFF4A3530)
private val LightLine = Color(0xFFD9C9D0)

private val looks = CatTier.entries.map { it.createLook() }
internal val CatTier.look: CatLook get() = looks[ordinal]

private fun CatTier.createLook(): CatLook =
    when (this) {
      CatTier.BLACK_KITTEN ->
        CatLook(
          fur = Color(0xFF2F2C33),
          outline = Color(0xFF17151A),
          innerEar = Color(0xFFB9707E),
          eye = Color(0xFFE8D447),
          nose = NosePink,
          whiskers = Color(0xFFBDB6C2),
          featureLine = LightLine,
          isKitten = true,
        )
      CatTier.WHITE_KITTEN ->
        CatLook(
          fur = Color(0xFFFAF8F2),
          outline = Color(0xFFB9B0A2),
          innerEar = Pink,
          eye = Color(0xFF66B4EA),
          nose = NosePink,
          whiskers = Color(0xFFB0A79B),
          featureLine = DarkLine,
          isKitten = true,
        )
      CatTier.GRAY_TABBY ->
        CatLook(
          fur = Color(0xFFA7ABB1),
          outline = Color(0xFF5E6268),
          innerEar = Pink,
          pattern = FurPattern.Tabby,
          patternColor = Color(0xFF6E737B),
          muzzle = Color(0xFFDDE0E3),
          eye = Color(0xFF9CCB5A),
          nose = NosePink,
          whiskers = Color(0xFFF4F4F4),
          featureLine = DarkLine,
        )
      CatTier.GINGER_TABBY ->
        CatLook(
          fur = Color(0xFFF29A42),
          outline = Color(0xFFA85A17),
          innerEar = Pink,
          pattern = FurPattern.Tabby,
          patternColor = Color(0xFFCC6A1C),
          muzzle = Color(0xFFFCE5C6),
          eye = Color(0xFFC5D650),
          nose = NosePink,
          whiskers = Color(0xFFFFF6EA),
          featureLine = DarkLine,
        )
      CatTier.SIAMESE ->
        CatLook(
          fur = Color(0xFFF4E8D6),
          outline = Color(0xFF8A6A55),
          leftEar = Color(0xFF5C4236),
          rightEar = Color(0xFF5C4236),
          innerEar = Color(0xFF8E6656),
          pattern = FurPattern.SiamesePoints,
          patternColor = Color(0xFF5C4236),
          eye = Color(0xFF4FA6E6),
          nose = Color(0xFF6B4A3E),
          whiskers = Color(0xFFFFFFFF),
          featureLine = Color(0xFF2E211C),
        )
      CatTier.TUXEDO ->
        CatLook(
          fur = Color(0xFF26252C),
          outline = Color(0xFF121116),
          innerEar = Color(0xFFB9707E),
          pattern = FurPattern.Tuxedo,
          patternColor = Color(0xFFFBFBFA),
          eye = Color(0xFFCADB4E),
          nose = NosePink,
          whiskers = Color(0xFFEDEDED),
          featureLine = DarkLine,
        )
      CatTier.CALICO ->
        CatLook(
          fur = Color(0xFFFCF9F3),
          outline = Color(0xFFA08C74),
          leftEar = Color(0xFFEF9C48),
          rightEar = Color(0xFF34302F),
          innerEar = Pink,
          pattern = FurPattern.Calico,
          patternColor = Color(0xFFEF9C48),
          patternColor2 = Color(0xFF34302F),
          eye = Color(0xFFE5B43A),
          nose = NosePink,
          whiskers = Color(0xFFB3A797),
          featureLine = DarkLine,
        )
      CatTier.SPHYNX ->
        CatLook(
          fur = Color(0xFFF3C6B7),
          outline = Color(0xFFB57C6B),
          innerEar = Color(0xFFE79A9C),
          earShape = EarShape.Big,
          pattern = FurPattern.Wrinkles,
          patternColor = Color(0xFFD39886),
          eye = Color(0xFFC3DE5E),
          nose = Color(0xFFD9707F),
          whiskers = null,
          featureLine = DarkLine,
          eyeScale = 1.1f,
        )
      CatTier.PERSIAN ->
        CatLook(
          fur = Color(0xFFD5D1E1),
          outline = Color(0xFF857C9C),
          innerEar = Pink,
          earShape = EarShape.Small,
          pattern = FurPattern.Fluffy,
          patternColor = Color(0xFFB9B2CB),
          muzzle = Color(0xFFF3F1F8),
          eye = Color(0xFFE88B2E),
          nose = NosePink,
          whiskers = Color(0xFFF8F7FB),
          featureLine = DarkLine,
          eyeScale = 1.15f,
        )
      CatTier.TIGER ->
        CatLook(
          fur = Color(0xFFF28A2E),
          outline = Color(0xFF8E4714),
          innerEar = Color(0xFFFFF4E4),
          earShape = EarShape.Round,
          pattern = FurPattern.Tiger,
          patternColor = Color(0xFF2B2320),
          patternColor2 = Color(0xFFFFF6EA),
          muzzle = Color(0xFFFFF6EA),
          eye = Color(0xFFF3C34E),
          nose = Color(0xFFD9707F),
          whiskers = Color(0xFFFFFFFF),
          featureLine = DarkLine,
        )
      CatTier.LION ->
        CatLook(
          fur = Color(0xFFEBB75C),
          outline = Color(0xFF7C3F17),
          innerEar = Color(0xFFC98A3E),
          earShape = EarShape.Round,
          pattern = FurPattern.Mane,
          patternColor = Color(0xFFB8652A),
          patternColor2 = Color(0xFF8C4A1E),
          muzzle = Color(0xFFFBE6BF),
          eye = Color(0xFFE29B2C),
          nose = Color(0xFF9A5B4F),
          whiskers = Color(0xFFFFF4DE),
          featureLine = DarkLine,
          faceScale = 0.74f,
        )
    }
