# FactFlow AI architecture

## Implemented today

- Offline story segmentation and heuristic sentence-to-image assignment using on-device ML Kit image labels and filename tokens. Scene durations are allocated proportionally to narration-script word counts and total audio duration.\n- Script-derived subtitle chunks with estimated (not waveform-aligned) timestamps.

The current Android application is a single-activity Compose preview. It uses:
- Android Storage Access Framework for selecting media and retaining read access.
- MediaMetadataRetriever for basic duration metadata.
- Media3 ExoPlayer for video preview.
- Media3 Transformer for trimming and MP4 export.
- AndroidX FileProvider for secure sharing of app-generated output.

This is intentionally a small, deterministic foundation. The AI pipeline described below is a target architecture, not code that is already present.

## Target modular engines

1. **Project Core** — non-destructive project model, asset catalog, autosave and recovery.
2. **Media Intelligence** — metadata, scene boundaries, audio levels, shot quality and face/subject hints.
3. **Speech Engine** — language detection, Hindi/Hinglish transcription, word timestamps and punctuation review.
4. **Story Engine** — narration segmentation, sentence-to-shot mapping, pacing and continuity.
5. **Edit Planner** — explicit edit decision list (EDL), trims, ordering, transitions and crop instructions.
6. **Visual Engine** — footage relevance, shot diversity, reframing and optional licensed asset suggestions.
7. **Audio Engine** — voice-first mix, loudness checks, fades, ducking and optional denoise.
8. **Caption Engine** — editable timed captions, safe zones, transliteration and spelling review.
9. **Render Engine** — deterministic export, progress, cancellation and recovery.
10. **Quality Engine** — inspect render for black/frozen frames, missing media, sync, clipped audio and subtitle timing.
11. **Knowledge Base** — versioned editing rules, examples, platform safe zones and licensing records.
12. **Device Manager** — model selection, memory budgets, proxy workflows, thermal checks and storage estimates.

## Processing boundaries

- The project model and EDL must be deterministic and testable without AI.
- AI outputs are suggestions with confidence values; low-confidence decisions should be shown for review.
- Never delete or overwrite source assets.
- Transcription must retain word-level timing when available. Speech cuts should be aligned to safe boundaries and reviewed.
- AI model files must be downloaded separately with license and checksum metadata; do not commit large weights to Git.
- Network features must be optional and explain data transfer before use.
- No model or service should be described as free forever unless its provider's terms guarantee that.

## Constraints

A mid-range phone cannot reliably run every large vision, language and speech model simultaneously. Use staged processing, quantized models, proxies and memory-aware fallbacks. 1080p should be the initial export target. 4K should be enabled only when source, encoder and device tests confirm it is stable.
