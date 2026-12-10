package com.jlsw.calorietracker.data.ai

object AiModelCatalogHelper {

    private val SUFFIXES_TO_STRIP = listOf(
        "/chat/completions",
        "/v1beta/models",
        "/models"
    )

    private val EXCLUDED_NON_VISION = listOf(
        "embedding",
        "whisper",
        "tts",
        "dall-e",
        "moderation",
        "rerank",
        "bge-",
        "text-davinci",
        "babbage",
        "ada"
    )

    private val VISION_KEYWORDS = listOf(
        "gpt-4o",
        "gpt-4.1",
        "gpt-4.5",
        "gpt-5",
        "o1",
        "o3",
        "o4",
        "gemini",
        "claude-3",
        "claude-4",
        "claude-sonnet-4",
        "claude-opus-4",
        "qwen-vl",
        "qwen2-vl",
        "qwen2.5-vl",
        "qwen3-vl",
        "qvq",
        "glm-4v",
        "glm-4.5v",
        "glm-4.6v",
        "vision",
        "-vl",
        "_vl",
        "omni",
        "pixtral",
        "llava",
        "internvl",
        "step-1v",
        "kimi-vl",
        "minicpm-v",
        "grok-2-vision"
    )

    fun normalizeBaseUrl(rawUrl: String): String {
        var clean = rawUrl.trim().trimEnd('/')
        for (suffix in SUFFIXES_TO_STRIP) {
            if (clean.endsWith(suffix, ignoreCase = true)) {
                clean = clean.dropLast(suffix.length).trimEnd('/')
            }
        }
        return clean
    }

    fun hasVersionSegment(baseUrl: String): Boolean {
        return Regex("/v\\d+[a-z0-9]*$", RegexOption.IGNORE_CASE).containsMatchIn(baseUrl)
    }

    fun isLikelyVisionModel(modelId: String): Boolean {
        val lower = modelId.trim().lowercase()
        if (lower.isEmpty()) return false
        if (EXCLUDED_NON_VISION.any { lower.contains(it) }) return false
        return VISION_KEYWORDS.any { kw ->
            if (kw == "o1" || kw == "o3" || kw == "o4") {
                lower == kw || lower.startsWith("$kw-") || lower.contains("/$kw")
            } else {
                lower.contains(kw)
            }
        }
    }

    fun filterModels(
        models: List<String>,
        query: String,
        visionOnly: Boolean
    ): List<String> {
        val q = query.trim().lowercase()
        return models
            .distinct()
            .filter { id ->
                val matchesQuery = q.isEmpty() || id.lowercase().contains(q)
                val matchesVision = !visionOnly || isLikelyVisionModel(id)
                matchesQuery && matchesVision
            }
            .sortedWith(
                compareByDescending<String> { isLikelyVisionModel(it) }
                    .thenBy { it.lowercase() }
            )
    }
}
