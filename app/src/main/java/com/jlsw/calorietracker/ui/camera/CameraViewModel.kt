package com.jlsw.calorietracker.ui.camera

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.core.calc.NutritionSanityChecker
import com.jlsw.calorietracker.core.calc.NutritionSnapshot
import com.jlsw.calorietracker.data.ai.FoodVisionClient
import com.jlsw.calorietracker.data.ai.FoodVisionResult
import com.jlsw.calorietracker.data.ai.ImagePreprocessor
import com.jlsw.calorietracker.data.ai.NormalizedCropRect
import com.jlsw.calorietracker.data.ai.RecognizedFoodItem
import com.jlsw.calorietracker.data.ai.SceneType
import com.jlsw.calorietracker.data.ai.VisionException
import com.jlsw.calorietracker.data.local.AiConfigPrefs
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.util.concurrent.atomic.AtomicLong

data class EditableFoodItem(
    val localId: Long,
    val name: String,
    val baseSnapshot: NutritionSnapshot,
    val current: NutritionSnapshot,
    val portionHint: String,
    val confidence: Float
) {
    val grams: Double get() = current.grams
    val kcal: Int get() = current.kcal
    val carbsG: Double get() = current.carbsG
    val proteinG: Double get() = current.proteinG
    val fatG: Double get() = current.fatG
    val adjustedBySanityCheck: Boolean get() = current.adjustedBySanityCheck
    val sanityNote: String? get() = current.sanityNote

    fun withUpdatedGrams(newGrams: Double): EditableFoodItem =
        copy(current = NutritionSanityChecker.scaleByGrams(baseSnapshot, newGrams))

    fun withMultiplier(multiplier: Double): EditableFoodItem =
        copy(current = NutritionSanityChecker.scaleByMultiplier(baseSnapshot, multiplier))

    fun toRecognized(): RecognizedFoodItem = RecognizedFoodItem(
        name = name,
        grams = grams,
        kcal = kcal,
        carbsG = carbsG,
        proteinG = proteinG,
        fatG = fatG,
        portionHint = portionHint,
        confidence = confidence,
        adjustedBySanityCheck = adjustedBySanityCheck,
        sanityNote = sanityNote
    )

    companion object {
        fun fromRecognized(id: Long, recognized: RecognizedFoodItem): EditableFoodItem {
            val snap = NutritionSnapshot(
                grams = recognized.grams,
                kcal = recognized.kcal,
                carbsG = recognized.carbsG,
                proteinG = recognized.proteinG,
                fatG = recognized.fatG,
                adjustedBySanityCheck = recognized.adjustedBySanityCheck,
                sanityNote = recognized.sanityNote
            )
            return EditableFoodItem(
                localId = id,
                name = recognized.name,
                baseSnapshot = snap,
                current = snap,
                portionHint = recognized.portionHint,
                confidence = recognized.confidence
            )
        }
    }
}

data class CameraUiState(
    val pendingCropUri: Uri? = null,
    val photoBase64: String? = null,
    val thumbnailPath: String? = null,
    val textMealDescription: String = "",
    val userHint: String = "",
    val mealType: MealType = defaultMealTypeForNow(),
    val sceneType: SceneType = SceneType.MEAL,
    val mealSummary: String = "",
    val oilAndSauceNote: String = "",
    val items: List<EditableFoodItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRevising: Boolean = false,
    val errorMessage: String? = null,
    val isMissingApiKey: Boolean = false,
    val saving: Boolean = false
) {
    val totalKcal: Int get() = items.sumOf { it.kcal }
    val totalCarbsG: Double get() = items.sumOf { it.carbsG }
    val totalProteinG: Double get() = items.sumOf { it.proteinG }
    val totalFatG: Double get() = items.sumOf { it.fatG }
    val canReviseWithAi: Boolean get() = photoBase64 != null || textMealDescription.isNotBlank()
}

fun defaultMealTypeForNow(hour: Int = LocalTime.now().hour): MealType = when {
    hour < 10 -> MealType.BREAKFAST
    hour < 15 -> MealType.LUNCH
    hour < 21 -> MealType.DINNER
    else -> MealType.SNACK
}

