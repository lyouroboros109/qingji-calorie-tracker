package com.jlsw.calorietracker.ui.home

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.core.calc.ExerciseMetCalculator
import com.jlsw.calorietracker.core.calc.ExerciseMetPreset
import com.jlsw.calorietracker.data.local.entity.DailyStepEntity
import com.jlsw.calorietracker.data.local.entity.ExerciseRecordEntity
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseSheet(
    stepRecord: DailyStepEntity?,
    exercises: List<ExerciseRecordEntity>,
    currentWeightKg: Double,
    dailyStepTarget: Int,
    isToday: Boolean,
    sensorAvailable: Boolean,
    hasStepPermission: Boolean,
    onSyncSteps: () -> Unit,
    onSetManualSteps: (Int) -> Unit,
    onAddExercise: (String, Int, Int) -> Unit,
    onDeleteExercise: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultPreset = remember {
        ExerciseMetCalculator.PRESETS.firstOrNull { it.name == "慢跑" } ?: ExerciseMetCalculator.PRESETS.first()
    }
    var stepInput by remember(stepRecord?.steps) { mutableStateOf((stepRecord?.steps ?: 0).toString()) }
    var selectedPreset by remember { mutableStateOf<ExerciseMetPreset?>(defaultPreset) }
    var exerciseName by remember { mutableStateOf(defaultPreset.name) }
    var durationText by remember { mutableStateOf(defaultPreset.defaultMinutes.toString()) }
    var kcalText by remember(currentWeightKg) {
        mutableStateOf(
            ExerciseMetCalculator.computeKcal(
                defaultPreset.met,
                currentWeightKg,
                defaultPreset.defaultMinutes
            ).toString()
        )
    }

    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSyncSteps()
    }

    val currentSteps = stepRecord?.steps ?: 0
    val safeStepTarget = dailyStepTarget.coerceAtLeast(1000)
    val stepFraction = (currentSteps.toFloat() / safeStepTarget.toFloat()).coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("运动与计步", fontSize = 18.sp, fontWeight = FontWeight.Bold)

            // Steps block with goal progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "今日步数：$currentSteps / $safeStepTarget 步",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "约消耗 ${stepRecord?.burnedKcal ?: 0} kcal（达成 ${(stepFraction * 100).toInt()}%）",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.AccentOrange
                    )
                }
                if (isToday && sensorAvailable) {
                    OutlinedButton(
                        onClick = {
                            if (hasStepPermission) {
                                onSyncSteps()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                            } else {
                                onSyncSteps()
                            }
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (hasStepPermission) "同步计步器" else "授权计步")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { stepFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = CalorieTrackerColors.AccentOrange,
                trackColor = CalorieTrackerColors.AccentOrangeSoft
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = stepInput,
                    onValueChange = { stepInput = it },
                    label = { Text("手动修正步数") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val s = stepInput.toIntOrNull() ?: return@Button
                        onSetManualSteps(s.coerceAtLeast(0))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.AccentOrange)
                ) {
                    Text("更新步数", color = Color.White)
                }
            }

            HorizontalDivider(color = CalorieTrackerColors.CardBorder)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("记录一项运动（19 项常见运动 · MET 动态换算）", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                val metHint = selectedPreset?.let {
                    String.format(Locale.US, "按当前体重 %.1f kg × MET(%.1f) 自动算热量，也可手改", currentWeightKg, it.met)
                } ?: "已切换自定义运动，可直接填写消耗热量"
                Text(metHint, fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExerciseMetCalculator.PRESETS.forEach { preset ->
                    SelectablePill(
                        text = preset.name,
                        selected = selectedPreset?.name == preset.name,
                        accentColor = CalorieTrackerColors.AccentOrange,
                        accentSoft = CalorieTrackerColors.AccentOrangeSoft,
                        onClick = {
                            selectedPreset = preset
                            exerciseName = preset.name
                            durationText = preset.defaultMinutes.toString()
                            kcalText = ExerciseMetCalculator.computeKcal(
                                preset.met,
                                currentWeightKg,
                                preset.defaultMinutes
                            ).toString()
                        }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = exerciseName,
                    onValueChange = { typed ->
                        exerciseName = typed
                        if (selectedPreset != null && typed != selectedPreset?.name) {
                            selectedPreset = ExerciseMetCalculator.PRESETS.firstOrNull { it.name == typed }
                        }
                    },
                    label = { Text("运动名称") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { typed ->
                        durationText = typed
                        val mins = typed.toIntOrNull()
                        val preset = selectedPreset
                        if (preset != null && mins != null && mins > 0) {
                            kcalText = ExerciseMetCalculator.computeKcal(
                                preset.met,
                                currentWeightKg,
                                mins
                            ).toString()
                        }
                    },
                    label = { Text("分钟") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.9f)
                )
            }

            Button(
                onClick = {
                    val mins = durationText.toIntOrNull()?.coerceAtLeast(1) ?: 30
                    val kcal = kcalText.toIntOrNull() ?: return@Button
                    if (kcal > 0) {
                        onAddExercise(exerciseName.ifBlank { "运动" }, mins, kcal)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.AccentOrange),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("保存运动消耗", color = Color.White, fontWeight = FontWeight.SemiBold)
            }

            if (exercises.isNotEmpty()) {
                HorizontalDivider(color = CalorieTrackerColors.CardBorder)
                Text("当日运动记录", fontSize = 13.sp, color = CalorieTrackerColors.TextSecondary)
                exercises.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${item.name} · ${item.durationMinutes} 分钟",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "-${item.burnedKcal} kcal",
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.AccentOrange
                            )
                        }
                        IconButton(onClick = { onDeleteExercise(item.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除",
                                tint = CalorieTrackerColors.TextHint
                            )
                        }
                    }
                }
            }
        }
    }
}
