package com.jlsw.calorietracker.ui.update

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.data.update.ApkInstaller
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.util.Locale

@Composable
fun AppUpdateDialog(viewModel: AppUpdateViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val release = state.availableRelease

    if (!state.showDialog || release == null) return

    val sizeMb = if (release.apkAssetSizeBytes > 0L) {
        String.format(Locale.US, "%.1f MB", release.apkAssetSizeBytes / 1_048_576.0)
    } else {
        "APK"
    }

    AlertDialog(
        onDismissRequest = { if (!state.downloading) viewModel.dismissDialog() },
        containerColor = CalorieTrackerColors.Card,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "发现新版本 ${release.tagName}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CalorieTrackerColors.PrimaryGreenSoft
                ) {
                    Text(
                        text = sizeMb,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.PrimaryGreen
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "当前版本 v${state.currentVersion} → 最新版本 ${release.tagName}（覆盖安装保留所有本地记录）",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CalorieTrackerColors.Background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    Text(
                        text = release.releaseNotes.ifBlank { "包含新功能升级与体验优化。" },
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        fontSize = 13.sp,
                        color = CalorieTrackerColors.TextPrimary,
                        lineHeight = 19.sp
                    )
                }

                if (state.downloading) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = CalorieTrackerColors.PrimaryGreen,
                            trackColor = CalorieTrackerColors.SurfaceMuted
                        )
                        Text(
                            text = "下载中 ${(state.downloadProgress * 100).toInt()}%...",
                            fontSize = 12.sp,
                            color = CalorieTrackerColors.PrimaryGreen
                        )
                    }
                } else if (!state.statusMessage.isNullOrBlank()) {
                    Text(
                        text = state.statusMessage!!,
                        fontSize = 12.sp,
                        color = if (state.isError) CalorieTrackerColors.OverBudgetRed else CalorieTrackerColors.PrimaryGreen
                    )
                }
            }
        },
        confirmButton = {
            val apkFile = state.downloadedApk
            if (apkFile != null && apkFile.exists()) {
                Button(
                    onClick = {
                        if (!ApkInstaller.canInstallPackages(context)) {
                            Toast.makeText(
                                context,
                                "请先开启「允许来自此来源的应用」，返回后再点立即安装",
                                Toast.LENGTH_LONG
                            ).show()
                            ApkInstaller.openInstallPermissionSettings(context)
                        } else {
                            runCatching {
                                ApkInstaller.launchInstaller(context, apkFile)
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    "拉起安装器失败：${err.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                ) {
                    Text("立即安装", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = {
                        val dest = ApkInstaller.updateApkFile(context, release.tagName)
                        viewModel.downloadAvailableApk(dest)
                    },
                    enabled = !state.downloading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                ) {
                    Text(
                        if (state.downloading) "下载中..." else "立即下载更新",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.dismissDialog() },
                enabled = !state.downloading
            ) {
                Text("稍后再说")
            }
        }
    )
}
