package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.BoothLayout
import com.example.model.DoodleBrushType
import com.example.model.DoodleStroke
import com.example.model.FilmDateColor
import com.example.model.FlipbookSpeed
import com.example.model.FrameTheme
import com.example.model.PhotoFilter
import com.example.model.StickerItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaRenderRepository(private val context: Context) {

    private val displayTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.DEFAULT_BOLD
    }

    private val bodyTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT
    }

    private val monoTypeface: Typeface by lazy {
        ResourcesCompat.getFont(context, R.font.jetbrains_mono) ?: Typeface.MONOSPACE
    }

    fun formatFilmDate(timestamp: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("''yy MM dd", Locale.ENGLISH).format(Date(timestamp))
    }

    fun cropAndOrientBitmap(
        source: Bitmap,
        rotationDegrees: Float,
        mirrorHorizontal: Boolean,
        targetAspect: Float = 4f / 3f
    ): Bitmap {
        val matrix = Matrix().apply {
            if (rotationDegrees != 0f) postRotate(rotationDegrees)
            if (mirrorHorizontal) postScale(-1f, 1f)
        }
        val oriented = if (rotationDegrees != 0f || mirrorHorizontal) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        val w = oriented.width
        val h = oriented.height
        val currentAspect = w.toFloat() / h.toFloat()
        val cropW: Int
        val cropH: Int
        if (currentAspect > targetAspect) {
            cropH = h
            cropW = (h * targetAspect).toInt().coerceAtMost(w)
        } else {
            cropW = w
            cropH = (w / targetAspect).toInt().coerceAtMost(h)
        }
        val x = (w - cropW) / 2
        val y = (h - cropH) / 2
        val cropped = Bitmap.createBitmap(oriented, x, y, cropW, cropH)

        // Normalkan saiz agar memori ringan & hasil tajam
        val targetW = 960
        val targetH = (targetW / targetAspect).toInt()
        val finalBmp = Bitmap.createScaledBitmap(cropped, targetW, targetH, true)

        if (oriented !== source && oriented !== cropped && oriented !== finalBmp) oriented.recycle()
        if (cropped !== finalBmp && cropped !== source) cropped.recycle()
        return finalBmp
    }

    suspend fun renderStripBitmap(
        frames: List<Bitmap>,
        layout: BoothLayout,
        frameTheme: FrameTheme,
        filter: PhotoFilter,
        dateStampEnabled: Boolean,
        dateStampColor: FilmDateColor,
        caption: String,
        subtitle: String,
        stickers: List<StickerItem>,
        strokes: List<DoodleStroke>,
        captionColorArgb: Int
    ): Bitmap = withContext(Dispatchers.Default) {
        val isGrid = layout == BoothLayout.GRID_2X2
        val canvasWidth = if (isGrid) 1080 else 720
        val margin = if (isGrid) 42f else 44f
        val gap = if (isGrid) 24f else 22f
        val headerHeight = if (isGrid) 72f else 64f
        val footerHeight = if (isGrid) 168f else 178f

        val slotW = (canvasWidth - margin * 2 - gap * (layout.columns - 1)) / layout.columns
        val slotH = if (isGrid) slotW * 0.78f else slotW * 0.76f

        val canvasHeight = (
            headerHeight +
                slotH * layout.rows +
                gap * (layout.rows - 1) +
                footerHeight
            ).toInt()

        val output = Bitmap.createBitmap(canvasWidth, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        // 1. Latar belakang bingkai bercorak Y2K
        drawFramePattern(canvas, canvasWidth.toFloat(), canvasHeight.toFloat(), frameTheme)

        // 2. Tajuk mini di atas strip
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.accentColor
            textSize = if (isGrid) 26f else 22f
            typeface = monoTypeface
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText(
            "★ SNAPCOMEL BOOTH ★",
            canvasWidth / 2f,
            headerHeight * 0.64f,
            headerPaint
        )

        // 3. Lukis setiap slot gambar + filter + tarikh filem
        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            filter.matrix?.let { colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.borderColor
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val dateText = formatFilmDate()
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dateStampColor.argb
            typeface = monoTypeface
            textSize = if (isGrid) 22f else 21f
            textAlign = Paint.Align.RIGHT
            setShadowLayer(8f, 0f, 0f, Color.argb(170, 0, 0, 0))
        }

        val count = minOf(frames.size, layout.shotCount)
        for (i in 0 until count) {
            val row = i / layout.columns
            val col = i % layout.columns
            val left = margin + col * (slotW + gap)
            val top = headerHeight + row * (slotH + gap)
            val rect = RectF(left, top, left + slotW, top + slotH)
            val corner = 22f

            val saveCount = canvas.save()
            val clipPath = Path().apply { addRoundRect(rect, corner, corner, Path.Direction.CW) }
            canvas.clipPath(clipPath)

            val src = frames[i]
            val srcRect = centerCropRect(src.width, src.height, slotW / slotH)
            canvas.drawBitmap(src, srcRect, rect, photoPaint)

            if (dateStampEnabled) {
                canvas.drawText(dateText, rect.right - 16f, rect.bottom - 14f, datePaint)
            }
            canvas.restoreToCount(saveCount)

            canvas.drawRoundRect(rect, corner, corner, borderPaint)
        }

        // 4. Kapsyen & nota kaki
        val footerCenterY = canvasHeight - footerHeight * 0.56f
        val effectiveCaption = caption.ifBlank { "SnapComel Memories" }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = captionColorArgb
            typeface = displayTypeface
            textSize = if (isGrid) 48f else 42f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(effectiveCaption, canvasWidth / 2f, footerCenterY, captionPaint)

        val effectiveSub = subtitle.ifBlank {
            SimpleDateFormat("dd MMM yyyy  •  Pastel Y2K", Locale.ENGLISH).format(Date())
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.textColor
            alpha = 185
            typeface = bodyTypeface
            textSize = if (isGrid) 23f else 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(effectiveSub, canvasWidth / 2f, footerCenterY + 38f, subPaint)

        // 5. Lapisan coretan tangan (guna offscreen layer supaya pemadam bekerja bersih)
        if (strokes.isNotEmpty()) {
            val layerSave = canvas.saveLayer(0f, 0f, canvasWidth.toFloat(), canvasHeight.toFloat(), null)
            for (stroke in strokes) {
                if (stroke.points.size < 2) continue
                val path = Path()
                path.moveTo(stroke.points.first().x * canvasWidth, stroke.points.first().y * canvasHeight)
                for (p in stroke.points.drop(1)) {
                    path.lineTo(p.x * canvasWidth, p.y * canvasHeight)
                }
                val baseWidth = stroke.strokeWidthRatio * canvasWidth
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = baseWidth
                    color = stroke.colorArgb
                    when (stroke.brushType) {
                        DoodleBrushType.SOLID -> alpha = 255
                        DoodleBrushType.PASTEL -> {
                            alpha = 155
                            strokeWidth = baseWidth * 1.45f
                        }
                        DoodleBrushType.NEON -> {
                            maskFilter = BlurMaskFilter(baseWidth * 0.9f, BlurMaskFilter.Blur.SOLID)
                            alpha = 255
                        }
                        DoodleBrushType.ERASER -> {
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                            strokeWidth = baseWidth * 1.6f
                        }
                    }
                }
                canvas.drawPath(path, paint)
            }
            canvas.restoreToCount(layerSave)
        }

        // 6. Lapisan pelekat Y2K
        for (sticker in stickers) {
            val cx = sticker.normX * canvasWidth
            val cy = sticker.normY * canvasHeight
            val stickerSize = (if (isGrid) 96f else 84f) * sticker.scale
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = stickerSize
                textAlign = Paint.Align.CENTER
            }
            val fm = paint.fontMetrics
            val baselineOffset = -(fm.ascent + fm.descent) / 2f
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(sticker.rotationDeg)
            canvas.drawText(sticker.glyph, 0f, baselineOffset, paint)
            canvas.restore()
        }

        output
    }

    suspend fun renderFlipbookGif(
        frames: List<Bitmap>,
        frameTheme: FrameTheme,
        filter: PhotoFilter,
        dateStampEnabled: Boolean,
        dateStampColor: FilmDateColor,
        speed: FlipbookSpeed,
        boomerang: Boolean,
        caption: String
    ): ByteArray = withContext(Dispatchers.Default) {
        val sequence = if (boomerang && frames.size > 2) {
            frames + frames.dropLast(1).drop(1).reversed()
        } else {
            frames
        }

        val gifW = 480
        val gifH = 440
        val pad = 26f
        val topSpace = 40f
        val bottomSpace = 62f
        val photoRect = RectF(pad, topSpace, gifW - pad, gifH - bottomSpace)

        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            filter.matrix?.let { colorFilter = ColorMatrixColorFilter(ColorMatrix(it)) }
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.borderColor
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.accentColor
            typeface = monoTypeface
            textSize = 16f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.1f
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frameTheme.textColor
            typeface = displayTypeface
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dateStampColor.argb
            typeface = monoTypeface
            textSize = 15f
            textAlign = Paint.Align.RIGHT
            setShadowLayer(6f, 0f, 0f, Color.argb(180, 0, 0, 0))
        }
        val dateText = formatFilmDate()
        val labelCaption = caption.ifBlank { "SnapComel Flipbook" }

        val renderedFrames = sequence.mapIndexed { idx, src ->
            val bmp = Bitmap.createBitmap(gifW, gifH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawFramePattern(canvas, gifW.toFloat(), gifH.toFloat(), frameTheme)
            canvas.drawText("★ SNAPCOMEL ${idx + 1}/${sequence.size} ★", gifW / 2f, 26f, headerPaint)

            val save = canvas.save()
            val clip = Path().apply { addRoundRect(photoRect, 18f, 18f, Path.Direction.CW) }
            canvas.clipPath(clip)
            val srcRect = centerCropRect(src.width, src.height, photoRect.width() / photoRect.height())
            canvas.drawBitmap(src, srcRect, photoRect, photoPaint)
            if (dateStampEnabled) {
                canvas.drawText(dateText, photoRect.right - 12f, photoRect.bottom - 10f, datePaint)
            }
            canvas.restoreToCount(save)
            canvas.drawRoundRect(photoRect, 18f, 18f, borderPaint)
            canvas.drawText(labelCaption, gifW / 2f, gifH - 22f, captionPaint)
            bmp
        }

        val bytes = GifEncoder.encode(renderedFrames, delayMs = speed.frameDelayMs, loopForever = true)
        renderedFrames.forEach { if (!it.isRecycled) it.recycle() }
        bytes
    }

    private fun centerCropRect(srcW: Int, srcH: Int, targetAspect: Float): android.graphics.Rect {
        val srcAspect = srcW.toFloat() / srcH.toFloat()
        return if (srcAspect > targetAspect) {
            val newW = (srcH * targetAspect).toInt()
            val left = (srcW - newW) / 2
            android.graphics.Rect(left, 0, left + newW, srcH)
        } else {
            val newH = (srcW / targetAspect).toInt()
            val top = (srcH - newH) / 2
            android.graphics.Rect(0, top, srcW, top + newH)
        }
    }

    private fun drawFramePattern(canvas: Canvas, w: Float, h: Float, theme: FrameTheme) {
        canvas.drawColor(theme.bgColor)
        val patPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.patternColor
        }
        when (theme.patternType) {
            "gingham" -> {
                val step = 52f
                patPaint.alpha = 135
                var x = 0f
                while (x < w) {
                    canvas.drawRect(x, 0f, x + step * 0.5f, h, patPaint)
                    x += step
                }
                var y = 0f
                while (y < h) {
                    canvas.drawRect(0f, y, w, y + step * 0.5f, patPaint)
                    y += step
                }
            }
            "stars" -> {
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.patternColor
                    textSize = 26f
                }
                var y = 34f
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 20f else 54f
                    while (x < w) {
                        canvas.drawText(if ((x.toInt() + row) % 3 == 0) "✦" else "⋆", x, y, starPaint)
                        x += 78f
                    }
                    y += 74f
                    row++
                }
            }
            "cherries" -> {
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.patternColor }
                var y = 30f
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 24f else 66f
                    while (x < w) {
                        canvas.drawCircle(x - 6f, y, 6f, dotPaint)
                        canvas.drawCircle(x + 6f, y + 2f, 6f, dotPaint)
                        x += 88f
                    }
                    y += 82f
                    row++
                }
            }
            "diagonal" -> {
                patPaint.strokeWidth = 18f
                patPaint.alpha = 150
                var d = -h
                while (d < w + h) {
                    canvas.drawLine(d, 0f, d + h, h, patPaint)
                    d += 56f
                }
            }
            "grid" -> {
                patPaint.strokeWidth = 2f
                patPaint.alpha = 170
                var x = 0f
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, patPaint)
                    x += 44f
                }
                var y = 0f
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, patPaint)
                    y += 44f
                }
            }
            else -> {
                var y = 26f
                var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 22f else 48f
                    while (x < w) {
                        canvas.drawCircle(x, y, 5f, patPaint)
                        x += 54f
                    }
                    y += 54f
                    row++
                }
            }
        }

        // Sempadan luar sticker-book
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.borderColor
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        canvas.drawRect(7f, 7f, w - 7f, h - 7f, outerBorder)
    }
}
