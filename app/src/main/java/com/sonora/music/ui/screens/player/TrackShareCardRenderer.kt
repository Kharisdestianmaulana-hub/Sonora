package com.sonora.music.ui.screens.player

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.sonora.music.domain.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class RenderedTrackShareCard(
    val bitmap: Bitmap,
    val shareUri: Uri,
)

object TrackShareCardRenderer {

    suspend fun renderCard(
        context: Context,
        song: Song,
        accentColorInt: Int = 0xFF5C7699.toInt(),
    ): RenderedTrackShareCard = withContext(Dispatchers.IO) {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val artworkBitmap: Bitmap? = song.thumbnailUrl?.let { url ->
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(720, 720)
                    .build()
                loader.execute(req).image?.toBitmap()
            }.getOrNull()
        }

        val dominantColor = extractDominantColor(artworkBitmap) ?: accentColorInt
        val topBg = ColorUtils.blendARGB(dominantColor, Color.BLACK, 0.28f)
        val midBg = ColorUtils.blendARGB(dominantColor, Color.BLACK, 0.58f)
        val bottomBg = ColorUtils.blendARGB(dominantColor, Color.BLACK, 0.84f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(topBg, midBg, bottomBg),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle decorative ExpressiveFlower halo behind album art
        val centerX = width / 2f
        val artCenterY = 470f
        val flowerPath = buildFlowerPath(
            cx = centerX,
            cy = artCenterY,
            baseRadius = 330f,
            petals = 12,
            amplitudeRatio = 0.06f,
        )
        val flowerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 26)
            style = Paint.Style.FILL
        }
        canvas.drawPath(flowerPath, flowerPaint)

        val flowerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 46)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawPath(flowerPath, flowerStroke)

        // Pill header: "SONORA • SEDANG DIPUTAR"
        val badgeText = "SEDANG DIPUTAR"
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 56f
        val badgeRect = RectF(
            centerX - badgeWidth / 2f,
            72f,
            centerX + badgeWidth / 2f,
            126f,
        )
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 36)
        }
        canvas.drawRoundRect(badgeRect, 27f, 27f, badgeBgPaint)
        canvas.drawText(
            badgeText,
            centerX - badgeTextPaint.measureText(badgeText) / 2f,
            108f,
            badgeTextPaint,
        )

        // Album Art (520x520 rounded)
        val artSize = 520f
        val artRect = RectF(
            centerX - artSize / 2f,
            artCenterY - artSize / 2f,
            centerX + artSize / 2f,
            artCenterY + artSize / 2f,
        )
        if (artworkBitmap != null) {
            val artPath = Path().apply { addRoundRect(artRect, 48f, 48f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(artPath)
            canvas.drawBitmap(artworkBitmap, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        } else {
            val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ColorUtils.setAlphaComponent(Color.WHITE, 40)
            }
            canvas.drawRoundRect(artRect, 48f, 48f, placeholderPaint)
        }

        // Song Title & Artist
        val textMaxWidth = (width - 144)
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 58f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder
            .obtain(song.title, 0, song.title.length, titlePaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .setLineSpacing(6f, 1f)
            .build()

        canvas.save()
        canvas.translate(72f, 835f)
        titleLayout.draw(canvas)
        canvas.restore()

        val artistY = 835f + titleLayout.height + 28f
        val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 210)
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val artistLayout = StaticLayout.Builder
            .obtain(song.artist, 0, song.artist.length, artistPaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(1)
            .build()

        canvas.save()
        canvas.translate(72f, artistY)
        artistLayout.draw(canvas)
        canvas.restore()

        // Divider + Footer Branding
        val dividerY = height - 150f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 45)
            strokeWidth = 2f
        }
        canvas.drawLine(96f, dividerY, width - 96f, dividerY, dividerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subBrandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(Color.WHITE, 175)
            textSize = 24f
        }
        canvas.drawText("Sonora", 96f, height - 86f, brandPaint)
        val linkText = "sonora.studiokharis.works"
        val linkWidth = subBrandPaint.measureText(linkText)
        canvas.drawText(linkText, width - 96f - linkWidth, height - 88f, subBrandPaint)

        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        dir.listFiles()?.forEach { old ->
            if (System.currentTimeMillis() - old.lastModified() > 600_000L) old.delete()
        }
        val outFile = File(dir, "track_card_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        RenderedTrackShareCard(bitmap = bitmap, shareUri = uri)
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "Sonora_Track_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Sonora")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Gagal membuat file gambar di Galeri")
            resolver.openOutputStream(imageUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("Gagal menulis gambar")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(imageUri, values, null, null)
            }
            Unit
        }
    }

    private fun extractDominantColor(bitmap: Bitmap?): Int? {
        if (bitmap == null) return null
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        for (x in 0 until scaled.width) {
            for (y in 0 until scaled.height) {
                val px = scaled.getPixel(x, y)
                if (Color.alpha(px) < 128) continue
                rSum += Color.red(px)
                gSum += Color.green(px)
                bSum += Color.blue(px)
                count++
            }
        }
        if (scaled != bitmap) scaled.recycle()
        if (count == 0) return null
        return Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
    }

    private fun buildFlowerPath(
        cx: Float,
        cy: Float,
        baseRadius: Float,
        petals: Int,
        amplitudeRatio: Float,
    ): Path {
        val path = Path()
        val steps = petals * 16
        val amp = baseRadius * amplitudeRatio
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseRadius + amp * cos(petals * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }
}
