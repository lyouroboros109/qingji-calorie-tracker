package com.jlsw.calorietracker.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class PreparedMealImage(
    val apiBase64Jpeg: String,
    val thumbnailPath: String
)

class ImagePreprocessor(private val context: Context) {

    private val thumbDir: File by lazy {
        File(context.filesDir, "meal_thumbs").apply { mkdirs() }
    }

    suspend fun prepare(
        uri: Uri,
        cropRect: NormalizedCropRect? = null
    ): Result<PreparedMealImage> = withContext(Dispatchers.IO) {
        runCatching {
            val rotation = readExifRotation(uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: throw IllegalStateException("无法读取照片文件")

            val targetDecodeEdge = if (cropRect != null) 1600 else 1024
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetDecodeEdge)
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: throw IllegalStateException("照片解码失败")

            val oriented = rotateIfNeeded(decoded, rotation)
            val cropped = applyCropIfNeeded(oriented, cropRect)
            val apiBitmap = scaleDownLongestEdge(cropped, 1024)
            val apiBase64 = encodeJpegBase64(apiBitmap, 82)

            val thumbBitmap = scaleDownLongestEdge(apiBitmap, 320)
            val thumbFile = File(thumbDir, "thumb_${UUID.randomUUID()}.jpg")
            FileOutputStream(thumbFile).use { out ->
                thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }

            if (thumbBitmap !== apiBitmap) thumbBitmap.recycle()
            if (apiBitmap !== cropped) apiBitmap.recycle()
            if (cropped !== oriented) cropped.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()

            PreparedMealImage(
                apiBase64Jpeg = apiBase64,
                thumbnailPath = thumbFile.absolutePath
            )
        }
    }

    fun deleteThumbnail(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private fun applyCropIfNeeded(bitmap: Bitmap, rect: NormalizedCropRect?): Bitmap {
        if (rect == null) return bitmap
        val l = rect.left.coerceIn(0f, 0.95f)
        val t = rect.top.coerceIn(0f, 0.95f)
        val r = rect.right.coerceIn(l + 0.05f, 1f)
        val b = rect.bottom.coerceIn(t + 0.05f, 1f)
        val x = (l * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
        val y = (t * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
        val w = ((r - l) * bitmap.width).roundToInt().coerceIn(1, bitmap.width - x)
        val h = ((b - t) * bitmap.height).roundToInt().coerceIn(1, bitmap.height - y)
        return Bitmap.createBitmap(bitmap, x, y, w, h)
    }

    private fun readExifRotation(uri: Uri): Float {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val longest = max(width, height)
        while (longest / (inSampleSize * 2) >= maxEdge) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownLongestEdge(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val scale = maxEdge.toFloat() / longest.toFloat()
        val newW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun encodeJpegBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
