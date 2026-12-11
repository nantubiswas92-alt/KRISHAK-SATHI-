package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.PosterFormat
import com.example.data.model.PosterTheme
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Renders genuine high-resolution, print- and social-ready trilingual Event Posters
 * in 6 curated themes and 5 aspect/size specifications using Android Canvas,
 * bundled Noto Sans Bengali / Devanagari / Plus Jakarta Sans typography, and ZXing QR codes.
 */
object AgriEventPosterRenderer {

    fun renderPosterBitmap(
        context: Context,
        event: AgriEventItem,
        language: AppLanguage,
        theme: PosterTheme,
        format: PosterFormat
    ): Bitmap {
        val w = format.widthPx
        val h = format.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgTop = theme.bgTopHex.toInt()
        val bgBottom = theme.bgBottomHex.toInt()
        val accentColor = theme.accentHex.toInt()
        val inkColor = theme.textInkHex.toInt()

        // 1. Rich Gradient Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                bgTop, bgBottom, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle organic decorative circles
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 26
        }
        canvas.drawCircle(w * 0.88f, h * 0.14f, minOf(w, h) * 0.24f, glowPaint)
        canvas.drawCircle(w * 0.12f, h * 0.84f, minOf(w, h) * 0.20f, glowPaint)

        // Inner Champagne Gold Frame
        val pad = minOf(w, h) * 0.045f
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = accentColor
            strokeWidth = (minOf(w, h) * 0.005f).coerceAtLeast(4f)
            alpha = 200
        }
        canvas.drawRoundRect(
            RectF(pad, pad, w - pad, h - pad),
            pad * 0.7f,
            pad * 0.7f,
            borderPaint
        )

        val typeface = loadTypefaceForLanguage(context, language)
        val isWideBanner = format == PosterFormat.BANNER_1920X1080
        val contentPad = pad * 1.65f

        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.ic_krishak_sathi_logo)
        }.getOrNull()
        val photoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, event.resolveDrawableResId())
        }.getOrNull()

        val qrContent = event.officialSourceUrl.takeIf { it.startsWith("https://") }
            ?: "https://krishaksathi.app/events/${event.id}"
        val qrSize = (minOf(w, h) * 0.155f).toInt().coerceIn(130, 240)
        val qrBitmap = generateQrBitmap(qrContent, qrSize)

        if (isWideBanner) {
            renderWideBannerLayout(
                canvas = canvas,
                w = w.toFloat(),
                h = h.toFloat(),
                contentPad = contentPad,
                accentColor = accentColor,
                inkColor = inkColor,
                typeface = typeface,
                event = event,
                language = language,
                photoBitmap = photoBitmap,
                logoBitmap = logoBitmap,
                qrBitmap = qrBitmap
            )
        } else {
            renderPortraitOrSquareLayout(
                canvas = canvas,
                w = w.toFloat(),
                h = h.toFloat(),
                contentPad = contentPad,
                accentColor = accentColor,
                inkColor = inkColor,
                typeface = typeface,
                event = event,
                language = language,
                format = format,
                photoBitmap = photoBitmap,
                logoBitmap = logoBitmap,
                qrBitmap = qrBitmap
            )
        }

        return bitmap
    }

    private fun renderPortraitOrSquareLayout(
        canvas: Canvas,
        w: Float,
        h: Float,
        contentPad: Float,
        accentColor: Int,
        inkColor: Int,
        typeface: Typeface,
        event: AgriEventItem,
        language: AppLanguage,
        format: PosterFormat,
        photoBitmap: Bitmap?,
        logoBitmap: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val innerWidth = (w - contentPad * 2).toInt()
        var cursorY = contentPad

        // Header Row: Crest + App Name + Category Pill
        val logoSize = (w * 0.085f).coerceIn(64f, 110f)
        if (logoBitmap != null) {
            drawCircularBitmap(canvas, logoBitmap, contentPad, cursorY, logoSize, accentColor)
        }

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = accentColor
            textSize = w * 0.030f
            letterSpacing = 0.08f
        }
        val taglinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = inkColor
            alpha = 215
            textSize = w * 0.022f
        }
        val brandX = contentPad + logoSize + 20f
        canvas.drawText("KRISHAK SATHI", brandX, cursorY + logoSize * 0.42f, brandPaint)
        canvas.drawText("Growing Together, Digitally.", brandX, cursorY + logoSize * 0.78f, taglinePaint)

        // Category badge pill at top-right
        val catLabel = "${event.category().emoji} ${event.category().getTitle(language)}"
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = Color.parseColor("#0A2A1D")
            textSize = w * 0.021f
        }
        val badgeTextW = badgeTextPaint.measureText(catLabel)
        val badgeW = (badgeTextW + 36f).coerceAtMost(w * 0.42f)
        val badgeH = logoSize * 0.56f
        val badgeRect = RectF(w - contentPad - badgeW, cursorY + 8f, w - contentPad, cursorY + 8f + badgeH)
        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(badgeRect, badgeH / 2f, badgeH / 2f, badgeBgPaint)
        canvas.drawText(
            catLabel,
            badgeRect.centerX() - badgeTextPaint.measureText(catLabel).coerceAtMost(badgeW - 20f) / 2f,
            badgeRect.centerY() + badgeTextPaint.textSize * 0.34f,
            badgeTextPaint
        )

        cursorY += logoSize + h * 0.025f

        // Hero Photo Block
        val photoHeightFactor = when (format) {
            PosterFormat.STORIES_1080X1920 -> 0.34f
            PosterFormat.SQUARE_1080X1080 -> 0.29f
            else -> 0.32f
        }
        val photoH = h * photoHeightFactor
        val photoRect = RectF(contentPad, cursorY, w - contentPad, cursorY + photoH)
        if (photoBitmap != null) {
            drawRoundedBitmapCrop(canvas, photoBitmap, photoRect, 28f, accentColor)
        }
        cursorY += photoH + h * 0.028f

        // Event Headline
        val titleSize = when (format) {
            PosterFormat.SQUARE_1080X1080 -> w * 0.044f
            else -> w * 0.048f
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = inkColor
            textSize = titleSize
        }
        val titleLayout = buildStaticLayout(event.getTitle(language), titlePaint, innerWidth, maxLines = 3)
        canvas.save()
        canvas.translate(contentPad, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + h * 0.015f

        // Subtitle
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = accentColor
            textSize = w * 0.028f
        }
        val subLayout = buildStaticLayout(event.getSubtitle(language), subPaint, innerWidth, maxLines = 3)
        canvas.save()
        canvas.translate(contentPad, cursorY)
        subLayout.draw(canvas)
        canvas.restore()
        cursorY += subLayout.height + h * 0.020f

        // Date & Venue Highlight Card
        val dateText = event.getDateDisplay(language)
        val venueText = "${event.getVenue(language)} • ${event.getOrganizer(language)}"
        val qrBoxSize = (qrBitmap?.width ?: 140).toFloat()
        val infoBoxH = maxOf(qrBoxSize + 36f, h * 0.145f)
        val bottomAnchorY = h - contentPad - infoBoxH - h * 0.055f
        val cardTopY = maxOf(cursorY, bottomAnchorY - 24f).coerceAtMost(bottomAnchorY)
        val infoRect = RectF(contentPad, cardTopY, w - contentPad, cardTopY + infoBoxH)
        val infoBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            alpha = 88
        }
        val infoStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = accentColor
            strokeWidth = 2.5f
            alpha = 180
        }
        canvas.drawRoundRect(infoRect, 24f, 24f, infoBgPaint)
        canvas.drawRoundRect(infoRect, 24f, 24f, infoStrokePaint)

        val textAreaW = (infoRect.width() - qrBoxSize - 64f).toInt().coerceAtLeast(300)
        val dateLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = accentColor
            textSize = w * 0.030f
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = inkColor
            alpha = 230
            textSize = w * 0.023f
        }
        val dateLayout = buildStaticLayout(dateText, dateLabelPaint, textAreaW, maxLines = 2)
        val venueLayout = buildStaticLayout(venueText, metaPaint, textAreaW, maxLines = 3)
        canvas.save()
        canvas.translate(infoRect.left + 24f, infoRect.top + 20f)
        dateLayout.draw(canvas)
        canvas.translate(0f, dateLayout.height + 10f)
        venueLayout.draw(canvas)
        canvas.restore()

        if (qrBitmap != null) {
            val qrLeft = infoRect.right - qrBoxSize - 20f
            val qrTop = infoRect.centerY() - qrBoxSize / 2f
            val qrBg = RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrBoxSize + 8f, qrTop + qrBoxSize + 8f)
            canvas.drawRoundRect(qrBg, 14f, 14f, Paint().apply { color = Color.WHITE })
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        }

        // Bottom Brand Footer
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = inkColor
            alpha = 190
            textSize = w * 0.020f
        }
        val footerStr = event.officialSourceName.ifBlank { "KRISHAK SATHI • Verified Agricultural Event Resource" }
        canvas.drawText(footerStr, contentPad, h - contentPad * 0.72f, footerPaint)
    }

    private fun renderWideBannerLayout(
        canvas: Canvas,
        w: Float,
        h: Float,
        contentPad: Float,
        accentColor: Int,
        inkColor: Int,
        typeface: Typeface,
        event: AgriEventItem,
        language: AppLanguage,
        photoBitmap: Bitmap?,
        logoBitmap: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val leftColW = (w * 0.54f - contentPad * 1.4f).toInt()
        val rightColLeft = w * 0.56f
        val photoRect = RectF(rightColLeft, contentPad, w - contentPad, h - contentPad)
        if (photoBitmap != null) {
            drawRoundedBitmapCrop(canvas, photoBitmap, photoRect, 32f, accentColor)
        }

        var cursorY = contentPad + 12f
        val logoSize = 84f
        if (logoBitmap != null) {
            drawCircularBitmap(canvas, logoBitmap, contentPad, cursorY, logoSize, accentColor)
        }
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = accentColor
            textSize = 34f
        }
        canvas.drawText("KRISHAK SATHI", contentPad + logoSize + 20f, cursorY + 42f, brandPaint)
        val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = inkColor
            alpha = 215
            textSize = 24f
        }
        canvas.drawText(
            "${event.category().emoji} ${event.category().getTitle(language)}",
            contentPad + logoSize + 20f,
            cursorY + 76f,
            catPaint
        )
        cursorY += logoSize + 44f

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = inkColor
            textSize = 54f
        }
        val titleLayout = buildStaticLayout(event.getTitle(language), titlePaint, leftColW, maxLines = 3)
        canvas.save()
        canvas.translate(contentPad, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 24f

        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = accentColor
            textSize = 30f
        }
        val subLayout = buildStaticLayout(event.getSubtitle(language), subPaint, leftColW, maxLines = 3)
        canvas.save()
        canvas.translate(contentPad, cursorY)
        subLayout.draw(canvas)
        canvas.restore()

        val qrSize = (qrBitmap?.width ?: 140).toFloat()
        val footerTop = h - contentPad - qrSize - 24f
        val infoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
            color = accentColor
            textSize = 32f
        }
        val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            color = inkColor
            alpha = 225
            textSize = 24f
        }
        val infoW = (leftColW - qrSize - 24f).toInt().coerceAtLeast(320)
        val dateLayout = buildStaticLayout(event.getDateDisplay(language), infoPaint, infoW, maxLines = 2)
        val orgLayout = buildStaticLayout("${event.getVenue(language)} • ${event.getOrganizer(language)}", orgPaint, infoW, maxLines = 3)
        canvas.save()
        canvas.translate(contentPad, footerTop)
        dateLayout.draw(canvas)
        canvas.translate(0f, dateLayout.height + 10f)
        orgLayout.draw(canvas)
        canvas.restore()

        if (qrBitmap != null) {
            val qrLeft = rightColLeft - qrSize - 36f
            val qrTop = h - contentPad - qrSize - 12f
            canvas.drawRoundRect(
                RectF(qrLeft - 8f, qrTop - 8f, qrLeft + qrSize + 8f, qrTop + qrSize + 8f),
                12f, 12f,
                Paint().apply { color = Color.WHITE }
            )
            canvas.drawBitmap(qrBitmap, qrLeft, qrTop, null)
        }
    }

    private fun loadTypefaceForLanguage(context: Context, language: AppLanguage): Typeface {
        val fontRes = when (language) {
            AppLanguage.BENGALI -> R.font.noto_sans_bengali
            AppLanguage.HINDI -> R.font.noto_sans_devanagari
            AppLanguage.ENGLISH -> R.font.plus_jakarta_sans
        }
        return runCatching { ResourcesCompat.getFont(context, fontRes) }.getOrNull()
            ?: Typeface.DEFAULT
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        maxLines: Int
    ): StaticLayout = StaticLayout.Builder
        .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setMaxLines(maxLines)
        .setLineSpacing(4f, 1.08f)
        .build()

    private fun drawCircularBitmap(
        canvas: Canvas,
        bmp: Bitmap,
        left: Float,
        top: Float,
        diameter: Float,
        borderColor: Int
    ) {
        val rect = RectF(left, top, left + diameter, top + diameter)
        val path = android.graphics.Path().apply { addOval(rect, android.graphics.Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(bmp, null, rect, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        canvas.drawOval(
            rect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = borderColor
                strokeWidth = 3f
            }
        )
    }

    private fun drawRoundedBitmapCrop(
        canvas: Canvas,
        bmp: Bitmap,
        dest: RectF,
        radius: Float,
        borderColor: Int
    ) {
        val path = android.graphics.Path().apply {
            addRoundRect(dest, radius, radius, android.graphics.Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(path)
        val srcRatio = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val destRatio = dest.width() / dest.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > destRatio) {
            val cropW = (bmp.height * destRatio).toInt().coerceAtLeast(1)
            val left = ((bmp.width - cropW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + cropW, bmp.height)
        } else {
            val cropH = (bmp.width / destRatio).toInt().coerceAtLeast(1)
            val top = ((bmp.height - cropH) / 2).coerceAtLeast(0)
            Rect(0, top, bmp.width, top + cropH)
        }
        canvas.drawBitmap(bmp, srcRect, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()
        canvas.drawRoundRect(
            dest,
            radius,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = borderColor
                strokeWidth = 3f
                alpha = 210
            }
        )
    }

    private fun generateQrBitmap(content: String, sizePx: Int): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix[x, y]) Color.parseColor("#103D2B") else Color.WHITE)
            }
        }
        bmp
    }.getOrNull()
}
