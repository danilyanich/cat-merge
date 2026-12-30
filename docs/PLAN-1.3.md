# Cat Merge 1.3 — personality and feedback

The player controls each drop. The cats react to the player and to one another.
Every screen uses pictures and numbers in portrait. The effects use their own randomness.
The same input and seed must give the same pile, scores and game over as 1.2.
Existing rounds, records and collection counts must survive an update.

## Commit sequence

1. **Dropper (G5, G1).** A drag into the top bar hides the guide. Release there cancels
   the drop. A return below the bar resumes aiming. After a successful drop the next cat
   jumps from the bubble to the current aim during the 500 ms cooldown. Pause freezes the jump.
2. **Warning (G4, G8, S4).** Only cats that count towards the warning look worried and
   pulse. Respect the grace period. When a visible warning clears, the cats smile and a
   single soft sound plays.
3. **Chains (G7).** Consecutive merges less than 600 ms apart produce progressively
   larger rings and bursts. The sound and the picture share one capped chain counter.
4. **Idle cats (A1, A2, A6).** Resting cats watch the moving dropper occasionally,
   twitch an ear, and rarely yawn, sneeze or stretch. Cache the expensive artwork.
5. **Reactions (A4, A7, A5).** After release, the approaching equal cat excites its
   likely partner. Nearby cats react to a heavy landing or a merge. Every breed has its
   own response to taps and strokes on the menu and in the gallery.
6. **Menu.** The cat jumps onto its cushion in 650 ms. The cushion compresses in 120 ms
   and rebounds in 250 ms on landings. The gallery button shows the latest unseen cat
   for 1,500 ms. Buttons press in 80 ms and rebound in 180 ms. Controls work immediately.
7. **Cards and victory (A8).** The pause and game-over cards fade and scale in and out
   in 250 and 160 ms. The biggest cat celebrates for 900 ms. Guard against stray taps.
8. **Voices and touch (S1, S2, S3, S7).** Use about six verified CC0 or public-domain
   meows. Give each breed a voice and avoid adjacent repeats. Synthesize quiet button
   sounds. Use Android touch feedback for merges and discoveries, respecting the system
   setting and limiting rapid pulses.

## Personality

The black kitten hops twice. The white kitten closes its eyes and leans. The gray tabby
wobbles. The ginger tabby bounces. The Siamese tilts its head and meows. The tuxedo bows.
The calico wiggles. The sphynx moves its ears. The Persian squints and purrs. The tiger
bounces heavily. The lion lifts its head.

Game over takes priority over danger, then merge, landing or falling, anticipation,
recovery or surprise, and finally idle behavior. Idle actions are sparse and independent.

## Verification

- Check each stage with focused JVM tests, the unit suite, lint, release assembly,
  documentation links and whitespace checks.
- Compare seeded balance simulations against 1.2. Check pause, restore, rapid taps,
  cancellation, multiple fingers, muted chains, sound selection and haptic limits.
- Render the seven portrait sizes. Include the jump, a full box with several cats above
  the yarn, recovery, a chain, anticipation, expressions, the menu entrance, cushion,
  gallery preview and victory. Inspect phone and tablet pictures.
- Exercise an Android build at phone and tablet dimensions. Check interrupted gestures,
  transitions, audio, feedback and frame times with a nearly full box. Physical tablet
  installation requires the owner's approval.

## Verification results

- All 126 regular JVM tests passed. Lint found no issues. The signed 1.3 APK uses the
  same certificate as 1.2 and requests no permissions.
- The [balance report](MANUAL.md#13-tuning-guide) for seeds 0 to 99 matched the 1.2
  report byte for byte. All 300 rounds ended before 1,000 drops.
- All 154 layout checks passed: 22 scenes at seven portrait sizes.
- On the API 35 emulator, the upgrade from 1.2 kept a 680-point pile, the held cat,
  the next cat and all six unlocked gallery counts. Two early taps on the game-over card
  had no effect. A later restart kept the 24,380-point record.
- With a nearly full box at tablet size, Android reported no missed frame deadlines
  in 603 idle frames and 616 frames during 16 drops. The emulator also confirmed audio
  playback requests, muting and the system setting for touch feedback.

The Android 16 portrait lock, device performance, audible sound and the feel of the
vibrations still need a check on physical hardware.
