# FactFlow AI

An Android-first, offline-first AI video editing project for Hindi storytelling and short-form creators.

## Current status

**Early foundation build (0.1.0).** This is not yet the promised one-tap AI editor. The current app provides a basic Android shell and media picker. Automated editing, speech intelligence, subtitles, asset matching, audio processing, quality inspection and final rendering are not implemented yet.

## Build

Open with Android Studio or run:

`gradle assembleDebug`

GitHub Actions builds a debug APK on pushes to `main` and manual workflow dispatch. Download it from the workflow run's Artifacts section.

## Principles

- No mandatory paid subscription for core functionality.
- Prefer on-device processing; optional online services must be clearly marked.
- Never claim an edit or export succeeded until it has been verified.
- Preserve original media and projects; edits should be non-destructive.
- Test on real devices, including thermal, memory and storage constraints.

## Roadmap

1. Reliable media import, project model and playback.
2. Timeline, trim/split and deterministic render pipeline.
3. Hindi/Hinglish transcription and subtitle timing.
4. Silence/take analysis and story-aware edit planning.
5. B-roll matching, audio mix, graphics and color tools.
6. Automated quality checks, recovery and device benchmarks.
7. On-device AI model evaluation and optional model downloads.

See `docs/PRODUCT_SPEC.md` for the complete feature specification.
