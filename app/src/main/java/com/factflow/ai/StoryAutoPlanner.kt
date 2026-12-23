package com.factflow.ai

import java.util.Locale

data class StoryImageAsset(
    val uri: String,
    val name: String,
    val labels: List<String> = emptyList()
)

data class StorySceneAssignment(
    val imageUri: String,
    val imageName: String,
    val narration: String,
    val durationMs: Long,
    val relevanceScore: Int,
    val usedVisualLabels: Boolean
)

data class StoryCaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

/**
 * Deterministic, offline story planner. It uses sentence boundaries and on-device
 * ML Kit labels/name tokens to suggest image assignments. This is not speech
 * recognition or a vision-language model; scores are lexical relevance hints.
 */
object StoryAutoPlanner {
    private val stopWords = setOf(
        "और","है","हैं","था","थी","थे","को","का","की","के","से","में","पर","एक","यह","वह",
        "तो","भी","कि","इस","उस","लेकिन","क्योंकि","जब","तब","फिर","अपने","अपनी","उनका",
        "the","and","for","with","that","this","was","were","are","you","your","from","into",
        "then","when","what","how","a","an","is","of","to","in","on","at","as","it"
    )

    fun splitNarration(script: String): List<String> {
        val normalized = script.replace('\r', ' ').replace('\n', ' ')
            .replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) return emptyList()
        val sentences = normalized.split(Regex("(?<=[.!?।])\\s+"))
            .map { it.trim() }.filter { it.isNotBlank() }
        return sentences.flatMap { sentence ->
            val words = sentence.split(Regex("\\s+"))
            if (words.size <= 24) listOf(sentence) else words.chunked(20).map { it.joinToString(" ") }
        }
    }

    fun build(
        script: String,
        images: List<StoryImageAsset>,
        totalDurationMs: Long
    ): List<StorySceneAssignment> {
        if (images.isEmpty() || totalDurationMs <= 0L) return emptyList()
        val parsedSentences = splitNarration(script)
        if (parsedSentences.isEmpty() || totalDurationMs < 500L) return emptyList()

        // Keep every narration beat, but never create scenes shorter than 500 ms.
        // When the script has more beats than the audio can reasonably display,
        // combine adjacent beats into the available number of scenes.
        val maxScenes = (totalDurationMs / 500L).coerceAtLeast(1L)
            .coerceAtMost(parsedSentences.size.toLong()).toInt()
        val groupSize = kotlin.math.ceil(parsedSentences.size.toDouble() / maxScenes).toInt()
        val sentences = parsedSentences.chunked(groupSize).map { it.joinToString(" ") }

        val used = mutableSetOf<String>()
        val raw = sentences.mapIndexed { index, sentence ->
            val words = tokens(sentence)
            val ranked = images.map { image ->
                val labelTokens = tokens(image.labels.joinToString(" "))
                val labelScore = words.intersect(labelTokens).size
                val nameScore = words.intersect(tokens(image.name)).size
                val score = labelScore * 3 + nameScore
                Triple(image, score, labelScore > 0)
            }.sortedWith(
                compareByDescending<Triple<StoryImageAsset, Int, Boolean>> { it.second }
                    .thenBy { if (it.first.uri in used) 1 else 0 }
                    .thenBy { images.indexOf(it.first) }
            )
            val best = ranked.firstOrNull { it.first.uri !in used && it.second > 0 }
                ?: ranked.firstOrNull { it.first.uri !in used }
                ?: ranked[index % ranked.size]
            used.add(best.first.uri)
            Triple(sentence, best.first, best)
        }

        val weights = raw.map { maxOf(1, tokens(it.first).size) }
        val totalWeight = weights.sum().coerceAtLeast(1)
        val distributableMs = totalDurationMs - (500L * raw.size)
        var distributedMs = 0L
        var elapsed = 0L
        return raw.mapIndexed { index, item ->
            val extraMs = if (index == raw.lastIndex) distributableMs - distributedMs
                else distributableMs * weights[index] / totalWeight
            distributedMs += extraMs
            val duration = 500L + extraMs
            elapsed += duration
            StorySceneAssignment(
                imageUri = item.second.uri,
                imageName = item.second.name,
                narration = item.first,
                durationMs = duration,
                relevanceScore = item.third.second,
                usedVisualLabels = item.third.third
            )
        }
    }

    /**
     * Creates readable 3–5 word caption chunks. Timing is estimated from script
     * length and total narration duration, not measured from the audio waveform.
     */
    fun estimateCaptions(script: String, totalDurationMs: Long, maxWords: Int = 4): List<StoryCaptionCue> {
        if (script.isBlank() || totalDurationMs <= 0L) return emptyList()
        val words = Regex("[\\p{L}\\p{N}][\\p{L}\\p{N}'’-]*[.!?,।]?")
            .findAll(script).map { it.value }.toList()
        if (words.isEmpty()) return emptyList()
        val chunks = words.chunked(maxWords.coerceIn(2, 6))
        val weights = chunks.map { chunk ->
            chunk.sumOf { word -> word.trimEnd('.', '!', '?', ',', '।').length.coerceAtLeast(1) } +
                if (chunk.last().endsWithAny(".", "!", "?", "।")) 3 else 0
        }
        val totalWeight = weights.sum().coerceAtLeast(1)
        var elapsed = 0L
        return chunks.mapIndexed { index, chunk ->
            val end = if (index == chunks.lastIndex) totalDurationMs
                else (elapsed + totalDurationMs * weights[index] / totalWeight).coerceAtMost(totalDurationMs)
            StoryCaptionCue(elapsed, end.coerceAtLeast(elapsed + 1L), chunk.joinToString(" ")).also {
                elapsed = it.endMs
            }
        }
    }

    private fun String.endsWithAny(vararg suffixes: String): Boolean = suffixes.any { endsWith(it) }

    private fun tokens(value: String): Set<String> =
        Regex("[\\p{L}\\p{N}]{2,}").findAll(value.lowercase(Locale.ROOT))
            .map { it.value }.filterNot { it in stopWords }.toSet()
}
