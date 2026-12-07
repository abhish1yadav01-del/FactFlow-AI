# FactFlow AI

Android-first, local-first video editing workspace designed around Hindi/Hinglish storytelling reels.

## Current build: 0.2.0 preview

Implemented in source:
- Import multiple video, audio and image files through Android's document picker.
- Read media type and duration for audio/video files.
- Preview imported video with Media3 playback controls.
- Select a video and set start/end trim points.
- Render a trimmed MP4 locally with Media3 Transformer.
- Share a completed export through Android's secure FileProvider.

Not implemented yet:
- Automatic speech recognition/transcription or Hindi proofreading.
- Story/scene understanding, best-take selection or automatic multi-clip assembly.
- Automatic B-roll selection or image generation.
- Animated captions, typography templates, transitions or motion graphics.
- Voice isolation/noise reduction, music mixing or automatic ducking.
- Full automated quality inspection, retry logic or crash-resumable project timeline.
- A one-tap AI Auto Edit director.

The current preview is a real media-import/preview/trim/export foundation, **not** the finished AI editor. Do not use it as a claim that all roadmap features are available.

## Build and download

GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch. Open the repository's Actions tab, select a successful **Android APK** run, and download the `FactFlow-AI-debug-apk` artifact. The artifact is a debug build, not a Play Store release. Install only builds from this repository that you trust.

## Design principles

- Core editing should not require a paid subscription or cloud account.
- Keep media on-device by default; any future online processing must be optional and clearly disclosed.
- Never silently discard source media.
- Keep edits reversible and preserve project state.
- Do not cut syllables, words or useful pauses when speech editing is introduced.
- Narration is the primary track; music and effects must remain subordinate.
- Avoid unrelated B-roll, repetitive zooms, deceptive hooks and excessive transitions.
- Verify successful export before showing a success state.

## Build requirements

- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- Java 17
- Gradle 8.9 (GitHub Actions provisioned)
- Android compile SDK 35, min SDK 26

See:
- `docs/PRODUCT_SPEC.md` — full product requirements
- `docs/ARCHITECTURE.md` — proposed modular architecture and constraints
- `docs/TEST_PLAN.md` — build and device validation checklist
- `knowledge-base/` — editorial rules intended for the future editing engines


## Version 0.3.0 milestone
- Project media references and subtitle drafts are saved locally and restored on next launch.
- Create, edit, time, delete, and export Hindi/Hinglish/English subtitle cues as UTF-8 SubRip (.srt).
- Subtitle export is a separate file; it is not yet burned into the MP4.
- Automatic speech recognition, AI story editing, multi-clip composition, audio mixing, and automated quality repair remain future milestones.
