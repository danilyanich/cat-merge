# Cat Merge

A drop-and-merge game with cats, made for one kid's Android tablet.
The player drops a cat into a box. When two equal cats touch, they merge into the next bigger cat.

The child drew all 11 cats. The game redraws each cat in Kotlin, down to the
uneven ears, pencil strokes, and gaps in the crayon. Each cat has eight expressions.
The cardboard box, cushion, buttons, and handwritten scores use the same pencil and crayon strokes.
Each cat has its own recorded voice. The golden cat has a second meow for strokes.

This is a family project: no ads, no network access, no analytics, and no permissions.

| The game | The menu | The gallery |
|---|---|---|
| ![A game in progress: cats of many sizes in a cardboard box](docs/screenshots/game.png) | ![The menu with the best score and the play button](docs/screenshots/menu.png) | ![The gallery with seven discovered cats and four silhouettes](docs/screenshots/gallery.png) |

The game runs in portrait on tablets and phones. Every screen uses pictures and numbers.
Drag below the top bar to aim. Lift your finger to drop the cat. To cancel a drop, drag into
the top bar and lift your finger there. Tap or stroke a cat on the menu or in the gallery
to see how that breed reacts.

The [manual](docs/MANUAL.md) explains how the game, the code, and the tools work.

## Download

The game needs Android 8.0 or newer.

