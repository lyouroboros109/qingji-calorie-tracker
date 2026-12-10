package com.jlsw.calorietracker.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.data.ai.AiProviderPresets
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showApiKey by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearFeedback()
        }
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
            // Section 1: AI Vision Configuration
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI 拍照识别配置", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "选一个厂商预设，粘贴自己的 API Key 即可使用拍照识菜与营养表识别（Key 仅保存在你的手机本地）。",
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
                Text(currentPreset.hint, fontSize = 12.sp, color = CalorieTrackerColors.PrimaryGreen)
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
                    label = { Text("接口地址 (Base URL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.modelName,
                    onValueChange = viewModel::updateModelName,
                    label = { Text("视觉模型名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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

            // Section 2: Personal Targets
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
                OutlinedTextField(
                    value = state.targetWeightText,
                    onValueChange = viewModel::updateTargetWeight,
                    label = { Text("目标体重 (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                Text("按活动量与目标重算推荐热量", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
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
                    Text("保存每日目标", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            // Section 3: Local JSON Backup
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Text("本地数据备份", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "导出所有饮食、饮水、运动、轻断食与体重围度记录为本地 JSON 文件（安全起见不包含 API Key）。",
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
}
