package com.jlsw.calorietracker.ui.camera

import com.jlsw.calorietracker.data.ai.FetchedModelsResult
import com.jlsw.calorietracker.data.ai.FoodVisionClient
import com.jlsw.calorietracker.data.ai.FoodVisionResult
import com.jlsw.calorietracker.data.ai.RecognizedFoodItem
import com.jlsw.calorietracker.data.ai.SceneType
import com.jlsw.calorietracker.data.ai.VisionException
import com.jlsw.calorietracker.data.local.AiConfigPrefs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeFoodVisionClient(
    private val analyzeResponse: Result<FoodVisionResult>,
    private val reviseResponse: Result<FoodVisionResult> = analyzeResponse,
    private val textResponse: Result<FoodVisionResult> = analyzeResponse
) : FoodVisionClient {
    var lastCorrection: String? = null
    var lastTextDescription: String? = null

    override suspend fun analyzeFood(
        config: AiConfigPrefs,
        imageBase64: String,
        userHint: String?
    ): Result<FoodVisionResult> = analyzeResponse

    override suspend fun analyzeFoodText(
        config: AiConfigPrefs,
        mealDescription: String
    ): Result<FoodVisionResult> {
        lastTextDescription = mealDescription
        return textResponse
    }

    override suspend fun reviseFood(
        config: AiConfigPrefs,
        imageBase64: String,
        previousResult: FoodVisionResult,
        correctionText: String
    ): Result<FoodVisionResult> {
        lastCorrection = correctionText
        return reviseResponse
    }

    override suspend fun testConnection(config: AiConfigPrefs): Result<String> = Result.success("OK")

    override suspend fun fetchModels(config: AiConfigPrefs): Result<FetchedModelsResult> =
        Result.success(FetchedModelsResult(listOf("gpt-4o-mini"), config.baseUrl))
}

class CameraViewModelTest {

    @Test
    fun `editable item scales grams and multiplier proportionally`() {
        val item = EditableFoodItem.fromRecognized(
            id = 1L,
            recognized = RecognizedFoodItem(
                name = "白米饭",
                grams = 200.0,
                kcal = 232,
                carbsG = 52.0,
                proteinG = 5.2,
                fatG = 0.6,
                portionHint = "一碗",
                confidence = 0.9f,
                adjustedBySanityCheck = false,
                sanityNote = null
            )
        )
        val half = item.withUpdatedGrams(100.0)
        assertEquals(100.0, half.grams, 0.01)
        assertEquals(116, half.kcal)
        assertEquals(26.0, half.carbsG, 0.01)

        val boosted = item.withMultiplier(1.5)
        assertEquals(300.0, boosted.grams, 0.01)
        assertEquals(348, boosted.kcal)
    }

    @Test
    fun `recognition engine populates items on success and supports one sentence revision`() = runTest {
        val initial = FoodVisionResult(
            sceneType = SceneType.MEAL,
            mealSummary = "米饭配鸡腿",
            oilAndSauceNote = "含约6g油",
            items = listOf(
                RecognizedFoodItem("米饭", 200.0, 232, 52.0, 5.2, 0.6, "一碗", 0.9f, false, null),
                RecognizedFoodItem("卤鸡腿", 120.0, 220, 4.0, 24.0, 12.0, "一只", 0.85f, false, null)
            )
        )
        val revised = initial.copy(
            items = listOf(
                RecognizedFoodItem("米饭", 100.0, 116, 26.0, 2.6, 0.3, "半碗", 0.92f, false, null),
                RecognizedFoodItem("去皮鸡腿", 100.0, 150, 2.0, 23.0, 5.5, "去皮", 0.9f, false, null)
            )
        )
        val fakeClient = FakeFoodVisionClient(
            analyzeResponse = Result.success(initial),
            reviseResponse = Result.success(revised)
        )
        val engine = CameraRecognitionEngine(
            visionClient = fakeClient,
            loadAiConfig = { AiConfigPrefs(apiKey = "test-key") }
        )

        val stateAfterAnalyze = engine.analyze(
            currentState = CameraUiState(
                photoBase64 = "BASE64",
                thumbnailPath = "/tmp/thumb.jpg",
                userHint = "少油"
            )
        )
        assertFalse(stateAfterAnalyze.isLoading)
        assertEquals(2, stateAfterAnalyze.items.size)
        assertEquals(452, stateAfterAnalyze.totalKcal)
        assertEquals(null, stateAfterAnalyze.errorMessage)

        val stateAfterRevise = engine.revise(
            currentState = stateAfterAnalyze,
            correctionText = "米饭吃了一半，鸡腿去皮了"
        )
        assertEquals("米饭吃了一半，鸡腿去皮了", fakeClient.lastCorrection)
        assertEquals(266, stateAfterRevise.totalKcal)
        assertEquals("去皮鸡腿", stateAfterRevise.items[1].name)
    }

    @Test
    fun `missing api key flags prompt while preserving thumbnail`() = runTest {
        val fakeClient = FakeFoodVisionClient(
            analyzeResponse = Result.failure(VisionException.MissingApiKey())
        )
        val engine = CameraRecognitionEngine(
            visionClient = fakeClient,
            loadAiConfig = { AiConfigPrefs(apiKey = "") }
        )
        val res = engine.analyze(
            CameraUiState(photoBase64 = "B64", thumbnailPath = "/tmp/keep.jpg")
        )
        assertTrue(res.isMissingApiKey)
        assertEquals("/tmp/keep.jpg", res.thumbnailPath)
        assertTrue(res.errorMessage!!.contains("API Key"))
    }

    @Test
    fun `text meal analysis populates items without photo and supports follow-up revision`() = runTest {
        val textParsed = FoodVisionResult(
            sceneType = SceneType.MEAL,
            mealSummary = "米饭配番茄炒蛋",
            oilAndSauceNote = "含约8g炒菜油",
            items = listOf(
                RecognizedFoodItem("白米饭", 120.0, 139, 31.1, 3.1, 0.4, "半碗", 0.9f, false, null),
                RecognizedFoodItem("番茄炒蛋", 180.0, 215, 9.0, 11.5, 14.2, "半盘", 0.85f, false, null)
            )
        )
        val fakeClient = FakeFoodVisionClient(
            analyzeResponse = Result.success(textParsed),
            textResponse = Result.success(textParsed)
        )
        val engine = CameraRecognitionEngine(
            visionClient = fakeClient,
            loadAiConfig = { AiConfigPrefs(apiKey = "test-key") }
        )

        val res = engine.analyzeText(
            currentState = CameraUiState(),
            mealDescription = "半碗米饭 + 番茄炒蛋"
        )
        assertFalse(res.isLoading)
        assertEquals("半碗米饭 + 番茄炒蛋", fakeClient.lastTextDescription)
        assertEquals(2, res.items.size)
        assertEquals(354, res.totalKcal)
        assertEquals(null, res.photoBase64)
        assertEquals("半碗米饭 + 番茄炒蛋", res.textMealDescription)

        val revised = engine.revise(res, "米饭没吃")
        assertTrue(fakeClient.lastTextDescription!!.contains("米饭没吃"))
        assertFalse(revised.isRevising)
    }
}
