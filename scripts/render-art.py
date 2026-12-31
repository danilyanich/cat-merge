#!/usr/bin/env python3
"""Render the production painter and compare its resting poses with the four local sheets."""

import subprocess
import tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/previews'
OWNER = 'io.github.danilyanich.catmerge.ui.art.CatGalleryKt'
PREVIEWS = ('Grid', 'Lineup', 'Gallery', 'Study', 'Motion')

# Sheet time, coordinate width, and crops in sheet coordinates. Each crop is a square with the
# center of the face at (cx, cy) in the corresponding study cell. Trim away adjacent pictures.
# Level: (sheet, width, x, y, radius, cx, cy, relative radius, (left, top, right, bottom))
STUDIES = [
    ('185416', 1320, 426, 334, 157, .50, .54, .31, (218,  89, 625, 533)),
    ('185416', 1320, 891, 751, 161, .50, .54, .31, (673, 519, 1104, 927)),
    ('185416', 1320, 397, 758, 162, .50, .54, .31, (188, 534, 602, 930)),
    ('185459', 1440, 754, 779, 176, .50, .54, .31, (547, 520, 977, 990)),
    ('185459', 1440, 1149, 817, 161, .50, .54, .30, (917, 562, 1389, 1012)),
    ('185511', 1300, 832, 478, 150, .50, .54, .292, (675, 217, 1082, 698)),
    ('185416', 1320, 866, 343, 161, .50, .54, .31, (648, 108, 1087, 529)),
    ('185511', 1300, 517, 525, 159, .465, .425, .20, (162, 222, 924, 916)),
    ('185459', 1440, 1034, 308, 168, .50, .48, .30, (799, 55, 1273, 562)),
    ('185459', 1440, 334, 753, 201, .50, .58, .31, (82, 398, 552, 1002)),
    ('185434', 1180, 226, 249, 188, .50, .54, .31, (34, 48, 426, 457)),
]


def compare(folder, sheets):
    """Make one side-by-side PNG. Only the reference column uses the photographs."""
    command = ['ffmpeg', '-loglevel', 'fatal', '-y', '-i', folder / 'cat-study.png']
    for photo in sheets.values():
        command.extend(['-i', photo])
    filters = []
    rows = []
    side = 640
    for i, (sheet, width, x, y, radius, cx, cy, size, crop) in enumerate(STUDIES):
        source = list(sheets).index(sheet) + 1
        left, top, right, bottom = crop
        zoom = side * size / radius
        w, h = round((right - left) * zoom), round((bottom - top) * zoom)
        dx, dy = round(side * cx + (left - x) * zoom), round(side * cy + (top - y) * zoom)
        region = ':'.join(str(round(v * 4000 / width)) for v in (right - left, bottom - top, left, top))
        filters.append(f'[{source}:v]crop={region},scale={w}:{h},format=rgb24,setsar=1,'
                       f'pad={side}:{side}:{dx}:{dy}:color=0xfcebd5[photo{i}]')
        # The last three cells sit half a cell to the right.
        col = (i % 4) + (0.5 if i >= 8 else 0)
        filters.append(f'[0:v]crop=iw/4:ih/3:iw*{col}/4:ih*{i // 4}/3,scale={side}:{side},'
                       f'format=rgb24,setsar=1[art{i}]')
        filters.append(f'[photo{i}][art{i}]hstack[row{i}]')
        rows.append(f'[row{i}]')
    filters.append(''.join(rows) + f'vstack=inputs={len(rows)}')
    subprocess.run([*command, '-filter_complex', ';'.join(filters), '-frames:v', '1',
                    folder / 'cat-comparison.png'], check=True)


def showcase(folder):
    """The last column of the motion sheet is the resting frame. Play the other 16 on a tap."""
    def picture(key):
        return f'<a id="{key}" href="cat-{key}.png"><img src="cat-{key}.png" alt="{key}"></a>'

    portraits = '\n'.join(f'<button class="cat" style="background-position-y:{i * 10}%" '
                          f'aria-label="Pet cat {i + 1}"></button>' for i in range(len(STUDIES)))
    comparison = picture('comparison') if (folder / 'cat-comparison.png').is_file() else ''
    (folder / 'index.html').write_text(f"""<!doctype html>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Cat Merge</title>
<style>
body {{ margin: auto; max-width: 1280px; background: #fcebd5 }}
img {{ display: block; width: 100%; margin-bottom: 2rem }}
#motion {{ display: grid; grid-template-columns: repeat(4, 1fr); margin: 0 auto 2rem; max-width: 960px }}
button {{ border: 0; padding: 0; cursor: pointer; background: transparent; color: #966343 }}
.cat {{ aspect-ratio: 8/9; background: url(cat-motion.png) 100% 0 / 1700% 1100% no-repeat }}
@media (max-width: 640px) {{ #motion {{ grid-template-columns: repeat(3, 1fr) }} }}
</style>
<section id="motion">
{portraits}
<button id="play" aria-label="Play all reactions">
  <svg width="48" height="48" viewBox="0 0 48 48" fill="currentColor">
    <circle cx="24" cy="24" r="22"/><path d="M18 12L37 24L18 36Z" fill="#fff"/>
  </svg>
</button>
</section>
{picture('lineup')}
{picture('grid')}
{comparison}
{picture('gallery')}
{picture('study')}
<script>
const cats = document.querySelectorAll('.cat');
function pet(cat) {{
  for (const animation of cat.getAnimations()) animation.cancel();
  cat.animate({{backgroundPositionX: ['0%', '100%']}}, {{duration: 640, easing: 'steps(16)'}});
}}
for (const cat of cats) cat.onclick = () => pet(cat);
document.querySelector('#play').onclick = () => cats.forEach(pet);
</script>
""", encoding='utf-8')


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUTPUT) as temporary:
        folder = Path(temporary)
        methods = [f'{OWNER}.Cat{name}Preview' for name in PREVIEWS]
        subprocess.run(['android', 'preview', 'render', f'--output={folder}',
                        *(f'--fqn={method}' for method in methods), ':app'], cwd=ROOT, check=True)
        for name in PREVIEWS:
            image, = folder.rglob(f'Cat{name}Preview_*.png')
            image.rename(folder / f'cat-{name.lower()}.png')

        sheets = {time: ROOT / f'docs/drawings/20261231_{time}~2.jpg' for time, *_ in STUDIES}
        if all(sheet.is_file() for sheet in sheets.values()):
            compare(folder, sheets)
        else:
            print('The photo comparison needs all four sheets in docs/drawings/.')
        showcase(folder)
        for output in folder.glob('*.*'):
            if output.is_file():
                output.replace(OUTPUT / output.name)
    print((OUTPUT / 'index.html').as_uri())


if __name__ == '__main__':
    main()
