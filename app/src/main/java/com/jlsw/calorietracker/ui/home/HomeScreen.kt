package com.jlsw.calorietracker.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.data.local.entity.MealWithItems
import com.jlsw.calorietracker.ui.components.CircularProgressRing
import com.jlsw.calorietracker.ui.components.MacroProgressBar
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenFoodSearch: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showWaterSheet by remember { mutableStateOf(false) }
    var showExerciseSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MealItemEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.syncStepsIfPermitted()
    }

    val dateLabel = remember(state.selectedDate, state.isToday) {
        val parsed = runCatching { LocalDate.parse(state.selectedDate) }.getOrNull()
        val formatted = parsed?.format(DateTimeFormatter.ofPattern("M月d日", Locale.CHINA)) ?: state.selectedDate
        if (state.isToday) "今天 · $formatted" else formatted
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CalorieTrackerColors.Background)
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.shiftDate(-1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "前一天")
                    }
                    Text(
                        text = dateLabel,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.TextPrimary,
                        modifier = Modifier.clickable { viewModel.jumpToToday() }
                    )
                    IconButton(
                        onClick = { viewModel.shiftDate(1) },
                        enabled = !state.isToday
                    ) {
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "后一天",
                            tint = if (state.isToday) CalorieTrackerColors.TextHint else CalorieTrackerColors.TextPrimary
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "设置",
                        tint = CalorieTrackerColors.TextSecondary
                    )
                }
            }
        }

        // Main Calorie Dashboard Card
        item {
            val ringColor = if (state.summary.isOverBudget) {
                CalorieTrackerColors.OverBudgetRed
            } else {
                CalorieTrackerColors.PrimaryGreen
            }

            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressRing(
                        progress = state.summary.progressFraction,
                        ringColor = ringColor,
                        size = 182.dp,
                        strokeWidth = 15.dp
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (state.summary.isOverBudget) "已超出" else "还可吃",
                                fontSize = 13.sp,
                                color = CalorieTrackerColors.TextSecondary
                            )
                            Text(
                                text = "${state.remainingDisplayValue}",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.summary.isOverBudget) {
                                    CalorieTrackerColors.OverBudgetRed
                                } else {
                                    CalorieTrackerColors.TextPrimary
                                }
                            )
                            Text(
                                text = "kcal",
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.TextHint
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricPill("已摄入", "${state.summary.eatenKcal}", CalorieTrackerColors.TextPrimary)
                    MetricPill(
                        label = if (state.profile.includeExerciseInBudget) "运动抵扣" else "运动消耗",
                        value = "${state.summary.burnedKcal}",
                        color = CalorieTrackerColors.AccentOrange
                    )
                    MetricPill("每日目标", "${state.summary.targetKcal}", CalorieTrackerColors.PrimaryGreen)
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MacroProgressBar(
                        label = "碳水",
                        currentG = state.carbsG,
                        targetG = state.carbTargetG,
                        color = CalorieTrackerColors.CarbAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = "蛋白质",
                        currentG = state.proteinG,
                        targetG = state.proteinTargetG,
                        color = CalorieTrackerColors.ProteinGreen,
                        modifier = Modifier.weight(1f)
                    )
                    MacroProgressBar(
                        label = "脂肪",
                        currentG = state.fatG,
                        targetG = state.fatTargetG,
                        color = CalorieTrackerColors.FatCoral,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Visual stacked food equivalent conversion pill (tappable to switch)
                EquivalentFoodStackBar(
                    eatenKcal = state.summary.eatenKcal,
                    equivalentFood = state.equivalentFood,
                    equivalentText = state.summary.equivalentText,
                    onCycleFood = { viewModel.cycleEquivalentFood() }
                )
            }
        }

        // Quick Water & Exercise Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WarmCard(
                    modifier = Modifier.weight(1f),
                    onClick = { showWaterSheet = true },
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.LocalDrink,
                            contentDescription = null,
                            tint = CalorieTrackerColors.WaterBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("饮水", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${state.totalWaterMl} ml",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.WaterBlue
                    )
                    Text(
                        text = "目标 ${state.profile.dailyWaterTargetMl} ml",
                        fontSize = 11.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { viewModel.quickAddWater(250, "白开水") },
                        shape = RoundedCornerShape(10.dp),
                        color = CalorieTrackerColors.WaterBlueSoft
                    ) {
                        Text(
                            text = "+250 ml",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.WaterBlue
                        )
                    }
                }

                WarmCard(
                    modifier = Modifier.weight(1f),
                    onClick = { showExerciseSheet = true },
                    contentPadding = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.AutoMirrored.Rounded.DirectionsRun,
                            contentDescription = null,
                            tint = CalorieTrackerColors.AccentOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("运动计步", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${state.summary.burnedKcal} kcal",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.AccentOrange
                    )
                    val todaySteps = state.stepRecord?.steps ?: 0
                    val stepTarget = state.profile.dailyStepTarget.coerceAtLeast(1000)
                    val stepFraction = (todaySteps.toFloat() / stepTarget.toFloat()).coerceIn(0f, 1f)
                    Text(
                        text = "$todaySteps / $stepTarget 步 · ${state.exerciseRecords.size} 项",
                        fontSize = 11.sp,
                        color = CalorieTrackerColors.TextHint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { stepFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CalorieTrackerColors.AccentOrange,
                        trackColor = CalorieTrackerColors.AccentOrangeSoft
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showExerciseSheet = true },
                        shape = RoundedCornerShape(10.dp),
                        color = CalorieTrackerColors.AccentOrangeSoft
                    ) {
                        Text(
                            text = "+ 记运动",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.AccentOrange
                        )
                    }
                }
            }
        }

        // Meals by MealType
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("饮食记录", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (state.meals.isNotEmpty()) {
                        Text(
                            "点击任意菜品可微调克重",
                            fontSize = 11.sp,
                            color = CalorieTrackerColors.TextHint
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenFoodSearch),
                    shape = RoundedCornerShape(14.dp),
                    color = CalorieTrackerColors.PrimaryGreenSoft
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CalorieTrackerColors.PrimaryGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            "查食物 / 记一笔",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.PrimaryGreen
                        )
                    }
                }
            }
        }

        if (state.meals.isEmpty()) {
            item {
                WarmCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = CalorieTrackerColors.PrimaryGreen,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "还没有饮食记录",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "可以拍照识餐、一句话文字记，或离线搜 1700+ 种中餐",
                            fontSize = 12.sp,
                            color = CalorieTrackerColors.TextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenFoodSearch,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("查食物 / 文字记", fontSize = 13.sp)
                            }
                            Button(
                                onClick = onOpenCamera,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("拍照记餐", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        } else {
            MealType.entries.forEach { mealType ->
                val groupMeals = state.meals.filter { it.meal.mealType == mealType }
                if (groupMeals.isNotEmpty()) {
                    item(key = mealType.name) {
                        MealGroupCard(
                            mealType = mealType,
                            meals = groupMeals,
                            onItemClick = { editingItem = it }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showWaterSheet) {
        WaterSheet(
            totalMl = state.totalWaterMl,
            targetMl = state.profile.dailyWaterTargetMl,
            records = state.waterRecords,
            onAddWater = { ml, name -> viewModel.quickAddWater(ml, name) },
            onDeleteWater = { viewModel.deleteWater(it) },
            onDismiss = { showWaterSheet = false }
        )
    }

    if (showExerciseSheet) {
        ExerciseSheet(
            stepRecord = state.stepRecord,
            exercises = state.exerciseRecords,
            currentWeightKg = state.profile.currentWeightKg,
            dailyStepTarget = state.profile.dailyStepTarget,
            isToday = state.isToday,
            sensorAvailable = viewModel.isStepSensorAvailable(),
            hasStepPermission = viewModel.hasStepPermission(),
            onSyncSteps = { viewModel.syncStepsIfPermitted() },
            onSetManualSteps = { viewModel.updateManualSteps(it) },
            onAddExercise = { name, mins, kcal -> viewModel.addExercise(name, mins, kcal) },
            onDeleteExercise = { viewModel.deleteExercise(it) },
            onDismiss = { showExerciseSheet = false }
        )
    }

    editingItem?.let { item ->
        EditMealItemSheet(
            item = item,
            onSave = { viewModel.updateMealItem(it) },
            onDelete = { viewModel.deleteMealItem(it) },
            onDismiss = { editingItem = null }
        )
    }
}

@Composable
private fun MetricPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
    }
}

@Composable
private fun MealGroupCard(
    mealType: MealType,
    meals: List<MealWithItems>,
    onItemClick: (MealItemEntity) -> Unit
) {
    val totalKcal = meals.sumOf { m -> m.items.sumOf { it.kcal } }
    WarmCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(mealType.label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                "$totalKcal kcal",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = CalorieTrackerColors.PrimaryGreen
            )
        }
        Spacer(Modifier.height(10.dp))

        meals.forEachIndexed { mealIdx, mealWithItems ->
            if (mealIdx > 0) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = CalorieTrackerColors.CardBorder
                )
            }
            val photoPath = mealWithItems.meal.photoPath
            val hasPhoto = !photoPath.isNullOrBlank() && File(photoPath).exists()
            if (hasPhoto || mealWithItems.meal.note.isNotBlank()) {
                Row(
                    modifier = Modifier.padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasPhoto) {
                        AsyncImage(
                            model = File(photoPath!!),
                            contentDescription = "餐食照片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    if (mealWithItems.meal.note.isNotBlank()) {
                        Text(
                            text = mealWithItems.meal.note,
                            fontSize = 12.sp,
                            color = CalorieTrackerColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            mealWithItems.items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onItemClick(item) }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = CalorieTrackerColors.TextPrimary
                        )
                        val gramsText = if (item.grams > 0.0) "${item.grams.toInt()}g · " else ""
                        Text(
                            text = "${gramsText}碳${item.carbsG.toInt()} 蛋${item.proteinG.toInt()} 脂${item.fatG.toInt()}",
                            fontSize = 11.sp,
                            color = CalorieTrackerColors.TextHint
                        )
                    }
                    Text(
                        text = "${item.kcal} kcal",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.TextPrimary
                    )
                }
            }
        }
    }
}
