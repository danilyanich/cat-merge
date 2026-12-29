#!/usr/bin/env python3
"""Render every screen of the game at every size, check the layout rules, and index all renders.

    python3 scripts/render-layouts.py           render the working tree, then rebuild the index
    python3 scripts/render-layouts.py --index   only rebuild the index

The screens and the sizes come from the Compose previews in LayoutPreviews.kt. The renders of a
commit go into captures/layouts/<short hash>-<subject>/. If the working tree has changes that are
not committed, the folder name ends with "-dirty", and the next such render replaces it.
captures/ stays out of Git. Open scripts/layouts.html in a browser to compare the renders.

Every render also saves its component tree, and the script checks the layout rules on that tree
(see RULES below). The script ends with exit code 1 if a picture is missing or a rule fails.
"""

import argparse
import datetime
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'app/src/main/kotlin/io/github/danilyanich/catmerge/ui/LayoutPreviews.kt'
CAPTURES = ROOT / 'captures' / 'layouts'
VIEWER = ROOT / 'scripts' / 'layouts.html'

# A preview name ends with the size in dp, for example "Galaxy S25 360x780".
SIZE_NAME = re.compile(r'^(?P<label>.+) (?P<width>\d+)x(?P<height>\d+)$')
# The grid of the viewer loads small JPEG copies with this many pixels per dp.
THUMB_DENSITY = 1
# Every revision in the index has these fields.
FIELDS = {'short', 'subject', 'date', 'dirty', 'rendered', 'scenes', 'sizes', 'shots'}

RULES = """\
- A touch target, that is a node with a clickable modifier, is at least 48 x 48 dp. A node that
  covers the whole screen, like the dimmed background of a card, does not count.
- A RoundIconButton is round: its width and its height differ by 1 dp at most.
- A RoundIconButton lies inside the screen and does not overlap another RoundIconButton.
- Every size shows as many RoundIconButtons as the size that shows the most, so no control is lost.
- A Card keeps 12 dp from every screen edge and stays below the Hud."""
MIN_TOUCH = 48
CARD_MARGIN = 12
# Rounding to whole pixels may cost this much, in dp.
SLACK = 0.5
PADDING = re.compile(r'(start|top|end|bottom|horizontal|vertical|all)=(-?[\d.]+)\.dp')


def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True, text=True).stdout.strip()


def now():
    return datetime.datetime.now().astimezone().isoformat(timespec='seconds')


def remove(path):
    if path.exists():
        shutil.rmtree(path)


def read_source():
    """Returns the screens as (id, fully qualified preview name) and the sizes, in source order."""
    text = SOURCE.read_text()
    package = re.search(r'^package ([\w.]+)', text, re.M).group(1)
    owner = f'{package}.{SOURCE.stem}Kt'
    scenes = []
    for name in re.findall(r'^internal fun (Layout[A-Z]\w*)\(', text, re.M):
        scene = re.sub(r'(?<!^)(?=[A-Z])', '-', name[len('Layout'):]).lower()
        scenes.append((scene, f'{owner}.{name}'))
    sizes = []
    for name in re.findall(r'^@Preview\(name = "([^"]+)"', text, re.M):
        match = SIZE_NAME.match(name)
        if not match:
            sys.exit(f'The preview name "{name}" must end with the size in dp, like "Phone 360x780".')
        width, height = int(match['width']), int(match['height'])
        sizes.append({'id': f'{width}x{height}', 'label': match['label'], 'width': width, 'height': height})
    if not scenes or not sizes:
        sys.exit(f'{SOURCE.relative_to(ROOT)} declares no Layout functions or no sizes.')
    return scenes, sizes


def read_revision():
    commit, short, subject, slug, date = git('log', '-1', '--format=%H%n%h%n%s%n%f%n%cI').split('\n')
    dirty = git('status', '--porcelain') != ''
    folder = f'{short}-{slug[:60].rstrip("-.")}' + ('-dirty' if dirty else '')
    branch = git('rev-parse', '--abbrev-ref', 'HEAD')
    return {'id': folder, 'commit': commit, 'short': short, 'subject': subject, 'date': date,
            'branch': branch, 'dirty': dirty}


def png_size(path):
    with open(path, 'rb') as file:
        head = file.read(24)
    if head[:8] != b'\x89PNG\r\n\x1a\n':
        sys.exit(f'{path} is not a PNG file.')
    return list(struct.unpack('>II', head[16:24]))


def render(fqns, output):
    """Renders the previews into output and returns the results of `android preview render`."""
    command = ['android', 'preview', 'render', '--format=json', '--component-tree', f'--output={output}',
               *(f'--fqn={fqn}' for fqn in fqns), ':app']
    # The build messages go to the terminal; the JSON report comes on standard output.
    result = subprocess.run(command, cwd=ROOT, stdout=subprocess.PIPE, text=True)
    start = re.search(r'^\{', result.stdout, re.M)
    report = json.loads(result.stdout[start.start():]) if start else {}
    if result.returncode != 0 or not report.get('success'):
        sys.stderr.write(result.stdout)
        sys.exit('android preview render failed.')
    return report['results']