class CameraRecognitionEngine(
    private val visionClient: FoodVisionClient,
    private val loadAiConfig: suspend () -> AiConfigPrefs
) {
    private val idCounter = AtomicLong(1L)

    suspend fun analyze(currentState: CameraUiState): CameraUiState {
        val base64 = currentState.photoBase64
            ?: return currentState.copy(isLoading = false, errorMessage = "请先拍照或选择照片")
        val config = loadAiConfig()
        val result = visionClient.analyzeFood(config, base64, currentState.userHint.ifBlank { null })
        return applyResult(currentState, result)
    }

    suspend fun analyzeText(currentState: CameraUiState, mealDescription: String): CameraUiState {
        val clean = mealDescription.trim()
        if (clean.isBlank()) {
            return currentState.copy(isLoading = false, errorMessage = "请先输入这一餐吃了什么")
        }
        val config = loadAiConfig()
        val stateWithText = currentState.copy(
            photoBase64 = null,
            thumbnailPath = null,
            textMealDescription = clean
        )
        val result = visionClient.analyzeFoodText(config, clean)
        return applyResult(stateWithText, result)
    }

    suspend fun revise(currentState: CameraUiState, correctionText: String): CameraUiState {
        if (correctionText.isBlank()) return currentState.copy(isRevising = false)

        val base64 = currentState.photoBase64
        if (base64 != null) {
            val config = loadAiConfig()
            val previous = FoodVisionResult(
                sceneType = currentState.sceneType,
                mealSummary = currentState.mealSummary,
                oilAndSauceNote = currentState.oilAndSauceNote,
                items = currentState.items.map { it.toRecognized() }
            )
            val result = visionClient.reviseFood(config, base64, previous, correctionText)
            return applyResult(currentState, result)
        }

        if (currentState.textMealDescription.isNotBlank()) {
            val combined = "${currentState.textMealDescription}；补充修正：${correctionText.trim()}"
            val config = loadAiConfig()
            val result = visionClient.analyzeFoodText(config, combined)
            return applyResult(currentState.copy(textMealDescription = combined), result)
        }

        return currentState.copy(isRevising = false, errorMessage = "缺少原图或文字描述，无法重新估算")
    }

    private fun applyResult(
        currentState: CameraUiState,
        result: Result<FoodVisionResult>
    ): CameraUiState {
        return result.fold(
            onSuccess = { parsed ->
                currentState.copy(
                    isLoading = false,
                    isRevising = false,
                    errorMessage = null,
                    isMissingApiKey = false,
                    sceneType = parsed.sceneType,
                    mealSummary = parsed.mealSummary,
                    oilAndSauceNote = parsed.oilAndSauceNote,
                    items = parsed.items.map {
                        EditableFoodItem.fromRecognized(idCounter.getAndIncrement(), it)
                    }
                )
            },
            onFailure = { error ->
                val isMissing = error is VisionException.MissingApiKey
                val message = (error as? VisionException)?.userMessage
                    ?: error.message
                    ?: "识别失败，请重试"
                currentState.copy(
                    isLoading = false,
                    isRevising = false,
                    errorMessage = message,
                    isMissingApiKey = isMissing
                )
            }
        )
    }
}

