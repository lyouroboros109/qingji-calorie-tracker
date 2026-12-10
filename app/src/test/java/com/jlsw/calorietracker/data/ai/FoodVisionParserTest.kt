package com.jlsw.calorietracker.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodVisionParserTest {

    @Test
    fun `parses clean meal json accurately`() {
        val raw = """
            {
              "sceneType": "meal",
              "mealSummary": "番茄炒蛋配米饭",
              "oilAndSauceNote": "炒菜约含8g烹调油",
              "items": [
                {
                  "name": "白米饭",
                  "estimatedGrams": 180,
                  "kcal": 209,
                  "carbsG": 46.6,
                  "proteinG": 4.7,
                  "fatG": 0.5,
                  "portionHint": "约一标准家用饭碗",
                  "confidence": 0.88
                },
                {
                  "name": "番茄炒蛋",
                  "estimatedGrams": 150,
                  "kcal": 185,
                  "carbsG": 7.5,
                  "proteinG": 9.8,
                  "fatG": 13.0,
                  "portionHint": "约半盘",
                  "confidence": 0.82
                }
              ]
            }
        """.trimIndent()

        val result = FoodVisionParser.parse(raw).getOrThrow()
        assertEquals(SceneType.MEAL, result.sceneType)
        assertEquals("番茄炒蛋配米饭", result.mealSummary)
        assertEquals(2, result.items.size)
        assertEquals("白米饭", result.items[0].name)
        assertEquals(209, result.items[0].kcal)
    }

    @Test
    fun `strips think tags markdown code fences and surrounding prose`() {
        val raw = """
            <think>先看看这是一包零食背面的营养成分表，每100g 1800kJ 约 430kcal。</think>
            好的，这是识别结果：
            ```json
            {
              "sceneType": "nutrition_label",
              "mealSummary": "全麦苏打饼干",
              "oilAndSauceNote": "按包装营养成分表 kJ 换算为 kcal",
              "items": [
                {
                  "name": "全麦苏打饼干",
                  "estimatedGrams": 50,
                  "kcal": 215,
                  "carbsG": 33.0,
                  "proteinG": 5.0,
                  "fatG": 7.0,
                  "portionHint": "约一小袋50g",
                  "confidence": 0.96
                }
              ]
            }
            ```
            祝你饮食健康！
        """.trimIndent()

        val result = FoodVisionParser.parse(raw).getOrThrow()
        assertEquals(SceneType.NUTRITION_LABEL, result.sceneType)
        assertEquals(1, result.items.size)
        assertEquals(215, result.items[0].kcal)
    }

    @Test
    fun `applies nutrition sanity checker to absurd kcal values`() {
        val raw = """
            {
              "sceneType": "meal",
              "mealSummary": "异常测试",
              "oilAndSauceNote": "",
              "items": [
                {
                  "name": "水煮鸡胸肉",
                  "estimatedGrams": 100,
                  "kcal": 1800,
                  "carbsG": 0.0,
                  "proteinG": 24.0,
                  "fatG": 2.0,
                  "portionHint": "一块",
                  "confidence": 0.7
                }
              ]
            }
        """.trimIndent()

        val result = FoodVisionParser.parse(raw).getOrThrow()
        val item = result.items.single()
        assertTrue(item.adjustedBySanityCheck)
        assertEquals(114, item.kcal) // 4*24 + 9*2 = 114
    }

    @Test
    fun `empty items list returns NoFoodDetected failure`() {
        val raw = """{"sceneType":"meal","mealSummary":"","oilAndSauceNote":"","items":[]}"""
        val res = FoodVisionParser.parse(raw)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is VisionException.NoFoodDetected)
    }

    @Test
    fun `corrupt non json text returns ParseFailed failure`() {
        val res = FoodVisionParser.parse("抱歉，我无法识别这张照片。")
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is VisionException.ParseFailed)
    }
}