def collect(results, scenes, sizes, staging):
    """Moves every rendered picture into staging, as <screen>--<width>x<height>.png, and its
    component tree into staging/trees/, and checks the rules of every single render."""
    scene_of = {fqn: scene for scene, fqn in scenes}
    size_of = {f'{size["label"]} {size["id"]}': size for size in sizes}
    (staging / 'trees').mkdir()
    shots = []
    for result in results:
        fqn = result['methodFqn']
        # The preview ID is "<fqn>_<preview name>_<hash>".
        name = result['previewId'][len(fqn) + 1:].rsplit('_', 1)[0]
        image = Path(result.get('imagePath', ''))
        if fqn not in scene_of or name not in size_of:
            continue
        if not image.is_file():
            print(f'No picture for {fqn} at {name}.', file=sys.stderr)
            continue
        stem = f'{scene_of[fqn]}--{size_of[name]["id"]}'
        target = staging / f'{stem}.png'
        image.rename(target)
        shot = {'scene': scene_of[fqn], 'size': size_of[name]['id'], 'image': target.name,
                'pixels': png_size(target)}
        tree = Path(result.get('componentTreePath', ''))
        if tree.is_file():
            shot['tree'] = f'trees/{stem}.json'
            tree.rename(staging / shot['tree'])
            shot['buttons'], shot['problems'] = check(json.loads((staging / shot['tree']).read_text()), size_of[name])
        else:
            shot['problems'] = ['The render has no component tree.']
        shots.append(shot)
    compare_buttons(shots)
    return shots


def walk(nodes):
    for node in nodes:
        yield node
        yield from walk(node.get('children', []))


def bounds(node, density):
    """The bounds of a node in dp, as (left, top, right, bottom). The renderer reports the area
    inside the padding of a node, so a node that draws a background adds its padding back."""
    box = node['bounds']
    left, top, right, bottom = (box[key] / density for key in ('left', 'top', 'right', 'bottom'))
    modifiers = node.get('modifiers', {})
    if 'background' in modifiers and 'padding' in modifiers:
        pad = {'start': 0.0, 'top': 0.0, 'end': 0.0, 'bottom': 0.0}
        for side, value in PADDING.findall(modifiers['padding']):
            sides = {'all': pad.keys(), 'horizontal': ('start', 'end'), 'vertical': ('top', 'bottom')}.get(side, (side,))
            for key in sides:
                pad[key] = float(value)
        left, top, right, bottom = left - pad['start'], top - pad['top'], right + pad['end'], bottom + pad['bottom']
    return left, top, right, bottom


def visible(node, density):
    """The bounds of a composable: of the first node in it that draws a background, or its own."""
    for inner in walk([node]):
        if 'background' in inner.get('modifiers', {}):
            return bounds(inner, density)
    return bounds(node, density)


def check(tree, size):
    """Checks the rules of one render. Returns the number of round buttons and the problems."""
    density = tree['width'] / size['width']
    width, height = size['width'], size['height']
    problems = []
    buttons = []
    hud = None
    cards = []
    for node in walk(tree['components']):
        left, top, right, bottom = bounds(node, density)
        w, h = right - left, bottom - top
        if w <= 0 or h <= 0:
            continue
        if node['name'] == 'RoundIconButton':
            buttons.append((left, top, right, bottom))
            if abs(w - h) > 1 + SLACK:
                problems.append(f'A round button is {w:.0f} x {h:.0f} dp, so it is not round.')
            if left < -SLACK or top < -SLACK or right > width + SLACK or bottom > height + SLACK:
                problems.append(f'A round button at {left:.0f}, {top:.0f} dp leaves the screen.')
        elif node['name'] == 'Hud':
            hud = bounds(node, density)
        elif node['name'] == 'Card':
            cards.append(visible(node, density))
        whole_screen = w >= width - 1 and h >= height - 1
        if 'clickable' in node.get('modifiers', {}) and not whole_screen and min(w, h) < MIN_TOUCH - SLACK:
            problems.append(f'A touch target is {w:.0f} x {h:.0f} dp, below {MIN_TOUCH} dp.')
    for index, a in enumerate(buttons):
        for b in buttons[index + 1:]:
            if min(a[2], b[2]) - max(a[0], b[0]) > SLACK and min(a[3], b[3]) - max(a[1], b[1]) > SLACK:
                problems.append(f'Two round buttons overlap at {max(a[0], b[0]):.0f}, {max(a[1], b[1]):.0f} dp.')
    for left, top, right, bottom in cards:
        edge = min(left, top, width - right, height - bottom)
        if edge < CARD_MARGIN - SLACK:
            problems.append(f'A card comes {edge:.0f} dp close to the screen edge, closer than {CARD_MARGIN} dp.')
        if hud and top < hud[3] - SLACK:
            problems.append(f'A card covers the top bar by {hud[3] - top:.0f} dp.')
    return len(buttons), problems


def compare_buttons(shots):
    """Adds a problem to every render that shows fewer round buttons than another size of its screen."""
    most = {}
    for shot in shots:
        most[shot['scene']] = max(most.get(shot['scene'], 0), shot.get('buttons', 0))
    for shot in shots:
        if 'buttons' in shot and shot['buttons'] < most[shot['scene']]:
            shot['problems'].append(f'The screen shows {shot["buttons"]} of {most[shot["scene"]]} round buttons.')


