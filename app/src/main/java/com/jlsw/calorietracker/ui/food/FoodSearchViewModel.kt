package com.jlsw.calorietracker.ui.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.data.local.DateUtils
import com.jlsw.calorietracker.data.local.FoodCatalogItem
import com.jlsw.calorietracker.data.local.FoodLibraryRepository
import com.jlsw.calorietracker.data.local.FoodSearchEngine
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.ui.camera.defaultMealTypeForNow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class ScaledCatalogNutrition(
    val grams: Double,
    val kcal: Int,
    val carbsG: Double,
    val proteinG: Double,
    val fatG: Double
)

object FoodPortionCalculator {
    fun scaleFromPer100g(food: FoodCatalogItem, grams: Double): ScaledCatalogNutrition {
        val safeGrams = grams.coerceIn(0.0, 5000.0)
        val factor = safeGrams / 100.0
        return ScaledCatalogNutrition(
            grams = (safeGrams * 10.0).roundToInt() / 10.0,
            kcal = (food.kcalPer100g * factor).roundToInt().coerceAtLeast(0),
            carbsG = (food.carbsPer100g * factor * 10.0).roundToInt() / 10.0,
            proteinG = (food.proteinPer100g * factor * 10.0).roundToInt() / 10.0,
            fatG = (food.fatPer100g * factor * 10.0).roundToInt() / 10.0
        )
    }
}

data class FoodSearchUiState(
    val query: String = "",
    val selectedCategory: String = "全部",
    val selectedMealType: MealType = defaultMealTypeForNow(),
    val results: List<FoodCatalogItem> = emptyList(),
    val recentItems: List<MealItemEntity> = emptyList(),
    val customBowlGrams: Int = 180,
    val totalLibraryCount: Int = 0,
    val isLoadingLibrary: Boolean = true,
    val feedbackMessage: String? = null
)

