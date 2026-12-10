package com.jlsw.calorietracker.data.ai

import com.jlsw.calorietracker.data.local.AiConfigPrefs

data class FetchedModelsResult(
    val models: List<String>,
    val resolvedBaseUrl: String
)

interface FoodVisionClient {
    suspend fun analyzeFood(
        config: AiConfigPrefs,
        imageBase64: String,
        userHint: String?
    ): Result<FoodVisionResult>

    suspend fun analyzeFoodText(
        config: AiConfigPrefs,
        mealDescription: String
    ): Result<FoodVisionResult>

    suspend fun reviseFood(
        config: AiConfigPrefs,
        imageBase64: String,
        previousResult: FoodVisionResult,
        correctionText: String
    ): Result<FoodVisionResult>

    suspend fun testConnection(config: AiConfigPrefs): Result<String>

    suspend fun fetchModels(config: AiConfigPrefs): Result<FetchedModelsResult>
}
