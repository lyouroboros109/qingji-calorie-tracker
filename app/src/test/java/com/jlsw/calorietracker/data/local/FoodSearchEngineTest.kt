package com.jlsw.calorietracker.data.local

import com.jlsw.calorietracker.data.local.entity.CustomFoodEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FoodSearchEngineTest {

    @Test
    fun `parses bundled cn_food_db asset and searches Chinese foods and custom foods accurately`() {
        val assetFile = listOf(
            File("src/main/assets/cn_food_db.json"),
            File("app/src/main/assets/cn_food_db.json")
        ).first { it.exists() }
        val builtIn = FoodSearchEngine.parseBuiltInJson(assetFile.readText(Charsets.UTF_8))
        assertTrue("Expected >1000 built-in foods", builtIn.size > 1000)

        val custom = listOf(
            FoodCatalogItem.fromCustom(
                CustomFoodEntity(
                    id = 7L,
                    name = "我的自制米饭便当",
                    category = "常见中餐",
                    kcalPer100g = 150,
                    carbsPer100g = 20.0,
                    proteinPer100g = 9.0,
                    fatPer100g = 3.5,
                    defaultUnitLabel = "盒",
                    defaultUnitGrams = 350,
                    createdAtEpochMs = 1L
                )
            )
        )

        val riceHits = FoodSearchEngine.search(builtIn, custom, query = "米饭", categoryFilter = null)
        assertTrue(riceHits.isNotEmpty())
        assertEquals("我的自制米饭便当", riceHits.first().name) // custom foods rank first
        assertTrue(riceHits.any { it.name.contains("白米饭") })

        val dishHits = FoodSearchEngine.search(builtIn, custom, query = "番茄炒蛋", categoryFilter = "常见中餐")
        assertTrue(dishHits.any { it.name == "番茄炒蛋" && it.kcalPer100g > 0 })
    }
}
