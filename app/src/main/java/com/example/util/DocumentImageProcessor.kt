package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class ApplicantDocumentType(
  val title: String,
  val requirementHint: String,
) {
  FULL_PHOTO(
    title = "Full Photo",
    requirementHint = "Clear full-body standing photo",
  ),
  PASSPORT_PHOTO(
    title = "Passport Photo",
    requirementHint = "Recent headshot on plain background",
  ),
  PASSPORT_DETAILS_PAGE(
    title = "Passport Details Page",
    requirementHint = "Clear scan or photo of passport bio-data page",
  ),
}

object DocumentImageProcessor {
  private const val MAX_DIMENSION_PX = 720
  private const val MAX_RAW_JPEG_BYTES = 140_000

  suspend fun encodeUriToBoundedBase64(context: Context, uri: Uri): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, boundsOptions)
        } ?: error("Unable to open selected image.")

        val srcWidth = boundsOptions.outWidth
        val srcHeight = boundsOptions.outHeight
        require(srcWidth > 0 && srcHeight > 0) { "Selected file is not a valid image." }

        var sampleSize = 1
        while (srcWidth / sampleSize > MAX_DIMENSION_PX * 2 || srcHeight / sampleSize > MAX_DIMENSION_PX * 2) {
          sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: error("Could not decode image.")

        val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
        if (scaled !== decoded) decoded.recycle()

        var quality = 78
        var jpegBytes: ByteArray
        do {
          val out = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
          jpegBytes = out.toByteArray()
          quality -= 10
        } while (jpegBytes.size > MAX_RAW_JPEG_BYTES && quality >= 38)

        if (jpegBytes.size > MAX_RAW_JPEG_BYTES) {
          val smaller = scaleDownIfNeeded(scaled, 480)
          if (smaller !== scaled) scaled.recycle()
          val out = ByteArrayOutputStream()
          smaller.compress(Bitmap.CompressFormat.JPEG, 55, out)
          jpegBytes = out.toByteArray()
          smaller.recycle()
        } else {
          scaled.recycle()
        }

        require(jpegBytes.size <= 160_000) {
          "Image is too large even after compression. Please select a clearer smaller photo."
        }

        Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
      }
    }

  fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.length < 20) return null
    return runCatching {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
  }

  private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
    val longest = max(bitmap.width, bitmap.height)
    if (longest <= maxEdge) return bitmap
    val ratio = maxEdge.toFloat() / longest.toFloat()
    val targetWidth = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
    val targetHeight = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
  }
}
