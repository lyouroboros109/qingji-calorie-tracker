package com.jlsw.calorietracker.ui.fasting

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jlsw.calorietracker.core.calc.FastingMetabolicStage
import com.jlsw.calorietracker.core.calc.FastingPhase
import com.jlsw.calorietracker.core.calc.FastingStateMachine
import com.jlsw.calorietracker.data.local.entity.FastingStatus
import com.jlsw.calorietracker.ui.components.SelectablePill
import com.jlsw.calorietracker.ui.components.TickArcGauge
import com.jlsw.calorietracker.ui.components.WarmCard
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FastingScreen(
    viewModel: FastingViewModel,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showEditStartDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.activeSession?.id) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.startFasting()
    }

    val progress = FastingStateMachine.evaluate(
        startEpochMs = state.activeSession?.startEpochMs,
        targetHours = state.selectedTargetHours,
        endEpochMs = state.activeSession?.endEpochMs,
        nowEpochMs = nowMs
    )
    val timeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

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
                Text("轻断食计时", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        Icons.Rounded.Settings,
                        contentDescription = "设置",
                        tint = CalorieTrackerColors.TextSecondary
                    )
                }
            }
        }

        // Plan Selector
        item {
            WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Text("断食方案", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FastingPresets.ALL.forEach { option ->
                        SelectablePill(
                            text = "${option.name} (${option.description})",
                            selected = state.selectedPlanName == option.name,
                            accentColor = CalorieTrackerColors.FastingPurple,
                            accentSoft = CalorieTrackerColors.FastingPurpleSoft,
                            onClick = {
                                if (state.activeSession == null) viewModel.selectPreset(option)
                            }
                        )
                    }
                    SelectablePill(
                        text = if (state.selectedPlanName.startsWith("自定义")) state.selectedPlanName else "自定义时长",
                        selected = state.selectedPlanName.startsWith("自定义"),
                        accentColor = CalorieTrackerColors.FastingPurple,
                        accentSoft = CalorieTrackerColors.FastingPurpleSoft,
                        onClick = {
                            if (state.activeSession == null) showCustomDialog = true
                        }
                    )
                }
                if (state.activeSession != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("进行中不可切换方案，结束本次断食后可更换。", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                }
            }
        }

        // Main Countdown TickArcGauge
        item {
            val ringColor = when (progress.phase) {
                FastingPhase.TARGET_REACHED -> CalorieTrackerColors.Success
                else -> CalorieTrackerColors.FastingPurple
            }

            WarmCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TickArcGauge(
                        progress = progress.progressFraction,
                        ringColor = ringColor,
                        size = 228.dp,
                        strokeWidth = 13.dp
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (progress.phase == FastingPhase.TARGET_REACHED) {
                                    CalorieTrackerColors.SuccessSoft
                                } else {
                                    CalorieTrackerColors.FastingPurpleSoft
                                }
                            ) {
                                Text(
                                    text = progress.phase.label,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ringColor
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = formatDurationHms(
                                    if (state.activeSession == null) progress.targetMs else progress.elapsedMs
                                ),
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Light,
                                color = CalorieTrackerColors.TextPrimary
                            )
                            Text(
                                text = when (progress.phase) {
                                    FastingPhase.IDLE -> "目标 ${state.selectedTargetHours} 小时"
                                    FastingPhase.FASTING -> "距离目标还剩 ${formatDurationHm(progress.remainingMs)}"
                                    FastingPhase.TARGET_REACHED -> "已超额完成，可随时结束"
                                    FastingPhase.COMPLETED -> "已完成"
                                },
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                state.activeSession?.let { active ->
                    val metabolicStage = FastingStateMachine.metabolicStage(progress.elapsedMs)
                    val stageIdx = FastingMetabolicStage.entries.indexOf(metabolicStage)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("开始时间", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                            Text(
                                timeFmt.format(Date(active.startEpochMs)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(onClick = { showEditStartDialog = true }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = CalorieTrackerColors.FastingPurple
                                )
                                Text(
                                    " 补改开始时间",
                                    fontSize = 12.sp,
                                    color = CalorieTrackerColors.FastingPurple
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("预计结束", fontSize = 11.sp, color = CalorieTrackerColors.TextHint)
                            Text(
                                timeFmt.format(Date(progress.estimatedEndEpochMs)),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CalorieTrackerColors.FastingPurple
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 4-stage metabolic science card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CalorieTrackerColors.FastingPurpleSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "当前身体阶段：${metabolicStage.title}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CalorieTrackerColors.FastingPurple
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = CalorieTrackerColors.Card
                                ) {
                                    Text(
                                        text = metabolicStage.hourRange,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CalorieTrackerColors.FastingPurple
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FastingMetabolicStage.entries.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                if (idx <= stageIdx) {
                                                    CalorieTrackerColors.FastingPurple
                                                } else {
                                                    CalorieTrackerColors.Card.copy(alpha = 0.7f)
                                                }
                                            )
                                    )
                                }
                            }
                            Text(
                                text = metabolicStage.description,
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.TextSecondary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (state.activeSession == null) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.startFasting()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.FastingPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("开始 ${state.selectedPlanName} 轻断食", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { viewModel.finishFasting() },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(
                            if (progress.phase == FastingPhase.TARGET_REACHED) "完成并打卡" else "提前结束断食",
                            color = if (progress.phase == FastingPhase.TARGET_REACHED) {
                                CalorieTrackerColors.PrimaryGreen
                            } else {
                                CalorieTrackerColors.OverBudgetRed
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // History
        item {
            Text("最近断食记录", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (state.history.isEmpty()) {
            item {
                WarmCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "还没有完成的断食记录。开始计时后即使杀掉 App 后台，进度也会准确保留。",
                        fontSize = 13.sp,
                        color = CalorieTrackerColors.TextSecondary
                    )
                }
            }
        } else {
            items(state.history, key = { it.id }) { session ->
                val durationMs = ((session.endEpochMs ?: session.startEpochMs) - session.startEpochMs).coerceAtLeast(0L)
                val done = session.status == FastingStatus.COMPLETED
                WarmCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "${session.planName} · 坚持 ${formatDurationHm(durationMs)}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${timeFmt.format(Date(session.startEpochMs))} 开始",
                                fontSize = 12.sp,
                                color = CalorieTrackerColors.TextHint
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (done) CalorieTrackerColors.PrimaryGreenSoft else CalorieTrackerColors.SurfaceMuted
                        ) {
                            Text(
                                text = if (done) "已达标" else "提前结束",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                color = if (done) CalorieTrackerColors.PrimaryGreen else CalorieTrackerColors.TextSecondary,
                                fontWeight = FontWeight.Medium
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

    if (showCustomDialog) {
        var sliderVal by remember { mutableFloatStateOf(state.selectedTargetHours.toFloat().coerceIn(8f, 24f)) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = CalorieTrackerColors.Card,
            title = { Text("自定义断食时长", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("目标：${sliderVal.roundToInt()} 小时", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = it },
                        valueRange = 8f..24f,
                        steps = 15,
                        colors = SliderDefaults.colors(
                            thumbColor = CalorieTrackerColors.FastingPurple,
                            activeTrackColor = CalorieTrackerColors.FastingPurple
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.selectCustomHours(sliderVal.roundToInt())
                        showCustomDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.FastingPurple)
                ) {
                    Text("确定", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showCustomDialog = false }) { Text("取消") } }
        )
    }

    if (showEditStartDialog && state.activeSession != null) {
        EditFastingStartTimeDialog(
            currentStartEpochMs = state.activeSession!!.startEpochMs,
            onDismiss = { showEditStartDialog = false },
            onConfirm = { newStartMs ->
                viewModel.updateActiveStartTime(newStartMs)
                showEditStartDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditFastingStartTimeDialog(
    currentStartEpochMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val initialDateTime = remember(currentStartEpochMs) {
        Instant.ofEpochMilli(currentStartEpochMs).atZone(zone).toLocalDateTime()
    }
    val today = remember { LocalDate.now(zone) }
    var isYesterday by remember { mutableStateOf(initialDateTime.toLocalDate().isBefore(today)) }
    var hourText by remember { mutableStateOf(String.format(Locale.US, "%02d", initialDateTime.hour)) }
    var minuteText by remember { mutableStateOf(String.format(Locale.US, "%02d", initialDateTime.minute)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalorieTrackerColors.Card,
        title = {
            Column {
                Text("修改断食开始时间", fontWeight = FontWeight.Bold)
                Text(
                    "忘了点开始？往前补记后，已坚持时长与提醒时间会自动重算",
                    fontSize = 12.sp,
                    color = CalorieTrackerColors.TextSecondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("快捷往前补记（以当前时刻为准）：", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        30 to "30 分钟前",
                        60 to "1 小时前",
                        120 to "2 小时前",
                        240 to "4 小时前"
                    ).forEach { (minsAgo, label) ->
                        SelectablePill(
                            text = label,
                            selected = false,
                            accentColor = CalorieTrackerColors.FastingPurple,
                            accentSoft = CalorieTrackerColors.FastingPurpleSoft,
                            onClick = {
                                val targetDt = LocalDateTime.now(zone).minusMinutes(minsAgo.toLong())
                                isYesterday = targetDt.toLocalDate().isBefore(today)
                                hourText = String.format(Locale.US, "%02d", targetDt.hour)
                                minuteText = String.format(Locale.US, "%02d", targetDt.minute)
                            }
                        )
                    }
                }

                Text("或手动指定具体时间：", fontSize = 12.sp, color = CalorieTrackerColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectablePill(
                        text = "昨天",
                        selected = isYesterday,
                        accentColor = CalorieTrackerColors.FastingPurple,
                        accentSoft = CalorieTrackerColors.FastingPurpleSoft,
                        onClick = { isYesterday = true }
                    )
                    SelectablePill(
                        text = "今天",
                        selected = !isYesterday,
                        accentColor = CalorieTrackerColors.FastingPurple,
                        accentSoft = CalorieTrackerColors.FastingPurpleSoft,
                        onClick = { isYesterday = false }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { hourText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("小时 (0~23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { minuteText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("分钟 (0~59)") },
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
                    val h = hourText.toIntOrNull()?.coerceIn(0, 23) ?: return@Button
                    val m = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: return@Button
                    val targetDate = if (isYesterday) today.minusDays(1) else today
                    val chosenMs = LocalDateTime.of(targetDate, LocalTime.of(h, m))
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli()
                        .coerceAtMost(System.currentTimeMillis())
                    onConfirm(chosenMs)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.FastingPurple)
            ) {
                Text("确认修改", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private fun formatDurationHms(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
}

private fun formatDurationHm(ms: Long): String {
    val totalMin = (ms / 60_000L).coerceAtLeast(0L)
    val h = totalMin / 60
    val m = totalMin % 60
    return "${h}小时${m}分"
}
