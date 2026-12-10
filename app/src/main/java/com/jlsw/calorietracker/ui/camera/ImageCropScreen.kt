package com.jlsw.calorietracker.ui.camera

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.exifinterface.media.ExifInterface
import coil.compose.AsyncImage
import com.jlsw.calorietracker.data.ai.NormalizedCropRect
import com.jlsw.calorietracker.ui.theme.CalorieTrackerColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.min

private enum class DragMode {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE
}

@Composable
fun ImageCropScreen(
    imageUri: Uri?,
    onBack: () -> Unit,
    onSkipCrop: (Uri) -> Unit,
    onConfirmCrop: (Uri, NormalizedCropRect) -> Unit
) {
    if (imageUri == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    val context = LocalContext.current
    var imageAspectRatio by remember(imageUri) { mutableFloatStateOf(0.75f) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    // Normalized crop coordinates [0f..1f] relative to the rendered image rect
    var left by remember(imageUri) { mutableFloatStateOf(0.08f) }
    var top by remember(imageUri) { mutableFloatStateOf(0.08f) }
    var right by remember(imageUri) { mutableFloatStateOf(0.92f) }
    var bottom by remember(imageUri) { mutableFloatStateOf(0.92f) }

    LaunchedEffect(imageUri) {
        val ratio = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(imageUri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                val orientation = context.contentResolver.openInputStream(imageUri)?.use {
                    ExifInterface(it).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
                val rotated = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270
                val w = if (rotated) opts.outHeight else opts.outWidth
                val h = if (rotated) opts.outWidth else opts.outHeight
                if (w > 0 && h > 0) w.toFloat() / h.toFloat() else 0.75f
            }.getOrDefault(0.75f)
        }
        imageAspectRatio = ratio
    }

    val imageRect = remember(boxSize, imageAspectRatio) {
        computeFittedImageRect(boxSize, imageAspectRatio)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        tint = Color.White
                    )
                }
                Column {
                    Text("框选要识别的食物", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "拖动四角可放大局部（如单盘菜或营养成分表）",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp
                    )
                }
            }
            TextButton(
                onClick = {
                    left = 0f
                    top = 0f
                    right = 1f
                    bottom = 1f
                }
            ) {
                Text("全图", color = CalorieTrackerColors.PrimaryGreen)
            }
        }

        // Image + Draggable Crop Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .onSizeChanged { boxSize = it },
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = imageUri,
                contentDescription = "待裁剪食物照片",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )

            val cropHandleColor = CalorieTrackerColors.Primary

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(imageRect) {
                        var activeMode = DragMode.NONE
                        val minSpan = 0.16f
                        val touchRadiusPx = 68f

                        detectDragGestures(
                            onDragStart = { startOffset ->
                                if (imageRect.width <= 1f || imageRect.height <= 1f) {
                                    activeMode = DragMode.NONE
                                    return@detectDragGestures
                                }
                                val lPx = imageRect.left + left * imageRect.width
                                val tPx = imageRect.top + top * imageRect.height
                                val rPx = imageRect.left + right * imageRect.width
                                val bPx = imageRect.top + bottom * imageRect.height

                                val dTL = hypot(startOffset.x - lPx, startOffset.y - tPx)
                                val dTR = hypot(startOffset.x - rPx, startOffset.y - tPx)
                                val dBL = hypot(startOffset.x - lPx, startOffset.y - bPx)
                                val dBR = hypot(startOffset.x - rPx, startOffset.y - bPx)
                                val minDist = min(min(dTL, dTR), min(dBL, dBR))

                                activeMode = when {
                                    minDist <= touchRadiusPx && minDist == dTL -> DragMode.TOP_LEFT
                                    minDist <= touchRadiusPx && minDist == dTR -> DragMode.TOP_RIGHT
                                    minDist <= touchRadiusPx && minDist == dBL -> DragMode.BOTTOM_LEFT
                                    minDist <= touchRadiusPx && minDist == dBR -> DragMode.BOTTOM_RIGHT
                                    startOffset.x in lPx..rPx && startOffset.y in tPx..bPx -> DragMode.MOVE
                                    else -> DragMode.NONE
                                }
                            },
                            onDragEnd = { activeMode = DragMode.NONE },
                            onDragCancel = { activeMode = DragMode.NONE },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (imageRect.width <= 1f || imageRect.height <= 1f) return@detectDragGestures
                                val dx = dragAmount.x / imageRect.width
                                val dy = dragAmount.y / imageRect.height

                                when (activeMode) {
                                    DragMode.TOP_LEFT -> {
                                        left = (left + dx).coerceIn(0f, right - minSpan)
                                        top = (top + dy).coerceIn(0f, bottom - minSpan)
                                    }
                                    DragMode.TOP_RIGHT -> {
                                        right = (right + dx).coerceIn(left + minSpan, 1f)
                                        top = (top + dy).coerceIn(0f, bottom - minSpan)
                                    }
                                    DragMode.BOTTOM_LEFT -> {
                                        left = (left + dx).coerceIn(0f, right - minSpan)
                                        bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                    }
                                    DragMode.BOTTOM_RIGHT -> {
                                        right = (right + dx).coerceIn(left + minSpan, 1f)
                                        bottom = (bottom + dy).coerceIn(top + minSpan, 1f)
                                    }
                                    DragMode.MOVE -> {
                                        val w = right - left
                                        val h = bottom - top
                                        val newL = (left + dx).coerceIn(0f, 1f - w)
                                        val newT = (top + dy).coerceIn(0f, 1f - h)
                                        left = newL
                                        right = newL + w
                                        top = newT
                                        bottom = newT + h
                                    }
                                    DragMode.NONE -> Unit
                                }
                            }
                        )
                    }
            ) {
                if (imageRect.width <= 1f || imageRect.height <= 1f) return@Canvas
                val cropRect = Rect(
                    left = imageRect.left + left * imageRect.width,
                    top = imageRect.top + top * imageRect.height,
                    right = imageRect.left + right * imageRect.width,
                    bottom = imageRect.top + bottom * imageRect.height
                )

                // Dark scrim outside crop box using EvenOdd path
                val scrimPath = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(Offset.Zero, size))
                    addRect(cropRect)
                }
                drawPath(path = scrimPath, color = Color.Black.copy(alpha = 0.56f))

                // Rule-of-thirds inner grid
                val thirdW = cropRect.width / 3f
                val thirdH = cropRect.height / 3f
                for (i in 1..2) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.32f),
                        start = Offset(cropRect.left + thirdW * i, cropRect.top),
                        end = Offset(cropRect.left + thirdW * i, cropRect.bottom),
                        strokeWidth = 1.5f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.32f),
                        start = Offset(cropRect.left, cropRect.top + thirdH * i),
                        end = Offset(cropRect.right, cropRect.top + thirdH * i),
                        strokeWidth = 1.5f
                    )
                }

                // Crop border
                drawRect(
                    color = Color.White,
                    topLeft = cropRect.topLeft,
                    size = cropRect.size,
                    style = Stroke(width = 3f)
                )

                // Four prominent corner handles
                val handleRadius = 14f
                listOf(
                    cropRect.topLeft,
                    cropRect.topRight,
                    cropRect.bottomLeft,
                    cropRect.bottomRight
                ).forEach { corner ->
                    drawCircle(color = Color.White, radius = handleRadius, center = corner)
                    drawCircle(
                        color = cropHandleColor,
                        radius = handleRadius - 4f,
                        center = corner
                    )
                }
            }
        }

        // Bottom controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = { onSkipCrop(imageUri) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("跳过裁剪直接识别", color = Color.White, fontSize = 13.sp)
            }
            Button(
                onClick = {
                    val isFull = left <= 0.01f && top <= 0.01f && right >= 0.99f && bottom >= 0.99f
                    if (isFull) {
                        onSkipCrop(imageUri)
                    } else {
                        onConfirmCrop(imageUri, NormalizedCropRect(left, top, right, bottom))
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CalorieTrackerColors.PrimaryGreen),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text("裁剪并识别", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun computeFittedImageRect(container: IntSize, aspectRatio: Float): Rect {
    if (container.width <= 0 || container.height <= 0 || aspectRatio <= 0f) {
        return Rect.Zero
    }
    val cw = container.width.toFloat()
    val ch = container.height.toFloat()
    val containerRatio = cw / ch
    return if (aspectRatio > containerRatio) {
        val drawW = cw
        val drawH = cw / aspectRatio
        val offsetY = (ch - drawH) / 2f
        Rect(Offset(0f, offsetY), Size(drawW, drawH))
    } else {
        val drawH = ch
        val drawW = ch * aspectRatio
        val offsetX = (cw - drawW) / 2f
        Rect(Offset(offsetX, 0f), Size(drawW, drawH))
    }
}
