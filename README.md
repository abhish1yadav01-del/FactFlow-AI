# Abhishek Yadav Studio

Android-first, local-first editing workspace for Hindi/Hinglish storytelling videos.

## Current preview: 0.9.0

### Implemented
- Import multiple video, audio and image files using Android's document picker.
- Retain media read access and save project references locally.
- Preview imported videos and audio.
- Trim a selected video and export MP4.
- Assemble multiple video clips in their current import order.
- Create, edit, retime and export subtitle cues as UTF-8 SRT.
- Offline filename-keyword planner for suggesting video clip order from a pasted narration.
- On-device image labelling using the bundled Google ML Kit base model; imported still images can be analysed locally and likely labels with confidence scores are shown.
- Offline visual-change inspection for video footage.

### Important limitations
This is an incremental preview, not yet the complete one-tap AI editor.

- No speech-to-text engine is integrated; narration is not yet transcribed from imported audio.
- No word-level speech timestamps or automatic Hindi/Hinglish captions.
- Image labels are broad visual categories. They do not yet understand story context or match images to narration segments.
- The offline filename planner matches names, not visual meaning.
- Still images are not yet automatically placed into a narration-timed video timeline.
- Subtitle cues are exported separately and are not burned into video.
- No automatic transitions, motion graphics, animated captions, B-roll sourcing, or audio mixing/ducking.
- No complete quality repair or resumable render pipeline.
- No guarantee of unlimited free cloud AI. Core editing should remain local-first; optional network features must disclose data use and limits.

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
