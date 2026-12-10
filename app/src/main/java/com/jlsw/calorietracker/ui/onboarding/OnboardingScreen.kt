package com.jlsw.calorietracker.ui.onboarding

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.ActivityLevel
import com.jlsw.calorietracker.core.calc.Gender
import com.jlsw.calorietracker.core.calc.GoalMode
import com.jlsw.calorietracker.core.calc.LossPace
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    onCompleted: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preview = state.previewTargets

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "欢迎使用轻记",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = CalorieTrackerColors.TextPrimary
        )
        Text(
            text = "填一下基础身体数据，马上为你估算每日热量与饮水目标（数据仅存本机，随时可在设置里修改）。",
            fontSize = 14.sp,
            color = CalorieTrackerColors.TextSecondary
        )

        WarmCard(modifier = Modifier.fillMaxWidth()) {
            Text("基础信息", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Gender.entries.forEach { g ->
                    SelectablePill(
                        text = g.label,
                        selected = state.gender == g,
                        onClick = { viewModel.setGender(g) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.ageText,
                    onValueChange = viewModel::setAge,
                    label = { Text("年龄") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.heightText,
                    onValueChange = viewModel::setHeight,
                    label = { Text("身高 (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.weightText,
                    onValueChange = viewModel::setWeight,
                    label = { Text("当前体重 (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.targetWeightText,
                    onValueChange = viewModel::setTargetWeight,
                    label = { Text("目标体重 (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        WarmCard(modifier = Modifier.fillMaxWidth()) {
            Text("日常活动强度", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ActivityLevel.entries.forEach { level ->
                    SelectablePill(
                        text = level.label,
                        selected = state.activityLevel == level,
                        onClick = { viewModel.setActivity(level) }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("你的目标", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalMode.entries.forEach { mode ->
                    SelectablePill(
                        text = mode.label,
                        selected = state.goalMode == mode,
                        onClick = { viewModel.setGoal(mode) }
                    )
                }
            }

            if (state.goalMode == GoalMode.LOSE) {
                Spacer(Modifier.height(12.dp))
                Text("减脂节奏", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LossPace.entries.forEach { pace ->
                        SelectablePill(
                            text = "${pace.label} (${pace.weeklyKgHint})",
                            selected = state.lossPace == pace,
                            onClick = { viewModel.setLossPace(pace) }
                        )
                    }
                }
            }
        }

        WarmCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = CalorieTrackerColors.PrimaryGreenSoft
        ) {
            Text(
                text = "为你推荐的每日目标",
                fontSize = 13.sp,
                color = CalorieTrackerColors.PrimaryGreen,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "${preview.calorieTarget} kcal",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.TextPrimary
                    )
                    Text(
                        text = "基础代谢 ${preview.bmr} · 每日消耗 ${preview.tdee}",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.TextSecondary
                    )
                }
                Column {
                    Text(
                        text = "${preview.waterTargetMl} ml",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.WaterBlue
                    )
                    Text(
                        text = "建议饮水",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.TextSecondary
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "碳水 ${preview.carbTargetG}g · 蛋白 ${preview.proteinTargetG}g · 脂肪 ${preview.fatTargetG}g",
                fontSize = 12.sp,
                color = CalorieTrackerColors.TextSecondary
            )
            state.estimatedGoalDays?.takeIf { it > 0 }?.let { days ->
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "按当前目标预计约 $days 天达成目标体重",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = CalorieTrackerColors.PrimaryGreen
                )
            }
        }

        state.errorMessage?.let { err ->
            Text(
                text = err,
                color = CalorieTrackerColors.OverBudgetRed,
                fontSize = 13.sp
            )
        }

        Button(
            onClick = { viewModel.submit(onCompleted) },
            enabled = !state.saving,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = if (state.saving) "保存中..." else "开始使用",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
