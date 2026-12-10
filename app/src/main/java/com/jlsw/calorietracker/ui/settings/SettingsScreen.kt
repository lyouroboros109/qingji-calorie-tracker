package com.jlsw.calorietracker.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.data.ai.AiModelCatalogHelper
import com.jlsw.calorietracker.data.ai.AiProviderPresets
import com.jlsw.calorietracker.data.local.AppThemeMode
import com.jlsw.calorietracker.data.local.entity.AiProtocol
import com.jlsw.calorietracker.data.update.ApkInstaller
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import com.jlsw.calorietracker.ui.update.AppUpdateViewModel
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    updateViewModel: AppUpdateViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.uiState.collectAsStateWithLifecycle()
    var showApiKey by remember { mutableStateOf(false) }
    var showGithubToken by remember { mutableStateOf(false) }
    val currentVersion = remember { ApkInstaller.currentVersionName(context) }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearFeedback()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.saveReminders()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.buildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    Toast.makeText(context, "备份文件导出成功", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "导出失败：${it.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (raw != null) {
                    viewModel.importBackupJson(raw)
                } else {
                    Toast.makeText(context, "无法读取所选备份文件", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val currentPreset = AiProviderPresets.findById(state.presetId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
            }
            Text("设置", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 0: Appearance Theme Switcher (Light Stone / Dark Obsidian / System)
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("外观主题", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "支持浅色石白 + 柔雾紫与暗夜黑双主题，点击立即生效。",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        SelectablePill(
                            text = mode.label,
                            selected = state.themeMode == mode,
                            onClick = { viewModel.selectThemeMode(mode) }
                        )
                    }
                }
            }

            // Section 1: AI Vision Configuration
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI 拍照 / 文字识餐配置", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "选一个厂商预设，粘贴自己的 API Key 即可使用拍照识菜、营养表识别与 AI 文字记餐（Key 仅保存在手机本地）。",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AiProviderPresets.ALL.forEach { preset ->
                        SelectablePill(
                            text = preset.displayName,
                            selected = state.presetId == preset.id,
                            onClick = { viewModel.selectPreset(preset) }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(currentPreset.hint, fontSize = 12.sp, color = CalorieTrackerColors.Primary)

                if (state.presetId == "custom_openai") {
                    Spacer(Modifier.height(10.dp))
                    Text("中转站接口协议", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiProtocol.entries.forEach { proto ->
                            SelectablePill(
                                text = proto.label,
                                selected = state.protocol == proto,
                                onClick = { viewModel.updateProtocol(proto) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.apiKey,
                    onValueChange = viewModel::updateApiKey,
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "显示/隐藏 Key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.baseUrl,
                    onValueChange = viewModel::updateBaseUrl,
                    label = { Text("接口地址 (Base URL，中转站填域名或 /v1 均可)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.modelName,
                        onValueChange = viewModel::updateModelName,
                        label = { Text("视觉模型名称") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { viewModel.fetchModelsFromEndpoint() },
                        enabled = !state.fetchingModels,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            if (state.fetchingModels) " 拉取中" else " 拉取模型",
                            fontSize = 12.sp
                        )
                    }
                }

                state.modelFetchError?.let { fetchErr ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = fetchErr,
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.OverBudgetRed
                    )
                }

                state.testStatusMessage?.let { status ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = status,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (state.testSucceeded) CalorieTrackerColors.PrimaryGreen else CalorieTrackerColors.OverBudgetRed
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.testAiConnection() },
                        enabled = !state.testingConnection,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (state.testingConnection) "测试中..." else "测试连接")
                    }
                    Button(
                        onClick = { viewModel.saveAiConfig() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("保存配置", color = Color.White)
                    }
                }
            }

            // Section 2: Personal Targets & Preferences
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("每日目标与偏好", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.calorieTargetText,
                        onValueChange = viewModel::updateCalorieTarget,
                        label = { Text("每日热量 (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.waterTargetText,
                        onValueChange = viewModel::updateWaterTarget,
                        label = { Text("每日饮水 (ml)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.targetWeightText,
                        onValueChange = viewModel::updateTargetWeight,
                        label = { Text("目标体重 (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.dailyStepTargetText,
                        onValueChange = viewModel::updateDailyStepTarget,
                        label = { Text("每日步数目标") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.customBowlGramsText,
                    onValueChange = viewModel::updateCustomBowlGrams,
                    label = { Text("我家标准饭碗克重 (g，默认 180g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("三大营养素目标占比 (%)", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.carbPctText,
                        onValueChange = viewModel::updateCarbPct,
                        label = { Text("碳水%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.proteinPctText,
                        onValueChange = viewModel::updateProteinPct,
                        label = { Text("蛋白%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.fatPctText,
                        onValueChange = viewModel::updateFatPct,
                        label = { Text("脂肪%") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text("按活动量、目标与节奏重算推荐热量", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ActivityLevel.entries.forEach { lvl ->
                        SelectablePill(
                            text = lvl.label,
                            selected = state.profile.activityLevel == lvl,
                            onClick = { viewModel.updateActivityAndGoal(lvl, state.profile.goalMode) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoalMode.entries.forEach { mode ->
                        SelectablePill(
                            text = mode.label,
                            selected = state.profile.goalMode == mode,
                            onClick = { viewModel.updateActivityAndGoal(state.profile.activityLevel, mode) }
                        )
                    }
                }
                if (state.profile.goalMode == GoalMode.LOSE) {
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LossPace.entries.forEach { pace ->
                            SelectablePill(
                                text = "${pace.label} (-${pace.deficitKcal})",
                                selected = state.profile.lossPace == pace,
                                onClick = {
                                    viewModel.updateActivityAndGoal(
                                        state.profile.activityLevel,
                                        GoalMode.LOSE,
                                        pace
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("运动消耗抵扣今日预算", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("开启后：还可吃 = 目标 - 饮食 + 运动", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                    }
                    Switch(
                        checked = state.includeExerciseInBudget,
                        onCheckedChange = viewModel::updateIncludeExercise,
                        colors = SwitchDefaults.colors(checkedTrackColor = CalorieTrackerColors.PrimaryGreen)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { viewModel.saveTargets() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存每日目标与偏好", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Section 3: Local Meal & Water Reminders
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("本地定时提醒（三餐 & 喝水）", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "纯本地系统定时通知，不挂常驻后台，也不走任何第三方推送服务。",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("三餐记餐提醒", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("按下方时间提醒记录早 / 午 / 晚餐", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                    }
                    Switch(
                        checked = state.mealReminderEnabled,
                        onCheckedChange = viewModel::setMealReminderEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = CalorieTrackerColors.PrimaryGreen)
                    )
                }

                if (state.mealReminderEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = state.breakfastTime,
                            onValueChange = viewModel::updateBreakfastTime,
                            label = { Text("早餐") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.lunchTime,
                            onValueChange = viewModel::updateLunchTime,
                            label = { Text("午餐") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = state.dinnerTime,
                            onValueChange = viewModel::updateDinnerTime,
                            label = { Text("晚餐") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("白天定时喝水提醒", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("09:00 ~ 21:00 每隔 2 小时轻提醒一次", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                    }
                    Switch(
                        checked = state.waterReminderEnabled,
                        onCheckedChange = viewModel::setWaterReminderEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = CalorieTrackerColors.WaterBlue)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val needsNotif = state.mealReminderEnabled || state.waterReminderEnabled
                        if (needsNotif &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.saveReminders()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存提醒设置", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Section 4: Private GitHub Repo Auto-Update
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("应用更新（私人 GitHub 仓库）", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CalorieTrackerColors.PrimaryGreenSoft
                    ) {
                        Text(
                            text = "v$currentVersion",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.PrimaryGreen
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "检索你自己的私人 GitHub Release 最新版本并一键下载覆盖安装（Token 仅存本机，不写入代码也不进备份）。",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "仓库已默认预填，仅需填入一次你的只读 Token（仅选本仓库并只勾 Contents: Read-only），后续升级永久保留。",
                    fontSize = 11.sp,
                    color = CalorieTrackerColors.Primary,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/settings/personal-access-tokens/new")
                            )
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(context, "无法打开浏览器，请手动访问 github.com 设置页", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(" 一键去 GitHub 生成只读 Token", fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = state.githubRepo,
                    onValueChange = viewModel::updateGithubRepo,
                    label = { Text("GitHub 仓库 (用户名/仓库名)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.githubToken,
                    onValueChange = viewModel::updateGithubToken,
                    label = { Text("GitHub 只读 Token (github_pat_...)") },
                    singleLine = true,
                    visualTransformation = if (showGithubToken) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showGithubToken = !showGithubToken }) {
                            Icon(
                                imageVector = if (showGithubToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "显示/隐藏 Token"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("启动时自动检查新版本", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("仅在已填写 Token 时静默检查一次", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                    }
                    Switch(
                        checked = state.autoCheckOnLaunch,
                        onCheckedChange = viewModel::updateAutoCheckOnLaunch,
                        colors = SwitchDefaults.colors(checkedTrackColor = CalorieTrackerColors.PrimaryGreen)
                    )
                }

                updateState.statusMessage?.let { msg ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (updateState.isError) CalorieTrackerColors.OverBudgetRed else CalorieTrackerColors.PrimaryGreen
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.saveUpdateConfig(showToast = true) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("保存更新配置")
                    }
                    Button(
                        onClick = {
                            val cfg = viewModel.buildCurrentUpdateConfig()
                            viewModel.saveUpdateConfig(showToast = false)
                            updateViewModel.checkManually(cfg)
                        },
                        enabled = !updateState.checking && !updateState.downloading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            when {
                                updateState.checking -> "检查中..."
                                updateState.downloading -> "下载 ${(updateState.downloadProgress * 100).toInt()}%"
                                else -> "立即检查更新"
                            },
                            color = Color.White
                        )
                    }
                }

                if (updateState.availableRelease != null && !updateState.showDialog) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { updateViewModel.reopenDialogIfAvailable() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("查看新版本 ${updateState.availableRelease!!.tagName}")
                    }
                }
            }

            // Section 5: Local JSON Backup
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("本地数据备份", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "导出所有饮食、自定义食物、饮水、运动、轻断食与体重围度记录为本地 JSON 文件（安全起见不包含 API Key 与 GitHub Token）。",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { exportLauncher.launch("qingji_backup_${LocalDate.now()}.json") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("导出备份")
                    }
                    OutlinedButton(
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("导入恢复")
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (state.showModelPicker && state.fetchedModels.isNotEmpty()) {
        ModelPickerDialog(
            allModels = state.fetchedModels,
            selectedModel = state.modelName,
            onPick = viewModel::pickModel,
            onDismiss = viewModel::dismissModelPicker
        )
    }
}

@Composable
private fun ModelPickerDialog(
    allModels: List<String>,
    selectedModel: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val visionCount = remember(allModels) { allModels.count { AiModelCatalogHelper.isLikelyVisionModel(it) } }
    var search by remember { mutableStateOf("") }
    var visionOnly by remember(allModels) { mutableStateOf(visionCount > 0) }
    val filtered = remember(allModels, search, visionOnly) {
        AiModelCatalogHelper.filterModels(allModels, search, visionOnly)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card,
        title = {
            Column {
                Text("选择 AI 模型（共 ${allModels.size} 个）", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(
                    "拍照识餐请选择支持看图的视觉 / 多模态模型",
                    fontSize = 11.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("搜索模型名，如 gpt-4o / gemini / vl", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectablePill(
                        text = "推荐视觉 ($visionCount)",
                        selected = visionOnly,
                        onClick = { visionOnly = true }
                    )
                    SelectablePill(
                        text = "全部 (${allModels.size})",
                        selected = !visionOnly,
                        onClick = { visionOnly = false }
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        "当前筛选无匹配模型，请切换到「全部」或修改搜索词。",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it }) { modelId ->
                            val isSelected = modelId == selectedModel.trim()
                            val isVision = AiModelCatalogHelper.isLikelyVisionModel(modelId)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPick(modelId) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) CalorieTrackerColors.PrimarySoft else CalorieTrackerColors.Background,
                                border = if (isSelected) BorderStroke(1.5.dp, CalorieTrackerColors.Primary) else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = modelId,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSelected) CalorieTrackerColors.Primary else CalorieTrackerColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isVision) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = CalorieTrackerColors.PrimarySoft
                                            ) {
                                                Text(
                                                    text = "视觉",
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = CalorieTrackerColors.Primary
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "已选中",
                                                tint = CalorieTrackerColors.Primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
