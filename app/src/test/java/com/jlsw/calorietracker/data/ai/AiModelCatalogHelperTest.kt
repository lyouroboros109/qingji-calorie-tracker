package com.jlsw.calorietracker.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiModelCatalogHelperTest {

    @Test
    fun `normalizes pasted full endpoint urls back to clean base url`() {
        assertEquals(
            "https://api.relay.com/v1",
            AiModelCatalogHelper.normalizeBaseUrl(" https://api.relay.com/v1/chat/completions/ ")
        )
        assertEquals(
            "https://api.relay.com/v1",
            AiModelCatalogHelper.normalizeBaseUrl("https://api.relay.com/v1/models")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com",
            AiModelCatalogHelper.normalizeBaseUrl("https://generativelanguage.googleapis.com/v1beta/models/")
        )
        assertEquals(
            "https://api.relay.com",
            AiModelCatalogHelper.normalizeBaseUrl("https://api.relay.com/")
        )
    }

    @Test
    fun `detects common multimodal vision models and filters or prioritizes them`() {
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("gpt-4o-mini"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("gpt-4.1"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("gemini-2.5-flash"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("claude-3-7-sonnet-20250219"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("Qwen/Qwen2.5-VL-72B-Instruct"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("glm-4v-flash"))
        assertTrue(AiModelCatalogHelper.isLikelyVisionModel("doubao-1-5-vision-pro-32k"))

        assertFalse(AiModelCatalogHelper.isLikelyVisionModel("text-embedding-3-large"))
        assertFalse(AiModelCatalogHelper.isLikelyVisionModel("deepseek-chat"))
        assertFalse(AiModelCatalogHelper.isLikelyVisionModel("whisper-1"))

        val all = listOf("deepseek-chat", "gpt-4o-mini", "text-embedding-3-small", "glm-4v-flash")
        val visionOnly = AiModelCatalogHelper.filterModels(all, query = "", visionOnly = true)
        assertEquals(listOf("glm-4v-flash", "gpt-4o-mini"), visionOnly)

        val allSorted = AiModelCatalogHelper.filterModels(all, query = "", visionOnly = false)
        assertEquals(listOf("glm-4v-flash", "gpt-4o-mini", "deepseek-chat", "text-embedding-3-small"), allSorted)

        val searched = AiModelCatalogHelper.filterModels(all, query = "deep", visionOnly = false)
        assertEquals(listOf("deepseek-chat"), searched)
    }
}
