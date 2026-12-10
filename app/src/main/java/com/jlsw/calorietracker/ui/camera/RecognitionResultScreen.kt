package com.jlsw.calorietracker.ui.camera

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.food.PortionGuideDialog
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun RecognitionResultScreen(
    viewModel: CameraViewModel,
    customBowlGrams: Int = 180,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var correctionInput by remember { mutableStateOf("") }
    var showAddManualItemDialog by remember { mutableStateOf(false) }
    var showPortionGuide by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    viewModel.discardUnusedThumbnail()
                    onBack()
                }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Text("识别结果确认", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { showPortionGuide = true }) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = CalorieTrackerColors.PrimaryGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(" 估重参考", color = CalorieTrackerColors.PrimaryGreen, fontSize = 13.sp)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Photo Header
            item {
                WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val thumbFile = state.thumbnailPath?.let { File(it) }
                        if (thumbFile != null && thumbFile.exists()) {
                            AsyncImage(
                                model = thumbFile,
                                contentDescription = "已拍摄食物",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!state.isLoading && state.items.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CalorieTrackerColors.PrimaryGreenSoft
                                ) {
                                    Text(
                                        text = state.sceneType.label,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        fontSize = 11.sp,
                                        color = CalorieTrackerColors.PrimaryGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = state.mealSummary.ifBlank { "识别完成" },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "合计 ${state.totalKcal} kcal · 碳${state.totalCarbsG.toInt()} 蛋${state.totalProteinG.toInt()} 脂${state.totalFatG.toInt()}",
                                    fontSize = 12.sp,
                                    color = CalorieTrackerColors.TextSecondary
                                )
                                if (state.oilAndSauceNote.isNotBlank()) {
                                    Text(
                                        text = state.oilAndSauceNote,
                                        fontSize = 11.sp,
                                        color = CalorieTrackerColors.AccentOrange
                                    )
                                }
                            } else if (state.isLoading) {
                                Text(
                                    if (state.textMealDescription.isNotBlank()) "AI 正在解析文字并估算每道菜热量..." else "AI 正在识别每道菜与估算克重...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("通常需要 2~5 秒，请稍候", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                            } else if (state.textMealDescription.isNotBlank()) {
                                Text("文字记餐描述", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(state.textMealDescription, fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                            } else {
                                Text("照片已保留", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("可以重试识别，或直接保留照片手动填热量", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                            }
                        }
                    }
                }
            }

            if (state.isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = CalorieTrackerColors.PrimaryGreen)
                    }
                }
            }

            state.errorMessage?.let { err ->
                item {
                    WarmCard(
                        modifier = Modifier.fillMaxWidth(),
                        backgroundColor = CalorieTrackerColors.OverBudgetRedSoft
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = CalorieTrackerColors.OverBudgetRed
                            )
                            Text(
                                text = err,
                                fontSize = 13.sp,
                                color = CalorieTrackerColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (state.isMissingApiKey) {
                                Button(
                                    onClick = onOpenSettings,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("去配置 API Key", color = Color.White)
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.retryAnalyze() },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("重试识别", color = Color.White)
                                }
                            }
                            OutlinedButton(
                                onClick = { showAddManualItemDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("手动填热量")
                            }
                        }
                    }
                }
            }

            if (!state.isLoading) {
                // Meal type selector
                item {
                    WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                        Text("记入餐次", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MealType.entries.forEach { t ->
                                SelectablePill(
                                    text = t.label,
                                    selected = state.mealType == t,
                                    onClick = { viewModel.setMealType(t) }
                                )
                            }
                        }
                    }
                }

                // Editable food items
                items(state.items, key = { it.localId }) { item ->
                    EditableFoodItemCard(
                        item = item,
                        onUpdateGrams = { g -> viewModel.updateItemGrams(item.localId, g) },
                        onApplyMultiplier = { m -> viewModel.applyItemMultiplier(item.localId, m) },
                        onRemove = { viewModel.removeItem(item.localId) }
                    )
                }

                // Add manual item button
                item {
                    OutlinedButton(
                        onClick = { showAddManualItemDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" 补充一道菜 / 手动录入")
                    }
                }

                // One-sentence AI revision card
                if (state.canReviseWithAi && state.items.isNotEmpty()) {
                    item {
                        WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = CalorieTrackerColors.PrimaryGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("一句话让 AI 重新估算", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = correctionInput,
                                    onValueChange = { correctionInput = it },
                                    placeholder = { Text("如：米饭只吃一半，鸡腿去皮了", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        viewModel.reviseWithAi(correctionInput)
                                        correctionInput = ""
                                    },
                                    enabled = !state.isRevising && correctionInput.isNotBlank(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                                ) {
                                    Text(if (state.isRevising) "重算中" else "重算", color = Color.White)
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }

        // Sticky bottom save bar
        if (!state.isLoading && state.items.isNotEmpty()) {
            Surface(color = CalorieTrackerColors.Card, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("本餐合计", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                        Text(
                            "${state.totalKcal} kcal",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = CalorieTrackerColors.PrimaryGreen
                        )
                    }
                    Button(
                        onClick = { viewModel.saveCurrentMeal(onSaved) },
                        enabled = !state.saving,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(
                            if (state.saving) "保存中..." else "存入今日${state.mealType.label}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (showAddManualItemDialog) {
        AddManualItemDialog(
            onDismiss = { showAddManualItemDialog = false },
            onAdd = { name, kcal, grams ->
                showAddManualItemDialog = false
                viewModel.addManualItemToResult(name = name, kcal = kcal, grams = grams)
            }
        )
    }

    if (showPortionGuide) {
        PortionGuideDialog(
            customBowlGrams = customBowlGrams,
            onDismiss = { showPortionGuide = false }
        )
    }
}

@Composable
private fun EditableFoodItemCard(
    item: EditableFoodItem,
    onUpdateGrams: (Double) -> Unit,
    onApplyMultiplier: (Double) -> Unit,
    onRemove: () -> Unit
) {
    val sliderMax = max(400f, (item.baseSnapshot.grams * 2.5).toFloat().coerceAtLeast(100f))

    WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (item.portionHint.isNotBlank()) {
                    Text(item.portionHint, fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${item.kcal} kcal",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CalorieTrackerColors.PrimaryGreen
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "删除菜品",
                        tint = CalorieTrackerColors.TextHint
                    )
                }
            }
        }

        if (item.adjustedBySanityCheck && !item.sanityNote.isNullOrBlank()) {
            Text(
                text = "校验提示：${item.sanityNote}",
                fontSize = 11.sp,
                color = CalorieTrackerColors.AccentOrange
            )
            Spacer(Modifier.height(4.dp))
        }

        Text(
            text = "${if (item.grams > 0) "${item.grams.roundToInt()}g · " else ""}碳水 ${item.carbsG}g · 蛋白 ${item.proteinG}g · 脂肪 ${item.fatG}g",
            fontSize = 12.sp,
            color = CalorieTrackerColors.TextSecondary
        )

        if (item.baseSnapshot.grams > 0.0) {
            Slider(
                value = item.grams.toFloat().coerceIn(0f, sliderMax),
                onValueChange = { onUpdateGrams(it.toDouble()) },
                valueRange = 0f..sliderMax,
                colors = SliderDefaults.colors(
                    thumbColor = CalorieTrackerColors.PrimaryGreen,
                    activeTrackColor = CalorieTrackerColors.PrimaryGreen
                )
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5 to "半份", 1.0 to "原份", 1.5 to "1.5份").forEach { (m, label) ->
                SelectablePill(
                    text = label,
                    selected = false,
                    onClick = { onApplyMultiplier(m) }
                )
            }
        }
    }
}

@Composable
private fun AddManualItemDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Int, Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card,
        title = { Text("手动添加食物", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("食物名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("热量 (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it },
                    label = { Text("克重 g（选填）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kcal = kcalText.toIntOrNull() ?: return@Button
                    if (name.isNotBlank() && kcal > 0) {
                        onAdd(name.trim(), kcal, gramsText.toDoubleOrNull() ?: 0.0)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
            ) {
                Text("添加", color = Color.White)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
