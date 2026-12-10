package com.jlsw.calorietracker.ui.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.ui.camera.defaultMealTypeForNow
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors

private val AI_TEXT_EXAMPLES = listOf(
    "半碗米饭 + 番茄炒蛋 + 清炒西兰花",
    "一个全麦鸡蛋三明治 + 一杯无糖冰美式",
    "一碗兰州牛肉面 + 一个卤蛋"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiTextMealDialog(
    initialMealType: MealType = defaultMealTypeForNow(),
    onDismiss: () -> Unit,
    onAnalyze: (MealType, String) -> Unit
) {
    var mealType by remember { mutableStateOf(initialMealType) }
    var description by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card,
        title = {
            Column {
                Text("AI 一句话文字记餐", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "忘了拍照也没关系，用大白话写下吃了什么，AI 自动拆菜算热量",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { t ->
                        SelectablePill(
                            text = t.label,
                            selected = mealType == t,
                            onClick = { mealType = t }
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("描述这一餐吃了什么") },
                    placeholder = { Text("例如：一碗米饭、半盘宫保鸡丁、一杯无糖乌龙茶") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("快捷示例（点一下填入）：", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AI_TEXT_EXAMPLES.forEach { sample ->
                        SelectablePill(
                            text = sample,
                            selected = false,
                            onClick = { description = sample }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = description.trim()
                    if (clean.isNotBlank()) {
                        onAnalyze(mealType, clean)
                    }
                },
                enabled = description.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
            ) {
                Text("AI 估算热量", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
