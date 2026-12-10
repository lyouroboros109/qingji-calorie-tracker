package com.jlsw.calorietracker.data.ai

import com.jlsw.calorietracker.data.local.entity.AiProtocol

data class AiProviderPreset(
    val id: String,
    val displayName: String,
    val protocol: AiProtocol,
    val baseUrl: String,
    val defaultModel: String,
    val hint: String
)

object AiProviderPresets {
    val ALL: List<AiProviderPreset> = listOf(
        AiProviderPreset(
            id = "zhipu_glm4v_flash",
            displayName = "智谱 GLM-4V-Flash（推荐/免费友好）",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultModel = "glm-4v-flash",
            hint = "在智谱开放平台 (bigmodel.cn) 申请 API Key，支持免费视觉模型，识别中餐表现优秀"
        ),
        AiProviderPreset(
            id = "zhipu_glm4v_plus",
            displayName = "智谱 GLM-4V-Plus（高精度）",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultModel = "glm-4v-plus",
            hint = "智谱高精度视觉模型，复杂多菜与估重更稳"
        ),
        AiProviderPreset(
            id = "qwen_vl_plus",
            displayName = "通义千问 Qwen-VL-Plus",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            defaultModel = "qwen-vl-plus",
            hint = "阿里云百炼 (dashscope.aliyun.com) API Key，对中餐与中文包装营养表识别准确"
        ),
        AiProviderPreset(
            id = "gemini_25_flash",
            displayName = "Google Gemini 2.5 Flash",
            protocol = AiProtocol.GEMINI_NATIVE,
            baseUrl = "https://generativelanguage.googleapis.com",
            defaultModel = "gemini-2.5-flash",
            hint = "在 Google AI Studio 申请 Gemini API Key，速度快、免费额度友好"
        ),
        AiProviderPreset(
            id = "custom_openai",
            displayName = "自定义 OpenAI 兼容接口",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4o-mini",
            hint = "适用于 OpenRouter、SiliconFlow 或各类自建/第三方 OpenAI 兼容中转站"
        )
    )

    fun findById(id: String): AiProviderPreset =
        ALL.firstOrNull { it.id == id } ?: ALL.first()
}