class CameraViewModel(
    private val repository: HealthRepository,
    private val visionClient: FoodVisionClient,
    private val imagePreprocessor: ImagePreprocessor
) : ViewModel() {

    private val idGenerator = AtomicLong(10_000L)
    private val engine = CameraRecognitionEngine(
        visionClient = visionClient,
        loadAiConfig = { repository.getAiConfigOnce() }
    )

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun resetSession() {
        _uiState.value = CameraUiState(mealType = defaultMealTypeForNow())
    }

    fun updateHint(hint: String) {
        _uiState.update { it.copy(userHint = hint) }
    }

    fun setMealType(type: MealType) {
        _uiState.update { it.copy(mealType = type) }
    }

    fun setPendingCropUri(uri: Uri?) {
        _uiState.update { it.copy(pendingCropUri = uri) }
    }

    fun clearPendingCropAndCleanup() {
        val uri = _uiState.value.pendingCropUri
        if (uri != null) {
            cleanupTempCapture(uri)
        }
        _uiState.update { it.copy(pendingCropUri = null) }
    }

    fun processImageAndAnalyze(
        uri: Uri,
        cropRect: NormalizedCropRect? = null,
        onReadyForResultScreen: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    pendingCropUri = null,
                    textMealDescription = "",
                    isLoading = true,
                    errorMessage = null,
                    isMissingApiKey = false,
                    items = emptyList()
                )
            }
            onReadyForResultScreen()

            val prepared = imagePreprocessor.prepare(uri, cropRect).getOrElse { err ->
                cleanupTempCapture(uri)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "照片预处理失败：${err.message ?: "请重新拍照"}"
                    )
                }
                return@launch
            }
            cleanupTempCapture(uri)

            _uiState.update {
                it.copy(
                    photoBase64 = prepared.apiBase64Jpeg,
                    thumbnailPath = prepared.thumbnailPath
                )
            }
            val updated = engine.analyze(_uiState.value)
            _uiState.value = updated
        }
    }

    fun analyzeTextMeal(
        description: String,
        mealType: MealType? = null,
        onReadyForResultScreen: () -> Unit
    ) {
        val clean = description.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _uiState.update {
                CameraUiState(
                    mealType = mealType ?: defaultMealTypeForNow(),
                    textMealDescription = clean,
                    isLoading = true
                )
            }
            onReadyForResultScreen()
            _uiState.value = engine.analyzeText(_uiState.value, clean)
        }
    }

    fun retryAnalyze() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isLoading = true, errorMessage = null, isMissingApiKey = false) }
            _uiState.value = if (state.photoBase64 != null) {
                engine.analyze(_uiState.value)
            } else {
                engine.analyzeText(_uiState.value, state.textMealDescription)
            }
        }
    }

    fun reviseWithAi(correctionText: String) {
        if (correctionText.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRevising = true, errorMessage = null) }
            _uiState.value = engine.revise(_uiState.value, correctionText)
        }
    }

    fun updateItemGrams(localId: Long, newGrams: Double) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.localId == localId) item.withUpdatedGrams(newGrams) else item
                }
            )
        }
    }

    fun applyItemMultiplier(localId: Long, multiplier: Double) {
        _uiState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.localId == localId) item.withMultiplier(multiplier) else item
                }
            )
        }
    }

    fun removeItem(localId: Long) {
        _uiState.update { state ->
            state.copy(items = state.items.filterNot { it.localId == localId })
        }
    }

    fun addManualItemToResult(
        name: String,
        kcal: Int,
        grams: Double = 0.0,
        carbsG: Double = 0.0,
        proteinG: Double = 0.0,
        fatG: Double = 0.0
    ) {
        val snap = NutritionSnapshot(
            grams = grams.coerceAtLeast(0.0),
            kcal = kcal.coerceAtLeast(0),
            carbsG = carbsG.coerceAtLeast(0.0),
            proteinG = proteinG.coerceAtLeast(0.0),
            fatG = fatG.coerceAtLeast(0.0)
        )
        val item = EditableFoodItem(
            localId = idGenerator.getAndIncrement(),
            name = name.ifBlank { "手动录入食物" },
            baseSnapshot = snap,
            current = snap,
            portionHint = "手动添加",
            confidence = 1.0f
        )
        _uiState.update { state ->
            state.copy(
                errorMessage = null,
                items = state.items + item
            )
        }
    }

    fun saveCurrentMeal(onSaved: () -> Unit) {
        val state = _uiState.value
        if (state.items.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true) }
            val noteParts = listOfNotNull(
                state.mealSummary.takeIf { it.isNotBlank() },
                state.oilAndSauceNote.takeIf { it.isNotBlank() }
            ).joinToString(" · ")

            repository.saveMeal(
                date = DateUtils.todayDate(),
                mealType = state.mealType,
                photoPath = state.thumbnailPath,
                note = noteParts,
                items = state.items.map { item ->
                    MealItemEntity(
                        mealRecordId = 0L,
                        name = item.name,
                        grams = item.grams,
                        kcal = item.kcal,
                        carbsG = item.carbsG,
                        proteinG = item.proteinG,
                        fatG = item.fatG,
                        portionHint = item.portionHint,
                        confidence = item.confidence
                    )
                }
            )
            _uiState.value = CameraUiState(mealType = defaultMealTypeForNow())
            onSaved()
        }
    }

    fun saveQuickManualMeal(
        mealType: MealType,
        name: String,
        kcal: Int,
        carbsG: Double,
        proteinG: Double,
        fatG: Double,
        onSaved: () -> Unit
    ) {
        if (name.isBlank() || kcal <= 0) return
        viewModelScope.launch {
            repository.saveMeal(
                date = DateUtils.todayDate(),
                mealType = mealType,
                photoPath = null,
                note = "快速手记",
                items = listOf(
                    MealItemEntity(
                        mealRecordId = 0L,
                        name = name.trim(),
                        grams = 0.0,
                        kcal = kcal,
                        carbsG = carbsG.coerceAtLeast(0.0),
                        proteinG = proteinG.coerceAtLeast(0.0),
                        fatG = fatG.coerceAtLeast(0.0),
                        portionHint = "手动记录",
                        confidence = 1.0f
                    )
                )
            )
            onSaved()
        }
    }

    fun discardUnusedThumbnail() {
        val thumb = _uiState.value.thumbnailPath
        if (thumb != null) {
            imagePreprocessor.deleteThumbnail(thumb)
        }
        resetSession()
    }

    private fun cleanupTempCapture(uri: Uri) {
        if (uri.scheme == "file") {
            val path = uri.path ?: return
            if (path.contains("captures")) {
                runCatching { java.io.File(path).delete() }
            }
        }
    }

    companion object {
        fun factory(
            repository: HealthRepository,
            visionClient: FoodVisionClient,
            imagePreprocessor: ImagePreprocessor
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CameraViewModel(repository, visionClient, imagePreprocessor) as T
        }
    }
}
