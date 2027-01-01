#!/usr/bin/env python3
"""Measure the running game while a person plays. Only the frame counters are reset."""

import argparse
import csv
import re
import subprocess
import sys
import time


def collect(report, frames):
    # Android keeps a short rolling history per window. Overlap the samples and count each
    # completed frame once. A frame can still be on the GPU when its UI timestamps are available.
    for window in report.split('---PROFILEDATA---')[1::2]:
        for row in csv.DictReader(window.strip().splitlines()):
            vsync = int(row['Vsync'])
            draw = int(row['DrawStart'])
            queued = int(row['SyncQueued'])
            if 0 < vsync <= draw <= queued <= int(row['FrameCompleted']):
                frames[vsync] = ((queued - draw) / 1e6, (queued - vsync) / 1e6)


def distribution(values):
    times = sorted(values)
    return ' / '.join(f'{times[int(p * (len(times) - 1))]:.2f}' for p in (0.5, 0.95, 0.99, 1))


def field(report, name, divisor=1):
    match = re.search(re.escape(name) + r':\s+(\d+)', report)
    if not match:
        return 'n/a'
    return match[1] if divisor == 1 else f'{int(match[1]) / divisor:.1f}'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('serial', help='adb device serial')
    parser.add_argument('--seconds', default=15, type=int, help='recording duration (default: 15)')
    parser.add_argument('--debug', action='store_true', help='measure Cat Merge (dev)')
    args = parser.parse_args()
    if args.seconds <= 0:
        parser.error('--seconds must be positive')
    package = 'io.github.danilyanich.catmerge' + ('.debug' if args.debug else '')

    def dump(service, *options):
        return subprocess.check_output(
            ['adb', '-s', args.serial, 'shell', 'dumpsys', service, package, *options], text=True)

    if 'Graphics info for pid' not in dump('gfxinfo', 'reset'):
        sys.exit(f'Open {package} on {args.serial} first.')
    print(f'Recording {package} on {args.serial} for {args.seconds} s. Play now.', flush=True)
    frames = {}
    end = time.monotonic() + args.seconds
    while True:
        time.sleep(max(0, min(0.5, end - time.monotonic())))
        report = dump('gfxinfo', 'framestats')
        collect(report, frames)
        if time.monotonic() >= end:
            break
    if not frames:
        sys.exit('No frames were recorded. Keep the game visible and interact with it.')
    memory = dump('meminfo')
    print(f"Frames: {field(report, 'Total frames rendered')} rendered, {len(frames)} sampled")
    print('Missed deadlines:', field(report, 'Number Frame deadline missed'))
    print('Slow bitmap uploads:', field(report, 'Number Slow bitmap uploads'))
    draw, ui = zip(*frames.values())
    print('Milliseconds: median / p95 / p99 / maximum')
    print('  Draw start to sync queue:', distribution(draw))
    print('  Vsync to sync queue:     ', distribution(ui))
    print('Memory at the end (MiB):')
    for name in ('TOTAL PSS', 'Native Heap', 'Java Heap'):
        print(f'  {name}:', field(memory, name, 1024))
    print('  GPU cache:', field(report, 'Total GPU memory usage', 1024 ** 2))


if __name__ == '__main__':
    main()
