package com.jlsw.calorietracker.data.local

import android.content.Context
import com.jlsw.calorietracker.data.local.dao.CustomFoodDao
import com.jlsw.calorietracker.data.local.dao.MealDao
import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class RawBuiltInFood(
    val id: String,
    val n: String,
    val c: String,
    val k: Int,
    val ch: Double,
    val p: Double,
    val f: Double,
    val ul: String = "份",
    val ug: Int = 100
)

data class FoodCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val kcalPer100g: Int,
    val carbsPer100g: Double,
    val proteinPer100g: Double,
    val fatPer100g: Double,
    val defaultUnitLabel: String,
    val defaultUnitGrams: Int,
    val isCustom: Boolean = false,
    val customEntityId: Long? = null
) {
    companion object {
        fun fromCustom(entity: CustomFoodEntity): FoodCatalogItem = FoodCatalogItem(
            id = "custom_${entity.id}",
            name = entity.name,
            category = entity.category,
            kcalPer100g = entity.kcalPer100g,
            carbsPer100g = entity.carbsPer100g,
            proteinPer100g = entity.proteinPer100g,
            fatPer100g = entity.fatPer100g,
            defaultUnitLabel = entity.defaultUnitLabel,
            defaultUnitGrams = entity.defaultUnitGrams,
            isCustom = true,
            customEntityId = entity.id
        )
    }
}

object FoodSearchEngine {

    val CATEGORIES = listOf(
        "全部",
        "常见中餐",
        "主食谷物",
        "蔬菜菌藻",
        "肉蛋水产",
        "水果",
        "豆奶坚果",
        "零食饮品",
        "我的自定义"
    )

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parseBuiltInJson(rawJson: String): List<FoodCatalogItem> {
        val raw = json.decodeFromString<List<RawBuiltInFood>>(rawJson)
        return raw.map {
            FoodCatalogItem(
                id = it.id,
                name = it.n,
                category = it.c,
                kcalPer100g = it.k,
                carbsPer100g = it.ch,
                proteinPer100g = it.p,
                fatPer100g = it.f,
                defaultUnitLabel = it.ul,
                defaultUnitGrams = it.ug,
                isCustom = false
            )
        }
    }

    fun search(
        builtIn: List<FoodCatalogItem>,
        custom: List<FoodCatalogItem>,
        query: String,
        categoryFilter: String?,
        limit: Int = 60
    ): List<FoodCatalogItem> {
        val q = query.trim().lowercase()
        val onlyCustom = categoryFilter == "我的自定义"
        val effectiveCategory = if (categoryFilter.isNullOrBlank() || categoryFilter == "全部" || onlyCustom) {
            null
        } else {
            categoryFilter
        }

        val pool = if (onlyCustom) custom else (custom + builtIn)
        val filtered = pool.filter { item ->
            val catOk = effectiveCategory == null || item.category == effectiveCategory
            val qOk = q.isEmpty() || item.name.lowercase().contains(q)
            catOk && qOk
        }

        if (q.isEmpty()) {
            return filtered.take(limit)
        }

        // Rank: custom first -> exact match -> startsWith -> shorter name match
        return filtered.sortedWith(
            compareByDescending<FoodCatalogItem> { it.isCustom }
                .thenByDescending { it.name.equals(q, ignoreCase = true) }
                .thenByDescending { it.name.lowercase().startsWith(q) }
                .thenBy { it.name.length }
        ).take(limit)
    }
}

class FoodLibraryRepository(
    private val context: Context,
    private val customFoodDao: CustomFoodDao,
    private val mealDao: MealDao
) {
    @Volatile
    private var cachedBuiltIn: List<FoodCatalogItem>? = null

    suspend fun getBuiltInFoods(): List<FoodCatalogItem> {
        cachedBuiltIn?.let { return it }
        return withContext(Dispatchers.IO) {
            val loaded = runCatching {
                context.assets.open("cn_food_db.json").bufferedReader(Charsets.UTF_8).use {
                    FoodSearchEngine.parseBuiltInJson(it.readText())
                }
            }.getOrDefault(emptyList())
            cachedBuiltIn = loaded
            loaded
        }
    }

    fun observeCustomFoods(): Flow<List<FoodCatalogItem>> =
        customFoodDao.observeAll().map { list -> list.map { FoodCatalogItem.fromCustom(it) } }

    fun observeRecentUniqueItems(limit: Int = 12): Flow<List<MealItemEntity>> =
        mealDao.observeRecentItems(60).map { items ->
            val seen = LinkedHashMap<String, MealItemEntity>()
            for (item in items) {
                val key = "${item.name}_${item.grams.toInt()}_${item.kcal}"
                if (!seen.containsKey(key)) {
                    seen[key] = item
                }
                if (seen.size >= limit) break
            }
            seen.values.toList()
        }

    suspend fun saveCustomFood(entity: CustomFoodEntity) {
        customFoodDao.upsert(entity)
    }

    suspend fun deleteCustomFood(id: Long) {
        customFoodDao.deleteById(id)
    }
}
