package com.actiary.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.net.Uri
import com.actiary.domain.ParsedWorkout
import com.actiary.domain.RecognizedLine
import com.actiary.domain.mergeParsedWorkouts
import com.actiary.domain.parseHuaweiWorkout
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val OCR_MAX_WIDTH_PX = 1440
private const val OCR_MAX_HEIGHT_PX = 4800
private const val HEADER_CROP_FRACTION = 0.40f
private const val HEADER_MIN_WIDTH_PX = 1080

internal suspend fun recognizeWorkoutScreenshot(context: Context, uri: String): ParsedWorkout? =
    withContext(Dispatchers.IO) {
        val parsedUri = Uri.parse(uri)
        val recognizer = TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        var fullBitmap: Bitmap? = null
        try {
            fullBitmap = decodeForOcr(context, parsedUri)
            val fullImage = fullBitmap?.let { InputImage.fromBitmap(it, 0) }
                ?: InputImage.fromFilePath(context, parsedUri)
            val primary = parseHuaweiWorkout(recognizer.recognizeLines(fullImage))
            if (fullBitmap == null || (primary?.date != null && primary.typeKey != null)) {
                return@withContext primary
            }
            // Retry with a high-contrast crop of the top header card so tall posters and dim dates
            // (e.g. grey "2026/12/8 21:02" on black) are not lost to ML Kit's internal downscaling.
            val headerBitmap = buildEnhancedHeaderCrop(fullBitmap)
            val headerResult = try {
                parseHuaweiWorkout(recognizer.recognizeLines(InputImage.fromBitmap(headerBitmap, 0)))
            } finally {
                headerBitmap.recycle()
            }
            mergeParsedWorkouts(primary, headerResult)
        } finally {
            fullBitmap?.recycle()
            recognizer.close()
        }
    }

private suspend fun TextRecognizer.recognizeLines(image: InputImage): List<RecognizedLine> {
    val lines = suspendCancellableCoroutine { continuation ->
        process(image).addOnCompleteListener { task ->
            when {
                task.isCanceled -> continuation.cancel()
                task.isSuccessful -> continuation.resumeWith(Result.success(task.result.textBlocks.flatMap { it.lines }))
                else -> continuation.resumeWith(Result.failure(checkNotNull(task.exception)))
            }
        }
    }
    return lines.mapNotNull { line ->
        line.boundingBox?.let { box ->
            RecognizedLine(line.text, box.left, box.top, box.right, box.bottom)
        }
    }
}

private fun decodeForOcr(context: Context, uri: Uri): Bitmap? = try {
    val source = ImageDecoder.createSource(context.contentResolver, uri)
    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val w = info.size.width
        val h = info.size.height
        if (w > 0 && h > 0) {
            val scaleW = if (w > OCR_MAX_WIDTH_PX) OCR_MAX_WIDTH_PX.toFloat() / w else 1f
            val scaleH = if (h > OCR_MAX_HEIGHT_PX) OCR_MAX_HEIGHT_PX.toFloat() / h else 1f
            val scale = minOf(scaleW, scaleH)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (w * scale).roundToInt().coerceAtLeast(1),
                    (h * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    }
} catch (_: Throwable) {
    null
}

private fun buildEnhancedHeaderCrop(source: Bitmap): Bitmap {
    val cropHeight = (source.height * HEADER_CROP_FRACTION).roundToInt().coerceIn(1, source.height)
    val scale = if (source.width < HEADER_MIN_WIDTH_PX) {
        (HEADER_MIN_WIDTH_PX.toFloat() / source.width).coerceAtMost(3f)
    } else {
        1f
    }
    val outW = (source.width * scale).roundToInt().coerceAtLeast(1)
    val outH = (cropHeight * scale).roundToInt().coerceAtLeast(1)
    val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val contrast = 1.35f
    val translate = (-0.5f * contrast + 0.5f) * 255f + 16f
    val matrix = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(matrix)
    }
    val srcRect = android.graphics.Rect(0, 0, source.width, cropHeight)
    val dstRect = android.graphics.Rect(0, 0, outW, outH)
    canvas.drawBitmap(source, srcRect, dstRect, paint)
    return out
}