class FoodSearchViewModel(
    private val foodLibraryRepository: FoodLibraryRepository,
    private val healthRepository: HealthRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val categoryFlow = MutableStateFlow("全部")
    private val mealTypeFlow = MutableStateFlow(defaultMealTypeForNow())
    private val builtInFoodsFlow = MutableStateFlow<List<FoodCatalogItem>>(emptyList())
    private val loadedFlagFlow = MutableStateFlow(false)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val loaded = foodLibraryRepository.getBuiltInFoods()
            builtInFoodsFlow.value = loaded
            loadedFlagFlow.value = true
        }
    }

    private val filterInputsFlow = combine(
        queryFlow,
        categoryFlow,
        mealTypeFlow,
        feedbackFlow
    ) { query, category, mealType, feedback ->
        FilterInputs(query, category, mealType, feedback)
    }

    private val libraryDataFlow = combine(
        builtInFoodsFlow,
        foodLibraryRepository.observeCustomFoods(),
        foodLibraryRepository.observeRecentUniqueItems(12),
        healthRepository.profileFlow,
        loadedFlagFlow
    ) { builtIn, custom, recent, profile, loaded ->
        LibraryBundle(builtIn, custom, recent, profile.customBowlGrams, loaded)
    }

    val uiState: StateFlow<FoodSearchUiState> = combine(
        filterInputsFlow,
        libraryDataFlow
    ) { filters, lib ->
        val rawResults = if (filters.query.isBlank() && filters.category == "全部") {
            // Show custom foods first, then everyday Chinese dishes, then staple/other foods
            val commonDishes = lib.builtIn.filter { it.category == "常见中餐" }
            val others = lib.builtIn.filter { it.category != "常见中餐" }
            (lib.custom + commonDishes + others).take(80)
        } else {
            FoodSearchEngine.search(
                builtIn = lib.builtIn,
                custom = lib.custom,
                query = filters.query,
                categoryFilter = filters.category,
                limit = 80
            )
        }

        FoodSearchUiState(
            query = filters.query,
            selectedCategory = filters.category,
            selectedMealType = filters.mealType,
            results = rawResults,
            recentItems = lib.recent,
            customBowlGrams = lib.customBowlGrams,
            totalLibraryCount = lib.builtIn.size + lib.custom.size,
            isLoadingLibrary = !lib.loaded,
            feedbackMessage = filters.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoodSearchUiState()
    )

    fun updateQuery(q: String) {
        queryFlow.value = q
    }

    fun selectCategory(category: String) {
        categoryFlow.value = category
    }

    fun selectMealType(type: MealType) {
        mealTypeFlow.value = type
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun addCatalogFoodToToday(
        food: FoodCatalogItem,
        grams: Double,
        mealType: MealType,
        portionHint: String
    ) {
        val scaled = FoodPortionCalculator.scaleFromPer100g(food, grams)
        if (scaled.grams <= 0.0 && scaled.kcal <= 0) return
        viewModelScope.launch {
            healthRepository.saveMeal(
                date = DateUtils.todayDate(),
                mealType = mealType,
                photoPath = null,
                note = "食物库记录",
                items = listOf(
                    MealItemEntity(
                        mealRecordId = 0L,
                        name = food.name,
                        grams = scaled.grams,
                        kcal = scaled.kcal,
                        carbsG = scaled.carbsG,
                        proteinG = scaled.proteinG,
                        fatG = scaled.fatG,
                        portionHint = portionHint,
                        confidence = 1.0f
                    )
                )
            )
            feedbackFlow.value = "已记入${mealType.label}：${food.name} ${scaled.kcal} kcal"
        }
    }

    fun relogRecentItem(item: MealItemEntity, mealType: MealType) {
        viewModelScope.launch {
            healthRepository.saveMeal(
                date = DateUtils.todayDate(),
                mealType = mealType,
                photoPath = null,
                note = "最近常吃复记",
                items = listOf(
                    item.copy(
                        id = 0L,
                        mealRecordId = 0L
                    )
                )
            )
            feedbackFlow.value = "已复记至${mealType.label}：${item.name} ${item.kcal} kcal"
        }
    }

    fun saveCustomFood(
        existingId: Long,
        name: String,
        category: String,
        kcalPer100g: Int,
        carbsPer100g: Double,
        proteinPer100g: Double,
        fatPer100g: Double,
        defaultUnitLabel: String,
        defaultUnitGrams: Int
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            foodLibraryRepository.saveCustomFood(
                CustomFoodEntity(
                    id = existingId,
                    name = cleanName,
                    category = category.ifBlank { "常见中餐" },
                    kcalPer100g = kcalPer100g.coerceIn(0, 950),
                    carbsPer100g = carbsPer100g.coerceIn(0.0, 100.0),
                    proteinPer100g = proteinPer100g.coerceIn(0.0, 100.0),
                    fatPer100g = fatPer100g.coerceIn(0.0, 100.0),
                    defaultUnitLabel = defaultUnitLabel.trim().ifBlank { "份" },
                    defaultUnitGrams = defaultUnitGrams.coerceIn(1, 2000),
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            feedbackFlow.value = if (existingId == 0L) "已保存自定义食物「$cleanName」" else "已更新「$cleanName」"
        }
    }

    fun deleteCustomFood(customEntityId: Long, name: String) {
        viewModelScope.launch {
            foodLibraryRepository.deleteCustomFood(customEntityId)
            feedbackFlow.value = "已删除自定义食物「$name」"
        }
    }

    private data class FilterInputs(
        val query: String,
        val category: String,
        val mealType: MealType,
        val feedback: String?
    )

    private data class LibraryBundle(
        val builtIn: List<FoodCatalogItem>,
        val custom: List<FoodCatalogItem>,
        val recent: List<MealItemEntity>,
        val customBowlGrams: Int,
        val loaded: Boolean
    )

    companion object {
        fun factory(
            foodLibraryRepository: FoodLibraryRepository,
            healthRepository: HealthRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FoodSearchViewModel(foodLibraryRepository, healthRepository) as T
        }
    }
}
