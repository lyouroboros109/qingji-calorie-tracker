package com.jlsw.calorietracker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.core.calc.NutritionSanityChecker
import com.jlsw.calorietracker.core.calc.NutritionSnapshot
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMealItemSheet(
    item: MealItemEntity,
    onSave: (MealItemEntity) -> Unit,
    onDelete: (MealItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val baseSnapshot = remember(item.id) {
        NutritionSnapshot(
            grams = item.grams,
            kcal = item.kcal,
            carbsG = item.carbsG,
            proteinG = item.proteinG,
            fatG = item.fatG
        )
    }
    var name by remember(item.id) { mutableStateOf(item.name) }
    var currentSnapshot by remember(item.id) { mutableStateOf(baseSnapshot) }
    var kcalText by remember(item.id) { mutableStateOf(item.kcal.toString()) }

    val sliderMax = max(500f, (baseSnapshot.grams * 2.5).toFloat().coerceAtLeast(100f))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("修改菜品与份量", fontSize = 18.sp, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("食物名称") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (baseSnapshot.grams > 0.0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("克重微调", fontSize = 14.sp, color = CalorieTrackerColors.TextSecondary)
                    Text(
                        "${currentSnapshot.grams.roundToInt()} g · ${currentSnapshot.kcal} kcal",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.PrimaryGreen
                    )
                }
                Slider(
                    value = currentSnapshot.grams.toFloat().coerceIn(0f, sliderMax),
                    onValueChange = { g ->
                        val scaled = NutritionSanityChecker.scaleByGrams(baseSnapshot, g.toDouble())
                        currentSnapshot = scaled
                        kcalText = scaled.kcal.toString()
                    },
                    valueRange = 0f..sliderMax,
                    colors = SliderDefaults.colors(
                        thumbColor = CalorieTrackerColors.PrimaryGreen,
                        activeTrackColor = CalorieTrackerColors.PrimaryGreen
                    )
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5 to "半份 (0.5x)", 1.0 to "原份 (1x)", 1.5 to "加量 (1.5x)").forEach { (mult, label) ->
                    SelectablePill(
                        text = label,
                        selected = false,
                        onClick = {
                            val scaled = NutritionSanityChecker.scaleByMultiplier(baseSnapshot, mult)
                            currentSnapshot = scaled
                            kcalText = scaled.kcal.toString()
                        }
                    )
                }
            }

            OutlinedTextField(
                value = kcalText,
                onValueChange = { v ->
                    kcalText = v
                    v.toIntOrNull()?.let { k ->
                        currentSnapshot = currentSnapshot.copy(kcal = k.coerceAtLeast(0))
                    }
                },
                label = { Text("直接调整热量 (kcal)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                "碳水 ${currentSnapshot.carbsG}g · 蛋白 ${currentSnapshot.proteinG}g · 脂肪 ${currentSnapshot.fatG}g",
                fontSize = 12.sp,
                color = CalorieTrackerColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDelete(item)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("删除", color = CalorieTrackerColors.OverBudgetRed)
                }
                Button(
                    onClick = {
                        onSave(
                            item.copy(
                                name = name.ifBlank { item.name },
                                grams = currentSnapshot.grams,
                                kcal = currentSnapshot.kcal,
                                carbsG = currentSnapshot.carbsG,
                                proteinG = currentSnapshot.proteinG,
                                fatG = currentSnapshot.fatG
                            )
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                    modifier = Modifier.weight(1.5f)
                ) {
                    Text("保存修改", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
