package com.krishinest_ai.ui.nursery.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileInputStream

/**
 * Resilient image loader & JPEG downscaler for Nursery AI vision tools (Plant Scan, AI Quality,
 * Soil Lab Card OCR, and Offline Leaf Triage).
 *
 * Ensures high-resolution 12–48 MP camera photos (6–12 MB) are safely downscaled on [Dispatchers.IO]
 * to <= 1600px JPEG (< 800 KB) with a valid JPEG signature accepted by `/plant-scan`, `/quality/assess`,
 * and `/agronomy/soil-tests/extract`.
 */
object ImageDataUriHelper {

    suspend fun uriToCompressedJpegDataUri(
        context: Context,
        uri: Uri,
        maxSidePx: Int = 1600,
        quality: Int = 86,
    ): String? = withContext(Dispatchers.IO) {
        val rawBytes = readBytesFromUri(context, uri) ?: return@withContext null
        if (rawBytes.isEmpty()) return@withContext null
        val bmp = decodeSubsampledBitmap(rawBytes, maxSidePx) ?: return@withContext null
        bitmapToDataUriInternal(bmp, maxSidePx, quality)
    }

    suspend fun uriToScaledBitmap(
        context: Context,
        uri: Uri,
        maxSidePx: Int = 1024,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val rawBytes = readBytesFromUri(context, uri) ?: return@withContext null
        if (rawBytes.isEmpty()) return@withContext null
        decodeSubsampledBitmap(rawBytes, maxSidePx)
    }

    suspend fun bitmapToCompressedJpegDataUri(
        bitmap: Bitmap,
        maxSidePx: Int = 1600,
        quality: Int = 88,
    ): String = withContext(Dispatchers.IO) {
        bitmapToDataUriInternal(bitmap, maxSidePx, quality)
    }

    fun launchResilientImagePicker(
        visualMediaLauncher: ActivityResultLauncher<PickVisualMediaRequest>,
        getContentLauncher: ActivityResultLauncher<String>,
        openDocumentLauncher: ActivityResultLauncher<Array<String>>,
        cameraLauncher: ActivityResultLauncher<Void?>? = null,
    ): String? {
        var lastErr: Throwable? = null
        val launched = runCatching {
            visualMediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }.onFailure { lastErr = it }.isSuccess || runCatching {
            getContentLauncher.launch("image/*")
        }.onFailure { lastErr = it }.isSuccess || runCatching {
            openDocumentLauncher.launch(arrayOf("image/jpeg", "image/png", "image/webp"))
        }.onFailure { lastErr = it }.isSuccess || (
            cameraLauncher != null && runCatching { cameraLauncher.launch(null) }.onFailure { lastErr = it }.isSuccess
            )
        return if (launched) null else (lastErr?.localizedMessage ?: "No gallery or camera app available.")
    }

    private fun readBytesFromUri(context: Context, uri: Uri): ByteArray? = runCatching {
        val cr = context.contentResolver
        cr.openInputStream(uri)?.use { it.readBytes() }
            ?: cr.openFileDescriptor(uri, "r")?.use { pfd ->
                FileInputStream(pfd.fileDescriptor).use { it.readBytes() }
            }
    }.getOrNull()

    private fun decodeSubsampledBitmap(bytes: ByteArray, maxSidePx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > maxSidePx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun bitmapToDataUriInternal(bmp: Bitmap, maxSidePx: Int, quality: Int): String {
        val maxSide = maxOf(bmp.width, bmp.height)
        val scaled = if (maxSide > maxSidePx) {
            val ratio = maxSidePx.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                bmp,
                (bmp.width * ratio).toInt().coerceAtLeast(1),
                (bmp.height * ratio).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bmp
        }
        val jpegBytes = ByteArrayOutputStream().use { bos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, bos)
            bos.toByteArray()
        }
        if (scaled !== bmp) scaled.recycle()
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }
}
