#!/usr/bin/env python3
"""Render every screen of the game at every size, and index all renders for the viewer.

    python3 scripts/render-layouts.py           render the working tree, then rebuild the index
    python3 scripts/render-layouts.py --index   only rebuild the index

The screens and the sizes come from the Compose previews in LayoutPreviews.kt. The renders of a
commit go into captures/layouts/<short hash>-<subject>/. If the working tree has changes that are
not committed, the folder name ends with "-dirty", and the next such render replaces it.
captures/ stays out of Git. Open scripts/layouts.html in a browser to compare the renders.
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
    command = ['android', 'preview', 'render', '--format=json', f'--output={output}',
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
    """Moves every rendered picture into staging, as <screen>--<width>x<height>.png."""
    scene_of = {fqn: scene for scene, fqn in scenes}
    size_of = {f'{size["label"]} {size["id"]}': size for size in sizes}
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
        target = staging / f'{scene_of[fqn]}--{size_of[name]["id"]}.png'
        image.rename(target)
        shots.append({'scene': scene_of[fqn], 'size': size_of[name]['id'], 'image': target.name,
                      'pixels': png_size(target)})
    return shots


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
    """Renders the working tree. Returns False if some pictures are missing."""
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
    return missing == 0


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
