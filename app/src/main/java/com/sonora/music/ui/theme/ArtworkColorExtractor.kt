package com.sonora.music.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a representative pastel seed color from album artwork URL via Coil 3.
 */
object ArtworkColorExtractor {

    suspend fun extractSeedColor(context: Context, imageUrl: String?): Color? {
        if (imageUrl.isNullOrBlank()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val loader = context.imageLoader
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .size(64)
                    .build()
                val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
                val bitmap = result.image.toBitmap()
                computeAverageColor(bitmap)
            }.getOrNull()
        }
    }

    private fun computeAverageColor(bitmap: Bitmap): Color? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null

        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L

        for (y in 0 until height step 2) {
            for (x in 0 until width step 2) {
                val pixel = bitmap.getPixel(x, y)
                val alpha = (pixel ushr 24) and 0xFF
                if (alpha < 128) continue
                val r = (pixel ushr 16) and 0xFF
                val g = (pixel ushr 8) and 0xFF
                val b = pixel and 0xFF
                // Skip near-black and near-white pixels for richer seed extraction
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                if (maxC < 30 || minC > 235) continue
                rSum += r
                gSum += g
                bSum += b
                count++
            }
        }

        if (count == 0L) return null
        return Color(
            red = (rSum / count).toInt(),
            green = (gSum / count).toInt(),
            blue = (bSum / count).toInt(),
        )
    }
}
