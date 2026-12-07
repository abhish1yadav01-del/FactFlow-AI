package com.factflow.ai

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max

/**
 * Deterministic, offline media inspection.
 *
 * This detects likely visual cuts and obvious picture defects. It deliberately does
 * not claim to recognise objects, actions, people, or story meaning; those require
 * a separate vision model.
 */
data class VisualSample(
    val timeMs: Long,
    val meanLuma: Double,
    val blackLike: Boolean,
    val fingerprint: Long
)

data class SceneBoundary(val timeMs: Long, val visualChange: Double)

data class MediaInspection(
    val durationMs: Long,
    val samples: List<VisualSample>,
    val boundaries: List<SceneBoundary>,
    val blackLikeSamples: Int,
    val repeatedSampleRuns: Int,
    val warnings: List<String>
)

object MediaIntelligence {
    /**
     * Samples the video at a bounded interval and detects abrupt visual changes.
     * Runs on Dispatchers.IO. A null frame is skipped rather than treated as black.
     */
    suspend fun inspect(
        context: Context,
        uri: Uri,
        sampleEveryMs: Long = 1_500L,
        maxSamples: Int = 240
    ): MediaInspection = withContext(Dispatchers.IO) {
        require(sampleEveryMs >= 500L) { "Sample interval must be at least 500 ms." }
        require(maxSamples in 2..600) { "Sample limit must be between 2 and 600." }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            require(duration > 0L) { "Could not read video duration." }

            val interval = max(sampleEveryMs, (duration / maxSamples).coerceAtLeast(1L))
            val samples = mutableListOf<VisualSample>()
            val signatures = mutableListOf<IntArray>()
            var time = 0L
            while (time < duration && samples.size < maxSamples) {
                val frame = retriever.getFrameAtTime(
                    time * 1_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )
                if (frame != null) {
                    try {
                        val signature = signature(frame)
                        val mean = signature[0] / 100.0
                        val hash = signature.drop(1).fold(17L) { acc, value ->
                            acc * 31L + value.toLong()
                        }
                        samples += VisualSample(
                            timeMs = time,
                            meanLuma = mean,
                            blackLike = mean < 7.0,
                            fingerprint = hash
                        )
                        signatures += signature.drop(1).toIntArray()
                    } finally {
                        frame.recycle()
                    }
                }
                time += interval
            }

            val boundaries = mutableListOf<SceneBoundary>()
            for (i in 1 until signatures.size) {
                val change = normalizedDifference(signatures[i - 1], signatures[i])
                // Conservative threshold: marks likely cuts, not every camera movement.
                if (change >= 0.28) {
                    boundaries += SceneBoundary(samples[i].timeMs, change)
                }
            }

            var repeatedRuns = 0
            var sameCount = 1
            for (i in 1 until samples.size) {
                if (samples[i].fingerprint == samples[i - 1].fingerprint) {
                    sameCount++
                } else {
                    if (sameCount >= 4) repeatedRuns++
                    sameCount = 1
                }
            }
            if (sameCount >= 4) repeatedRuns++

            val blackCount = samples.count { it.blackLike }
            val warnings = buildList {
                if (samples.isEmpty()) add("No decodable video frames were sampled.")
                if (blackCount > 0) add("$blackCount sampled frame(s) are nearly black; review these moments.")
                if (repeatedRuns > 0) add("$repeatedRuns run(s) of identical sampled frames may indicate frozen footage.")
                if (samples.size < 3) add("Too few frames were available for reliable scene inspection.")
                if (boundaries.isEmpty() && samples.size >= 3) add("No strong visual cuts were detected; this does not mean the video has no scenes.")
            }
            MediaInspection(duration, samples, boundaries, blackCount, repeatedRuns, warnings)
        } finally {
            retriever.release()
        }
    }

    // A compact 16-bin luminance histogram plus average luma, sampled on a 32x18 grid.
    private fun signature(bitmap: Bitmap): IntArray {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val bins = IntArray(16)
        var total = 0L
        var count = 0
        for (gy in 0 until 18) {
            val y = (gy * (height - 1) / 17).coerceIn(0, height - 1)
            for (gx in 0 until 32) {
                val x = (gx * (width - 1) / 31).coerceIn(0, width - 1)
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xff
                val g = (pixel shr 8) and 0xff
                val b = pixel and 0xff
                val luma = (0.2126 * r + 0.7152 * g + 0.0722 * b).toInt()
                total += luma
                count++
                bins[(luma / 16).coerceIn(0, 15)]++
            }
        }
        return intArrayOf((total * 100 / count).toInt(), *bins)
    }

    private fun normalizedDifference(a: IntArray, b: IntArray): Double {
        if (a.isEmpty() || a.size != b.size) return 0.0
        val totalA = a.sum().coerceAtLeast(1)
        val totalB = b.sum().coerceAtLeast(1)
        var difference = 0.0
        for (i in a.indices) {
            difference += abs(a[i].toDouble() / totalA - b[i].toDouble() / totalB)
        }
        return difference / 2.0
    }
}
