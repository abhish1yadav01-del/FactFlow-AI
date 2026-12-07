# FactFlow AI validation plan

## CI checks

- [ ] Gradle build succeeds on Java 17 / Gradle 8.9.
- [ ] Debug APK artifact is uploaded and downloadable.
- [ ] Dependency and manifest checks pass.
- [ ] Add automated unit tests for EDL timing and project serialization before implementing AI decisions.

## Manual Android validation (Realme GT 6T)

- [ ] Install the debug APK on Android.
- [ ] Import one MP4, multiple MP4s, an audio file and an image.
- [ ] Confirm persisted URI access after app restart.
- [ ] Preview each imported video and switch between clips.
- [ ] Trim from the beginning, middle and end; confirm end is after start.
- [ ] Export a short clip and a longer clip.
- [ ] Confirm output plays in the device gallery/player and can be shared.
- [ ] Test unsupported/corrupt media and low-storage conditions.
- [ ] Test backgrounding, screen rotation and process recreation.
- [ ] Record export duration, output size, battery use, heat and memory pressure.

## Future AI benchmark corpus

Use consented, non-sensitive test assets:
- Hindi narration with clear speech and normal pauses.
- Hinglish with English names and technical terms.
- Fast speech, quiet speech and noisy-room recordings.
- Multiple takes with mistakes, repeated phrases and incomplete sentences.
- Historical, science and animal-story narration.
- Relevant and irrelevant B-roll candidates.
- Mixed frame rates, portrait/landscape clips and varied resolutions.

## Quality gates for future AI Auto Edit

- No dropped words or syllables in the voice track.
- Subtitle timing aligns with speech and line breaks remain readable.
- Visuals are relevant to the spoken sentence.
- No accidental black frames, frozen frames or abrupt audio endings.
- Voice remains intelligible above music and effects.
- No stretched footage; crop and safe zones are respected.
- Export is playable, correctly oriented and within requested duration.
- Any failed check either triggers a bounded repair or a clear explanation; never report false success.
