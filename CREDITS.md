# Credits

## Cat drawings

The child who plays Cat Merge drew all 11 cats on paper. The [drawing plan](docs/PLAN-DRAWINGS.md)
shows where each cat appears on the four sheets.

## Sounds

The game synthesizes the pops, plips, thumps, and chimes itself (see `audio/SoundSynth.kt`).
The six meows come from Wikimedia Commons. The authors released the recordings under CC0
or placed them in the public domain.

| File | Source | Author | License | Changes |
|---|---|---|---|---|
| `app/src/main/res/raw/meow_soft.wav` | [2015-11-24.νιαούρισμα.Νιάου.noise reduced.flac](https://commons.wikimedia.org/wiki/File:2015-11-24.%CE%BD%CE%B9%CE%B1%CE%BF%CF%8D%CF%81%CE%B9%CF%83%CE%BC%CE%B1.%CE%9D%CE%B9%CE%AC%CE%BF%CF%85.noise_reduced.flac) | Tsester | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) | Mono, 44.1 kHz, high-pass and low-pass filters, trimmed silence, fades, loudness normalized |
| `app/src/main/res/raw/meow_young.wav` | [Maullido de gata hembra joven.ogg](https://commons.wikimedia.org/wiki/File:Maullido_de_gata_hembra_joven.ogg) | George Miquilena | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) | Mono, 44.1 kHz, trimmed to the meow, high-pass and low-pass filters, noise reduction, fades, loudness normalized |
| `app/src/main/res/raw/meow_bright.wav` | [GettingOutImpatient.ogg](https://commons.wikimedia.org/wiki/File:GettingOutImpatient.ogg) | Heismark | Public domain | 4.61–5.55 s |
| `app/src/main/res/raw/meow_chirp.wav` | [NoTrip.ogg](https://commons.wikimedia.org/wiki/File:NoTrip.ogg) | Heismark | Public domain | 0.54–1.43 s, first call only |
| `app/src/main/res/raw/meow_plea.wav` | [Meow of a pleading cat.oga](https://commons.wikimedia.org/wiki/File:Meow_of_a_pleading_cat.oga) | Heismark | Public domain | 0.25–1.56 s |
| `app/src/main/res/raw/meow_siamese.wav` | [Meow of a Siamese cat](https://commons.wikimedia.org/wiki/File:Meow_of_a_Siamese_cat_-_freemaster2.wav) | freemaster2 | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) | 0.12–1.10 s |

The last four clips use the listed time ranges. Each clip uses mono 44.1 kHz PCM,
250 Hz and 9 kHz filters, noise reduction (`afftdn=nr=9:nf=-43`), 10 ms and 60 ms
fades and the loudness settings below.

The processing used ffmpeg. For example, the soft meow came from:

```sh
ffmpeg -i input.flac -af "aformat=channel_layouts=mono,aresample=44100,highpass=f=250,lowpass=f=9000,silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.02,areverse,silenceremove=start_periods=1:start_threshold=-45dB:start_silence=0.04,areverse,afade=t=in:d=0.01,areverse,afade=t=in:d=0.06,areverse,loudnorm=I=-16:TP=-1.5:LRA=11,aresample=44100" -c:a pcm_s16le meow_soft.wav
```

## Code

- [JBox2D](https://github.com/jbox2d/jbox2d), a Java port of Box2D, under the BSD 2-Clause license.
- Android Jetpack libraries under the Apache License 2.0.