| Source | Steps |
|---|---|
| GitHub | Download the APK from the [latest release](https://github.com/danilyanich/cat-merge/releases/latest), and open the APK on the device. |
| [Komi Store](https://github.com/komi-store/komi-store) | Search for `cat-merge`, and install the game. |
| [Obtainium](https://github.com/ImranR98/Obtainium) | Add the app with the URL `https://github.com/danilyanich/cat-merge`. |

Komi Store and Obtainium also find and install updates.

### Signing certificate

Every release carries the same signing key. The SHA-256 fingerprint of the signing certificate is:

```
C9:C5:BD:97:F9:3C:35:ED:F7:B4:D3:12:F9:96:3D:5D:A2:50:A3:FB:7C:94:9C:6B:F4:05:D2:40:82:A6:87:71
```

`apksigner verify --print-certs <file>.apk` prints the same digest in lowercase and without colons.

## Requirements

| Software | Install |
|---|---|
| JDK 21 (Temurin) | `brew install --cask temurin@21` |
| Android CLI | `brew tap android/tap`, then `brew install android-cli` |
| Android SDK packages | `android sdk install platform-tools platforms/android-37.2 build-tools/36.0.0` |
| GitHub CLI (only for releases) | `brew install gh`, then `gh auth login` |

The photo comparison and the preparation of new meow recordings use ffmpeg.
See [Credits](CREDITS.md) for the recordings.

Environment, for example in `~/.zshrc` (`android info sdk` prints the SDK folder):

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
```

The Gradle wrapper downloads Gradle itself, so a separate Gradle install is not needed.

## Build and test

| Task | Command |
|---|---|
| Debug build | `./gradlew assembleDebug` |
| Unit tests | `./gradlew testDebugUnitTest` |
| Lint | `./gradlew lintDebug` |
| Release build | `./gradlew assembleRelease` |
| List the Compose previews | `android preview list :app` |
| Render a preview to PNG | `android preview render --fqn=<preview name> --output=<folder> :app` |
| See the 11 drawings, expressions, and animations | `python3 scripts/render-art.py`, then open `build/previews/index.html` |
| Hear the 12 local meows with the cat animations | After the art render, run `python3 scripts/render-meows.py` with the four recordings in `docs/meows/`, then open `build/previews/meows.html` |
| Rebuild the 12 game clips from the [local recordings](CREDITS.md#sounds) | `python3 scripts/render-meows.py --game` |
| Render every screen at every size | `python3 scripts/render-layouts.py`, then open `scripts/layouts.html` |
| [Measure frame times and memory](docs/MANUAL.md#frame-times-and-memory) while playing | `python3 scripts/profile-frames.py <adb-serial>` |

## Install on the tablet

1. On the tablet, open Settings, then About tablet, and tap "Build number" seven times. This unlocks the developer options.
2. In the developer options, turn on USB debugging.
3. Connect the tablet with a USB cable and allow USB debugging for this Mac.
4. Run `./gradlew installDebug`. Then follow the [launch instructions](docs/MANUAL.md#12-everyday-tasks).

| Build | Application ID | Name on the tablet |
|---|---|---|
| Debug (test build) | `io.github.danilyanich.catmerge.debug` | Cat Merge (dev) |
| Release (the real game) | `io.github.danilyanich.catmerge` | Cat Merge |

The test build installs next to the real game and never replaces it.
To remove it from the tablet: `adb uninstall io.github.danilyanich.catmerge.debug`.

## The real game: release builds

Release builds are signed with a private key that stays outside Git:

| File | Content |
|---|---|
| `keystore/cat-merge-release.jks` | The release key |
| `keystore.properties` | The key path, the alias, and the passwords |

Build and install the real game:

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

**Back up both files** in a safe place, for example in a password manager. Android accepts an update
only when it carries the same key as the installed game. Without the key, an update needs an
uninstall first, and the uninstall deletes the best score and the saved game.

On a new computer, copy both files back into the repository folder. Without `keystore.properties`,
release builds stay unsigned.

The [manual](docs/MANUAL.md#12-everyday-tasks) describes how to publish a release on GitHub.

## Project layout

| Path | Content |
|---|---|
| `app/src/main/kotlin/io/github/danilyanich/catmerge/game/` | Game rules and JBox2D physics, pure Kotlin |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/` | Game screen, layout, effects, overlays, and the view model |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/menu/` | The menu, its layout, and the cushion animation |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/gallery/` | The collection grid, portraits, and petting reactions |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/drawing/` | Reusable pencil, graphite, and crayon strokes |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/` | The 11 vector drawings, their expressions, and the sprite cache |
| `app/src/main/assets/cats.bin` | The [first-frame layers](docs/MANUAL.md#the-cats) for all 88 expressions |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/audio/` | Synthesized effects and music, breed voices, and Android playback |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/data/` | Best score, sound settings, collection, and the saved game |
| `app/src/main/res/raw/` | 11 cat voices and the golden cat's petting meow |
| `app/src/test/kotlin/` | JVM unit tests |
| `gradle/libs.versions.toml` | Versions of the plugins and libraries |
| `docs/MANUAL.md` | The manual: a walkthrough of the code, the tools, and everyday tasks |
| [`docs/PLAN-1.3.md`](docs/PLAN-1.3.md) | The plan for cat behavior, feedback, and verification in version 1.3 |
| [`docs/PLAN-DRAWINGS.md`](docs/PLAN-DRAWINGS.md) | The drawing order and the location of each cat on the four sheets |
| [`docs/PLAN-UI.md`](docs/PLAN-UI.md) | The hand-drawn interface, its previews, and its checks |
| `docs/screenshots/` | The screenshots in this README: the tablet renders of `scripts/render-layouts.py`, 600 pixels wide |
| `scripts/` | The documentation link check, the art showcase, the meow gallery and game clips, and the layout renders with their rule checks and viewer |
| `captures/layouts/` | The layout renders of every commit; Git ignores this folder |

## Technical notes

- The game runs in portrait only. The manifest declares the game category, because Android 16 ignores orientation locks on large screens, except for games.
- The app targets API 36, because the tablet runs Android 16. It compiles against API 37.2, because Compose 1.13 needs at least API 37.1.
- AGP 9.5.3 and Gradle 9.6.0 stay pinned as a tested pair.

## License

The code is under the [MIT License](LICENSE). The libraries keep their own licenses.
The [credits](CREDITS.md) describe the original drawings and recordings.
