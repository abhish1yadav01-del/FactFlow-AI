# Abhishek Yadav Studio

Android-first, local-first editing workspace for Hindi/Hinglish storytelling videos.

## Current preview: 1.0.0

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
- One-tap photo slideshow export: imported still images are kept in import order, their durations add up to the selected narration duration, and the narration is placed on a parallel audio track.

### Important limitations
This is a useful automatic slideshow milestone, not yet a full AI editor.

- The photo reel currently uses import order and even timing. It does not semantically match each image to each narration sentence.
- No automatic transcription of imported audio or word-level Hindi/Hinglish timestamps.
- Subtitle cues remain manually editable and export as a separate SRT; they are not burned into the video.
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
