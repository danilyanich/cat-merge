# Cat Merge

A drop-and-merge game with cats, made for one kid's Android tablet.
The player drops a cat into a box. When two equal cats touch, they merge into the next bigger cat.

This is a private family project: no ads, no network access, no analytics, and no permissions.

## Requirements

| Software | Install |
|---|---|
| JDK 21 (Temurin) | `brew install --cask temurin@21` |
| Android CLI | `brew tap android/tap`, then `brew install android-cli` |
| Android SDK packages | `android sdk install platform-tools platforms/android-37.2 build-tools/36.0.0` |
| ffmpeg (prepares the sound files) | `brew install ffmpeg` |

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

## Install on the tablet

1. On the tablet, open Settings, then About tablet, and tap "Build number" seven times. This unlocks the developer options.
2. In the developer options, turn on USB debugging.
3. Connect the tablet with a USB cable and allow USB debugging for this Mac.
4. Run `android run :app`. It installs and starts the test build.

| Build | Application ID | Name on the tablet |
|---|---|---|
| Debug (test build) | `io.github.danilyanich.catmerge.debug` | Cat Merge (dev) |
| Release (the real game) | `io.github.danilyanich.catmerge` | Cat Merge |

The test build installs next to the real game and never replaces it.

## Project layout

| Path | Content |
|---|---|
| `app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt` | The fullscreen activity |
| `app/src/main/kotlin/io/github/danilyanich/catmerge/ui/` | Compose screens and the theme |
| `app/src/test/kotlin/` | JVM unit tests |
| `gradle/libs.versions.toml` | Versions of the plugins and libraries |

## Technical notes

- The app has no orientation lock. The game follows the rotation of the tablet.
- The app targets API 36, because the tablet runs Android 16. It compiles against API 37.2, because Compose 1.13 needs at least API 37.1.
- AGP 9.5.3 and Gradle 9.6.0 stay pinned as a tested pair.
