package com.jlsw.calorietracker.ui.body

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.BmiCategory
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.util.Locale
import kotlin.math.abs

@Composable
fun BodyScreen(
    viewModel: BodyViewModel,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showWeightDialog by remember { mutableStateOf(false) }
    var showCircumferenceDialog by remember { mutableStateOf(false) }

    val diffToTarget = state.currentWeightKg - state.targetWeightKg
    val diffText = when {
        abs(diffToTarget) < 0.05 -> "已达成目标体重"
        diffToTarget > 0 -> String.format(Locale.US, "距目标还需减 %.1f kg", diffToTarget)
        else -> String.format(Locale.US, "距目标还需增 %.1f kg", abs(diffToTarget))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(CalorieTrackerColors.HeaderGlow, Color.Transparent)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        item {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("体重与围度", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "设置",
                        tint = CalorieTrackerColors.TextSecondary
                    )
                }
            }
        }

        // Weight Card + Trend Chart
        item {
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("当前体重", fontSize = 13.sp, color = CalorieTrackerColors.TextSecondary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f kg", state.currentWeightKg),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Light,
                                color = CalorieTrackerColors.TextPrimary
                            )
                            val (bmiFg, bmiBg) = when (state.bmiResult.category) {
                                BmiCategory.UNDERWEIGHT -> CalorieTrackerColors.WaterBlue to CalorieTrackerColors.WaterBlueSoft
                                BmiCategory.NORMAL -> CalorieTrackerColors.Success to CalorieTrackerColors.SuccessSoft
                                BmiCategory.OVERWEIGHT -> CalorieTrackerColors.AccentOrange to CalorieTrackerColors.AccentOrangeSoft
                                BmiCategory.OBESE -> CalorieTrackerColors.OverBudgetRed to CalorieTrackerColors.OverBudgetRedSoft
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bmiBg
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "BMI %.1f · %s",
                                        state.bmiResult.value,
                                        state.bmiResult.category.label
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = bmiFg
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        val fatSuffix = state.latestBodyFatPct?.let {
                            String.format(Locale.US, " · 体脂 %.1f%%", it)
                        }.orEmpty()
                        Text(
                            text = "目标 ${String.format(Locale.US, "%.1f", state.targetWeightKg)} kg · $diffText$fatSuffix",
                            fontSize = 12.sp,
                            color = CalorieTrackerColors.PrimaryGreen
                        )
                        state.estimatedGoalDateText?.let { est ->
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = est,
                                fontSize = 11.sp,
                                color = CalorieTrackerColors.TextSecondary
                            )
                        }
                    }
                    Button(
                        onClick = { showWeightDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                    ) {
                        Text("记体重", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                val chartPoints = state.weightRecords
                    .take(14)
                    .reversed()
                    .mapNotNull { it.weightKg }

                if (chartPoints.size >= 2) {
                    Spacer(Modifier.height(16.dp))
                    WeightTrendChart(points = chartPoints)
                } else {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "记录 2 次以上体重后自动绘制变化趋势线。",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                }
            }
        }

        // Circumference Card
        item {
            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("身体围度 (cm)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = { showCircumferenceDialog = true },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("记围度")
                    }
                }
                Spacer(Modifier.height(10.dp))
                state.circumferenceSummaries.forEachIndexed { idx, item ->
                    if (idx > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            color = CalorieTrackerColors.CardBorder
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.label, fontSize = 14.sp, color = CalorieTrackerColors.TextPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            item.deltaCm?.let { d ->
                                val sign = if (d > 0) "+" else ""
                                Text(
                                    text = String.format(Locale.US, "%s%.1f", sign, d),
                                    fontSize = 12.sp,
                                    color = if (d <= 0) CalorieTrackerColors.PrimaryGreen else CalorieTrackerColors.AccentOrange
                                )
                            }
                            Text(
                                text = item.latestCm?.let { String.format(Locale.US, "%.1f cm", it) } ?: "--",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CalorieTrackerColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Recent weight log entries
        if (state.weightRecords.isNotEmpty()) {
            item {
                Text("最近体重记录", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            items(state.weightRecords.take(8), key = { it.id }) { entry ->
                WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val fatLabel = entry.bodyFatPct?.let {
                                String.format(Locale.US, " · 体脂 %.1f%%", it)
                            }.orEmpty()
                            Text(
                                text = String.format(Locale.US, "%.1f kg%s", entry.weightKg ?: 0.0, fatLabel),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(entry.date, fontSize = 12.sp, color = CalorieTrackerColors.TextHint)
                        }
                        IconButton(onClick = { viewModel.deleteEntry(entry.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除记录",
                                tint = CalorieTrackerColors.TextHint
                            )
                        }
                    }
                }
            }
        }

            item {
                Spacer(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .height(100.dp)
                )
            }
        }
    }

    if (showWeightDialog) {
        var input by remember { mutableStateOf(String.format(Locale.US, "%.1f", state.currentWeightKg)) }
        var bodyFatInput by remember {
            mutableStateOf(state.latestBodyFatPct?.let { String.format(Locale.US, "%.1f", it) }.orEmpty())
        }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            containerColor = CalorieTrackerColors.Card,
            title = { Text("记录今日体重", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("体重 (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bodyFatInput,
                        onValueChange = { bodyFatInput = it },
                        label = { Text("体脂率 %（选填，例如 22.5）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        input.toDoubleOrNull()?.let { w ->
                            viewModel.recordWeight(w, bodyFatInput.toDoubleOrNull())
                        }
                        showWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                ) {
                    Text("保存", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("取消") } }
        )
    }

    if (showCircumferenceDialog) {
        var waist by remember { mutableStateOf("") }
        var hip by remember { mutableStateOf("") }
        var chest by remember { mutableStateOf("") }
        var thigh by remember { mutableStateOf("") }
        var arm by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCircumferenceDialog = false },
            containerColor = CalorieTrackerColors.Card,
            title = { Text("记录身体围度 (cm)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("可只填今天测量的几项，留空不覆盖。", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = waist, onValueChange = { waist = it }, label = { Text("腰围") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hip, onValueChange = { hip = it }, label = { Text("臀围") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = chest, onValueChange = { chest = it }, label = { Text("胸围") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thigh, onValueChange = { thigh = it }, label = { Text("大腿围") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = arm, onValueChange = { arm = it }, label = { Text("手臂围") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.recordCircumferences(
                            waist = waist.toDoubleOrNull(),
                            hip = hip.toDoubleOrNull(),
                            chest = chest.toDoubleOrNull(),
                            thigh = thigh.toDoubleOrNull(),
                            arm = arm.toDoubleOrNull()
                        )
                        showCircumferenceDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                ) {
                    Text("保存", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showCircumferenceDialog = false }) { Text("取消") } }
        )
    }
}

@Composable
private fun WeightTrendChart(points: List<Double>) {
    val minVal = points.minOrNull() ?: 0.0
    val maxVal = points.maxOrNull() ?: 1.0
    val range = (maxVal - minVal).takeIf { it > 0.1 } ?: 1.0
    val lineColor = CalorieTrackerColors.Primary
    val dotHaloColor = CalorieTrackerColors.Card

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                String.format(Locale.US, "最高 %.1f kg", maxVal),
                fontSize = 11.sp,
                color = CalorieTrackerColors.TextHint
            )
            Text(
                String.format(Locale.US, "最低 %.1f kg", minVal),
                fontSize = 11.sp,
                color = CalorieTrackerColors.TextHint
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            val padX = 16f
            val padY = 14f
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padY * 2).coerceAtLeast(1f)
            val stepX = usableW / (points.size - 1).coerceAtLeast(1)

            val coords = points.mapIndexed { i, value ->
                val x = padX + i * stepX
                val normY = ((value - minVal) / range).toFloat()
                val y = size.height - padY - normY * usableH
                Offset(x, y)
            }

            val path = Path().apply {
                coords.forEachIndexed { i, pt ->
                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 6f, cap = StrokeCap.Round)
            )
            coords.forEach { pt ->
                drawCircle(color = dotHaloColor, radius = 9f, center = pt)
                drawCircle(color = lineColor, radius = 6f, center = pt)
            }
        }
    }
}
