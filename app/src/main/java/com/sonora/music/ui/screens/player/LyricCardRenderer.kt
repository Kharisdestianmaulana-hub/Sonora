package com.sonora.music.ui.screens.player

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.sonora.music.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class RenderedLyricCard(
    val bitmap: Bitmap,
    val shareUri: Uri,
)

object LyricCardRenderer {

    suspend fun render(
        context: Context,
        title: String,
        artist: String,
        thumbnailUrl: String?,
        lines: List<String>,
    ): RenderedLyricCard = withContext(Dispatchers.IO) {
        val artworkBitmap = loadArtworkBitmap(context, thumbnailUrl)
        val rawColor = extractBaseColor(artworkBitmap)
        val luminance = ColorUtils.calculateLuminance(rawColor)
        val accentRgb = if (luminance < 0.08) {
            ColorUtils.blendARGB(rawColor, Color.rgb(66, 76, 108), 0.72f)
        } else {
            rawColor
        }
        val topBg = ColorUtils.blendARGB(accentRgb, Color.rgb(20, 22, 30), 0.35f)
        val bottomBg = ColorUtils.blendARGB(accentRgb, Color.rgb(14, 15, 22), 0.65f)

        val width = 1080
        val pad = 80f
        val artSize = 148f

        val lyricPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val contentWidth = (width - pad * 2).toInt()
        val lineLayouts = lines.map { line ->
            StaticLayout.Builder
                .obtain(line, 0, line.length, lyricPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.08f)
                .build()
        }

        val lineGap = 28
        val lyricsTotalHeight = lineLayouts.sumOf { it.height } +
            ((lineLayouts.size - 1).coerceAtLeast(0) * lineGap)
        val headerHeight = artSize + 56f
        val footerHeight = 96f
        val height = (pad + headerHeight + lyricsTotalHeight + footerHeight + pad).toInt().coerceAtLeast(760)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                topBg,
                bottomBg,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle inner card highlight border
        val cardRect = RectF(28f, 28f, width - 28f, height - 28f)
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = ColorUtils.setAlphaComponent(Color.WHITE, 28)
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, cardBorderPaint)

        // Album Art
        val artRect = RectF(pad, pad, pad + artSize, pad + artSize)
        if (artworkBitmap != null) {
            val saveCount = canvas.save()
            val clipPath = android.graphics.Path().apply {
                addRoundRect(artRect, 24f, 24f, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            canvas.drawBitmap(artworkBitmap, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(Color.WHITE, 28)
            }
            canvas.drawRoundRect(artRect, 24f, 24f, placeholderPaint)
        }

        // Sonora Logo locked inside right padding (width - pad)
        val logoSize = 52f
        val logoDrawable = ContextCompat.getDrawable(context, R.drawable.sonora_logo)
        if (logoDrawable != null) {
            val logoBitmap = logoDrawable.toBitmap(128, 128)
            val logoTop = pad + (artSize - logoSize) / 2f
            val logoRect = RectF(width - pad - logoSize, logoTop, width - pad, logoTop + logoSize)
            canvas.drawBitmap(logoBitmap, null, logoRect, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Title + Artist
        val textLeft = pad + artSize + 28f
        val textMaxWidth = (width - pad - logoSize - 28f - textLeft).coerceAtLeast(180f)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val ellipsizedTitle = TextUtils.ellipsize(title, titlePaint, textMaxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedTitle, textLeft, pad + 64f, titlePaint)

        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 200)
            textSize = 30f
            typeface = Typeface.DEFAULT
        }
        val ellipsizedArtist = TextUtils.ellipsize(artist, artistPaint, textMaxWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(ellipsizedArtist, textLeft, pad + 112f, artistPaint)

        // Subtle divider line
        val dividerY = pad + artSize + 36f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 42)
            strokeWidth = 2f
        }
        canvas.drawLine(pad, dividerY, width - pad, dividerY, dividerPaint)

        // Selected Lyric Lines
        var currentY = dividerY + 48f
        for (layout in lineLayouts) {
            canvas.save()
            canvas.translate(pad, currentY)
            layout.draw(canvas)
            canvas.restore()
            currentY += layout.height + lineGap
        }

        // Footer watermark with generous spacing
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 165)
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Sonora Music", pad, height - pad + 8f, footerPaint)

        val dir = File(context.cacheDir, "shared_lyrics").apply { mkdirs() }
        dir.listFiles()?.forEach { old -> if (System.currentTimeMillis() - old.lastModified() > 600_000L) old.delete() }
        val outFile = File(dir, "lyric_card_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        RenderedLyricCard(bitmap = bitmap, shareUri = uri)
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "Sonora_Lyric_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Sonora")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Gagal membuat file di Galeri")
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Gagal menulis gambar")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        }
    }

    private suspend fun loadArtworkBitmap(context: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            loader.execute(request).image?.toBitmap()
        }.getOrNull()
    }

    private fun extractBaseColor(bitmap: Bitmap?): Int {
        if (bitmap == null || bitmap.width == 0 || bitmap.height == 0) return Color.rgb(66, 76, 108)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        val stepX = (bitmap.width / 12).coerceAtLeast(1)
        val stepY = (bitmap.height / 12).coerceAtLeast(1)
        for (x in 0 until bitmap.width step stepX) {
            for (y in 0 until bitmap.height step stepY) {
                val pixel = bitmap.getPixel(x, y)
                rSum += Color.red(pixel)
                gSum += Color.green(pixel)
                bSum += Color.blue(pixel)
                count++
            }
        }
        return if (count > 0) {
            Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        } else {
            Color.rgb(66, 76, 108)
        }
    }
}
