package com.jlsw.calorietracker.ui.food

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.PortionGuide
import com.jlsw.calorietracker.data.local.FoodCatalogItem
import com.jlsw.calorietracker.data.local.FoodSearchEngine
import com.jlsw.calorietracker.data.local.entity.MealItemEntity
import com.jlsw.calorietracker.data.local.entity.MealType
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FoodSearchScreen(
    viewModel: FoodSearchViewModel,
    onBack: () -> Unit,
    onAnalyzeTextMeal: (MealType, String) -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var selectedFoodForPortion by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var editingCustomFood by remember { mutableStateOf<FoodCatalogItem?>(null) }
    var showCreateCustomDialog by remember { mutableStateOf(false) }
    var showPortionGuide by remember { mutableStateOf(false) }
    var showAiTextDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearFeedback()
        }
    }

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
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                }
                Column {
                    Text("查食物 / 记一笔", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (state.totalLibraryCount > 0) {
                        Text(
                            "离线收录 ${state.totalLibraryCount} 种中餐与常见食材",
                            fontSize = 11.sp,
                            color = CalorieTrackerColors.TextHint
                        )
                    }
                }
            }
            TextButton(onClick = { showPortionGuide = true }) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = CalorieTrackerColors.PrimaryGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("估重参考", color = CalorieTrackerColors.PrimaryGreen, fontSize = 13.sp)
            }
        }

        // Search input
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::updateQuery,
            placeholder = { Text("搜米饭、番茄炒蛋、鸡胸肉、奶茶...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.updateQuery("") }) {
                        Icon(Icons.Rounded.Clear, contentDescription = "清除")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Quick action bar: AI Text Meal + Custom Food + MealType selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showAiTextDialog = true },
                shape = RoundedCornerShape(12.dp),
                color = CalorieTrackerColors.PrimaryGreenSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CalorieTrackerColors.PrimaryGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "AI 一句话记餐",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.PrimaryGreen
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showCreateCustomDialog = true },
                shape = RoundedCornerShape(12.dp),
                color = CalorieTrackerColors.AccentOrangeSoft
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = null,
                        tint = CalorieTrackerColors.AccentOrange,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "自定义食物",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.AccentOrange
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Meal type target strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("记入：", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
            MealType.entries.forEach { t ->
                SelectablePill(
                    text = t.label,
                    selected = state.selectedMealType == t,
                    onClick = { viewModel.selectMealType(t) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Category filter strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(FoodSearchEngine.CATEGORIES) { cat ->
                SelectablePill(
                    text = cat,
                    selected = state.selectedCategory == cat,
                    onClick = { viewModel.selectCategory(cat) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        if (state.isLoadingLibrary) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CalorieTrackerColors.PrimaryGreen)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Recent frequent items section (only on default home view)
                if (state.query.isBlank() && state.selectedCategory == "全部" && state.recentItems.isNotEmpty()) {
                    item(key = "recent_header") {
                        Text(
                            text = "最近常吃（点一下直接复记入${state.selectedMealType.label}）",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.TextSecondary
                        )
                    }
                    item(key = "recent_row") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.recentItems, key = { "rec_${it.id}" }) { recent ->
                                RecentFoodChip(
                                    item = recent,
                                    onClick = { viewModel.relogRecentItem(recent, state.selectedMealType) }
                                )
                            }
                        }
                    }
                }

                if (state.results.isEmpty()) {
                    item(key = "empty_state") {
                        WarmCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    if (state.selectedCategory == "我的自定义") "还没有添加自定义食物" else "未找到「${state.query}」",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "你可以直接把它加入自定义词典，或用 AI 一句话记餐自动估算。",
                                    fontSize = 12.sp,
                                    color = CalorieTrackerColors.TextSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { showCreateCustomDialog = true },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("+ 建自定义食物")
                                    }
                                    Button(
                                        onClick = { showAiTextDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
                                    ) {
                                        Text("AI 帮我估算", color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(state.results, key = { it.id }) { food ->
                        FoodCatalogRow(
                            food = food,
                            onClick = { selectedFoodForPortion = food },
                            onEditCustom = if (food.isCustom) {
                                { editingCustomFood = food }
                            } else null,
                            onDeleteCustom = if (food.isCustom && food.customEntityId != null) {
                                { viewModel.deleteCustomFood(food.customEntityId, food.name) }
                            } else null
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    selectedFoodForPortion?.let { food ->
        AddFoodPortionSheet(
            food = food,
            initialMealType = state.selectedMealType,
            customBowlGrams = state.customBowlGrams,
            onOpenGuide = { showPortionGuide = true },
            onConfirm = { grams, mealType, hint ->
                viewModel.addCatalogFoodToToday(food, grams, mealType, hint)
                selectedFoodForPortion = null
            },
            onDismiss = { selectedFoodForPortion = null }
        )
    }

    if (showCreateCustomDialog || editingCustomFood != null) {
        CustomFoodDialog(
            editing = editingCustomFood,
            initialName = if (editingCustomFood == null) state.query else editingCustomFood!!.name,
            onDismiss = {
                showCreateCustomDialog = false
                editingCustomFood = null
            },
            onSave = { id, name, category, kcal, c, p, f, unitLabel, unitGrams ->
                viewModel.saveCustomFood(id, name, category, kcal, c, p, f, unitLabel, unitGrams)
                showCreateCustomDialog = false
                editingCustomFood = null
            }
        )
    }

    if (showPortionGuide) {
        PortionGuideDialog(
            customBowlGrams = state.customBowlGrams,
            onDismiss = { showPortionGuide = false }
        )
    }

    if (showAiTextDialog) {
        AiTextMealDialog(
            initialMealType = state.selectedMealType,
            onDismiss = { showAiTextDialog = false },
            onAnalyze = { mealType, desc ->
                showAiTextDialog = false
                onAnalyzeTextMeal(mealType, desc)
            }
        )
    }
}

@Composable
private fun RecentFoodChip(
    item: MealItemEntity,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = CalorieTrackerColors.Card,
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = item.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${if (item.grams > 0) "${item.grams.roundToInt()}g · " else ""}${item.kcal} kcal",
                fontSize = 11.sp,
                color = CalorieTrackerColors.PrimaryGreen,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun FoodCatalogRow(
    food: FoodCatalogItem,
    onClick: () -> Unit,
    onEditCustom: (() -> Unit)?,
    onDeleteCustom: (() -> Unit)?
) {
    WarmCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 13.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = food.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CalorieTrackerColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (food.isCustom) CalorieTrackerColors.PrimaryGreenSoft else CalorieTrackerColors.SurfaceMuted
                    ) {
                        Text(
                            text = if (food.isCustom) "自定义" else food.category,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            color = if (food.isCustom) CalorieTrackerColors.PrimaryGreen else CalorieTrackerColors.TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "1${food.defaultUnitLabel} ≈ ${food.defaultUnitGrams}g · 碳${food.carbsPer100g} 蛋${food.proteinPer100g} 脂${food.fatPer100g}",
                    fontSize = 11.sp,
                    color = CalorieTrackerColors.TextHint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${food.kcalPer100g}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.PrimaryGreen
                    )
                    Text(
                        text = "kcal/100g",
                        fontSize = 10.sp,
                        color = CalorieTrackerColors.TextHint
                    )
                }
                if (onEditCustom != null) {
                    IconButton(onClick = onEditCustom, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "编辑",
                            tint = CalorieTrackerColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (onDeleteCustom != null) {
                    IconButton(onClick = onDeleteCustom, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "删除",
                            tint = CalorieTrackerColors.TextHint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddFoodPortionSheet(
    food: FoodCatalogItem,
    initialMealType: MealType,
    customBowlGrams: Int,
    onOpenGuide: () -> Unit,
    onConfirm: (grams: Double, mealType: MealType, portionHint: String) -> Unit,
    onDismiss: () -> Unit
) {
    val units = remember(food.id, customBowlGrams) {
        PortionGuide.unitsForFood(
            category = food.category,
            foodName = food.name,
            defaultUnitLabel = food.defaultUnitLabel,
            defaultUnitGrams = food.defaultUnitGrams,
            customBowlGrams = customBowlGrams
        )
    }
    var selectedUnit by remember(food.id) { mutableStateOf(units.first()) }
    var quantityText by remember(food.id, selectedUnit.label) {
        mutableStateOf(if (selectedUnit.label == "克") food.defaultUnitGrams.toString() else "1")
    }
    var mealType by remember { mutableStateOf(initialMealType) }

    val qty = quantityText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val totalGrams = if (selectedUnit.label == "克") qty else qty * selectedUnit.grams
    val scaled = FoodPortionCalculator.scaleFromPer100g(food, totalGrams)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(food.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${food.kcalPer100g} kcal / 100g · 碳${food.carbsPer100g}g 蛋${food.proteinPer100g}g 脂${food.fatPer100g}g",
                        fontSize = 12.sp,
                        color = CalorieTrackerColors.TextSecondary
                    )
                }
                TextButton(onClick = onOpenGuide) {
                    Text("不知道多重？", color = CalorieTrackerColors.PrimaryGreen, fontSize = 12.sp)
                }
            }

            // Natural portion units
            Text("选择常用单位", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                units.forEach { unit ->
                    val labelText = if (unit.label == "克") {
                        "精确克数(g)"
                    } else {
                        "${unit.label} (${unit.grams.roundToInt()}g)"
                    }
                    SelectablePill(
                        text = labelText,
                        selected = selectedUnit.label == unit.label,
                        onClick = {
                            selectedUnit = unit
                            quantityText = if (unit.label == "克") {
                                food.defaultUnitGrams.toString()
                            } else {
                                "1"
                            }
                        }
                    )
                }
            }

            // Quantity quick presets + numeric input
            val quickValues = if (selectedUnit.label == "克") {
                listOf("50", "100", "150", "200", "300")
            } else {
                listOf("0.5", "1", "1.5", "2")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text(if (selectedUnit.label == "克") "克重 (g)" else "数量 (${selectedUnit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickValues.forEach { v ->
                    SelectablePill(
                        text = if (selectedUnit.label == "克") "${v}g" else "${v}${selectedUnit.label}",
                        selected = quantityText == v,
                        onClick = { quantityText = v }
                    )
                }
            }

            // Live nutrition summary card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CalorieTrackerColors.PrimaryGreenSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "约 ${scaled.grams.roundToInt()} g",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CalorieTrackerColors.TextPrimary
                        )
                        Text(
                            "碳水 ${scaled.carbsG}g · 蛋白 ${scaled.proteinG}g · 脂肪 ${scaled.fatG}g",
                            fontSize = 11.sp,
                            color = CalorieTrackerColors.TextSecondary
                        )
                    }
                    Text(
                        "${scaled.kcal} kcal",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalorieTrackerColors.PrimaryGreen
                    )
                }
            }

            // Meal type
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("餐次：", fontSize = 13.sp, color = CalorieTrackerColors.TextSecondary)
                MealType.entries.forEach { t ->
                    SelectablePill(
                        text = t.label,
                        selected = mealType == t,
                        onClick = { mealType = t }
                    )
                }
            }

            Button(
                onClick = {
                    if (totalGrams > 0.0) {
                        val hint = if (selectedUnit.label == "克") {
                            "${scaled.grams.roundToInt()}g"
                        } else {
                            "${quantityText}${selectedUnit.label} (约${scaled.grams.roundToInt()}g)"
                        }
                        onConfirm(totalGrams, mealType, hint)
                    }
                },
                enabled = totalGrams > 0.0,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    "确认记入今日${mealType.label} (${scaled.kcal} kcal)",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFoodDialog(
    editing: FoodCatalogItem?,
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        name: String,
        category: String,
        kcal: Int,
        carbs: Double,
        protein: Double,
        fat: Double,
        unitLabel: String,
        unitGrams: Int
    ) -> Unit
) {
    val editableCategories = remember {
        FoodSearchEngine.CATEGORIES.filter { it != "全部" && it != "我的自定义" }
    }
    var name by remember { mutableStateOf(editing?.name ?: initialName) }
    var category by remember { mutableStateOf(editing?.category ?: "常见中餐") }
    var kcalText by remember { mutableStateOf(editing?.kcalPer100g?.toString() ?: "") }
    var carbText by remember { mutableStateOf(editing?.carbsPer100g?.let { String.format(Locale.US, "%.1f", it) } ?: "0") }
    var proteinText by remember { mutableStateOf(editing?.proteinPer100g?.let { String.format(Locale.US, "%.1f", it) } ?: "0") }
    var fatText by remember { mutableStateOf(editing?.fatPer100g?.let { String.format(Locale.US, "%.1f", it) } ?: "0") }
    var unitLabel by remember { mutableStateOf(editing?.defaultUnitLabel ?: "份") }
    var unitGramsText by remember { mutableStateOf(editing?.defaultUnitGrams?.toString() ?: "100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card,
        title = {
            Text(
                if (editing == null) "新增自定义食物" else "编辑自定义食物",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "按每 100g 填写热量和营养成分（可照零食/牛奶包装袋直接抄）",
                    fontSize = 11.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("食物名称（必填）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    editableCategories.forEach { cat ->
                        SelectablePill(
                            text = cat,
                            selected = category == cat,
                            onClick = { category = cat }
                        )
                    }
                }
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it },
                    label = { Text("热量 kcal / 100g（必填）") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = carbText,
                        onValueChange = { carbText = it },
                        label = { Text("碳水g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("蛋白g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("脂肪g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitLabel,
                        onValueChange = { unitLabel = it },
                        label = { Text("常用单位(如碗/包)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitGramsText,
                        onValueChange = { unitGramsText = it },
                        label = { Text("1单位克重(g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val kcal = kcalText.toIntOrNull() ?: return@Button
                    if (name.isNotBlank() && kcal >= 0) {
                        onSave(
                            editing?.customEntityId ?: 0L,
                            name,
                            category,
                            kcal,
                            carbText.toDoubleOrNull() ?: 0.0,
                            proteinText.toDoubleOrNull() ?: 0.0,
                            fatText.toDoubleOrNull() ?: 0.0,
                            unitLabel.ifBlank { "份" },
                            unitGramsText.toIntOrNull()?.coerceIn(1, 2000) ?: 100
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen)
            ) {
                Text("保存", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
