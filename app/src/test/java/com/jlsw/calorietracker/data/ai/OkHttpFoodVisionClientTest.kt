package com.jlsw.calorietracker.data.ai

import com.jlsw.calorietracker.data.local.AiConfigPrefs
import com.jlsw.calorietracker.data.local.entity.AiProtocol
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OkHttpFoodVisionClientTest {

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpFoodVisionClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = OkHttpFoodVisionClient()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `blank api key fails fast with MissingApiKey`() = runTest {
        val config = AiConfigPrefs(
            presetId = "zhipu_glm4v_flash",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString(),
            modelName = "glm-4v-flash",
            apiKey = "   "
        )
        val result = client.analyzeFood(config, "AAAA", null)
        assertTrue(result.exceptionOrNull() is VisionException.MissingApiKey)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `openai compatible request sends bearer token and parses vision json`() = runTest {
        val innerJson = """{"sceneType":"meal","mealSummary":"鸡蛋","oilAndSauceNote":"","items":[{"name":"水煮蛋","estimatedGrams":55,"kcal":78,"carbsG":0.6,"proteinG":6.5,"fatG":5.3,"portionHint":"1个","confidence":0.95}]}"""
        val responseBody = """{"choices":[{"message":{"content":${kotlinx.serialization.json.JsonPrimitive(innerJson)}}}]}"""
        server.enqueue(MockResponse().setResponseCode(200).setBody(responseBody))

        val config = AiConfigPrefs(
            presetId = "zhipu_glm4v_flash",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/api/paas/v4").toString().trimEnd('/'),
            modelName = "glm-4v-flash",
            apiKey = "test-secret-key"
        )

        val result = client.analyzeFood(config, "BASE64IMG", "一个鸡蛋").getOrThrow()
        assertEquals(1, result.items.size)
        assertEquals("水煮蛋", result.items[0].name)

        val recorded = server.takeRequest()
        assertEquals("/api/paas/v4/chat/completions", recorded.path)
        assertEquals("Bearer test-secret-key", recorded.getHeader("Authorization"))
        val bodyStr = recorded.body.readUtf8()
        assertTrue(bodyStr.contains("data:image/jpeg;base64,BASE64IMG"))
        assertTrue(bodyStr.contains("一个鸡蛋"))
    }

    @Test
    fun `gemini native request posts inline_data and parses candidate text`() = runTest {
        val innerJson = """{"sceneType":"meal","mealSummary":"牛奶","oilAndSauceNote":"","items":[{"name":"纯牛奶","estimatedGrams":250,"kcal":160,"carbsG":12.0,"proteinG":8.0,"fatG":8.8,"portionHint":"1盒","confidence":0.92}]}"""
        val responseBody = """{"candidates":[{"content":{"parts":[{"text":${kotlinx.serialization.json.JsonPrimitive(innerJson)}}]}}]}"""
        server.enqueue(MockResponse().setResponseCode(200).setBody(responseBody))

        val config = AiConfigPrefs(
            presetId = "gemini_25_flash",
            protocol = AiProtocol.GEMINI_NATIVE,
            baseUrl = server.url("").toString().trimEnd('/'),
            modelName = "gemini-2.5-flash",
            apiKey = "gem-key-123"
        )

        val result = client.analyzeFood(config, "GEMBASE64", null).getOrThrow()
        assertEquals("纯牛奶", result.items.single().name)

        val recorded = server.takeRequest()
        assertEquals("/v1beta/models/gemini-2.5-flash:generateContent?key=gem-key-123", recorded.path)
        val bodyStr = recorded.body.readUtf8()
        assertTrue(bodyStr.contains("inline_data"))
        assertTrue(bodyStr.contains("GEMBASE64"))
    }

    @Test
    fun `maps 401 to AuthFailed and 429 to RateLimited`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"message":"invalid key"}}"""))
        server.enqueue(MockResponse().setResponseCode(429).setBody("""{"error":{"message":"quota exceeded"}}"""))

        val config = AiConfigPrefs(
            presetId = "custom",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "test-model",
            apiKey = "k"
        )

        assertTrue(client.analyzeFood(config, "IMG", null).exceptionOrNull() is VisionException.AuthFailed)
        assertTrue(client.analyzeFood(config, "IMG", null).exceptionOrNull() is VisionException.RateLimited)
    }

    @Test
    fun `testConnection returns success on 200 and AuthFailed on 401`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"choices":[{"message":{"content":"OK"}}]}"""))
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"unauthorized"}"""))

        val config = AiConfigPrefs(
            presetId = "custom",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "test-model",
            apiKey = "k"
        )

        assertTrue(client.testConnection(config).isSuccess)
        assertTrue(client.testConnection(config).exceptionOrNull() is VisionException.AuthFailed)
    }

    @Test
    fun `analyzeFoodText parses pure Chinese meal description without image`() = runTest {
        val innerJson = """{"sceneType":"meal","mealSummary":"牛肉面加卤蛋","oilAndSauceNote":"","items":[{"name":"兰州牛肉面","estimatedGrams":400,"kcal":472,"carbsG":76.0,"proteinG":20.8,"fatG":9.2,"portionHint":"1碗","confidence":0.9},{"name":"卤蛋","estimatedGrams":55,"kcal":82,"carbsG":1.0,"proteinG":7.0,"fatG":5.5,"portionHint":"1个","confidence":0.95}]}"""
        val responseBody = """{"choices":[{"message":{"content":${kotlinx.serialization.json.JsonPrimitive(innerJson)}}}]}"""
        server.enqueue(MockResponse().setResponseCode(200).setBody(responseBody))

        val config = AiConfigPrefs(
            presetId = "zhipu_glm4v_flash",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1").toString().trimEnd('/'),
            modelName = "glm-4v-flash",
            apiKey = "test-key"
        )

        val result = client.analyzeFoodText(config, "中午吃了一碗牛肉面加一个卤蛋").getOrThrow()
        assertEquals(2, result.items.size)
        assertEquals("兰州牛肉面", result.items[0].name)
        val reqBody = server.takeRequest().body.readUtf8()
        assertTrue(reqBody.contains("中午吃了一碗牛肉面加一个卤蛋"))
    }

    @Test
    fun `fetchModels parses OpenAI relay models and strips chat completions suffix`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":[{"id":"gpt-4o-mini"},{"id":"deepseek-chat"},{"id":"gpt-4o-mini"}]}"""
            )
        )
        val config = AiConfigPrefs(
            presetId = "custom_openai",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = server.url("/v1/chat/completions").toString(),
            modelName = "",
            apiKey = "relay-key"
        )
        val fetched = client.fetchModels(config).getOrThrow()
        assertEquals(listOf("gpt-4o-mini", "deepseek-chat"), fetched.models)
        assertTrue(fetched.resolvedBaseUrl.endsWith("/v1"))
        val req = server.takeRequest()
        assertEquals("/v1/models", req.path)
        assertEquals("Bearer relay-key", req.getHeader("Authorization"))
    }

    @Test
    fun `fetchModels auto-falls back to v1 models when relay baseUrl omits version segment`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":"not found"}"""))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"data":[{"id":"claude-3-5-sonnet"},{"id":"gemini-2.5-flash"}]}"""
            )
        )
        val rootUrl = server.url("").toString().trimEnd('/')
        val config = AiConfigPrefs(
            presetId = "custom_openai",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            baseUrl = rootUrl,
            modelName = "",
            apiKey = "relay-key"
        )
        val fetched = client.fetchModels(config).getOrThrow()
        assertEquals(listOf("claude-3-5-sonnet", "gemini-2.5-flash"), fetched.models)
        assertEquals("$rootUrl/v1", fetched.resolvedBaseUrl)
        assertEquals("/models", server.takeRequest().path)
        assertEquals("/v1/models", server.takeRequest().path)
    }

    @Test
    fun `fetchModels parses Gemini v1beta models and strips models prefix`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "models": [
                    {"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"]},
                    {"name":"models/text-embedding-004","supportedGenerationMethods":["embedContent"]},
                    {"name":"models/gemini-2.5-pro","supportedGenerationMethods":["generateContent","countTokens"]}
                  ]
                }
                """.trimIndent()
            )
        )
        val config = AiConfigPrefs(
            presetId = "gemini_25_flash",
            protocol = AiProtocol.GEMINI_NATIVE,
            baseUrl = server.url("").toString().trimEnd('/'),
            modelName = "",
            apiKey = "gem-key"
        )
        val fetched = client.fetchModels(config).getOrThrow()
        assertEquals(listOf("gemini-2.5-flash", "gemini-2.5-pro"), fetched.models)
        assertEquals("/v1beta/models?key=gem-key", server.takeRequest().path)
    }
}
