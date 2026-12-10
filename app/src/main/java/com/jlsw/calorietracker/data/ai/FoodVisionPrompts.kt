package com.jlsw.calorietracker.data.ai

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object FoodVisionPrompts {

    val SYSTEM_PROMPT: String = """
你是一名严谨的中国临床营养师与食物视觉估重专家。请分析用户拍摄的照片，只输出严格合法的 JSON 对象，不要输出任何额外解释、寒暄或 Markdown 标记。

核心规则：
1. 自动判断画面类型 sceneType：
   - 如果拍摄的是零食/饮料/预包装食品的「营养成分表」：sceneType 设为 "nutrition_label"。请精准读取表格上的能量与碳水/蛋白质/脂肪；注意中国包装常用千焦(kJ)，必须除以 4.184 换算为千卡(kcal)，再按净含量或用户说明计算实际食用份量。
   - 如果拍摄的是成品餐盘/外卖/自制饭菜/水果/饮品：sceneType 设为 "meal"。结合画面中的餐具参照物（家用饭碗、餐盘、筷子、勺子、外卖餐盒格）拆解出每一道可见主食、菜品与配菜，绝不要把多道菜笼统合并成一项。
2. 中餐炒菜、焖炖、外卖菜品请合理计入烹调油与酱汁热量，并在 oilAndSauceNote 中简要说明（例如“家常炒菜已估算约8g烹调油”）。
3. 保证营养素数值自洽：kcal 应与 4*carbsG + 4*proteinG + 9*fatG 大致一致，所有数值均为非负数。
4. 如果照片模糊或完全不含食物，返回空数组 "items": []。

输出 JSON 固定格式：
{
  "sceneType": "meal",
  "mealSummary": "简短总结这顿饭（15字以内）",
  "oilAndSauceNote": "烹调油/酱汁/营养表换算说明（可为空）",
  "items": [
    {
      "name": "白米饭",
      "estimatedGrams": 180,
      "kcal": 209,
      "carbsG": 46.6,
      "proteinG": 4.7,
      "fatG": 0.5,
      "portionHint": "约一标准家用饭碗",
      "confidence": 0.85
    }
  ]
}
""".trimIndent()

    fun buildAnalyzeUserPrompt(userHint: String?): String {
        val hint = userHint?.trim().orEmpty()
        return if (hint.isEmpty()) {
            "请识别照片中的所有食物并拆解估算克重、热量(kcal)与碳水/蛋白质/脂肪，按规定 JSON 格式输出。"
        } else {
            "请识别照片中的所有食物并拆解估算克重、热量(kcal)与三大营养素。用户补充说明：$hint。请务必结合该补充说明调整份量、去皮/少油或饮品糖度估算，并按规定 JSON 格式输出。"
        }
    }

    fun buildReviseUserPrompt(previousResult: FoodVisionResult, correctionText: String): String {
        val prevJson = buildJsonObject {
            put("sceneType", if (previousResult.sceneType == SceneType.NUTRITION_LABEL) "nutrition_label" else "meal")
            put("mealSummary", previousResult.mealSummary)
            put("oilAndSauceNote", previousResult.oilAndSauceNote)
            put("items", buildJsonArray {
                previousResult.items.forEach { item ->
                    add(buildJsonObject {
                        put("name", item.name)
                        put("estimatedGrams", item.grams)
                        put("kcal", item.kcal)
                        put("carbsG", item.carbsG)
                        put("proteinG", item.proteinG)
                        put("fatG", item.fatG)
                        put("portionHint", item.portionHint)
                        put("confidence", item.confidence)
                    })
                }
            })
        }
        return "这是上一轮针对该照片的识别结果：\n${Json.encodeToString(JsonObject.serializer(), prevJson)}\n\n" +
            "用户补充修正说明：${correctionText.trim()}\n" +
            "请结合原图与用户修正说明重新估算，按完全相同的 JSON 格式输出更新后的完整结果。"
    }

    fun buildAnalyzeTextMealPrompt(mealDescription: String): String {
        return "用户没有拍照，而是用文字描述了这顿饭：「${mealDescription.trim()}」。" +
            "请结合中国常见餐饮份量与《中国食物成分表》常识，将其拆解为具体食物条目，估算每项克重、热量(kcal)与碳水/蛋白质/脂肪，按规定 JSON 格式输出。"
    }
}
