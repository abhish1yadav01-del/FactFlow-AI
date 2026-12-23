# Abhishek Yadav Studio

Android-first, local-first video editing workspace for Hindi/Hinglish storytelling videos.

## Current build: 0.4.0 preview

Implemented in the Android app:
- Import multiple video, audio and image files using Android's document picker.
- Retain read access to imported media and save the media bin locally.
- Preview videos using Media3.
- Trim a selected video and export it as MP4.
- Assemble multiple imported video clips into one MP4 in import order using Media3 Transformer.
- Create, edit, retime and delete Hindi/Hinglish/English subtitle cues.
- Save and restore subtitle drafts with the local project.
- Export subtitle cues as UTF-8 SubRip (.srt) and share them.
- Share completed MP4 exports through Android's secure FileProvider.
- CI builds a debug APK on pushes to main.

Important limitations (not yet implemented):
- No speech-to-text engine is integrated. Subtitles must currently be entered manually.
- Multi-clip assembly follows import order; it does not understand narration, detect scenes, choose takes or determine story order.
- Subtitle files are exported separately; captions are not yet burned into the video.
- No automatic silence/mistake removal, script-to-footage matching, AI B-roll, animated captions, transitions or motion graphics.
- No audio ducking, voice isolation, noise reduction, music/SFX mixing or audio mastering.
- No automatic color matching, subject tracking, face tracking or smart reframing.
- No full quality engine for black/frozen-frame detection, sync validation, automatic repair or resumable rendering.
- No guarantee of offline AI or unlimited free cloud AI.

This is a functional editing foundation and not yet the complete one-tap AI editor described in the product specification. The app has not been physically validated on every supported Android device.

## Build and download

GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch. Open the repository's Actions tab, select a successful **Android APK** run, and download the `Abhishek-Yadav-Studio-debug-apk` artifact. It is a debug build, not a Play Store release.

## Design principles

- Keep core editing local-first and avoid mandatory paid services.
- Preserve source media and keep project edits reversible where possible.
- Never silently cut words, syllables or meaningful pauses.
- Keep narration intelligible and primary.
- Avoid unrelated B-roll, repetitive effects and deceptive retention tactics.
- Verify exports and clearly report errors instead of claiming success.

## Build requirements

- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Java 17
- Gradle 8.9 (provisioned in GitHub Actions)
- Android compile SDK 35, min SDK 26

See `docs/PRODUCT_SPEC.md`, `docs/ARCHITECTURE.md`, `docs/TEST_PLAN.md` and `knowledge-base/`.


## 0.6.0 preview update
- Added a persistent narration/script field for Hindi, Hinglish and English.
- Added an offline filename-keyword planner that scores imported video filenames against the pasted narration and suggests a clip order.
- Added JSON edit-decision-list export with script, clip URI, duration, order and keyword score.
- Important limitation: this planner matches filenames only. It does not inspect video frames, transcribe imported audio, or understand semantic scene content.
