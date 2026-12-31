# Cat Merge — the child's drawings

The eleven drawings become the main artwork. The resting pose of each cat should look like
the child's drawing. The cat keeps that character when it moves. The player sees the same
cat in the box, the dropper, the next bubble, the menu, the gallery and the victory portrait.

## Order

The four reference photos are in `docs/drawings/`. The numbers below are the times in the
file names. The level numbers still identify the same game and save slots.

| Level | Drawing | Sheet and position |
|---|---|---|
| 1 | Yellow kitten with eyelashes | 185416, upper left |
| 2 | Pink and white kitten | 185416, lower right |
| 3 | Lavender kitten | 185416, lower left |
| 4 | Green-eyed ginger tabby | 185459, lower middle |
| 5 | Golden cat with blue triangles | 185459, lower right |
| 6 | Blue cat with a brown chest | 185511, right |
| 7 | Calico | 185416, upper right |
| 8 | Red cat with a yellow curl | 185511, left |
| 9 | Yellow cat with red swirls | 185459, upper right |
| 10 | Tiger | 185459, lower left |
| 11 | Lion | 185434 |

## Implementation

1. Make reusable Kotlin drawing tools for colored pencil, graphite and crayon. Keep the
   tools independent of cats. A later project can use them for the rest of the interface.
2. Trace the contours, color boundaries and individual marks of all eleven cats. Use the
   photos as references. Preserve the uneven ears, eye spacing, lashes, mouths, pencil
   pressure, stroke directions, paper gaps and loose marks beyond the outline.
3. Give each drawing its own moving ears, eyes and mouth. Derive all eight expressions from
   the original face. Keep the existing glances, petting gestures, squash and rotation.
4. Cache the textured artwork at its display size. Keep grain fixed to the drawing during
   motion. Use the same drawing for the gallery silhouette. Fit the artwork around the
   existing collision circle. Preserve physics, scores, progression, voices and saves.
5. Render a showcase under `build/previews/` with an equal-size grid, a lineup at game
   proportions, every expression and a comparison with the originals. The first visual
   review covers **all eleven** drawings together.
6. Check the pictures at phone and tablet sizes, including the smallest bubble, a crowded
   box, the menu and the victory card. Check the layout matrix, deterministic rendering,
   tests, lint, release assembly and performance with a full box.

## Review

Run `python3 scripts/render-art.py` and open `build/previews/index.html`. Tap a cat to
see its reaction. The triangle plays all eleven reactions together. The lineup shows
the relative sizes in the game. The grid gives each face the same space.

The comparison shows the original on the left and the Kotlin drawing on the right.
The [drawing study](MANUAL.md#the-cats) keeps the long marks at their full length.
During play, the longest marks end closer to the body. The ears and loose strokes
pass behind the other faces. The box hides the parts behind its sides and floor.

## Verification results

- All 126 regular JVM tests passed. Lint found no issues. Both debug and release
  builds succeeded. The release APK contains no reference photographs.
- The showcase includes all 11 comparisons and 88 expressions. WebKit checks at
  widths of 360 and 1,200 pixels covered every reaction, all 16 frames per reaction,
  repeated taps, simultaneous playback and the return to rest.
- All 154 layout checks passed for 22 scenes at seven portrait sizes, including the
  Galaxy S25 and Idea Tab Plus layouts. A second render produced 154 byte-identical
  PNGs. At every size, the sampled pixels along the sides and floor matched across
  three different piles, including the crowded warning scene.
- On the API 35 tablet emulator at 1,600 × 2,560 pixels, the release build reached
  9,920 points. With the pile near the yarn, Android reported no missed frame deadlines
  in 603 idle frames or in 621 frames during 16 drops. An earlier run missed two
  deadlines in 645 frames during 16 drops and none in 604 idle frames.
- The debug build restored a version-1 round at 24,380 points. The yarn warning
  appeared. The victory card showed the lion. The game saved the new record and
  cleared the finished round. The gallery cleared the discovery dot. Every portrait
  reacted to a tap or stroke. All 11 counts stayed the same.

The new drawings still need a visual review on the physical devices.
