package com.jlsw.calorietracker.data.update

import com.jlsw.calorietracker.data.local.UpdateConfigPrefs
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class GitHubReleaseUpdaterTest {

    private lateinit var apiServer: MockWebServer
    private lateinit var cdnServer: MockWebServer
    private lateinit var updater: GitHubReleaseUpdater

    @Before
    fun setUp() {
        apiServer = MockWebServer()
        cdnServer = MockWebServer()
        apiServer.start()
        cdnServer.start()
        updater = GitHubReleaseUpdater(apiBaseUrl = apiServer.url("").toString().trimEnd('/'))
    }

    @After
    fun tearDown() {
        apiServer.shutdown()
        cdnServer.shutdown()
    }

    @Test
    fun `detects newer release from private repo using bearer token`() = runTest {
        val assetUrl = apiServer.url("/repos/me/app/releases/assets/99").toString()
        val body = """
            {
              "tag_name": "v0.2.0",
              "name": "轻记 v0.2.0",
              "body": "- 新增离线食物库\n- 新增自动更新",
              "assets": [
                {
                  "id": 99,
                  "name": "qingji-v0.2.0-debug.apk",
                  "size": 21500000,
                  "url": "$assetUrl"
                }
              ]
            }
        """.trimIndent()
        apiServer.enqueue(MockResponse().setResponseCode(200).setBody(body))

        val config = UpdateConfigPrefs(githubRepo = "me/app", githubToken = "ghp_secret_readonly")
        val check = updater.checkLatestRelease(config, currentVersion = "0.1.1").getOrThrow()

        assertTrue(check is UpdateCheckResult.Available)
        val avail = check as UpdateCheckResult.Available
        assertEquals("v0.2.0", avail.release.tagName)
        assertEquals("qingji-v0.2.0-debug.apk", avail.release.apkAssetName)
        assertEquals(assetUrl, avail.release.apkAssetApiUrl)

        val req = apiServer.takeRequest()
        assertEquals("/repos/me/app/releases/latest", req.path)
        assertEquals("Bearer ghp_secret_readonly", req.getHeader("Authorization"))
    }

    @Test
    fun `returns UpToDate when remote version is not newer`() = runTest {
        val body = """{"tag_name":"v0.2.0","name":"v0.2.0","body":"","assets":[{"id":1,"name":"a.apk","size":10,"url":"https://example.com/a"}]}"""
        apiServer.enqueue(MockResponse().setResponseCode(200).setBody(body))

        val check = updater.checkLatestRelease(
            UpdateConfigPrefs(githubRepo = "me/app", githubToken = "tok"),
            currentVersion = "0.2.0"
        ).getOrThrow()
        assertTrue(check is UpdateCheckResult.UpToDate)
    }

    @Test
    fun `downloads private release asset via 302 redirect WITHOUT forwarding Authorization header to CDN`() = runTest {
        val fakeApkBytes = "PK\u0003\u0004FAKE_APK_PAYLOAD_1234567890".toByteArray()
        val cdnUrl = cdnServer.url("/signed-s3-download?sig=abc").toString()

        apiServer.enqueue(
            MockResponse()
                .setResponseCode(302)
                .setHeader("Location", cdnUrl)
        )
        cdnServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Length", fakeApkBytes.size.toString())
                .setBody(okio.Buffer().write(fakeApkBytes))
        )

        val destFile = File.createTempFile("test_update_", ".apk")
        try {
            var lastProgress = 0f
            val result = updater.downloadApk(
                config = UpdateConfigPrefs(githubRepo = "me/app", githubToken = "ghp_tok"),
                assetApiUrl = apiServer.url("/repos/me/app/releases/assets/99").toString(),
                destFile = destFile,
                onProgress = { p -> lastProgress = p }
            )
            assertTrue(result.isSuccess)
            assertEquals(fakeApkBytes.toList(), destFile.readBytes().toList())
            assertEquals(1f, lastProgress, 0.01f)

            val apiReq = apiServer.takeRequest()
            assertEquals("Bearer ghp_tok", apiReq.getHeader("Authorization"))
            assertEquals("application/octet-stream", apiReq.getHeader("Accept"))

            val cdnReq = cdnServer.takeRequest()
            assertNull("CDN signed redirect must NOT receive GitHub Authorization header", cdnReq.getHeader("Authorization"))
        } finally {
            destFile.delete()
        }
    }

    @Test
    fun `blank token on 404 explains clearly that private repo requires readonly token`() = runTest {
        apiServer.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
        val res = updater.checkLatestRelease(
            UpdateConfigPrefs(githubRepo = "me/private-repo", githubToken = ""),
            currentVersion = "0.2.0"
        )
        assertTrue(res.isFailure)
        val msg = res.exceptionOrNull()?.message.orEmpty()
        assertTrue("Expected clear token prompt, got: $msg", msg.contains("只读 Token"))
        assertTrue("Should not confuse user with repo missing wording, got: $msg", !msg.startsWith("未找到仓库"))
    }
}
