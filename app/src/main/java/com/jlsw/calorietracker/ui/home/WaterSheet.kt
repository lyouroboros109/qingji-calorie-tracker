package com.jlsw.calorietracker.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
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
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private data class DrinkPreset(val name: String, val ml: Int)

private val drinkPresets = listOf(
    DrinkPreset("白开水", 150),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("今日饮水", fontSize = 19.sp, fontWeight = FontWeight.Bold)

            // Zumo-inspired Visual Hydration Vessel Card
            HydrationVesselCard(
                totalMl = totalMl,
                targetMl = targetMl,
                cupsCount = records.size
            )

            // Quick add pills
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
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.WaterBlue)
                ) {
                    Text("记一杯", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            if (records.isNotEmpty()) {
                HorizontalDivider(color = CalorieTrackerColors.CardBorder)
                Text("当日明细", fontSize = 13.sp, color = CalorieTrackerColors.TextSecondary)
                records.take(8).forEach { record ->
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
                Text(
                    "今天还没记录喝水，点上方快捷胶囊记第一杯吧。",
                    fontSize = 13.sp,
                    color = CalorieTrackerColors.TextHint
                )
            }
        }
    }
}

@Composable
private fun HydrationVesselCard(
    totalMl: Int,
    targetMl: Int,
    cupsCount: Int
) {
    val safeTarget = targetMl.coerceAtLeast(250)
    val rawFraction = (totalMl.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val animatedLevel by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = tween(durationMillis = 550),
        label = "water_vessel_level"
    )
    val pct = ((totalMl.toDouble() / safeTarget.toDouble()) * 100.0).roundToInt().coerceIn(0, 999)
    val waterColor = CalorieTrackerColors.WaterBlue
    val waterWaveBack = waterColor.copy(alpha = 0.36f)
    val waterWaveFront = waterColor.copy(alpha = 0.82f)
    val vesselBg = CalorieTrackerColors.WaterBlueSoft

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CalorieTrackerColors.Background,
        border = BorderStroke(1.dp, CalorieTrackerColors.CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Rounded glass water vessel
            Surface(
                modifier = Modifier
                    .width(96.dp)
                    .height(146.dp),
                shape = RoundedCornerShape(24.dp),
                color = vesselBg,
                border = BorderStroke(1.5.dp, waterColor.copy(alpha = 0.25f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (animatedLevel > 0.005f) {
                            val fillTop = h * (1f - animatedLevel.coerceIn(0.06f, 1f))
                            val amp = if (animatedLevel >= 0.98f) 2f else 6f

                            // Back wave
                            val backPath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, fillTop)
                                val steps = 24
                                for (i in 0..steps) {
                                    val x = w * i / steps
                                    val y = fillTop + sin((i.toDouble() / steps) * 2.0 * PI + 1.4).toFloat() * amp
                                    lineTo(x, y)
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(backPath, color = waterWaveBack)

                            // Front wave
                            val frontPath = Path().apply {
                                moveTo(0f, h)
                                lineTo(0f, fillTop + 3f)
                                val steps = 24
                                for (i in 0..steps) {
                                    val x = w * i / steps
                                    val y = fillTop + 3f + sin((i.toDouble() / steps) * 2.0 * PI).toFloat() * amp
                                    lineTo(x, y)
                                }
                                lineTo(w, h)
                                close()
                            }
                            drawPath(frontPath, color = waterWaveFront)
                        }
                    }

                    Text(
                        text = "${pct.coerceAtMost(100)}%",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (animatedLevel > 0.52f) Color.White else waterColor
                    )
                }
            }

            // Right metrics column (Zumo ultra-light display numerals)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "今日已喝",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f", totalMl / 1000.0),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light,
                        color = CalorieTrackerColors.TextPrimary
                    )
                    Text(
                        text = "/ ${String.format(Locale.US, "%.1f", safeTarget / 1000.0)} L",
                        fontSize = 14.sp,
                        color = CalorieTrackerColors.TextSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CalorieTrackerColors.Card,
                        border = BorderStroke(1.dp, CalorieTrackerColors.CardBorder)
                    ) {
                        Text(
                            text = "${totalMl} ml",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = waterColor
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CalorieTrackerColors.Card,
                        border = BorderStroke(1.dp, CalorieTrackerColors.CardBorder)
                    ) {
                        Text(
                            text = "已记 $cupsCount 次",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            color = CalorieTrackerColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}
