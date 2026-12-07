# Video editing rules

- Build a non-destructive edit decision list before rendering.
- Keep source assets immutable and store trim ranges in milliseconds.
- Validate every trim: start >= 0, end > start, end <= source duration.
- Avoid repeated micro-cuts and preserve natural rhythm.
- Match aspect ratio using crop/reframe; never stretch footage to fit.
- Keep the subject and captions inside platform safe zones.
- Use transitions only when they improve continuity or mark a meaningful beat.
- Keep color adjustments consistent across adjacent shots.
- Use audio fades and voice-first gain staging.
- Render to a temporary output, verify it, then publish it as completed.
- On failure, preserve the project and explain the reason. Never claim a failed render succeeded.
