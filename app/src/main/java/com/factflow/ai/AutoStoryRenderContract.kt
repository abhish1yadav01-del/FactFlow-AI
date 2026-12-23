package com.factflow.ai

/**
 * The one-tap photo reel composition is assembled in Workspace using Media3.
 * Images are assigned durations that add up exactly to the selected narration
 * duration, then the narration is placed on a parallel audio sequence.
 *
 * Current scope is intentionally explicit: imported image order is preserved.
 * Semantic scene matching, camera keyframes, transitions and burned-in captions
 * are separate features and are not implied by this renderer.
 */
internal object AutoStoryRenderContract {
    const val OUTPUT_FRAME_RATE = 30
    const val MIN_IMAGE_DURATION_MS = 500L
}
