package com.jlsw.calorietracker.data.update

import com.jlsw.calorietracker.core.calc.AppVersionComparator
import com.jlsw.calorietracker.data.local.UpdateConfigPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val tagName: String,
    val title: String,
    val releaseNotes: String,
    val apkAssetName: String,
    val apkAssetSizeBytes: Long,
    val apkAssetApiUrl: String
)

sealed class UpdateCheckResult {
    data class Available(val release: ReleaseInfo) : UpdateCheckResult()
    data class UpToDate(val latestTag: String) : UpdateCheckResult()
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val id: Long = 0L,
    val name: String = "",
    val size: Long = 0L,
    val url: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

class GitHubReleaseUpdater(
    private val apiBaseUrl: String = "https://api.github.com"
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val apiClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(false)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun checkLatestRelease(
        config: UpdateConfigPrefs,
        currentVersion: String
    ): Result<UpdateCheckResult> = withContext(Dispatchers.IO) {
        val repo = config.githubRepo.trim().trim('/')
        if (repo.isBlank() || !repo.contains('/')) {
            return@withContext Result.failure(IllegalArgumentException("请填写正确的仓库名，例如 用户名/仓库名"))
        }

        val reqBuilder = Request.Builder()
            .url("${apiBaseUrl.trimEnd('/')}/repos/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Qingji-CalorieTracker")

        if (config.githubToken.isNotBlank()) {
            reqBuilder.header("Authorization", "Bearer ${config.githubToken.trim()}")
        }

        try {
            apiClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                when (resp.code) {
                    in 200..299 -> {
                        val dto = json.decodeFromString<GitHubReleaseDto>(raw)
                        if (dto.tagName.isBlank()) {
                            return@withContext Result.failure(IllegalStateException("仓库 Release 版本号为空"))
                        }
                        if (!AppVersionComparator.isNewer(dto.tagName, currentVersion)) {
                            return@withContext Result.success(UpdateCheckResult.UpToDate(dto.tagName))
                        }
                        val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                            ?: return@withContext Result.failure(IllegalStateException("新版本 ${dto.tagName} 尚未上传 APK 安装包"))

                        val downloadTarget = apkAsset.url.ifBlank { apkAsset.browserDownloadUrl }
                        Result.success(
                            UpdateCheckResult.Available(
                                ReleaseInfo(
                                    tagName = dto.tagName,
                                    title = dto.name.ifBlank { dto.tagName },
                                    releaseNotes = dto.body.trim(),
                                    apkAssetName = apkAsset.name,
                                    apkAssetSizeBytes = apkAsset.size,
                                    apkAssetApiUrl = downloadTarget
                                )
                            )
                        )
                    }
                    401 -> Result.failure(IllegalStateException("GitHub Token 无效或已过期，请检查设置"))
                    403 -> Result.failure(IllegalStateException("GitHub Token 权限不足或请求受限，请确认已授予 Contents 只读权限"))
                    404 -> Result.failure(
                        IllegalStateException(
                            if (config.githubToken.isBlank()) {
                                "当前未填写 GitHub 只读 Token：私人仓库必须填入只读 Token 才能检查更新（点上方按钮 1 分钟生成）"
                            } else {
                                "未找到该仓库的 Release，请确认仓库名正确、Token 已勾选本仓库且已发布版本"
                            }
                        )
                    )
                    else -> Result.failure(IllegalStateException("检查更新失败（HTTP ${resp.code}）"))
                }
            }
        } catch (e: IOException) {
            Result.failure(IllegalStateException("无法连接 GitHub（请确认手机网络可访问 GitHub）：${e.message}", e))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Private GitHub Release asset download:
     * 1) Request API asset URL with Bearer Token & Accept: application/octet-stream without auto-redirect.
     * 2) Follow the 302 Location signed URL using a clean client WITHOUT Authorization header.
     */
    suspend fun downloadApk(
        config: UpdateConfigPrefs,
        assetApiUrl: String,
        destFile: File,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val step1Req = Request.Builder()
                .url(assetApiUrl)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", "Qingji-CalorieTracker")
                .apply {
                    if (config.githubToken.isNotBlank()) {
                        header("Authorization", "Bearer ${config.githubToken.trim()}")
                    }
                }
                .build()

            var redirectUrl: String? = null
            apiClient.newCall(step1Req).execute().use { resp ->
                when (resp.code) {
                    in 300..399 -> {
                        redirectUrl = resp.header("Location")
                            ?: return@withContext Result.failure(IllegalStateException("未获取到下载地址"))
                    }
                    in 200..299 -> {
                        streamToFile(resp.body ?: return@withContext Result.failure(IllegalStateException("空下载流")), destFile, onProgress)
                        return@withContext Result.success(destFile)
                    }
                    401, 403 -> return@withContext Result.failure(IllegalStateException("Token 无下载权限，请检查 Contents 只读权限"))
                    else -> return@withContext Result.failure(IllegalStateException("下载请求失败（HTTP ${resp.code}）"))
                }
            }

            val signedUrl = redirectUrl ?: return@withContext Result.failure(IllegalStateException("缺少签名下载地址"))
            val step2Req = Request.Builder()
                .url(signedUrl)
                .header("User-Agent", "Qingji-CalorieTracker")
                .build()

            downloadClient.newCall(step2Req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("安装包下载失败（HTTP ${resp.code}）"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("空安装包响应"))
                streamToFile(body, destFile, onProgress)
            }
            Result.success(destFile)
        } catch (e: IOException) {
            Result.failure(IllegalStateException("下载中断，请确认手机可正常访问 GitHub：${e.message}", e))
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun streamToFile(
        body: okhttp3.ResponseBody,
        destFile: File,
        onProgress: (Float) -> Unit
    ) {
        destFile.parentFile?.mkdirs()
        val total = body.contentLength()
        body.byteStream().use { input ->
            FileOutputStream(destFile).use { output ->
                val buf = ByteArray(16 * 1024)
                var copied = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    output.write(buf, 0, read)
                    copied += read
                    if (total > 0) {
                        onProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                }
                output.flush()
            }
        }
        onProgress(1f)
    }
}
