# Cat Merge 1.4 — hand-drawn interface

The eleven approved cats set the style. The pink kitten and the calico leave a lot of paper
visible. The ginger has long strokes that cross the contour. The blue cat has dense crayon
marks. Use the first technique for the room, the second for the cardboard and cushion, and
the third for the controls. The cats should draw attention first.

## Completed tasks

1. Capture the 22 scenes of `v1.3` at the seven portrait sizes. Keep this revision in the
   [layout gallery](../scripts/layouts.html) for comparison.
2. Reuse `PencilSketch` for the paper, borders, shading, and cached prints. Draw the picture
   controls, the crown, the digits 0–9, and both signs. Keep the hit areas and number semantics.
3. Draw the room, cushion, box, yarn, aiming guide, and next-cat bubble. Fit the two inner edges
   and the floor to `StageLayout`. Move the pigment with each animated piece.
4. Draw the collection sheets, locked silhouettes, count patches, pause and result cards,
   celebration rays, and effects. Adapt the ginger drawing to the adaptive launcher masks.
5. Add studies and motion previews to the existing gallery. Compare the phone and tablet with
   `v1.3`. Check the compact layouts, the large numbers, every button state, and the warning.
   Render twice and compare the PNGs. Run the JVM tests, lint, and both builds.

## Constraints

Every game screen uses pictures and numbers in portrait orientation. Each button keeps a
touch target of at least 48 dp. A score stays on one line. The paper grain stays still.
The cats keep their approved paths, proportions, expressions, and reactions. The game keeps
its scoring, timing, physics, dropper, audio, collection keys, and version 1 saves.

The layout gallery reads the scenes and sizes from `LayoutPreviews.kt`. The capture folders
and their index stay under `captures/layouts/`. The HTML viewer stays independent of the art.

## Visual review

Open the [layout gallery](../scripts/layouts.html). **By revision** shows all 27 scenes.
**Compare** shows the two newest visible revisions. Select **Galaxy S25 360×780** or
**Idea Tab Plus 941×1506** and open a picture. The left and right arrow keys switch
between the two versions of that picture.

The gallery stores previews locally. To reproduce this comparison, run
`python3 scripts/render-layouts.py` on a clean `v1.3` checkout. Switch to `v1.4` in the
same checkout and run the command again. The [manual](MANUAL.md#12-everyday-tasks)
describes the layout checks and viewer.

## Verification results

- All 126 regular JVM tests passed. The suite skipped two optional balance reports.
  Lint found no issues. Both debug and release builds succeeded.
- Both renders passed all 189 layout checks: 27 scenes at seven portrait sizes. Every PNG
  had the same SHA-256 hash in both runs. The smallest button measured 56 dp. At every
  size, the pixels outside the inner walls and below the floor matched across three piles,
  including the warning scene.
- The 154 previews that both versions share kept the same top bar bounds, 462 numeric labels,
  and 154 gallery portrait positions and sizes. Across all seven sizes, the pixel differences
  for all 88 expressions stayed within the change in paper tint.
- WebKit at 360 and 1,200 pixels showed all 22 original scenes side by side with their new
  versions. The five new scenes show the controls, handwriting, petting reactions, lion
  celebration, and launcher masks. The filters, arrow keys, and full-size viewer worked.
  The comparison headings fit at 10%, 30%, and 100% zoom in both scale modes.
- The debug build restored a version 1 save at 24,380 points. Two merges cleared the warning.
  The pause save held 24,630 points. In a separate round, the game ignored an early replay tap,
  kept the 24,380-point record, and cleared the completed save. All 11 portraits reacted to
  taps or strokes. The gallery kept every count.

### Tablet emulator

The API 35 emulator ran at 1,600 × 2,560 pixels and 272 dpi. The release build started
cold in 615 ms. It restored a crowded box at 5,980 points. After 16 drops, the score
was 6,740. Android reported one missed deadline in 604 idle frames and two in 634 frames
during the drops. The crash and application-not-responding logs had no Cat Merge entries.

The table gives the longest draw in each transition in one run per build. The measurement
uses `DrawStart` to `SyncQueued` in `dumpsys gfxinfo ... framestats`. Each run used the
same saved round. The menu had time to prepare the cats before the first tap.

| Transition | `v1.3` | First redesign | With cached prints |
|---|---:|---:|---:|
| Open the gallery | 1,407 ms | 1,692 ms | 200 ms |
| Return to the menu | 204 ms | 495 ms | 42 ms |
| Open the saved round | 779 ms | 977 ms | 152 ms |
| Pause | 1 ms | 246 ms | 32 ms |
| Resume | 2 ms | 35 ms | 1 ms |
| Pause again | 1 ms | 249 ms | 20 ms |

The game now prepares the cats and pause controls on background workers. The textured
pause card still takes longer to draw than the flat card in `v1.3`.
