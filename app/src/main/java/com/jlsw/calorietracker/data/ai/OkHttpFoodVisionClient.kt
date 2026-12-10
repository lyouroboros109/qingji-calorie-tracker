package com.jlsw.calorietracker.data.ai

import com.jlsw.calorietracker.data.local.AiConfigPrefs
import com.jlsw.calorietracker.data.local.entity.AiProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class OkHttpFoodVisionClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) : FoodVisionClient {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun analyzeFood(
        config: AiConfigPrefs,
        imageBase64: String,
        userHint: String?
    ): Result<FoodVisionResult> {
        val userPrompt = FoodVisionPrompts.buildAnalyzeUserPrompt(userHint)
        return executeVisionRequest(config, imageBase64, userPrompt)
    }

    override suspend fun analyzeFoodText(
        config: AiConfigPrefs,
        mealDescription: String
    ): Result<FoodVisionResult> {
        if (mealDescription.isBlank()) {
            return Result.failure(VisionException.NoFoodDetected())
        }
        val userPrompt = FoodVisionPrompts.buildAnalyzeTextMealPrompt(mealDescription)
        return executeVisionRequest(config, imageBase64 = null, userPrompt = userPrompt)
    }

    override suspend fun reviseFood(
        config: AiConfigPrefs,
        imageBase64: String,
        previousResult: FoodVisionResult,
        correctionText: String
    ): Result<FoodVisionResult> {
        val userPrompt = FoodVisionPrompts.buildReviseUserPrompt(previousResult, correctionText)
        return executeVisionRequest(config, imageBase64, userPrompt)
    }

    override suspend fun testConnection(config: AiConfigPrefs): Result<String> =
        withContext(Dispatchers.IO) {
            if (config.apiKey.isBlank()) {
                return@withContext Result.failure(VisionException.MissingApiKey())
            }
            val cleanBase = AiModelCatalogHelper.normalizeBaseUrl(config.baseUrl)
            val cleanModel = config.modelName.trim()
            if (cleanBase.isBlank() || cleanModel.isBlank()) {
                return@withContext Result.failure(VisionException.ParseFailed("请填写完整的接口地址和模型名称"))
            }

            val request = when (config.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    val bodyObj = buildJsonObject {
                        put("model", cleanModel)
                        put("max_tokens", 16)
                        put("messages", buildJsonArray {
                            add(buildJsonObject {
                                put("role", "user")
                                put("content", "回复OK")
                            })
                        })
                    }
                    Request.Builder()
                        .url("$cleanBase/chat/completions")
                        .header("Authorization", "Bearer ${config.apiKey.trim()}")
                        .header("Content-Type", "application/json")
                        .post(bodyObj.toString().toRequestBody(jsonMediaType))
                        .build()
                }
                AiProtocol.GEMINI_NATIVE -> {
                    val bodyObj = buildJsonObject {
                        put("contents", buildJsonArray {
                            add(buildJsonObject {
                                put("parts", buildJsonArray {
                                    add(buildJsonObject { put("text", "回复OK") })
                                })
                            })
                        })
                    }
                    Request.Builder()
                        .url("$cleanBase/v1beta/models/$cleanModel:generateContent?key=${config.apiKey.trim()}")
                        .header("Content-Type", "application/json")
                        .post(bodyObj.toString().toRequestBody(jsonMediaType))
                        .build()
                }
            }

            executeRawHttp(request).map { "连接成功，模型响应正常" }
        }

    override suspend fun fetchModels(config: AiConfigPrefs): Result<FetchedModelsResult> =
        withContext(Dispatchers.IO) {
            if (config.apiKey.isBlank()) {
                return@withContext Result.failure(VisionException.MissingApiKey())
            }
            val cleanBase = AiModelCatalogHelper.normalizeBaseUrl(config.baseUrl)
            if (cleanBase.isBlank()) {
                return@withContext Result.failure(VisionException.ParseFailed("请先填写接口地址 (Base URL)"))
            }

            when (config.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> fetchOpenAiModels(cleanBase, config.apiKey.trim())
                AiProtocol.GEMINI_NATIVE -> fetchGeminiModels(cleanBase, config.apiKey.trim())
            }
        }

    private fun fetchOpenAiModels(cleanBase: String, apiKey: String): Result<FetchedModelsResult> {
        val primaryReq = Request.Builder()
            .url("$cleanBase/models")
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .get()
            .build()

        val primaryRes = executeRawHttp(primaryReq)
        if (primaryRes.isSuccess) {
            val parsed = parseOpenAiModelIds(primaryRes.getOrThrow())
            if (parsed.isNotEmpty()) {
                return Result.success(FetchedModelsResult(models = parsed, resolvedBaseUrl = cleanBase))
            }
            return Result.failure(VisionException.ParseFailed("中转站返回了空模型列表，请手动填写模型名"))
        }

        val err = primaryRes.exceptionOrNull()
        val is404 = err is VisionException.ServerError && err.code == 404
        if (is404 && !AiModelCatalogHelper.hasVersionSegment(cleanBase)) {
            val fallbackBase = "$cleanBase/v1"
            val fallbackReq = Request.Builder()
                .url("$fallbackBase/models")
                .header("Authorization", "Bearer $apiKey")
                .header("Accept", "application/json")
                .get()
                .build()
            val fallbackRes = executeRawHttp(fallbackReq)
            if (fallbackRes.isSuccess) {
                val parsed = parseOpenAiModelIds(fallbackRes.getOrThrow())
                if (parsed.isNotEmpty()) {
                    return Result.success(FetchedModelsResult(models = parsed, resolvedBaseUrl = fallbackBase))
                }
            }
        }

        return Result.failure(err ?: VisionException.ParseFailed("拉取模型列表失败"))
    }

    private fun fetchGeminiModels(cleanBase: String, apiKey: String): Result<FetchedModelsResult> {
        val req = Request.Builder()
            .url("$cleanBase/v1beta/models?key=$apiKey")
            .header("Accept", "application/json")
            .get()
            .build()
        val raw = executeRawHttp(req).getOrElse { return Result.failure(it) }
        val parsed = parseGeminiModelIds(raw)
        return if (parsed.isNotEmpty()) {
            Result.success(FetchedModelsResult(models = parsed, resolvedBaseUrl = cleanBase))
        } else {
            Result.failure(VisionException.ParseFailed("未解析到可用 Gemini 模型，请手动填写模型名"))
        }
    }

    private fun parseOpenAiModelIds(rawJson: String): List<String> {
        return runCatching {
            val element = json.parseToJsonElement(rawJson)
            val array = when {
                element is JsonObject && element["data"] != null -> element["data"]!!.jsonArray
                element is JsonObject && element["models"] != null -> element["models"]!!.jsonArray
                else -> element.jsonArray
            }
            array.mapNotNull { item ->
                val obj = item as? JsonObject
                val id = obj?.get("id")?.jsonPrimitive?.contentOrNull
                    ?: obj?.get("name")?.jsonPrimitive?.contentOrNull
                    ?: item.jsonPrimitive.contentOrNull
                id?.trim()?.takeIf { it.isNotEmpty() }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    private fun parseGeminiModelIds(rawJson: String): List<String> {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val arr = root["models"]?.jsonArray ?: return emptyList()
            arr.mapNotNull { entry ->
                val obj = entry.jsonObject
                val methods = obj["supportedGenerationMethods"]?.jsonArray
                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                if (methods != null && methods.none { it.equals("generateContent", ignoreCase = true) }) {
                    return@mapNotNull null
                }
                obj["name"]?.jsonPrimitive?.contentOrNull
                    ?.removePrefix("models/")
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }.distinct()
        }.getOrDefault(emptyList())
    }

    private suspend fun executeVisionRequest(
        config: AiConfigPrefs,
        imageBase64: String?,
        userPrompt: String
    ): Result<FoodVisionResult> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(VisionException.MissingApiKey())
        }
        val cleanBase = AiModelCatalogHelper.normalizeBaseUrl(config.baseUrl)
        val cleanModel = config.modelName.trim()
        if (cleanBase.isBlank() || cleanModel.isBlank()) {
            return@withContext Result.failure(VisionException.ParseFailed("接口地址或模型名称为空，请检查设置"))
        }

        val request = when (config.protocol) {
            AiProtocol.OPENAI_COMPATIBLE -> buildOpenAiRequest(cleanBase, cleanModel, config.apiKey.trim(), imageBase64, userPrompt)
            AiProtocol.GEMINI_NATIVE -> buildGeminiRequest(cleanBase, cleanModel, config.apiKey.trim(), imageBase64, userPrompt)
        }

        val rawResponse = executeRawHttp(request).getOrElse { return@withContext Result.failure(it) }
        val textContent = extractModelText(config.protocol, rawResponse)
            ?: return@withContext Result.failure(VisionException.ParseFailed("未从模型响应中提取到文本内容"))

        FoodVisionParser.parse(textContent)
    }

    private fun buildOpenAiRequest(
        baseUrl: String,
        model: String,
        apiKey: String,
        imageBase64: String?,
        userPrompt: String
    ): Request {
        val bodyObj = buildJsonObject {
            put("model", model)
            put("temperature", 0.2)
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", "system")
                    put("content", FoodVisionPrompts.SYSTEM_PROMPT)
                })
                add(buildJsonObject {
                    put("role", "user")
                    if (imageBase64 == null) {
                        put("content", userPrompt)
                    } else {
                        put("content", buildJsonArray {
                            add(buildJsonObject {
                                put("type", "text")
                                put("text", userPrompt)
                            })
                            add(buildJsonObject {
                                put("type", "image_url")
                                put("image_url", buildJsonObject {
                                    put("url", "data:image/jpeg;base64,$imageBase64")
                                })
                            })
                        })
                    }
                })
            })
        }

        return Request.Builder()
            .url("$baseUrl/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(bodyObj.toString().toRequestBody(jsonMediaType))
            .build()
    }

    private fun buildGeminiRequest(
        baseUrl: String,
        model: String,
        apiKey: String,
        imageBase64: String?,
        userPrompt: String
    ): Request {
        val bodyObj = buildJsonObject {
            put("system_instruction", buildJsonObject {
                put("parts", buildJsonArray {
                    add(buildJsonObject { put("text", FoodVisionPrompts.SYSTEM_PROMPT) })
                })
            })
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray {
                        add(buildJsonObject { put("text", userPrompt) })
                        if (imageBase64 != null) {
                            add(buildJsonObject {
                                put("inline_data", buildJsonObject {
                                    put("mime_type", "image/jpeg")
                                    put("data", imageBase64)
                                })
                            })
                        }
                    })
                })
            })
            put("generationConfig", buildJsonObject {
                put("temperature", 0.2)
            })
        }

        return Request.Builder()
            .url("$baseUrl/v1beta/models/$model:generateContent?key=$apiKey")
            .header("Content-Type", "application/json")
            .post(bodyObj.toString().toRequestBody(jsonMediaType))
            .build()
    }

    private fun executeRawHttp(request: Request): Result<String> {
        return try {
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                when (response.code) {
                    in 200..299 -> Result.success(body)
                    401, 403 -> Result.failure(VisionException.AuthFailed())
                    429 -> Result.failure(VisionException.RateLimited())
                    else -> Result.failure(VisionException.ServerError(response.code))
                }
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(VisionException.NetworkTimeout(e))
        } catch (e: IOException) {
            Result.failure(VisionException.NetworkTimeout(e))
        } catch (t: Throwable) {
            Result.failure(VisionException.ServerError(0, "请求失败：${t.message ?: "未知错误"}"))
        }
    }

    private fun extractModelText(protocol: AiProtocol, responseBody: String): String? {
        return runCatching {
            val root: JsonObject = json.parseToJsonElement(responseBody).jsonObject
            when (protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    val content = root["choices"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("message")?.jsonObject?.get("content")
                    when {
                        content == null -> null
                        content is JsonObject -> content.toString()
                        else -> content.jsonPrimitive.contentOrNull
                    }
                }
                AiProtocol.GEMINI_NATIVE -> {
                    root["candidates"]?.jsonArray?.firstOrNull()
                        ?.jsonObject?.get("content")
                        ?.jsonObject?.get("parts")?.jsonArray
                        ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                        ?.joinToString("\n")
                }
            }
        }.getOrNull()
    }
}
