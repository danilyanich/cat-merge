#!/usr/bin/env python3
"""Prepare the same local recordings for the listening page or Android SoundPool."""

import argparse
import base64
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUTPUT = ROOT / 'build/previews'
RATE = 48000

# Level, resource suffix, recording, take, start and end in seconds, median voiced pitch in Hz.
# The two golden calls are the regular meow and the longer response to a stroke.
MEOWS = [
    (1, 'yellow_kitten',   'da-1', 2, 3.29, 3.90, 1348),
    (2, 'pink_kitten',     'da-2', 1, 0.36, 1.59, 1289),
    (3, 'lavender_kitten', 'dz-2', 2, 3.99, 5.41, 643),
    (4, 'ginger',          'dz-1', 1, 0.23, 2.28, 462),
    (5, 'golden',          'dz-2', 1, 0.35, 2.49, 434),
    (5, 'golden_petting',  'da-2', 2, 3.06, 5.66, 432),
    (6, 'blue',            'da-1', 1, 0.22, 1.80, 405),
    (7, 'calico',          'da-2', 3, 6.63, 8.14, 374),
    (8, 'red',             'dz-1', 2, 2.74, 3.89, 367),
    (9, 'swirl',           'dz-1', 3, 4.85, 6.50, 312),
    (10, 'tiger',          'dz-2', 3, 6.08, 7.48, 289),
    (11, 'lion',           'da-1', 3, 5.20, 6.35, 274),
]


def encode(data):
    return base64.b64encode(data).decode('ascii')


def clip(recording, start, end):
    path = ROOT / f'docs/meows/meaw-{recording}.m4a'
    if not path.is_file():
        raise SystemExit(f'Missing recording: {path}')
    # Keep a short lead and tail. Fade the edges without changing the speed or pitch.
    filters = (f'aresample={RATE},atrim=start_sample={round((start - .02) * RATE)}:'
               f'end_sample={round((end + .04) * RATE)},asetpts=N/SR/TB,'
               f'afade=t=in:d=0.01,afade=t=out:st={end - start:.2f}:d=0.06,'
               'ebur128=peak=true:framelog=verbose')
    result = subprocess.run(['ffmpeg', '-nostdin', '-hide_banner', '-nostats', '-i', path,
                             '-af', filters, '-ac', '1', '-ar', str(RATE), '-f', 's16le', 'pipe:1'],
                            capture_output=True, check=True)
    # Match perceived volume with one constant gain per clip. Leave 2 dB of peak headroom.
    report = result.stderr.decode()
    loudness = float(re.search(r'I:\s+(-?[\d.]+) LUFS', report)[1])
    peak = float(re.search(r'Peak:\s+(-?[\d.]+) dBFS', report)[1])
    gain = 10 ** (min(-19 - loudness, -2 - peak) / 20)
    return result.stdout, round(gain, 5)


def export_game():
    raw = ROOT / 'app/src/main/res/raw'
    raw.mkdir(parents=True, exist_ok=True)
    for _, key, recording, _, start, end, _ in MEOWS:
        pcm, gain = clip(recording, start, end)
        path = raw / f'meow_{key}.m4a'
        subprocess.run(['ffmpeg', '-nostdin', '-loglevel', 'error', '-y',
                        '-f', 's16le', '-ar', str(RATE), '-ac', '1', '-i', 'pipe:0',
                        '-af', f'volume={gain}', '-c:a', 'aac', '-b:a', '128k',
                        '-map_metadata', '-1', '-bitexact', path], input=pcm, check=True)
        print(path.relative_to(ROOT))


def preview():
    motion = OUTPUT / 'cat-motion.png'
    if not motion.is_file():
        raise SystemExit('Run python3 scripts/render-art.py first to render the cat motion sheet.')
    # Each of the 17 × 11 cells occupies exactly 160 × 180 pixels.
    sheet = subprocess.check_output(['ffmpeg', '-nostdin', '-loglevel', 'error', '-i', motion,
                                     '-vf', 'scale=2720:1980:flags=lanczos,format=rgb24',
                                     '-c:v', 'png', '-pred', 'mixed', '-f', 'image2pipe', 'pipe:1'])
    clips = []
    for level, key, recording, take, start, end, pitch in MEOWS:
        pcm, gain = clip(recording, start, end)
        name = 'Golden · Petting' if key == 'golden_petting' else key.replace('_', ' ').capitalize()
        clips.append(dict(level=level, name=name, recording=recording, take=take, pitch=pitch,
                          gain=gain, pcm=encode(pcm)))
    template = (ROOT / 'scripts/meows.html.in').read_text(encoding='utf-8')
    page = template.replace('@SHEET@', encode(sheet)).replace('@RATE@', str(RATE))
    output = OUTPUT / 'meows.html'
    output.write_text(page.replace('@CLIPS@', json.dumps(clips, ensure_ascii=False)), encoding='utf-8')
    print(output.as_uri())


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--game', action='store_true', help='write the Android clips instead of the preview')
    if parser.parse_args().game:
        export_game()
    else:
        preview()
