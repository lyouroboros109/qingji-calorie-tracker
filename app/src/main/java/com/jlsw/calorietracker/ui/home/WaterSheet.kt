package com.jlsw.calorietracker.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jlsw.calorietracker.data.local.entity.WaterRecordEntity
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DrinkPreset(val name: String, val ml: Int)

private val drinkPresets = listOf(
    DrinkPreset("白开水", 250),
    DrinkPreset("矿泉水", 500),
    DrinkPreset("黑咖啡", 300),
    DrinkPreset("无糖茶", 350)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WaterSheet(
    totalMl: Int,
    targetMl: Int,
    records: List<WaterRecordEntity>,
    onAddWater: (Int, String) -> Unit,
    onDeleteWater: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var customName by remember { mutableStateOf("白开水") }
    var customMl by remember { mutableStateOf("250") }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("今日饮水记录", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "$totalMl / $targetMl ml",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CalorieTrackerColors.WaterBlue
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                drinkPresets.forEach { preset ->
                    SelectablePill(
                        text = "+${preset.ml}ml ${preset.name}",
                        selected = false,
                        accentColor = CalorieTrackerColors.WaterBlue,
                        accentSoft = CalorieTrackerColors.WaterBlueSoft,
                        onClick = { onAddWater(preset.ml, preset.name) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("饮品") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customMl,
                    onValueChange = { customMl = it },
                    label = { Text("容量(ml)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val ml = customMl.toIntOrNull() ?: return@Button
                        if (ml > 0) onAddWater(ml, customName.ifBlank { "饮水" })
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.WaterBlue)
                ) {
                    Text("记一杯", color = Color.White)
                }
            }

            if (records.isNotEmpty()) {
                HorizontalDivider(color = CalorieTrackerColors.CardBorder)
                Text("当日明细", fontSize = 13.sp, color = CalorieTrackerColors.TextSecondary)
                records.take(6).forEach { record ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${record.drinkName} · ${record.amountMl} ml",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                timeFmt.format(Date(record.createdAtEpochMs)),
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.TextHint
                            )
                        }
                        IconButton(onClick = { onDeleteWater(record.id) }) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "删除",
                                tint = CalorieTrackerColors.TextHint
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(4.dp))
                Text("今天还没记录喝水，点上方快捷按钮记一杯吧。", fontSize = 13.sp, color = CalorieTrackerColors.TextHint)
            }
        }
    }
}
