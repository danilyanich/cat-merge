# Credits

## Cat drawings

The child who plays Cat Merge drew all 11 cats on paper. The [drawing plan](docs/PLAN-DRAWINGS.md)
shows where each cat appears on the four sheets.

## Sounds

The 12 meows are original recordings of children imitating cats. Each source contains three
calls. The smallest kitten has the highest voice. The lion has the lowest voice.

| Local source in `docs/meows/` | First call | Second call | Third call |
|---|---|---|---|
| `meaw-da-1.m4a` | Blue | Yellow kitten | Lion |
| `meaw-da-2.m4a` | Pink kitten | Golden (stroke) | Calico |
| `meaw-dz-1.m4a` | Ginger | Red | Swirl |
| `meaw-dz-2.m4a` | Golden | Lavender kitten | Tiger |

[The preparation script](scripts/render-meows.py) lists the cut points and median pitches.
It uses ffmpeg to trim each call, fade the first 10 ms and last 60 ms, and match the loudness
to −19 LUFS with a constant gain. The preview and the game use the same cuts and gains.
`python3 scripts/render-meows.py --game` writes 48 kHz mono AAC clips to
[`app/src/main/res/raw/`](app/src/main/res/raw/). Android builds use these clips directly.

The game synthesizes the other effects, including the purrs, pops, and chimes
([SoundSynth.kt](app/src/main/kotlin/io/github/danilyanich/catmerge/audio/SoundSynth.kt)).

## Code

- [JBox2D](https://github.com/jbox2d/jbox2d), a Java port of Box2D, under the BSD 2-Clause license.
- Android Jetpack libraries under the Apache License 2.0.