def report(shots):
    """Prints the problems of every render. Returns the number of renders with a problem."""
    failed = [shot for shot in shots if shot['problems']]
    for shot in sorted(failed, key=lambda shot: (shot['scene'], shot['size'])):
        print(f'{shot["scene"]} at {shot["size"]}:')
        for problem in shot['problems']:
            print(f'  {problem}')
    if failed:
        print(f'{len(failed)} of {len(shots)} renders break a layout rule:\n{RULES}')
    else:
        print(f'All {len(shots)} renders keep the layout rules.')
    return len(failed)


def add_thumbnails(shots, sizes, staging):
    """Gives every shot a JPEG copy with THUMB_DENSITY pixels per dp, which the grid of the viewer loads."""
    if not shutil.which('sips'):
        print('sips is missing, so the viewer loads the full pictures.', file=sys.stderr)
        return
    width_of = {size['id']: size['width'] * THUMB_DENSITY for size in sizes}
    (staging / 'thumbs').mkdir()

    def add(shot):
        width = width_of[shot['size']]
        full_width, full_height = shot['pixels']
        if width >= full_width:
            return
        shot['thumb'] = f'thumbs/{Path(shot["image"]).stem}.jpg'
        shot['thumbPixels'] = [width, round(full_height * width / full_width)]
        subprocess.run(['sips', '--setProperty', 'format', 'jpeg', '--setProperty', 'formatOptions', '82',
                        '--resampleWidth', str(width), str(staging / shot['image']), '--out', str(staging / shot['thumb'])],
                       check=True, capture_output=True)

    with ThreadPoolExecutor(max_workers=os.cpu_count()) as pool:
        list(pool.map(add, shots))


def replace(folder, staging):
    """Moves the new render into place. An older render of the same revision goes only afterwards."""
    old = folder.with_name(f'.{folder.name}.old')
    remove(old)
    if folder.exists():
        folder.rename(old)
    staging.rename(folder)
    remove(old)


def render_revision():
    """Renders the working tree. Returns False if some pictures are missing or break a rule."""
    started = time.monotonic()
    scenes, sizes = read_source()
    revision = read_revision()
    folder = CAPTURES / revision['id']
    staging = folder.with_name(f'.{folder.name}.new')
    raw = folder.with_name(f'.{folder.name}.raw')
    try:
        remove(staging)
        remove(raw)
        staging.mkdir(parents=True)
        print(f'Rendering {len(scenes)} screens at {len(sizes)} sizes for {revision["id"]} ...', flush=True)
        shots = collect(render([fqn for _, fqn in scenes], raw), scenes, sizes, staging)
        add_thumbnails(shots, sizes, staging)
        revision.update(rendered=now(), scenes=[scene for scene, _ in scenes], sizes=sizes, shots=shots)
        (staging / 'meta.json').write_text(json.dumps(revision, indent=1) + '\n')
        replace(folder, staging)
    finally:
        remove(raw)
        remove(staging)
    print(f'Rendered {len(shots)} pictures in {time.monotonic() - started:.0f} s into {folder.relative_to(ROOT)}/')
    missing = len(scenes) * len(sizes) - len(shots)
    if missing:
        print(f'{missing} pictures are missing.', file=sys.stderr)
    failed = report(shots)
    return missing == 0 and failed == 0


def build_index():
    """Collects the metadata of every rendered revision into captures/layouts/index.js."""
    revisions = []
    for meta in CAPTURES.glob('*/meta.json'):
        try:
            revision = json.loads(meta.read_text())
        except (OSError, ValueError) as error:
            print(f'Skipping {meta.relative_to(ROOT)}: {error}', file=sys.stderr)
            continue
        if not FIELDS <= revision.keys():
            print(f'Skipping {meta.relative_to(ROOT)}: it lacks {", ".join(sorted(FIELDS - revision.keys()))}', file=sys.stderr)
            continue
        # The folder name wins, so a renamed folder still loads.
        revision['id'] = meta.parent.name
        revisions.append(revision)

    def newest_first(revision):
        return (datetime.datetime.fromisoformat(revision['date']), revision['dirty'],
                datetime.datetime.fromisoformat(revision['rendered']))

    revisions.sort(key=newest_first, reverse=True)
    CAPTURES.mkdir(parents=True, exist_ok=True)
    partial = CAPTURES / '.index.js.new'
    partial.write_text('window.LAYOUTS = ' + json.dumps({'generated': now(), 'revisions': revisions}, indent=1) + ';\n')
    partial.replace(CAPTURES / 'index.js')
    print(f'Indexed {len(revisions)} revisions. Open {VIEWER.relative_to(ROOT)} in a browser:')
    print(VIEWER.as_uri())


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--index', action='store_true', help='only rebuild captures/layouts/index.js')
    arguments = parser.parse_args()
    complete = True if arguments.index else render_revision()
    build_index()
    return 0 if complete else 1


if __name__ == '__main__':
    sys.exit(main())
