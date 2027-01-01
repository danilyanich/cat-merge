# Cat Merge manual

This manual explains how Cat Merge works: the game, the code, the tools, and the everyday tasks.
Source links open files in this repository. Search each file for the named function or property.

## Contents

1. [The game in one page](#1-the-game-in-one-page)
2. [The map of the project](#2-the-map-of-the-project)
3. [Walkthrough A: the app starts](#3-walkthrough-a-the-app-starts)
4. [Walkthrough B: one tap, from the finger to the meow](#4-walkthrough-b-one-tap-from-the-finger-to-the-meow)
5. [The rules engine](#5-the-rules-engine)
6. [The physics](#6-the-physics)
7. [Drawing](#7-drawing)
8. [Sound](#8-sound)
9. [Screens, pausing, and saving](#9-screens-pausing-and-saving)
10. [The app shell and the build](#10-the-app-shell-and-the-build)
11. [Tests](#11-tests)
12. [Everyday tasks](#12-everyday-tasks)
13. [Tuning guide](#13-tuning-guide)
14. [Troubleshooting](#14-troubleshooting)
15. [Changing the save format](#15-changing-the-save-format)
16. [Glossary](#16-glossary)

## 1. The game in one page

The player drops cats into a cardboard box. If two equal cats touch, then they merge into one cat
of the next level. Every merge earns points. The game has 11 levels, and the dropper hands out
only the 5 smallest cats.

A yarn string crosses the box near the top and marks the danger line. If a cat stays above the
yarn line for 0.4 seconds after any drop grace, a 3-second warning starts. If the pile
stays too high for the whole warning, the game ends.

| Level | Cat | Code name | Radius (units) | Points for a merge into it | Base share in the dropper |
|---|---|---|---|---|---|
| 1 | Yellow kitten | `BLACK_KITTEN` | 0.42 | – | 30 % |
| 2 | Pink and white kitten | `WHITE_KITTEN` | 0.52 | 10 | 25 % |
| 3 | Lavender kitten | `GRAY_TABBY` | 0.64 | 30 | 20 % |
| 4 | Ginger tabby | `GINGER_TABBY` | 0.78 | 60 | 15 % |
| 5 | Golden cat with blue triangles | `SIAMESE` | 0.94 | 100 | 10 % |
| 6 | Blue cat | `TUXEDO` | 1.12 | 150 | – |
| 7 | Calico | `CALICO` | 1.33 | 210 | – |
| 8 | Red cat with a yellow curl | `SPHYNX` | 1.57 | 280 | – |
| 9 | Yellow cat with red swirls | `PERSIAN` | 1.84 | 360 | – |
| 10 | Tiger | `TIGER` | 2.14 | 450 | – |
| 11 | Lion | `LION` | 2.48 | 550 | – |

The code names date from the first artwork. Saved rounds and gallery counts use these names as
keys. The [drawing plan](PLAN-DRAWINGS.md) identifies each picture on the original sheets.

Two lions do not make a bigger cat. Instead, they leave the box together, and the player gets
1000 points.

More rules:

- The newest finger that starts below the top bar moves the dropper. Lift that finger below the
  bar to drop the cat. Drag into the bar to hide the guide. Release there to cancel, or move
  back below the bar to aim again. A touch that starts on the bar never drops a cat.
- The next cat jumps from its bubble to the dropper during the 0.5-second cooldown.
  The player can aim during the jump. A pause freezes the jump.
- The dropper spreads the cats evenly: the chance of a cat grows with every drop since it last came.
  It also helps a little: a cat that can land on an equal cat comes more often, and big cats come less
  often while the pile is high. [Section 5](#5-the-rules-engine) explains both layers.
- A bubble in the HUD shows the cat that comes after the held cat.
- A dotted guide line shows where the held cat will land.
- A freshly dropped cat does not count for the yarn line during its first second. A cat that falls
  past the yarn line therefore does not start the warning.
- During the warning, the yarn glows red. Only the cats that count towards the warning look
  worried and have pulsing rings. If the warning clears, then the cats smile and a soft sound plays.
- When the game ends, every cat in the box falls asleep. The dropper and the bubble empty.
  The biggest cat of the round celebrates on a card above the score and the best score.

The screens show numbers but no words. Every button is a picture, because the player is a child.

## 2. The map of the project

```
MainActivity                      Android entry point, full screen
└── GameScreen (Compose)          touch input, frame loop, HUD, overlays
    └── GameViewModel             screens, saving, best score, sound setting
        ├── GameEngine            rules: aim, drop, dropper, merge, score, warning
        │   └── JBox2dPhysics → JBox2D world (circles in a box)
        ├── CatAnimations         faces, motion, and particles
        ├── TouchFeedback         Android touch effects
        ├── SoundDirector         SoundPool: 10 synthesized effects, 12 meows; AudioTrack: music
        └── PreferencesGameStore  SharedPreferences with JSON
```

The Kotlin sources live under
[`app/src/main/kotlin/io/github/danilyanich/catmerge/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/).

| Folder | Files | Job | Uses Android? |
|---|---|---|---|
| [`game/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/) | `GameEngine`, `GameState`, `GameConfig`, `CatTier`, `Cat`, `GameEvent`, `JBox2dPhysics`, `Dropper`, `SavedGame` | Rules and physics | No |
| [`ui/game/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/) | `GameScreen`, `GameScreenPreviews`, `DropInput`, `GameViewModel`, `StageLayout`, `StageRenderer`, `RoomRenderer`, `CatAnimations`, `CatMood`, `IdleMotion`, `MergeChain`, `Particles`, `EffectsRenderer`, `TouchFeedback`, `Overlays`, `GameIcons`, `Handwriting` | The game screen and feedback | Yes |
| [`ui/menu/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/menu/) | `MenuScreen`, `MenuLayout` | The menu and the cushion | Yes |
| [`ui/gallery/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/gallery/) | `GalleryScreen`, `GalleryLayout`, `CatPortrait`, `Petting` | The collection and interactive portraits | Yes |
| [`ui/drawing/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/drawing/) | `PencilSketch`, `Paper` | Vector strokes, shading, paper grain, cached prints, and sheets | Yes |
| [`ui/art/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/) | `CatDrawing`, `PencilCats`, `StripedCats`, `LinkedCats`, `CrayonCats`, `Lion`, `CatPainter`, `FirstCats`, `CatSprites`, `CatGallery`, `LauncherIconPreview` | The cat drawings, expressions, and previews | Yes |
| [`ui/theme/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/theme/) | `Color`, `Sizes` | Colors and sizes | Yes |
| [`ui/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/) | `LayoutPreviews` | Every screen at every size, for the layout renders | Compose previews only |
| [`audio/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/) | `GameSounds`, `SoundDirector`, `Voices`, `SoundPlayer`, `SoundCache`, `SoundSynth`, `MusicSynth`, `MusicPlayer` | Sound | `SoundPlayer` and `MusicPlayer` |
| [`data/`](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/) | `GameStore` | Saving | Only `PreferencesGameStore` |
| (root) | [`MainActivity`](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt) | The entry point | Yes |

Most of the code follows from three ideas:

1. **World units.** The engine does not know about pixels. The box is 10 units wide, the floor is
   at y = 0, and y points up. `StageLayout` converts world units into screen pixels. On the tablet,
   one unit is about 129 pixels.
2. **Fixed steps.** The physics always moves forward in steps of 1/180 second. A 90 Hz frame runs
   2 steps, and a 60 Hz frame runs 3 steps. So the physics behaves the same at every frame rate.
3. **Events.** The engine does not play sounds or draw effects. It only records what happens as
   `GameEvent` values. The view model handles a successful drop immediately, so a pause before
   the next frame still saves the discovery. It handles physics events after each frame update.

The `game/` folder does not depend on any other folder. So JVM tests can check the rules on the
Mac, without the tablet.

A good reading order:

1. [`game/CatTier.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/CatTier.kt) and
   [`game/GameConfig.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt):
   the levels and the tuning values.
2. [`game/Cat.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Cat.kt) and
   [`game/GameEvent.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEvent.kt):
   the data.
3. [`game/GameEngine.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)
   and [`game/Dropper.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Dropper.kt):
   the rules and the dropper.
4. [`game/JBox2dPhysics.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt):
   the physics.
5. [`ui/game/GameViewModel.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt):
   the screens and the per-frame logic.
6. [`ui/game/GameScreen.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt):
   the input and the layers.
7. [`ui/game/StageRenderer.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt),
   then [`ui/art/CatSprites.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatSprites.kt)
   and [`ui/art/CatPainter.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatPainter.kt):
   the drawing.
8. [`ui/game/Particles.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Particles.kt)
   and [`audio/SoundDirector.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundDirector.kt):
   the reactions to events.
9. [`data/GameStore.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt):
   the saving.

## 3. Walkthrough A: the app starts

1. Android starts `MainActivity`, and the window shows the room color at once, so there is no white
   flash. The activity hides the system bars and connects the volume buttons to the media volume.

   Code: [MainActivity.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt),
   [themes.xml](../app/src/main/res/values/themes.xml)

2. A worker builds the paper grain and decodes the [first-frame artwork](#the-cats) while
   `setContent` sets up the game. The system launch screen stays visible until the menu can draw.

   Code: [MainActivity.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt)

3. `MainActivity` asks Android for its `GameViewModel` and passes it a `SoundDirector` and a
   `PreferencesGameStore`. It passes the view model to `GameScreen`. Android keeps the view model alive when the configuration changes.

   Code: [MainActivity.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt)

4. `SoundPlayer` creates the SoundPool and loads the 12 meows. A background worker prepares
   the 10 synthesized effects and their WAV cache. Another worker streams the music.

   Code: [SoundPlayer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundPlayer.kt)

5. The view model restores the saved game, if one exists, and applies the sound setting. The screen
   starts as `Menu`. `ScoreNumber` draws the score with handwritten digits.

   Code: [GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt)

6. The largest unlocked cat jumps onto the cushion in 650 ms. A new player sees a ginger tabby.
   The controls work from the first frame. Play resumes the saved pile if one exists.

## 4. Walkthrough B: one tap, from the finger to the meow

In this example, the tablet runs at 90 Hz. The player touches the screen, moves the finger, and
lifts it. The cat lands on an equal cat, and the two cats merge.

**Step 1: the frame loop runs.** `GameScreen` calls `GameViewModel.onFrame` on every display
frame of the stage. Pause and game over stop the physics. The animation clock keeps running.
Idle portraits wake at eye changes. A touch starts continuous frames until the reaction ends.
The restart button animates only while armed.

Code: [GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt),
[GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt)

**Step 2: the finger touches the screen.** The touch handler of the stage waits for a touch. If the
game is not running, then it ignores the touch. `DropInput` accepts a touch that starts anywhere
below the top bar, also in the empty band above the box
([DropInput.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/DropInput.kt)). The
handler converts the finger position from pixels into world units and aims the dropper.
`GameEngine.aim` keeps the held cat between the walls.

Code: [GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt),
[StageLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageLayout.kt),
[GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)

**Step 3: the finger moves.** Below the bar, the dropper follows the finger. The guide line ends
where the held cat would first touch a cat or the floor. `GameEngine.landingBottom` computes this
height with circle geometry. If the finger enters the bar, then `DropInput` hides the guide and
stops aiming. Moving back down restores the guide.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt),
[StageRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt)

**Step 4: the finger lifts.** Only a normal release below the bar by the owning finger calls
`GameViewModel.drop`, which calls `GameEngine.drop`. An older finger never regains control.
The engine shifts the drop sideways by a random amount of at most `GameConfig.dropJitter` (0.04 units). Without this offset,
cats dropped on exactly the same spot balance in a perfect tower. Then the engine creates the cat at
the dropper height, starts the 0.5-second cooldown, and records a `Dropped` event.

Code: [GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt),
[GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)

`GameEngine.spawn` creates two objects: a `Cat` for the rules and the drawing, and a body in the
JBox2D world. The cat id links the two.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt),
[JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)

**Step 5: the next frame arrives.** About 11 ms later, `onFrame` measures the time since the last
frame and calls `GameEngine.update`. `update` adds this time to an accumulator. It then runs fixed
steps of 1/180 second while the accumulator holds enough time. At 90 Hz, that is 2 steps per frame.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)

**Step 6: one step runs.** Every step does five things, always in this order:

1. JBox2D moves every body by 1/180 second.
2. `syncCats` copies the new positions and speeds into the `Cat` objects. It also keeps the old
   positions for smooth drawing.
3. `processMerges` merges equal cats that touch.
4. `updateCooldown` puts the next cat into the dropper when the cooldown ends.
5. `updateWarning` checks the yarn line.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)

**Step 7: the cat lands.** In free fall, the speed changes only a little per step. Suppose a cat
falls faster than 3 units per second, and its fall slows by more than 2 units per second within one
step. Then the cat has hit something, and `syncCats` records a `Landed` event with the impact speed.
Each dropped cat reports only its first landing.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)

**Step 8: two equal cats merge.** `processMerges` asks the physics for every pair of cats that
touch. For each pair of equal cats, `merge` removes both and creates a cat of the next level at
their midpoint. The new cat moves with the average speed of the two old cats. The score grows by the
points of the new cat, and the engine records a `Merged` event. A cat can take part in only one
merge per step. The new cat can merge again in a later step, so chains of merges happen on their
own. If both cats are lions, then both vanish, the score grows by 1000, and the engine records
`LionsVanished`.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt),
[JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)

**Step 9: the dropper refills.** `NextBubble` uses `refillProgress` to draw the next cat along
a curve from the bubble to the current aim. After 0.5 seconds, `updateCooldown` puts that cat in
the dropper. The aid sets a target mix from the pile. The rising chance picks a new cat for the
bubble from that mix.

Code: [GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt),
[Dropper.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Dropper.kt)

**Step 10: the effects and the sounds react.** `GameViewModel.handleEvents` passes each event to
`CatAnimations.onEvent` and `SoundDirector.onEvent`. A `GameOver` event also changes the screen.

Code: [GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt),
[Particles.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Particles.kt),
[SoundDirector.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundDirector.kt)

| Event | On the screen | Sound |
|---|---|---|
| `Dropped` | The next cat jumps. A likely match looks up after release. | A soft "plip" |
| `Landed` | A squash and blink; dust and startled neighbors after a hard fall | A thump: louder for faster cats, deeper for bigger cats |
| `Merged` | Rings, hearts, paws, sparkles, "+points", and startled neighbors | A pop and a meow; a new lion also gets a chime |
| `LionsVanished` | A white flash, confetti, hearts, and "+1000" | A chime and the lion's meow |
| `WarningStarted` | The yarn glows. The cats above it pulse after their grace period. | "Uh-oh" |
| `WarningEnded` | The cats smile for 650 ms | One soft rising tone |
| `GameOver` | The pile sleeps. The biggest cat celebrates on the card. | A lullaby |

**Step 11: the view model publishes.** `publish` increases the `frame` counter. It also copies the
score, the next cat, and the biggest merged cat into Compose state. At game over, `onGameOver`
compares the biggest merged cat with every cat in the box to pick the victory portrait.

Code: [GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt)

**Step 12: the screen draws.** The stage canvas reads `frame` inside its drawing code. So Compose
redraws the stage after every update, without a new layout pass. `drawStage` draws the dropper,
every cat, the yarn line, and the particles. Each cat is drawn between its last two physics
positions, so the motion stays smooth at every frame rate.

Code: [GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt),
[StageRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt),
[Cat.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Cat.kt)

Every cat goes through `drawCat`. It places the cached ears, body, eyes, and mouth.
`catFace` picks the face. A cat that comes from a merge pops in with `popScale`. A landed cat
squashes with `squashX` and `squashY`.

Code: [CatSprites.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatSprites.kt),
[CatMood.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatMood.kt)

Then the loop starts again at step 1. Everything else in the app exists to support this loop.

## 5. The rules engine

`GameEngine` ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt))
holds the whole state of a game. It contains no Android code. The UI calls it only from the main
thread.

| Member | Job |
|---|---|
| `aim(x)` | Moves the dropper ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `drop()` | Drops the held cat; returns false during the cooldown ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `update(frameSeconds)` | Moves the game forward in fixed steps ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `landingBottom(x, radius)` | Finds where the guide line ends ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `drainEvents()` | Returns the events since the last call, then forgets them ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `restart()` | Empties the box ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `snapshot()`, `restore(saved)` | Saves and loads a game ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |
| `cats`, `score`, `phase`, `heldTier`, `nextTier`, `aimX`, `biggestTier` | The state that the screen shows |
| `refillProgress` | The fraction of the cooldown that has elapsed |
| `isWarning`, `warningProgress`, `aboveYarn(cat)` | The warning state and the cats that count towards it |
| `interpolation` | How far real time is past the last step, from 0 to 1 ([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)) |

**Time.** `update` counts every frame as 0.1 second at most, so a long pause never makes the cats
jump. It also runs at most 12 steps per frame. If a frame hits that limit, then the game slows down
for a moment instead of catching up
([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)).

**The warning.** In every step, `updateWarning`
([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt))
looks for a cat whose top is above `dangerLineY`. Freshly dropped cats do not count during their
first second. The first 0.4 seconds above the line are silent. Then the warning lasts
3 seconds before the phase becomes `GameOver`. If no cat is above the line anymore, then the warning
time goes back to zero at once.

**Rest.** If a cat moves slower than 0.05 units per second, then `syncCats` records when its rest
started (`Cat.restingSince`). The drawing uses this for the sleepy face.

**Randomness.** The engine takes a seed
([GameEngine.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameEngine.kt)).
The same seed with the same inputs gives the same pile, and a test checks this. The app uses the
clock as the seed, so every game is different.

**The dropper.** Every cat comes from two separate layers
([Dropper.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Dropper.kt)). The layers
share only the target mix: the shares of the five spawnable cats for the next pick.

| Layer | Reads | Decides | Remembers | Setting |
|---|---|---|---|---|
| `SpawnAid` | The settled pile (no falling cat) | The target mix | Nothing | `GameConfig.aid`, now 0.5; 0 is off |
| `RisingChance` | Only the target mix | Which cat comes next | The drops since each cat last came | `GameConfig.fairness`, now 1; 0 picks independently |

- The aid starts from `spawnWeights`. A cat that would first touch an equal cat somewhere along the
  box gets its weight multiplied by 1 + 3 × aid. While the highest settled cat rises from half the
  yarn height to the yarn, the bigger cats lose up to 80 % × aid of their weight. The golden cat loses
  the most. The yellow kitten loses nothing. The weights are then scaled to a sum of 1.
- The rising chance picks with weight = target^(1 + fairness) × (drops since that cat came)^fairness.
  This rule needs no tuning: with a fixed target, the shares stay within 0.5 points of the target.
  With fairness 1, only about 8 % of the drops repeat the cat before, against 22.5 % with
  independent picks.
- Every pick uses one random number of the engine. The held cat and the next cat of a fresh round
  come from the empty box, so they follow `spawnWeights`.

The simulator chose these defaults: with them, a round lasts 12 to 16 % longer than with independent
picks and no aid, and no simulated round became endless.

**Tuning values.** `GameConfig`
([GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt))
holds every number for the rules and the physics. Its `init` block checks the values at start
([GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt)).

## 6. The physics

The engine uses the adapter `JBox2dPhysics`
([JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)).
Only this class uses JBox2D types. It creates bodies, advances the simulation, and reports
positions and contacts. JBox2D 2.2.1.1 is a pure-Java version of Box2D.

- **The world.** Gravity is 40 units per second squared, pointing down. That is stronger than real
  gravity, so the box feels like a small cardboard box.
- **The box.** The floor and the two walls are rectangles, 1 unit thick. A thin edge could let a
  fast cat slip through. The walls are 3 times as tall as the box, so no cat can leave the box
  sideways
  ([JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)).
- **The cats.** Every cat is a circle. Its density is `radius ^ -1`, so a lion weighs about as much
  as 6 kittens instead of about 35. Box2D stacks stay stable with such mass ratios
  ([GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt)).
- **The material.** Friction is 0.4. Restitution (bounciness) is 0.15.
- **Sleep.** Box2D stops simulating a body that rests. When a body disappears in a merge, Box2D
  wakes every body that touched it, so a cat on top falls down. A test guards this behavior
  ([JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)).
- **Touching pairs.** `forEachTouchingPair` visits the contacts in Box2D order. The engine
  saves only equal-tier pairs in a reusable list. It removes the bodies after the walk so
  the contact list stays valid. If two pairs share a cat, then the first pair wins
  ([JBox2dPhysics.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysics.kt)).

## 7. Drawing

### The layout

`StageLayout`
([StageLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageLayout.kt))
maps world units to pixels and places the game screen in one portrait column:

- **The safe area.** The room fills the whole screen, but the column keeps clear of a camera
  cutout, like the hole at the top of the Galaxy S25 (`WindowInsets.displayCutout`).
- **The column.** The column is as wide as the safe area. A window wider than tall, for example in
  split screen, gets a square column in the middle.
- **The top bar** sits one margin below the top of the column. Its height comes from its tallest part:
  the next-cat bubble, or the score with the best score below it.
- **The stage** sits one margin above the bottom. It grows until it meets the margins at the sides
  or comes one gap close to the top bar.
- **The drop area** is everything below the top bar. On a tall phone, a band of wall stays free
  above the stage; a touch there aims and drops too.
- **The card area** is the space below the top bar, inside the margins. The pause card and the
  game-over card stay there, so they never hide the score.

`Sizes`
([Sizes.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/theme/Sizes.kt)) holds every
size of the screens in two sets: `Compact` fits a phone that is 320 dp wide, and `Regular` is the
tablet. A screen at least 480 dp wide and 900 dp tall uses `Regular`. A shorter screen uses `Compact`,
because the smaller top bar leaves more height for the stage.

| Size | Compact | Regular |
|---|---|---|
| Margin from the screen edge | 12 dp | 16 dp |
| Gap below the top bar | 8 dp | 16 dp |
| Score in the top bar | 48 sp | 72 sp |
| Crown of the best score | 28 dp | 40 dp |
| Next-cat bubble | 72 dp | 120 dp |
| Pause button | 56 dp | 72 dp |
| Gap between the parts of the top bar | 12 dp | 24 dp |

Every part of the top bar except the numbers keeps its size, and the numbers shrink into the rest of
the row. So a long score never pushes the pause button away. During a pause, the pause button
leaves, and at the end of a round, the next-cat bubble leaves too. Their places stay empty, so
nothing else moves.

The pause card and the game-over card sit in the middle of the card area
([Overlays.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Overlays.kt)).
`pauseCardSize` and `gameOverCardSize` add up the sizes of a card from its buttons, its numbers, its
padding, and its gaps. Every one of these sizes grows evenly from `Compact` to `Regular`, so
`fitCard` finds the biggest blend of the two sets that fits the card area with one division per
side. The tablet gets the regular cards; the smallest phone gets cards that fill its width or its
height. The rays behind a new best score take no room of their own and draw behind the card
content.

The menu
([MenuLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/menu/MenuLayout.kt))
scales its controls with the screen, but they never get smaller than on a compact phone: the small
buttons stay at least 56 dp, and the play button stays at least 112 dp. The cat on its cushion takes
the height that the controls leave, up to 0.7 times the width, and the whole menu keeps 24 dp free
above and below. The dot for a new cat on the gallery button is at least 14 dp. Like the game, the
menu keeps clear of a camera cutout, and its wallpaper fills the whole screen.

The gallery
([GalleryLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/gallery/GalleryLayout.kt))
picks the number of columns that gives the biggest tiles. A tile is 1.18 times as tall as it is
wide. If height is left over, as on a tall phone, then the tiles grow taller, up to 1.5 times their
width, and the cat moves down to the middle of the room above its count. The cat portrait stays
square, because petting measures the finger in fractions of the portrait. The counts are between 16
and 32 sp. The grid sits 12 dp below the back button, and both keep clear of a camera cutout.

The stage always keeps its shape. `WorldFrame.of`
([StageLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageLayout.kt))
sets the visible part of the world: the box with its walls and flaps, plus the dropper above it. In
the world, y points up. On the screen, y points down, so `toScreenY` flips it
([StageLayout.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageLayout.kt)).

The layout renders show every screen at every size side by side (see
[Everyday tasks](#12-everyday-tasks)). Render them before and after a layout change.

### The layers

The screen has four layers, from back to front:

| Layer | Code | Redraws |
|---|---|---|
| The room and the box | `roomAndBox` ([RoomRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/RoomRenderer.kt)) | When the layout changes or its prints arrive |
| The stage: dropper, cats, yarn line, particles | `drawStage` ([StageRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt)), `drawYarnLine` ([RoomRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/RoomRenderer.kt)) | Every frame |
| The HUD: score, best score, next cat, pause button | `Hud`, `NextBubble` ([GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt)) | The bubble reads the frame to follow the refill. The other parts redraw when their values change. |
| The overlay: the pause card or the game-over card | `CardTransition`, `PauseOverlay`, `GameOverOverlay` ([Overlays.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Overlays.kt)) | When the screen changes or an animation runs |

### The paper and the interface

The [interface plan](PLAN-UI.md) connects the marks in the cat drawings to the rest of the game.
[Paper.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/drawing/Paper.kt) uses
`PencilSketch` to print each drawing at its measured size. The wallpaper repeats three faint
dots on the same paper grain as the cats. Each gallery sheet has its own uneven outline.
The worker prints each sheet separately. A locked portrait uses the cat shape as a mask for
graphite shading. The worker puts the shaded silhouette directly on the sheet. It releases
the mask and the graphite patch. Each locked tile keeps only the sheet. Each tile has its
own drawing layer, so a blink or a touch updates only that tile.

The box has separate prints for its two sides, its base, and the floorboards. The inner edges
follow the collision walls and floor. `StagePaths` uses the same coordinates for the pile clip,
the aiming guide, and the yarn. The warning adds a red thread and a pulsing glow. If play
starts before the prints are ready, then simple shapes show the box, yarn, and guide at
the same positions.

`ButtonPrints` keeps one print for each picture and pixel size in the current window.
During play, a worker prepares the pause controls at the sizes that the card will use.
If a tap comes first, then a small bitmap shows the button's outline and colors immediately.
`printBase` uses a drawing width of at most 128 pixels for each button, the cushion, and the
rays behind a new record. This keeps the GPU from allocating large temporary buffers for
the paths. The worker adds the pencil texture at the requested size. The grain moves with
each piece.

### The cats

The child drew the 11 cats on four sheets of paper. The app builds each picture from Kotlin
paths. Only the local comparison uses photographs. The [drawing plan](PLAN-DRAWINGS.md) lists
the sheets and the level order.

| File | Drawings |
|---|---|
| [PencilCats.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/PencilCats.kt) | The yellow, pink, and lavender kittens and the calico |
| [StripedCats.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/StripedCats.kt) | The ginger tabby and the tiger |
| [LinkedCats.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/LinkedCats.kt) | The golden cat and the cat with red swirls. Each keeps one end of the red line that joins them on paper. |
| [CrayonCats.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CrayonCats.kt) | The blue and red cats |
| [Lion.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/Lion.kt) | The lion and its mane |

[PencilSketch.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/drawing/PencilSketch.kt)
works with any drawing. `fill` colors a shape. `line` draws a pencil mark with a broken edge.
`shade` fills a region with overlapping strokes at a chosen angle. Each command takes an RGB
color, an SVG path, and an optional pressure. `print` adds repeatable paper grain and returns
a cropped transparent bitmap with its offset from an anchor. `printSurface` keeps the long
shading strokes on paper and cardboard smooth between their edges. The fur uses the original
broken strokes throughout.

[CatDrawing.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatDrawing.kt)
maps each `CatTier` to a drawing. The paths, ear pivots, eyes, and mouth use the coordinates
of the same sheet. The renderer aligns the center and radius of the drawing with the physics
circle. Loose marks can extend outside the circle. The art study shows their full length.
During play the longest marks stop closer to the body.

[CatPainter.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatPainter.kt)
uses the original eyes and mouth for the resting face. Each expression uses the position and
size of those features. For example, the golden cat opens its mouth by stretching the nested
blue triangles together.

[FirstCats.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/FirstCats.kt)
reads [cats.bin](../app/src/main/assets/cats.bin) once per activity. This pack contains 253
cropped, lossless WebP layers at a radius of 48 pixels. The 11 cats share the pack across
screens. It covers all 88 expressions and needs 1,237,252 bytes of decoded pixels. A blink
changes the eyes. It does not need another copy of the body.

[CatSprites.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/art/CatSprites.kt)
uses the same layer order for the pack and for the Kotlin drawings. Each ear turns about its
own root. The grain moves with the layer. The renderer scales the starter layers to the exact
radius until the larger or smaller prints are ready. The collision circle never changes.

One worker at a time prints at the measured size, up to a radius of 384 pixels. The UI thread
publishes a complete set in one step. A draw, a first blink, or a new merge never waits for a
cat drawing or prints one. The stage prepares every expression through the next possible
merge. The next bubble needs only the resting face. A pettable portrait needs four faces.
The discovery button and the victory portrait need only the smile. The standalone previews
print directly from the paths, so the render time cannot affect a screenshot.

The menu and the game share the stage prints. A restart releases the large tiers that the new
round does not yet need. Opening the gallery releases the stage prints. Leaving the gallery
releases its sheets and portraits. The menu keeps its large portrait only while it is visible.

[StageRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt)
draws the ears, mane, and loose strokes of the whole pile first. It then draws the bodies
and faces. A long ear can pass behind another cat without covering its eyes. The box hides
marks behind its floor and sides. Above the rim, the full width of the stage is visible.

### The faces

The renderer sees a read-only `GameState` with `CatView` entries. `CatAnimations` computes each
face once per frame. Blinks, bobbing, and snooze letters use elapsed frame time even on pause.
The simulation clock controls the refill, landing squash, merge growth, warning pulse, and
reactions to other cats.

`catFace`
([CatMood.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatMood.kt))
picks the face of a cat. The first row that matches wins:

| Order | Condition | Face |
|---|---|---|
| 1 | The game is over | Sleepy |
| 2 | The warning is visible and this cat counts towards it | Worried |
| 3 | The cat came from a merge less than 0.9 seconds ago | Happy |
| 4 | The cat falls faster than 5 units per second | Surprised |
| 5 | The cat landed less than 0.12 seconds ago | Blink |
| 6 | A matching cat has left the dropper and is about to hit this cat first | Expectant |
| 7 | A visible warning cleared less than 0.65 seconds ago | Happy |
| 8 | A nearby merge or hard landing happened less than 0.31 seconds ago | Surprised |
| 9 | The cat has rested for more than 10 seconds | Sleepy |
| 10 | It is the cat's moment to blink (every 3 to 5.5 seconds, for 0.14 seconds) | Blink |
| 11 | None of the above | Idle |

[`CatAnimations`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatAnimations.kt)
checks for a matching partner with `firstContact` during the first second after release.
The check stops at the first landing. A merge or a landing at 14 units per second or more
can startle a neighbor if the gap between the two circles is less than 0.75 units.

### The motion

- **Pop:** a cat from a merge grows from 55 % to full size in 0.6 seconds, with a small overshoot
  (`popScale`,
  [CatMood.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatMood.kt)).
- **Squash:** a landed cat goes flat and wide, then wobbles back within 0.35 seconds. A harder
  landing gives a stronger squash (`squashX`, `squashY`,
  [CatMood.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatMood.kt)).
- **Dropper:** the waiting cat bobs gently and blinks
  ([StageRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/StageRenderer.kt)).
- **Resting cats:** after 0.35 seconds at rest, an awake cat with an idle or blinking face can
  glance at the moving dropper, twitch either ear, yawn, sneeze, or stretch. `IdleMotion` offsets
  these actions by cat id and accounts for the head angle when aiming the eyes
  ([IdleMotion.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/IdleMotion.kt)).
- **Smoothness:** each cat is drawn between its last two physics positions (`drawX`, `drawY`,
  `drawAngle`,
  [Cat.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/Cat.kt)).

### The effects

`Particles`
([Particles.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Particles.kt))
keeps short-lived particles in world units: hearts, paws, sparkles, confetti, dust, rings, score
numbers, and "z" letters. The effects run on real time, so they finish even after the game is over.
No more than 400 particles exist at once. Above each sleeping cat, a "z" rises every 1.6 seconds. A
new best score sets off 70 pieces of falling confetti (`celebrate`,
[Particles.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Particles.kt)).
`drawEffects`
([EffectsRenderer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/EffectsRenderer.kt))
draws every particle and the white flash. A worker prepares one print per stamp and color.
If a particle appears first, then it uses the same outline until the print arrives.
Floating points use the same digits as the score, with a paper outline over the fur.

[`MergeChain`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/MergeChain.kt)
starts at zero. Each merge less than 600 ms after the previous one adds a step, up to five.
Each step increases the ring size and particle speed by 10 % of their base values and adds
three particles. A second ring appears from step two. The pop pitch uses the same step.
Pausing or restarting resets the chain. Muting the sound does not affect the bursts.

## 8. Sound

The game has two kinds of sound effects:

- **Synthesized sounds.** `SoundSynth`
  ([SoundSynth.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundSynth.kt))
  computes 10 effects with plain math: rising and falling sine tones, filtered noise, and bell tones.
  No recordings are involved.
- **Recorded meows.** The 12 clips of children imitating cats live in
  [`app/src/main/res/raw/`](../app/src/main/res/raw/).
  [`CREDITS.md`](../CREDITS.md#sounds) lists the four sources, the assignments, and the processing steps.

| Sound | Shape | Plays when |
|---|---|---|
| Button | A quiet 75 ms tone, lower for Home, Back, and Pause | A picture button accepts a tap |
| Purr | A soft rumble with a 25 Hz pulse and filtered air bursts | A stroke on any cat except the golden cat, or a tap on the cat with red swirls |
| Drop | A "plip" that falls from 900 to 450 Hz in 0.08 s | A cat is dropped |
| Land | A low thump from 150 to 70 Hz with a puff of noise and a short 1.1 kHz knock | A dropped cat first lands |
| Pop | A bubble pop that rises from 380 to 1100 Hz | Any merge |
| Twinkle | Two short bell tones and a crown pop | The player passes an existing record during play |
| Chime | The notes C5, E5, G5, C6 | A discovery, a lion, a lion pair, or a new best score |
| UhOh | The notes E5, C5 | A warning starts |
| Relief | A gentle rise from 410 to 820 Hz in 0.35 s | A visible warning clears |
| Lullaby | The notes G4, E4, C4 | The game is over |

**The first start.** `SoundCache.file`
([SoundCache.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundCache.kt))
renders each synthesized sound into a WAV file in the folder `cache/sounds/<lastUpdateTime>/`.
Later starts reuse these files. Each install or update replaces the previous sound folder.
If the cache is cleared, then the game renders the sounds again.

**Playback.** `SoundPlayer`
([SoundPlayer.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundPlayer.kt))
loads 10 synthesized effects and 12 meows into an Android `SoundPool` with 8 streams. Pops less than 600 ms apart
rise along a pentatonic scale up to one octave. `SoundDirector.onEvent`
([SoundDirector.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundDirector.kt))
picks the sound, the volume, and the playback speed for each event.

- [Voices.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/Voices.kt) gives each
  drawing one recording. The pitch falls as the cats grow. Every recording plays at its natural speed.
  A merge uses the voice of the new cat. A tap uses the same voice, except that Swirl purrs.
- A stroke on the golden cat plays a second, longer meow. A continuous stroke lets that call finish.
  A stroke on any other cat produces a purr.
- The thump also gets deeper with the level (`thumpRate`,
  [GameSounds.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/GameSounds.kt)).
- Every merge pops. Meows start at least 150 ms apart. A new meow replaces the previous one.
  Muting the effects or leaving the app stops the current meow.

**Volume.** The tablet's volume buttons change the media volume, and the game plays on the media
volume
([MainActivity.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt)).
The speaker button controls the effects. The note button controls the music. Both buttons
appear on the menu and pause card. The game remembers both settings. An existing installation
starts with music off if the player previously muted the game.

**Music.** `MusicSynth` renders an original 20-second, eight-bar music-box loop at 22,050 Hz.
Bell releases wrap across the loop boundary. `SoundCache` keeps the PCM alongside the effects.
`MusicMixer` fades the sound. `MusicPlayer` owns a streaming Android `AudioTrack` on a worker.
The menu, gallery and pause card play bells and bass. Play adds an arpeggio. A visible
warning adds a soft tick-tock. All parts share a sample position. Game over fades the
music and leaves 250 ms before the lullaby. The music stops when the app leaves the
foreground and resumes when the app returns to a screen with music.

**Tests** use `RecordingSounds` and `InMemoryGameStore`. Previews draw the screen directly.

### Touch feedback

[`TouchFeedback`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/TouchFeedback.kt)
chooses one Android touch effect per frame. A discovery takes priority over a merge in the same
frame. The game discards further pulses for 180 ms. `View.performHapticFeedback` respects the
system setting and needs no vibration permission. The sound switch controls audio only.

## 9. Screens, pausing, and saving

`GameViewModel`
([GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt))
controls navigation:

```
  Menu → Play resumes the saved game or starts a new round.
  Paused ──────────────▶ Playing ───────────────────▶ GameOver
    ▲                      │                             │
    │  pause button,       │                             │ play-again button
    └── back button, ──────┘                             ▼
        leaving the app                       Playing (an empty box)
```

- **Start.** The app opens on the main menu. The cat jumps onto its cushion in 650 ms.
  The cushion compresses in 120 ms and recovers in 250 ms. The controls work during the jump.
  Every picture button shrinks on a press over 80 ms and rebounds over 180 ms.
- **Gallery.** Tap the framed cat to see all 11 tiers. Silhouettes mark locked cats.
  The first appearance of each tier produces sparkles and a chime. The gallery button shows the
  latest unseen cat for 1.5 seconds on each menu visit. A pink dot stays until the gallery opens.
  The number under each unlocked cat counts pairs of that tier that merged. Back returns home.
- **Petting.** A tap or stroke on the menu cat or an unlocked portrait starts a breed-specific
  reaction. The yellow kitten hops twice. The pink kitten leans with closed eyes. The lavender
  kitten wobbles. The ginger tabby bounces. The golden cat tilts its head and meows. The blue cat
  bows. The calico wiggles. The red cat moves its ears. The cat with red swirls squints and purrs. The tiger
  makes a heavy bounce, and the lion lifts its head. Strokes also release hearts and make the cat
  lean towards the finger. The speaker switch mutes petting and discoveries
  ([Petting.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/gallery/Petting.kt)).
- **Cards.** The pause and game-over cards fade and scale in over 250 ms and out over 160 ms.
  Only the drawing scales. The buttons keep their touch areas. Home or Back returns to the menu.
  The first navigation request wins. Play waits until the exit finishes. Leaving the app during
  the exit cancels the request.
- **Pause.** The pause button, the back button during play, and leaving the app all pause the game.
  The game saves every 20 seconds of simulated play and once on pause. `GameEngine.hasProgress` determines whether to keep a save.
  The save includes the remaining cooldown, the elapsed warning time and each cat's landing status.
- **Leaving the app.** `GameScreen` listens for Android's `ON_PAUSE` event and then calls
  `onAppHidden`
  ([GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt),
  [GameViewModel.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModel.kt)).
- **Restart.** The restart button appears on the pause card only if the box holds some progress. It
  needs two taps within 3 seconds, so a stray tap never deletes a pile
  ([Overlays.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Overlays.kt)).
  A restart keeps a new record before it empties the box.
- **Play again.** The biggest cat of the round celebrates for 900 ms. The portrait includes
  drops and merges, even if a pair of lions left the box. The two buttons appear after 1.2 seconds
  ([Overlays.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Overlays.kt)).
  So fast tapping at the end of a game does not start a new game by accident.
- **Screen timeout.** The screen stays on only during play
  ([GameScreen.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameScreen.kt)).
- **Orientation.** The game runs in portrait only. The activity asks for `userPortrait`, so with
  auto-rotation on, the game also turns to the upside-down portrait
  ([AndroidManifest.xml](../app/src/main/AndroidManifest.xml)). Android 16 ignores orientation locks
  of apps that target API 36 on screens that are 600 dp or wider, except for games. So the manifest
  declares the game category to request the game exemption. The `configChanges` setting keeps
  the activity alive when the window changes, for example in split screen. The view model would keep
  the engine anyway.

### Saving

`PreferencesGameStore`
([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt))
keeps these values in a SharedPreferences file named `cat_merge`:

| Key | Type | Content |
|---|---|---|
| `best_score` | Int | The best score |
| `sound_on` | Boolean | The effects setting |
| `music_on` | Boolean | The independent music setting |
| `saved_game` | String | The running game as JSON |
| `cat_counts` | JSON | Lifetime merges per unlocked tier. A missing tier is locked. |
| `new_cats` | Boolean | The player has discovered a cat since the last gallery visit. |
| `latest_cat` | String | The tier name of the latest discovery. Older collections use the largest unlocked tier. |

`CatCollection` credits one merge to the pair that joined, including two lions. Drops and merge
results unlock their tiers at zero. An older save unlocks its visible cats and biggest merged cat.
Earlier merge totals cannot be recovered. Opening the gallery clears `new_cats` and keeps
`latest_cat`. Restarting a round keeps the collection. The round format stays at version 1.

- `SavedGame`
  ([SavedGame.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/SavedGame.kt))
  holds the score, the time, the held cat, the next cat, the aim, the biggest merged cat, the remaining
  cooldown, the elapsed warning time, the dropper's five counters, and every cat in the box with its
  position, angle, speed, origin, age, and landing status. A save without counters restores with
  fresh counters.
- kotlinx.serialization converts `SavedGame` to JSON and back
  ([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt)).
- If a save is damaged or comes from another version, then `decodeSavedGame` returns null, and a
  fresh game starts
  ([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt)).
  A bad save never crashes the app. [Section 15](#15-changing-the-save-format) explains the
  versions.
- A game over and a restart both delete the save. The best score stays.
- SharedPreferences reads synchronously. The game restores the pile before the player taps Play.
- Updating the app keeps the data. Uninstalling and `pm clear` delete it.
- Android backup includes the data
  ([data_extraction_rules.xml](../app/src/main/res/xml/data_extraction_rules.xml)).

A save after three drops looks like this. The store keeps it on one line; here it is formatted,
with rounded numbers:

```json
{
  "version": 1,
  "score": 0,
  "time": 3.5,
  "heldTier": "WHITE_KITTEN",
  "nextTier": "GRAY_TABBY",
  "aimX": 7.0,
  "biggestTier": null,
  "cats": [
    { "tier": "BLACK_KITTEN", "x": 3.035, "y": 0.428, "angle": 0.0, "vx": 0.0, "vy": 0.0, "angularVelocity": 0.0, "origin": "Dropped", "age": 3.5, "hasLanded": true },
    { "tier": "GRAY_TABBY", "x": 4.998, "y": 0.649, "angle": 0.0, "vx": 0.0, "vy": 0.0, "angularVelocity": 0.0, "origin": "Dropped", "age": 3.0, "hasLanded": true },
    { "tier": "WHITE_KITTEN", "x": 7.038, "y": 0.529, "angle": 0.0, "vx": 0.0, "vy": 0.0, "angularVelocity": 0.0, "origin": "Dropped", "age": 2.5, "hasLanded": true }
  ],
  "warningElapsed": 0.0,
  "cooldown": 0.0,
  "spawnCounters": [5, 2, 1, 6, 6]
}
```

## 10. The app shell and the build

### The app shell

- `MainActivity`
  ([MainActivity.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/MainActivity.kt))
  hides the system bars (immersive mode), connects the volume buttons to the media volume, and
  shows `GameScreen`. `ScoreNumber` fits each number on one line, even with a large system font.
  [Handwriting.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Handwriting.kt)
  caches the digits and signs, scales both axes together, and supplies the number as text to
  Android accessibility services.
- `RoundIconButton` is always a square, so it stays round. If its row has too little room, then
  it gets smaller instead of flat. Each symbol has a dark outline on a crayon disk.
  A press shrinks the drawing and keeps the full touch area
  ([GameIcons.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/GameIcons.kt),
  [Overlays.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/Overlays.kt)).
- `AndroidManifest.xml` locks the game to portrait, declares the game category, and declares no
  permissions. It removes a permission that the androidx.core library would otherwise add
  ([AndroidManifest.xml](../app/src/main/AndroidManifest.xml)).
- The adaptive launcher icon shows the ginger tabby on pink pencil strokes. It keeps the
  unequal ears and green eyes. The themed icon cuts out the eyes and mouth
  ([foreground](../app/src/main/res/drawable/ic_launcher_foreground.xml),
  [background](../app/src/main/res/drawable/ic_launcher_background.xml),
  [monochrome](../app/src/main/res/drawable/ic_launcher_monochrome.xml)).

### The tools

| Tool | Version | Job |
|---|---|---|
| JDK (Temurin) | 21 | Runs Gradle; the app compiles to Java 17 bytecode |
| Gradle (wrapper) | 9.6.0 | The build tool; `./gradlew` downloads it and checks its SHA-256 sum ([gradle-wrapper.properties](../gradle/wrapper/gradle-wrapper.properties)) |
| Android Gradle Plugin | 9.5.3 | Builds the APK, with Kotlin support built in |
| Kotlin | 2.5.0 | The language; it comes with the Compose compiler plugin |
| Android CLI (`android`) | 1.1 | Installs SDK packages, renders previews, analyzes APKs |
| Python 3 | 3.7 or newer | Runs the link check, the art showcase, and the layout renders in [`scripts/`](../scripts/) |
| Android SDK | platform 37.2, build-tools 36.0.0, platform-tools | Compiles the app; its `adb` tool talks to the tablet |
| ffmpeg | 9.1 | Compares the artwork with local reference photos and processes the meow recordings |
| GitHub CLI (`gh`) | 2.107 | Only needed to publish a release on GitHub; the build does not need it |

The versions live in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

| Setting | Value | Meaning |
|---|---|---|
| `minSdk` | 26 | The oldest Android that can install the app (Android 8.0) |
| `targetSdk` | 36 | The app behaves like an Android 16 app, which matches the tablet |
| `compileSdk` | 37.2 | The API the compiler sees; Compose 1.13 needs at least 37.1 |

### The two builds

| | Debug (test build) | Release (the real game) |
|---|---|---|
| Application ID | `io.github.danilyanich.catmerge.debug` | `io.github.danilyanich.catmerge` |
| Name on the tablet | Cat Merge (dev) | Cat Merge |
| Code shrinking | None | R8 in full mode, plus resource shrinking |
| Signature | The automatic debug key | The private release key |
| Gradle task | `installDebug` | `assembleRelease` |

The two builds are separate apps on the tablet. Each one has its own best score and its own save.

### Signing

[app/build.gradle.kts](../app/build.gradle.kts) reads `keystore.properties`. If that file
exists, then [app/build.gradle.kts](../app/build.gradle.kts) creates the release signing
config, and [app/build.gradle.kts](../app/build.gradle.kts) uses it. If the file is missing,
then the build produces `app-release-unsigned.apk`, which Android refuses to install.

Android accepts an update only if it is signed with the same key as the installed app. This rule
also protects everybody who installs the game from a GitHub release. Back up
`keystore/cat-merge-release.jks` and `keystore.properties`. Git ignores both files
([.gitignore](../.gitignore)).

## 11. Tests

The JVM tests live in [`app/src/test/kotlin/`](../app/src/test/kotlin/). A normal run executes
128 tests and skips two optional reports.

| Suite | Tests | What it checks |
|---|---|---|
| [`GalleryLayoutTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/gallery/GalleryLayoutTest.kt) | 2 | Every cat fits every render size and a wide window; spare height makes taller tiles, and the tablet keeps big tiles |
| [`MenuLayoutTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/menu/MenuLayoutTest.kt) | 3 | The menu fits every render size with its margins; every control keeps its smallest size; the tablet keeps its controls |
| `DropInputTest` | 5 | The drop area, finger ownership, interruption, cancellation in the top bar, and reentry |
| [`CardSizesTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/game/CardSizesTest.kt) | 3 | The tablet keeps its cards; every card fits the smallest phone and fills it on one side; a tiny window gets the compact card |
| `PettingTest` | 4 | Taps, strokes, hearts, breed reactions, and cushion impacts |
| `CatCollectionTest` | 4 | Source pairs, chains, lions, stored counts, and the latest discovery |
| `MusicTest` | 3 | Cache, loop seam, headroom, layer selection, fades and wrap |
| `BalanceReportTest` | 2 + 2 optional reports | Serial and parallel runs agree for the balance report and the dropper report |
| [`SoundDirectorTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/audio/SoundDirectorTest.kt) | 9 | Voice order, the golden cat's second call, petting, buttons, chains, event cues, meow timing, muting, and cache replacement |
| [`CatTierTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/CatTierTest.kt) | 5 | 11 levels, growth, the merge chain, two lions fit side by side, the 5 cats the dropper hands out |
| [`GameEngineTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/GameEngineTest.kt) | 18 | Drops, landings, the tower fix, aim limits, merges, simultaneous contacts, chains, lions, warning delay and grace, fixed steps, guide, restart, seeds |
| [`JBox2dPhysicsTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/JBox2dPhysicsTest.kt) | 2 | A sleeping cat falls when the cats below it vanish; touching pairs |
| [`PhysicsStressTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/PhysicsStressTest.kt) | 1 | 60 random drops stay in the box, merge, settle, and do not sink into each other |
| [`DropperTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/DropperTest.kt) | 8 | Independent picks follow the shares; a zero share never comes up; every fairness keeps the mix and cuts repeats; counters; the aid's matches, crowding, and fallback; a restart resets the counters; the first contact |
| [`SavedGameTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/SavedGameTest.kt) | 8 | A restored game equals the original, with the dropper counters, and keeps playing; the save survives JSON; every save names its version; a save without a version counts as version 1; a save without counters starts fresh counters; each version loads only its own saves; bad data is rejected |
| [`GameViewModelTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/game/GameViewModelTest.kt) | 17 | Discovery, navigation, saving and restoring a refill, the victory portrait, records, muted chains, haptic limits, sound, music modes, and drops only during play |
| [`StageLayoutTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/game/StageLayoutTest.kt) | 8 | The top bar at the top and the stage at the bottom, the growth of the stage, the tablet box of 758 dp, a wide window, the camera cutout, the drop area and the card area, the stage shape, the conversions |
| [`CatMoodTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/game/CatMoodTest.kt) | 12 | Faces, gaze, idle gestures, blink deadlines, warning eligibility, recovery, pop, and squash |
| [`EffectsTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/ui/game/EffectsTest.kt) | 8 | Anticipation, reactions to nearby impacts and landings on a stack, paused blinking, merge bursts, lion confetti, landing dust, and "z" letters |
| [`SoundSynthTest`](../app/src/test/kotlin/io/github/danilyanich/catmerge/audio/SoundSynthTest.kt) | 6 | Energy above 700 Hz, length, loudness, clipping, silent ends, repeatability, WAV header, landing pitch |

The simulations use fixed seeds.
[`TestHelpers.kt`](../app/src/test/kotlin/io/github/danilyanich/catmerge/game/TestHelpers.kt) adds
`advance` and `advanceUntil`, which run physics steps without a screen.

The debug build includes a [pixel check for every expression](#12-everyday-tasks).
The previews, the layout renders, and manual checks on a device cover the screen.

### Frame times and memory

Open the game on the target device. Run [profile-frames.py](../scripts/profile-frames.py)
with the device's adb serial. Play during the recording. Use `--debug` for Cat Merge (dev).

```sh
python3 scripts/profile-frames.py emulator-5556 --seconds 15
```

The script resets the frame counters for the running game. It samples `dumpsys gfxinfo`
twice a second because Android keeps only a short history. It counts each completed frame
once. Compare the sample count with the rendered count to check coverage.

`DrawStart` to `SyncQueued` measures the drawing work on the UI thread. `Vsync` to
`SyncQueued` also includes input, animation and layout. Android counts missed deadlines
and slow bitmap uploads over the whole recording. A short draw can still miss a deadline
if the GPU finishes late. The memory figures are snapshots at the end. Total PSS includes
the app's share of shared pages. Android reports the GPU cache separately.

**Release comparison with [1.4](https://github.com/danilyanich/cat-merge/releases/tag/v1.4).**
One API 35 emulator used two CPU cores, 1,536 MiB of RAM, host graphics, and a 60 Hz
display. The phone used 720 × 1280 pixels at 320 dpi. The tablet used 1600 × 2560 pixels
at 272 dpi. These measurements compare builds on the same emulator. A physical phone
can have different CPU and GPU speeds.

| Measurement | Phone 1.4 | Phone with layers | Tablet 1.4 | Tablet with layers |
|---|---:|---:|---:|---:|
| Launch after clearing app data, median (ms) | 887 | 338 | 1,073 | 373 |
| Open the gallery immediately, slowest draw (ms) | 933.88 | 4.69 | 1,597.43 | 14.38 |
| Start play immediately, slowest draw (ms) | 190.22 | 6.63 | 428.04 | 13.01 |
| Pet the menu cat, slowest draw (ms) | 14.96 | 0.79 | 30.13 | 0.48 |
| Open a saved pile, slowest draw (ms) | 333.80 | 14.13 | 810.63 | 29.55 |
| 16 drops, draw p95 (ms) | 0.43 | 0.36 | 0.58 | 0.35 |
| 16 drops, draw p99 (ms) | 4.47 | 1.13 | 6.25 | 0.91 |
| 16 drops, slowest draw (ms) | 23.80 | 4.10 | 28.12 | 7.14 |
| 16 drops, longest UI work before sync (ms) | 25.57 | 6.26 | 31.68 | 9.50 |
| 16 drops, missed deadlines / rendered frames | 1 / 689 | 1 / 689 | 2 / 688 | 1 / 690 |
| PSS after 16 drops (MiB) | 66.4 | 67.2 | 94.8 | 73.6 |
| Native heap after 16 drops (MiB) | 22.4 | 18.6 | 51.1 | 31.1 |
| GPU cache after 16 drops (MiB) | 9.2 | 10.5 | 42.1 | 28.4 |
| PSS on immediate gallery visits (MiB) | 77.1 | 80.8 | 100.6 | 104.5 |
| GPU cache on immediate gallery visits (MiB) | 11.3 | 5.0 | 49.9 | 18.0 |

Launch times and immediate visits use the median of three trials. Each visit contributes
its longest draw. The frame recordings used 16 taps at 660 ms intervals. Each recording
captured all but one frame. Android counted zero slow bitmap uploads during the four
recordings. With the new layers, the UI queued each of the two late frames within 1.2 ms.
The GPU finished 0.24 ms late on the phone and 0.50 ms late on the tablet. A separate
16-drop run on each build supplied the memory snapshots.

Opening a screen can still miss a deadline. For example, on a return to the tablet gallery,
11 of 12 frames reached the sync queue within 5 ms, but all 12 finished late. The longest
delay past the deadline fell from 233.76 ms to 13.08 ms. The gallery updates individual
tiles as the worker finishes them.

**Repeated visits on the phone.** Each build made six trips from the menu to the locked
gallery, back to the menu, into play and home again. Each process kept one activity.
Median gallery PSS rose from 61.0 to 68.5 MiB. The native heap rose from 21.3 to 28.1 MiB.
The GPU cache fell from 18.7 to 14.7 MiB. The new build used 71.1 MiB PSS on the first
gallery visit and 68.1 MiB on the sixth. Its six stage visits used 62.8–64.3 MiB PSS.

**Stress test.** A separate phone test used debug builds with an 81-cat saved pile.
Over five seconds of play, missed deadlines fell from 43 of 263 frames to 2 of 303 frames.
Android kept timings for the last 119 completed frames of each run. In that sample,
the 95th percentile of UI work fell from 19.36 to 4.22 ms.

The signed APK in this comparison grew from 1,509,460 to 1,876,401 bytes.
The compressed artwork accounts for 350,450 bytes of the increase.

## 12. Everyday tasks

Run every command in the repository folder.

**Check everything before a release:**

```sh
./gradlew testDebugUnitTest lintDebug assembleRelease
```

The reports go to `app/build/reports/`.

**Run one test suite:**

```sh
./gradlew testDebugUnitTest --tests "io.github.danilyanich.catmerge.game.GameEngineTest"
```

**Install and start the test build:**

```sh
adb devices
./gradlew installDebug
adb shell am start -W -n io.github.danilyanich.catmerge.debug/io.github.danilyanich.catmerge.MainActivity
```

**Install and start the real game:**

```sh
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell am start -W -n io.github.danilyanich.catmerge/io.github.danilyanich.catmerge.MainActivity
```

`adb install -r` replaces the app but keeps the best score and the save. Run these steps one after
another, never in parallel. A local install does not need a new `versionCode`, but every public
release does (see the next task). [`README.md`](../README.md) lists the required tools.

**Publish a release on GitHub:**

A GitHub release lets people install and update the game directly, with Komi Store, or with
Obtainium. Android refuses an update with a lower `versionCode`, and every update must carry the
release key.

1. Raise `versionCode` by one, and set the new `versionName`
   ([app/build.gradle.kts](../app/build.gradle.kts)). Commit the change, and push the commit.
2. Build from the committed state:

   ```sh
   ./gradlew clean
   ./gradlew testDebugUnitTest lintDebug assembleRelease
   ```

3. Check the signature. The SHA-256 digest must match the fingerprint in
   [`README.md`](../README.md#signing-certificate).

   ```sh
   "$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```

4. Tag the commit, and push the tag. The example uses version 1.1:

   ```sh
   git tag -a v1.1 -m "Cat Merge 1.1"
   git push origin v1.1
   ```

5. Copy the APK under a name with the version, and write the release notes into
   `build/release/notes-1.1.md`. Then create the release:

   ```sh
   mkdir -p build/release
   cp app/build/outputs/apk/release/app-release.apk build/release/cat-merge-1.1.apk
   gh release create v1.1 build/release/cat-merge-1.1.apk --verify-tag --title "Cat Merge 1.1" --notes-file build/release/notes-1.1.md
   ```

The release must be neither a draft nor a pre-release. Komi Store lists only published releases,
and Obtainium skips pre-releases by default. `--verify-tag` stops the command if the tag is not on
GitHub yet.

**Rebuild the first-frame layers after a change to the drawings, expressions, or layer order:**

The debug APK contains [PrintCats](../app/src/debug/kotlin/io/github/danilyanich/catmerge/ui/art/PrintCats.kt).
It uses the same Android canvas, grain, and path effects as the game. The encoder needs API 30
or later. The following example uses an API 35 emulator. Set `serial` to the emulator's serial.

```sh
serial=emulator-5556
./gradlew :app:assembleDebug
adb -s "$serial" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$serial" shell am instrument -w io.github.danilyanich.catmerge.debug/io.github.danilyanich.catmerge.ui.art.PrintCats
adb -s "$serial" exec-out run-as io.github.danilyanich.catmerge.debug cat cache/cats.bin > build/cats.bin
cmp build/cats.bin app/src/main/assets/cats.bin
```

The generator reads the result back and compares all 88 expressions pixel by pixel with
the source drawings. The `cmp` command checks the pack in the project. If the art changed, then
copy the new file with `cp build/cats.bin app/src/main/assets/cats.bin` and rebuild the APK.
Keep the pack and its source changes together. The game reads the pack on Android 8 and later.

**Review the drawings and animations:**

```sh
python3 scripts/render-art.py
open build/previews/index.html
```

Tap a portrait to see its reaction. The triangle plays all 11 reactions together.
The [script](../scripts/render-art.py) renders the lineup at game proportions, an equal-size
grid, all 88 expressions, and a study with full-length strokes. The motion sheet has 16 frames
at 40 ms per frame and a resting pose for each cat. It uses the same poses as the menu and gallery.

If `docs/drawings/` contains all four local `20261231_<time>~2.jpg` sheets from the
[drawing plan](PLAN-DRAWINGS.md), then the script also uses ffmpeg to make `cat-comparison.png`.
Each row shows the original on the left and the study on the right. The showcase lives in
`build/previews/`. The layout viewer has its own renders and index.

**Listen to the meows, or change a cut:**

```sh
python3 scripts/render-art.py
python3 scripts/render-meows.py
open build/previews/meows.html
```

The page plays the 12 meows from the smallest kitten to the lion, with each cat's petting
animation. "Match volume" plays each clip at the loudness of the game. The
[script](../scripts/render-meows.py) reads the four local recordings in `docs/meows/`, and `MEOWS`
in the script lists the cut points. After a change to a cut, check the page again, write the game
clips, and rebuild the APK:

```sh
python3 scripts/render-meows.py --game
./gradlew assembleDebug
```

The clips replace the files in [`app/src/main/res/raw/`](../app/src/main/res/raw/).

**Render individual previews to PNG files:**

```sh
android preview list :app
android preview render --fqn=io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatGalleryPreview --output=build/previews :app
```

| Preview | Shows |
|---|---|
| `io.github.danilyanich.catmerge.ui.menu.MenuScreenKt.MenuPreview` | The menu with a new discovery |
| `io.github.danilyanich.catmerge.ui.gallery.GalleryScreenKt.GalleryPreview` | The gallery with seven unlocked cats |
| `io.github.danilyanich.catmerge.ui.game.GameScreenPreviewsKt.GameScreenPreview` | The game on the tablet |
| `io.github.danilyanich.catmerge.ui.game.GameScreenPreviewsKt.PausedPreview` | The pause card |
| `io.github.danilyanich.catmerge.ui.game.GameScreenPreviewsKt.GameOverPreview` | The game-over card with a new best score |
| `io.github.danilyanich.catmerge.ui.game.GameScreenPreviewsKt.GameScreenWarningPreview` | The warning and a merge burst |
| `io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatGalleryPreview` | Every cat with every face |
| `io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatGridPreview` | Equal-size portraits |
| `io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatStudyPreview` | The full strokes from the sheets |
| `io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatMotionPreview` | The frames of each petting reaction |
| `io.github.danilyanich.catmerge.ui.art.CatGalleryKt.CatLineupPreview` | Every cat at its true relative size |
| `io.github.danilyanich.catmerge.ui.art.LauncherIconPreviewKt.LauncherIconPreview` | The launcher icon under round and square masks |
| `io.github.danilyanich.catmerge.ui.LayoutPreviewsKt.LayoutMenu` and the other `Layout` functions | Every screen at every size (see the next task) |

**Render every screen at every size:**

```sh
python3 scripts/render-layouts.py
```

The script renders the previews in
[`LayoutPreviews.kt`](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/LayoutPreviews.kt):
27 scenes at 7 portrait sizes, for 189 pictures and component trees:

- The menu, its entrance and cushion compression, the gallery, and all eight expressions.
  The entrance and cushion scenes show the latest discovery on the gallery button.
- Play, the refill jump, anticipation, a full box with a warning, recovery, a chain, and the
  celebration when two lions leave the box.
- Pause with and without a round, plus a frame of the pause transition.
- Game over with and without a new record, a frame of the transition, and the victory portrait.
  The pile sleeps and the dropper is empty. The two intermediate scenes precede the buttons.
- Four scenes at twice the normal font size: pause and game over with 6-digit scores, the menu
  with a 6-digit record, and the gallery with 3-digit counts.
- Four studies: the buttons at rest and pressed, handwriting and floating points, five poses
  of each petting reaction, and the regular and themed launcher icons under two masks.

| Size | dp | Pixels per dp |
|---|---|---|
| Small phone | 320 × 568 | 2 |
| Compact phone | 360 × 640 | 2 |
| Galaxy S25 | 360 × 780 | 3, like the phone; a camera hole at the top keeps about 33 dp free |
| Large phone | 412 × 915 | 2 |
| Small tablet | 600 × 960 | 2 |
| Foldable | 750 × 832 | 2 |
| Idea Tab Plus | 941 × 1506 | 1.75; the renderer knows only standard densities, and the tablet's 1.7 is none |

Each preview shows a fixed frame. The portrait eyes and the rays behind a new record stay still
so that two renders can be compared. The renderer leaves the camera hole of the S25 out of the
picture, but it reports the hole to the layout, like the real phone.

The renders of each commit go into their own folder in `captures/layouts/`. The folder name holds
the short hash and the subject of the commit, for example
`75a750e-build-release-raise-the-version-to-1.1/`. If the working tree has uncommitted changes, then
the folder name ends with `-dirty`, and the next such render replaces that folder.
Git ignores `captures/` ([.gitignore](../.gitignore)). The folder survives
`./gradlew clean`.

Every render also saves its component tree into the `trees/` folder of the render: every
composable with its bounds in pixels, its modifiers, and its text. The script checks these rules on
every tree:

| Rule | Why |
|---|---|
| Every node with a `clickable` modifier is at least 48 × 48 dp, except a node that covers the whole screen | Compose Foundation adds no minimum touch area, so the button size is the touch area |
| Every `RoundIconButton` is round within 1 dp | A squeezed button means that its row has too little room |
| Every `RoundIconButton` lies inside the screen and overlaps no other `RoundIconButton` | A hidden or covered button cannot take a touch |
| Every size of a screen shows as many `RoundIconButton`s as the size that shows the most | A button that gets no room at all vanishes from the tree |
| Every `Card` keeps 12 dp from every screen edge and stays below the `Hud` | The cards must not hide the score |

The script prints every broken rule and then ends with exit code 1. The checks know the composables
by name, so a renamed `RoundIconButton`, `Card`, or `Hud` needs the same new name in
[`render-layouts.py`](../scripts/render-layouts.py).

Open [`scripts/layouts.html`](../scripts/layouts.html) in a browser. It needs no server. The page
reads `captures/layouts/index.js`, which the script writes, so the page does not change with the
renders:

| Tab | Rows | Columns |
|---|---|---|
| By revision | The screens of one revision | The sizes |
| By screen | The revisions | The sizes |
| By size | The revisions | The screens |
| Compare | The screens that both revisions share at the selected size | The two newest visible revisions, older on the left |

- The orientation filter, the scale (true size or one box for every picture), and the zoom change
  the grid. The revision menu hides revisions. In **Compare**, select a size and use the left
  and right arrow keys on an open picture to switch between the two revisions.
- A click on a row head or a column head opens the tab of that row or column.
- A click on a picture shows it at full size. The arrow keys move through the grid, so in the
  screen and size tabs, the up and down arrows flip between revisions. Space shows one picture pixel
  per screen pixel.
- The address keeps the view, so a reload or a bookmark shows the same grid.

`python3 scripts/render-layouts.py --index` only rebuilds the index, for example after you delete a
folder in `captures/layouts/`.

To add a screen, add a function with the `@LayoutSizes` annotation to `LayoutPreviews.kt`. Its name
must start with `Layout`. To add a size, add a `@Preview` to `LayoutSizes`. Its name must end with
the size in dp, like `Galaxy S25 360x780`. The page shows new screens and sizes without changes.

**Update the screenshots in the README.** Render the layouts, and then scale the three tablet renders
of the commit to 600 pixels wide. `<folder>` is the folder of the commit in `captures/layouts/`:

```sh
python3 scripts/render-layouts.py
sips --resampleWidth 600 captures/layouts/<folder>/game--941x1506.png --out docs/screenshots/game.png
sips --resampleWidth 600 captures/layouts/<folder>/menu--941x1506.png --out docs/screenshots/menu.png
sips --resampleWidth 600 captures/layouts/<folder>/gallery--941x1506.png --out docs/screenshots/gallery.png
```

**Look at the tablet:**

```sh
adb exec-out screencap -p > ~/Desktop/cat-merge.png
adb logcat -d -b crash -t 50
adb shell dumpsys gfxinfo io.github.danilyanich.catmerge
```

The first command saves a screenshot. The second shows recent crashes. The third shows frame times
and janky frames.

**Check the release signature and the APK:**

```sh
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify --print-certs app/build/outputs/apk/release/app-release.apk
android analyze app/build/outputs/apk/release/app-release.apk
```

**Remove the test build from the tablet:**

```sh
adb uninstall io.github.danilyanich.catmerge.debug
```

**Erase the data of the real game.** This command deletes the best score and the save:

```sh
adb shell pm clear io.github.danilyanich.catmerge
```

**Commit a change.** The project uses scoped commits in the form `type(scope): subject`, for example
`fix(game): ...` or `feat(art): ...`.

## 13. Tuning guide

`./gradlew testDebugUnitTest --tests "*BalanceReport*" -Pbalance=200` writes
`app/build/reports/balance.md`. Each strategy plays the same 200 seeds with one drop per second.
RandomAim picks a random position. HalfMatch tries a direct match half the time and otherwise
aims randomly. Planner prefers direct matches, then the lowest first contact. The strategies
use the actual engine. They do not model an individual child. The normal suite checks that
serial and parallel runs agree and skips the full report. This report uses the default
`GameConfig`, so it includes the game's dropper.

`./gradlew testDebugUnitTest --tests "*BalanceReport*" -Pdropper=400` writes
`app/build/reports/dropper.md`. It compares the dropper of the game with other settings of
`fairness` and `aid`: the dropper before the two layers (independent picks, no aid), each layer
alone, the game default, a strong aid of 100 %, and a stress test with an aid of 300 %. Every bot
plays 400 rounds per setting, and 100 in the stress test. For every bot, the report shows two tables:

- the round length with a paired difference against the dropper before the two layers, the longest
  round, the endless rounds, and the shares of rounds with the cat with red swirls, a tiger, or a lion;
- the repeats, the runs of big cats, the gaps without a yellow kitten, and the mix of the cats.

The report fails if a round of a real setting reaches 1000 drops. Each report sends all of its
rounds to one pool with a thread per processor core, and the bots with the longest rounds start
first. The dropper report with 400 rounds takes about 20 minutes on the Mac.

| Wish | Value | Place |
|---|---|---|
| A gentler game over | `warningSeconds` (3) and `warningDelaySeconds` (0.4) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| More room above the pile | `dangerLineY` (11.5); the rim is at 12.5 | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| Easier merges | More weight for small cats in `spawnWeights` (now 30, 25, 20, 15, 10) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| More or less help from the dropper | `aid` (now 0.5); 0 is off, 1 is strong | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| A more even or a more random order | `fairness` (now 1); 0 picks independently, 2 is very regular | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| A faster pace | Lower `dropCooldownSeconds` (now 0.5) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| Floatier falls | Lower `gravity` (now 40) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| Bouncier cats | Higher `restitution` (now 0.15) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| More slippery cats | Lower `friction` (now 0.4) | [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| Different cat sizes | The radii | [CatTier.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/CatTier.kt) |
| Different points | The formula, and the lion bonus | [CatTier.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/CatTier.kt), [GameConfig.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/GameConfig.kt) |
| Different colors or patterns | The drawing for that level | [The cats](#the-cats) |
| Different face timings | `HAPPY_SECONDS`, `SLEEP_AFTER_SECONDS` | [CatMood.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/ui/game/CatMood.kt) |
| Different volumes or pitches | The calls in `onEvent` | [SoundDirector.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundDirector.kt) |
| Different synthesized sounds | `SoundSynth.render`, then reinstall | [SoundSynth.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundSynth.kt), [SoundCache.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundCache.kt) |

Rules for safe tuning:

- `GameConfig` checks its values at start. If a check fails, then the app stops at start with a
  clear message.
- If you change the radii, then keep each level bigger than the level below it, and keep two lions
  narrower than the box. `CatTierTest` checks both rules.
- If you change the radii or the size of the box, then also raise `CURRENT_VERSION`. Otherwise an
  old saved pile loads into the new sizes, and its cats overlap
  ([section 15](#15-changing-the-save-format)).
- Some tests expect the default values, so run the tests after every change.
- Play a few rounds on the tablet after each change. The numbers alone do not show how the game
  feels.

## 14. Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `adb devices` lists no device, or shows "unauthorized" | A cable problem, or USB debugging is not allowed yet | Reconnect, then accept the prompt on the tablet |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app is signed with a different key | Use the backed-up key. Otherwise uninstall first, which deletes the data |
| Only `app-release-unsigned.apk` appears | `keystore.properties` is missing | Copy both key files back into the repository |
| `INSTALL_FAILED_VERSION_DOWNGRADE` | The new APK has a lower `versionCode` | Raise `versionCode` |
| AAPT error "resource mipmap/ic_launcher not found" | Stale build state, for example after a rename | Run `./gradlew clean`, then build again |
| No sound | The media volume is low, or the sound button is off | Use the volume buttons during play, and check the button on the pause card |
| The pause card shows after returning to the game | This is on purpose | Tap the play button |
| Two cat icons on the tablet | The test build is installed | Uninstall the test build |

## 15. Changing the save format

Every save names the version of its format
([SavedGame.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/SavedGame.kt)).
The app loads only the saves of its own version, `CURRENT_VERSION`
([SavedGame.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/game/SavedGame.kt)).
For every other save, `decodeSavedGame` returns null, and a fresh game starts
([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt)).

Raise `CURRENT_VERSION` by one if old saves no longer fit the code. Three examples:

- A field of `SavedGame` or `SavedCat` changes its meaning.
- The box changes its size.
- The cats change their sizes.

If the tablet holds a saved game during such an update, then that game starts fresh once. The best
score, the collection, and both sound settings stay, because they live outside the save.

Two kinds of change need no raise. If a new field has a default value, then an old save gets that
default. If a field disappears, then the decoder ignores it in old saves.

Two details make the version check reliable:

- By default, kotlinx.serialization does not write a field whose value equals its default value.
  The setting `encodeDefaults = true` makes every save write its version
  ([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt)).
- The saves of the first builds carry no version field. The decoder counts a missing version as
  version 1
  ([GameStore.kt](../app/src/main/kotlin/io/github/danilyanich/catmerge/data/GameStore.kt)).
  So a later version rejects these old saves too.

`SavedGameTest` checks these rules: every save names its version, a save without a version counts as
version 1, and each version loads only its own saves.

## 16. Glossary

| Term | Meaning |
|---|---|
| World unit | The game's length unit; the box is 10 units wide |
| Level, tier | One of the 11 cat sizes; the code calls it `CatTier` |
| Step | One physics update of 1/180 second |
| Accumulator | Real time that is waiting to be used by the next step |
| Interpolation | Drawing a cat between its last two step positions |
| Event | A record of something that happened, for example `Merged` |
| Sprite | The cached layers of one drawing at one size |
| HUD | The top bar: the score, the best score, the next cat, and the pause button |
| Scrim | The dark layer behind a card; it blocks every touch |
| Seed | The starting value for the random numbers |
| R8 | The tool that shrinks and optimizes the release code |
| Keystore | The file that holds the private release key |
| Application ID | The unique name of an app on Android |
| `adb` | The command-line tool that talks to the tablet |
| SoundPool | The Android API for short sound effects |
