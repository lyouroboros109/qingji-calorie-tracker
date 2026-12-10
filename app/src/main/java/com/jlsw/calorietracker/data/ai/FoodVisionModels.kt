package com.jlsw.calorietracker.data.ai

enum class SceneType(val label: String) {
    MEAL("成品餐盘估算"),
    NUTRITION_LABEL("包装营养成分表")
}

data class RecognizedFoodItem(
    val name: String,
    val grams: Double,
    val kcal: Int,
    val carbsG: Double,
    val proteinG: Double,
    val fatG: Double,
    val portionHint: String,
    val confidence: Float,
    val adjustedBySanityCheck: Boolean,
    val sanityNote: String?
)

data class FoodVisionResult(
    val sceneType: SceneType,
    val mealSummary: String,
    val oilAndSauceNote: String,
    val items: List<RecognizedFoodItem>
)

sealed class VisionException(val userMessage: String, cause: Throwable? = null) :
    Exception(userMessage, cause) {

    class MissingApiKey : VisionException("尚未配置视觉大模型 API Key，请先到设置页粘贴 Key")

    class AuthFailed(detail: String? = null) :
        VisionException(detail ?: "API Key 无效或无该模型访问权限，请到设置页检查并测试连接")

    class RateLimited :
        VisionException("模型请求频率超限或当前额度已用完，请稍后重试或切换其他模型")

    class NetworkTimeout(cause: Throwable? = null) :
        VisionException("网络连接超时或不可用，你可以点击重试，或保留照片手动填热量", cause)

    class ParseFailed(detail: String? = null, cause: Throwable? = null) :
        VisionException(detail ?: "模型返回的数据格式异常，你可以点击重试，或保留照片手动填热量", cause)

    class NoFoodDetected :
        VisionException("未在照片中识别到明确食物，建议重拍或补充一句说明")

    class ServerError(val code: Int, detail: String? = null) :
        VisionException(detail ?: "模型服务暂时异常（HTTP $code），请稍后重试")
}
