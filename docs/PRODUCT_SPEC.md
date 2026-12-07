# FactFlow AI — Product Specification

## Product goal
A mobile-first editor for Hindi/Hinglish fact and storytelling videos. Target workflow: import clips, voiceover and assets; tap AI Auto Edit; inspect a finished, publish-ready export. Manual timeline editing remains optional.

## Twelve core engines
1. AI Director: story-level creative decisions.
2. Video Intelligence: scene analysis, take comparison and trimming.
3. Story Engine: narrative order, continuity and pacing.
4. Visual Engine: relevant B-roll and image matching.
5. Motion Engine: restrained transitions, reframing and motion graphics.
6. Audio Engine: voice cleanup, ducking, music and sound effects.
7. Typography Engine: Hindi/Hinglish/English captions and animation.
8. Cinematography Engine: framing, tracking and color consistency.
9. Knowledge Base: searchable editing rules and examples.
10. Quality Engine: inspect and correct edit/export defects.
11. Render Engine: robust final rendering and recovery.
12. Performance Engine: memory, battery, storage and thermal management.

## Additional capabilities
Script-to-video matching; best-take selection; intelligent speed changes; automatic music ducking; social safe zones; visual consistency; Hindi proofreading; asset library and duplicate detection; footage rescue; resumable rendering; alternative edit evaluation; retention-aware pacing without deceptive clickbait.

## Editing rules
- Understand the complete narration before planning the edit.
- Never cut words, syllables or context; preserve natural pauses where they aid meaning.
- Every visual should support the sentence being spoken.
- Avoid repetitive zooms, transitions, effects and generic stock imagery.
- Keep narration intelligible and primary; music and effects are subordinate.
- Avoid abrupt audio edges, stretched images and unsafe subtitle placement.
- Do not fabricate facts or imply unlicensed assets are safe to use.

## Platform and device
Initial target: Android 8+; validate on Realme GT 6T. Export presets should include vertical 9:16 and landscape 16:9, with 1080p as the practical initial target. 4K availability depends on device support, source media, heat and memory.

## Reliability requirements
Non-destructive project state, autosave, crash recovery, render-space checks, bounded retries, black/frozen-frame checks, audio/video sync checks, export verification, and device benchmark suite. No release is called complete solely because it compiles.

## Cost and privacy
Core workflow should work offline wherever practical. Model downloads and optional network features must disclose size, data use, licensing and limitations. No promise of unlimited free cloud AI.
