# Abhishek Yadav Studio

Android-first, local-first editing workspace for Hindi/Hinglish storytelling videos.

## Current preview: 1.3.0

### Implemented in this preview
- Import multiple video, audio and image files using Android's document picker.
- Retain media read access and save project references locally.
- Preview imported videos and audio.
- Trim a selected video and export MP4.
- Assemble multiple video clips in their current import order.
- Create, edit, retime and export subtitle cues as UTF-8 SRT.
- Offline filename-keyword planner for suggesting video clip order from a pasted narration.
- On-device image labelling using the bundled Google ML Kit base model; imported still images can be analysed locally.
- Offline visual-change inspection for video footage.
- Offline story planner: splits a pasted narration script into sentence/beat segments, scores imported images using on-device ML Kit labels plus filenames, assigns suggested images, and allocates variable durations across the selected narration length.
- Script-estimated caption cues: creates editable Hindi/Hinglish/English subtitle chunks with estimated timings and exports them as SRT. These timings are estimates from script length, not speech recognition.
- Short narration safety: adjacent narration beats are combined when needed so generated scenes are at least 500 ms; scripts too short for a safe scene are rejected rather than producing invalid timing.
- One-tap photo reel export uses the generated story plan when available, otherwise falls back to import-order timing; narration is placed on a parallel audio sequence.

### Important limitations
This is a useful automatic slideshow milestone, not yet a full AI editor.

- Image-to-sentence matching is lexical: it compares sentence words with broad ML Kit labels and filenames. It is a heuristic, not full visual/story understanding; low-confidence matches fall back to unused images in import order.
- No automatic transcription of imported audio or true word-level Hindi/Hinglish timestamps. Caption timing is estimated from pasted script length and must be reviewed.
- Subtitle cues are editable and export as a separate SRT; they are not burned into the video.
- No animated camera keyframes, transitions, motion graphics, automatic B-roll, or background music ducking.
- Image labels are broad visual categories, not full story/action understanding.
- No complete quality repair or resumable render pipeline.
- No unlimited free cloud AI is included. The current photo reel and image labelling are local-first; cloud AI would require a separate optional service and clear usage limits.

## Build and download
GitHub Actions builds a debug APK. Open the repository's Actions tab, select a successful **Android APK** run, and download the `Abhishek-Yadav-Studio-debug-apk` artifact. This is a debug build, not a Play Store release.

## Design principles
- Keep core editing local-first and avoid mandatory paid services.
- Process still-image labels on-device; this feature does not upload image bytes.
- Preserve source media and keep project edits reversible where possible.
- Never silently cut words, syllables or meaningful pauses.
- Treat AI outputs as suggestions and expose uncertainty.
- Verify exports and clearly report errors instead of claiming success.

## Build requirements
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Java 17
- Gradle 8.9
- Android compile SDK 35, min SDK 26

See `docs/PRODUCT_SPEC.md`, `docs/ARCHITECTURE.md`, and `docs/TEST_PLAN.md`.
