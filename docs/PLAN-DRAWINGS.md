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
