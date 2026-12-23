package com.factflow.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAutoPlannerTest {
    @Test
    fun sceneDurationsExactlyCoverNarration() {
        val images = listOf(
            StoryImageAsset("content://lion", "lion.jpg", listOf("Lion", "Animal")),
            StoryImageAsset("content://forest", "forest.jpg", listOf("Forest", "Trees"))
        )
        val plan = StoryAutoPlanner.build(
            "The lion walks into the forest. Trees surround the path!",
            images,
            12_345L
        )
        assertEquals(2, plan.size)
        assertEquals(12_345L, plan.sumOf { it.durationMs })
        assertTrue(plan.all { it.durationMs > 0L })
        assertEquals("lion.jpg", plan.first().imageName)
        assertEquals("forest.jpg", plan.last().imageName)
    }

    @Test
    fun captionsAreContiguousAndEndAtNarrationDuration() {
        val cues = StoryAutoPlanner.estimateCaptions(
            "कभी दो पेड़ों को एक साथ बढ़ते हुए देखा है? हर पेड़ का अपना समय होता है।",
            8_000L
        )
        assertTrue(cues.isNotEmpty())
        assertEquals(0L, cues.first().startMs)
        assertEquals(8_000L, cues.last().endMs)
        cues.zipWithNext().forEach { (a, b) -> assertEquals(a.endMs, b.startMs) }
    }

    @Test
    fun shortNarrationMergesBeatsInsteadOfCreatingSubHalfSecondScenes() {
        val images = listOf(
            StoryImageAsset("content://one", "one.jpg", listOf("Lion")),
            StoryImageAsset("content://two", "two.jpg", listOf("Forest")),
            StoryImageAsset("content://three", "three.jpg", listOf("River"))
        )
        val plan = StoryAutoPlanner.build(
            "The lion wakes. It walks outside. It reaches the forest. It finds a river. The journey ends.",
            images,
            1_200L
        )
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.size <= 2)
        assertTrue(plan.all { it.durationMs >= 500L })
        assertEquals(1_200L, plan.sumOf { it.durationMs })
    }

    @Test
    fun audioShorterThanMinimumSceneIsRejected() {
        val plan = StoryAutoPlanner.build(
            "A short story.",
            listOf(StoryImageAsset("content://one", "one.jpg")),
            400L
        )
        assertTrue(plan.isEmpty())
    }

    @Test
    fun blankScriptDoesNotCreateScenes() {
        assertTrue(StoryAutoPlanner.build("  ", listOf(StoryImageAsset("u", "a.jpg")), 5_000L).isEmpty())
    }
}
