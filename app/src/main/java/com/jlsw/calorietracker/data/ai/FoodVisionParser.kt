package com.jlsw.calorietracker.data.ai

import com.jlsw.calorietracker.core.calc.NutritionSanityChecker
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class RawVisionPayload(
    val sceneType: String = "meal",
    val mealSummary: String = "",
    val oilAndSauceNote: String = "",
    val items: List<RawVisionItem> = emptyList()
)

@Serializable
private data class RawVisionItem(
    val name: String = "",
    val estimatedGrams: Double = 0.0,
    val kcal: Double = 0.0,
    val carbsG: Double = 0.0,
    val proteinG: Double = 0.0,
    val fatG: Double = 0.0,
    val portionHint: String = "",
    val confidence: Float = 0.8f
)

object FoodVisionParser {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val thinkTagRegex = Regex("<think>[\\s\\S]*?</think>", RegexOption.IGNORE_CASE)
    private val fenceRegex = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

    fun parse(rawText: String): Result<FoodVisionResult> {
        val extracted = extractJsonObject(rawText)
            ?: return Result.failure(VisionException.ParseFailed())

        val payload = try {
            lenientJson.decodeFromString<RawVisionPayload>(extracted)
        } catch (t: Throwable) {
            return Result.failure(VisionException.ParseFailed(cause = t))
        }

        val validRawItems = payload.items.filter { it.name.isNotBlank() }
        if (validRawItems.isEmpty()) {
            return Result.failure(VisionException.NoFoodDetected())
        }

        val sanitizedItems = validRawItems.map { raw ->
            val checked = NutritionSanityChecker.sanitize(
                grams = raw.estimatedGrams,
                kcal = raw.kcal.toInt(),
                carbsG = raw.carbsG,
                proteinG = raw.proteinG,
                fatG = raw.fatG
            )
            RecognizedFoodItem(
                name = raw.name.trim(),
                grams = checked.grams,
                kcal = checked.kcal,
                carbsG = checked.carbsG,
                proteinG = checked.proteinG,
                fatG = checked.fatG,
                portionHint = raw.portionHint.trim(),
                confidence = raw.confidence.coerceIn(0f, 1f),
                adjustedBySanityCheck = checked.adjustedBySanityCheck,
                sanityNote = checked.sanityNote
            )
        }

        val scene = if (payload.sceneType.equals("nutrition_label", ignoreCase = true)) {
            SceneType.NUTRITION_LABEL
        } else {
            SceneType.MEAL
        }

        return Result.success(
            FoodVisionResult(
                sceneType = scene,
                mealSummary = payload.mealSummary.trim().ifBlank {
                    sanitizedItems.joinToString("、") { it.name }.take(24)
                },
                oilAndSauceNote = payload.oilAndSauceNote.trim(),
                items = sanitizedItems
            )
        )
    }

    private fun extractJsonObject(raw: String): String? {
        val withoutThink = thinkTagRegex.replace(raw, "").trim()
        val fenceMatch = fenceRegex.find(withoutThink)
        val candidate = fenceMatch?.groupValues?.getOrNull(1)?.trim() ?: withoutThink
        val start = candidate.indexOf('{')
        val end = candidate.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return candidate.substring(start, end + 1)
    }
}
