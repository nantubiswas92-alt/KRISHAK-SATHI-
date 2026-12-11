package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.CalendarContract
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AgriEventItem
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadFileFormat
import com.example.data.model.EventMediaStatus
import com.example.data.model.EventPhotoAsset
import com.example.data.model.PosterFormat
import com.example.data.model.PosterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportedFileResult(
    val fileName: String,
    val mimeType: String,
    val cacheFile: File,
    val shareUri: Uri,
    val mediaStoreUri: Uri?,
    val byteCount: Int
)

/**
 * Handles real, authorized file generation and Downloads storage across:
 * PNG, JPG, WebP, PDF, CSV, ICS Calendar, and bulk ZIP archives.
 * Uses zero broad storage permissions (MediaStore.Downloads on API 29+ and FileProvider).
 */
object AgriEventDownloadManager {

    private fun shareAuthority(context: Context): String = "${context.packageName}.fileprovider"

    suspend fun exportPoster(
        context: Context,
        event: AgriEventItem,
        language: AppLanguage,
        theme: PosterTheme,
        posterFormat: PosterFormat,
        fileFormat: DownloadFileFormat
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        if (!event.downloadAllowed) {
            return@withContext Result.failure(SecurityException("Downloads are currently disabled for this event."))
        }
        return@withContext runCatching {
            val bitmap = AgriEventPosterRenderer.renderPosterBitmap(
                context = context,
                event = event,
                language = language,
                theme = theme,
                format = posterFormat
            )
            val safeId = event.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "${safeId}_${posterFormat.code.lowercase()}_${language.code}.${fileFormat.ext}"
            val bytes = when (fileFormat) {
                DownloadFileFormat.PNG -> encodeBitmap(bitmap, Bitmap.CompressFormat.PNG, 100)
                DownloadFileFormat.JPG -> encodeBitmap(bitmap, Bitmap.CompressFormat.JPEG, 92)
                DownloadFileFormat.WEBP -> encodeWebp(bitmap, 90)
                DownloadFileFormat.PDF -> renderBitmapToA4PdfBytes(bitmap)
                else -> throw IllegalArgumentException("Unsupported poster export format: ${fileFormat.label}")
            }
            bitmap.recycle()
            require(bytes.isNotEmpty()) { "Generated poster payload was empty." }
            saveAndExposeBytes(context, fileName, fileFormat.mimeType, bytes)
        }
    }

    suspend fun exportGalleryPhoto(
        context: Context,
        photo: EventPhotoAsset,
        fileFormat: DownloadFileFormat
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        if (!photo.canDownload() || photo.mediaStatus() != EventMediaStatus.APPROVED) {
            return@withContext Result.failure(SecurityException("Photo download requires approved authorization."))
        }
        return@withContext runCatching {
            val bitmap = BitmapFactory.decodeResource(context.resources, photo.resolveDrawableResId())
                ?: throw IllegalStateException("Unable to decode bundled gallery photograph.")
            val safeId = photo.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val fileName = "krishak_sathi_${safeId}.${fileFormat.ext}"
            val bytes = when (fileFormat) {
                DownloadFileFormat.PNG -> encodeBitmap(bitmap, Bitmap.CompressFormat.PNG, 100)
                DownloadFileFormat.JPG -> encodeBitmap(bitmap, Bitmap.CompressFormat.JPEG, 92)
                DownloadFileFormat.WEBP -> encodeWebp(bitmap, 90)
                DownloadFileFormat.PDF -> renderBitmapToA4PdfBytes(bitmap)
                else -> throw IllegalArgumentException("Unsupported photo download format: ${fileFormat.label}")
            }
            require(bytes.isNotEmpty()) { "Encoded image payload was empty." }
            saveAndExposeBytes(context, fileName, fileFormat.mimeType, bytes)
        }
    }

    suspend fun exportEventDetailsPdf(
        context: Context,
        event: AgriEventItem,
        language: AppLanguage
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        if (!event.downloadAllowed) {
            return@withContext Result.failure(SecurityException("PDF download is disabled for this event."))
        }
        return@withContext runCatching {
            val pageW = 1240
            val pageH = 1754
            val bmp = Bitmap.createBitmap(pageW, pageH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)

            // Header bar in Royal Green + Champagne Gold trim
            canvas.drawRect(0f, 0f, pageW.toFloat(), 220f, Paint().apply { color = Color.parseColor("#103D2B") })
            canvas.drawRect(0f, 220f, pageW.toFloat(), 232f, Paint().apply { color = Color.parseColor("#D6B56D") })

            val tf = when (language) {
                AppLanguage.BENGALI -> runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_bengali) }.getOrNull()
                AppLanguage.HINDI -> runCatching { ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) }.getOrNull()
                AppLanguage.ENGLISH -> runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
            } ?: Typeface.DEFAULT

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tf, Typeface.BOLD)
                color = Color.parseColor("#D6B56D")
                textSize = 34f
            }
            canvas.drawText("KRISHAK SATHI — AGRICULTURE EVENTS", 68f, 92f, titlePaint)

            val subHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                color = Color.WHITE
                textSize = 22f
            }
            canvas.drawText("Growing Together, Digitally • Official Event Information Sheet", 68f, 146f, subHeaderPaint)

            var y = 290f
            val hPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tf, Typeface.BOLD)
                color = Color.parseColor("#103D2B")
                textSize = 38f
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                color = Color.parseColor("#193229")
                textSize = 24f
            }
            val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(tf, Typeface.BOLD)
                color = Color.parseColor("#146B45")
                textSize = 24f
            }

            fun drawWrappedBlock(label: String?, text: String, paint: TextPaint) {
                if (y > pageH - 120f || text.isBlank()) return
                if (!label.isNullOrBlank()) {
                    canvas.drawText(label, 68f, y, labelPaint)
                    y += 34f
                }
                val layout = StaticLayout.Builder
                    .obtain(text, 0, text.length, paint, pageW - 136)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(4f, 1.15f)
                    .build()
                canvas.save()
                canvas.translate(68f, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + 28f
            }

            drawWrappedBlock(null, event.getTitle(language), hPaint)
            drawWrappedBlock("Category & Focus", "${event.category().getTitle(language)} • ${event.regionFocus().getTitle(language)} (${event.stateName})", bodyPaint)
            drawWrappedBlock("Event Date & Schedule", "${event.getDateDisplay(language)} ${if (event.eventTimeLabel.isNotBlank()) "(${event.eventTimeLabel})" else ""}", bodyPaint)
            drawWrappedBlock("Venue / Region", event.getVenue(language), bodyPaint)
            drawWrappedBlock("Organizer", event.getOrganizer(language), bodyPaint)
            drawWrappedBlock("Overview", event.getDescription(language), bodyPaint)
            drawWrappedBlock("Registration & Participation", event.getRegistrationInfo(language), bodyPaint)
            if (event.officialSourceUrl.isNotBlank()) {
                drawWrappedBlock("Official Source Link", "${event.officialSourceName}: ${event.officialSourceUrl}", bodyPaint)
            }

            val bytes = renderBitmapToA4PdfBytes(bmp)
            bmp.recycle()
            val safeId = event.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            saveAndExposeBytes(context, "${safeId}_event_details_${language.code}.pdf", DownloadFileFormat.PDF.mimeType, bytes)
        }
    }

    suspend fun exportEventsCsv(
        context: Context,
        events: List<AgriEventItem>,
        language: AppLanguage
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val authorized = events.filter { it.downloadAllowed }
            require(authorized.isNotEmpty()) { "No downloadable events selected." }
            val sb = StringBuilder()
            sb.appendLine("id,title,category,region,state,district,date_status,confirmed_date,venue,organizer,official_source_url")
            authorized.forEach { e ->
                val cols = listOf(
                    e.id,
                    e.getTitle(language),
                    e.category().getTitle(language),
                    e.regionFocus().getTitle(language),
                    e.stateName,
                    e.districtName,
                    e.dateStatus().getBadgeLabel(language),
                    e.confirmedDateIso.ifBlank { "Date Not Confirmed" },
                    e.getVenue(language),
                    e.getOrganizer(language),
                    e.officialSourceUrl
                ).joinToString(",") { cell ->
                    "\"${cell.replace("\"", "\"\"")}\""
                }
                sb.appendLine(cols)
            }
            val bytes = ("\uFEFF" + sb.toString()).toByteArray(Charsets.UTF_8)
            saveAndExposeBytes(
                context,
                "krishak_sathi_agri_events_${language.code}.csv",
                DownloadFileFormat.CSV.mimeType,
                bytes
            )
        }
    }

    suspend fun exportEventIcs(
        context: Context,
        event: AgriEventItem,
        language: AppLanguage
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        if (!event.downloadAllowed || !event.hasConfirmedDate()) {
            return@withContext Result.failure(
                IllegalStateException("Calendar .ics file can only be exported once the official event date is confirmed.")
            )
        }
        return@withContext runCatching {
            val ymd = resolveCalendarYmd(event)
            val dtStart = String.format("%04d%02d%02d", ymd.first, ymd.second, ymd.third)
            val icsBody = buildString {
                appendLine("BEGIN:VCALENDAR")
                appendLine("VERSION:2.0")
                appendLine("PRODID:-//KRISHAK SATHI//AgriEvents//EN")
                appendLine("CALSCALE:GREGORIAN")
                appendLine("BEGIN:VEVENT")
                appendLine("UID:${event.id}@krishaksathi.app")
                appendLine("DTSTART;VALUE=DATE:$dtStart")
                appendLine("SUMMARY:${escapeIcsText(event.getTitle(language))}")
                appendLine("DESCRIPTION:${escapeIcsText(event.getDescription(language))}")
                appendLine("LOCATION:${escapeIcsText(event.getVenue(language))}")
                if (event.officialSourceUrl.isNotBlank()) {
                    appendLine("URL:${event.officialSourceUrl}")
                }
                appendLine("END:VEVENT")
                appendLine("END:VCALENDAR")
            }
            val bytes = icsBody.toByteArray(Charsets.UTF_8)
            saveAndExposeBytes(
                context,
                "${event.id}_calendar.ics",
                DownloadFileFormat.ICS.mimeType,
                bytes
            )
        }
    }

    suspend fun exportBulkZipCollection(
        context: Context,
        events: List<AgriEventItem>,
        photos: List<EventPhotoAsset>,
        language: AppLanguage,
        posterTheme: PosterTheme
    ): Result<ExportedFileResult> = withContext(Dispatchers.IO) {
        return@withContext runCatching {
            val approvedPhotos = photos.filter { it.canDownload() }.take(8)
            val featuredEvents = events.filter { it.downloadAllowed }.take(6)
            require(approvedPhotos.isNotEmpty() || featuredEvents.isNotEmpty()) {
                "No authorized media or event packs available for bulk export."
            }
            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zip ->
                // 1. Authorized gallery photos
                approvedPhotos.forEach { photo ->
                    val bmp = BitmapFactory.decodeResource(context.resources, photo.resolveDrawableResId())
                    if (bmp != null) {
                        val jpgBytes = encodeBitmap(bmp, Bitmap.CompressFormat.JPEG, 90)
                        zip.putNextEntry(ZipEntry("photos/${photo.id}.jpg"))
                        zip.write(jpgBytes)
                        zip.closeEntry()
                    }
                }
                // 2. Social & A4 posters for top featured events
                featuredEvents.take(3).forEach { ev ->
                    val posterBmp = AgriEventPosterRenderer.renderPosterBitmap(
                        context = context,
                        event = ev,
                        language = language,
                        theme = posterTheme,
                        format = PosterFormat.SQUARE_1080X1080
                    )
                    val pngBytes = encodeBitmap(posterBmp, Bitmap.CompressFormat.PNG, 95)
                    posterBmp.recycle()
                    zip.putNextEntry(ZipEntry("posters/${ev.id}_square.png"))
                    zip.write(pngBytes)
                    zip.closeEntry()
                }
                // 3. Events CSV Directory
                val csvLines = buildString {
                    appendLine("id,title,category,state,date_status,confirmed_date,venue,organizer,source_url")
                    featuredEvents.forEach { e ->
                        appendLine("\"${e.id}\",\"${e.getTitle(language).replace("\"", "\"\"")}\",\"${e.category().getTitle(language)}\",\"${e.stateName}\",\"${e.dateStatus().wireValue}\",\"${e.confirmedDateIso}\",\"${e.getVenue(language).replace("\"", "\"\"")}\",\"${e.getOrganizer(language).replace("\"", "\"\"")}\",\"${e.officialSourceUrl}\"")
                    }
                }
                zip.putNextEntry(ZipEntry("krishak_sathi_events_${language.code}.csv"))
                zip.write(csvLines.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val bytes = baos.toByteArray()
            require(bytes.size > 100) { "ZIP archive generation produced invalid size." }
            saveAndExposeBytes(
                context,
                "krishak_sathi_agri_events_pack_${language.code}.zip",
                DownloadFileFormat.ZIP.mimeType,
                bytes
            )
        }
    }

    fun openSystemCalendarInsert(
        context: Context,
        event: AgriEventItem,
        language: AppLanguage
    ): Boolean {
        if (!event.hasConfirmedDate()) return false
        val ymd = resolveCalendarYmd(event)
        val cal = Calendar.getInstance().apply {
            set(ymd.first, (ymd.second - 1).coerceIn(0, 11), ymd.third.coerceIn(1, 31), 9, 0, 0)
        }
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            putExtra(CalendarContract.Events.TITLE, event.getTitle(language))
            putExtra(CalendarContract.Events.DESCRIPTION, event.getDescription(language))
            putExtra(CalendarContract.Events.EVENT_LOCATION, event.getVenue(language))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun shareExportedFile(context: Context, result: ExportedFileResult, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = result.mimeType
            putExtra(Intent.EXTRA_STREAM, result.shareUri)
            putExtra(Intent.EXTRA_SUBJECT, result.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun shareText(context: Context, subject: String, body: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    private fun saveAndExposeBytes(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): ExportedFileResult {
        val exportDir = File(context.cacheDir, "shared_exports").apply { mkdirs() }
        val cacheFile = File(exportDir, fileName)
        FileOutputStream(cacheFile).use { it.write(bytes) }

        val shareUri = runCatching {
            FileProvider.getUriForFile(context, shareAuthority(context), cacheFile)
        }.getOrElse { Uri.fromFile(cacheFile) }

        val mediaUri = saveToDownloadsStore(context, fileName, mimeType, bytes)
        return ExportedFileResult(
            fileName = fileName,
            mimeType = mimeType,
            cacheFile = cacheFile,
            shareUri = shareUri,
            mediaStoreUri = mediaUri,
            byteCount = bytes.size
        )
    }

    private fun saveToDownloadsStore(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/KrishakSathi")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return null
                resolver.openOutputStream(uri)?.use { out -> out.write(bytes) }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            }.getOrNull()
        } else {
            return runCatching {
                val appDownloads = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: File(context.filesDir, "downloads")
                val targetDir = File(appDownloads, "KrishakSathi").apply { mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { it.write(bytes) }
                FileProvider.getUriForFile(context, shareAuthority(context), outFile)
            }.getOrNull()
        }
    }

    private fun encodeBitmap(bitmap: Bitmap, format: Bitmap.CompressFormat, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        bitmap.compress(format, quality, baos)
        return baos.toByteArray()
    }

    private fun encodeWebp(bitmap: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, quality, baos)
        return baos.toByteArray()
    }

    /**
     * Generates a standards-compliant A4 PDF-1.4 document embedding the high-resolution
     * bitmap using JPEG (/Filter /DCTDecode) compression, preserving crisp layout and Indic fonts.
     */
    private fun renderBitmapToA4PdfBytes(bitmap: Bitmap): ByteArray {
        val isLandscape = bitmap.width > bitmap.height
        val pageW = if (isLandscape) 842 else 595
        val pageH = if (isLandscape) 595 else 842
        val margin = 18f
        val maxW = pageW - margin * 2f
        val maxH = pageH - margin * 2f
        val scale = minOf(maxW / bitmap.width.toFloat().coerceAtLeast(1f), maxH / bitmap.height.toFloat().coerceAtLeast(1f))
        val drawW = bitmap.width * scale
        val drawH = bitmap.height * scale
        val xPos = (pageW - drawW) / 2f
        val yPos = (pageH - drawH) / 2f

        val jpgBytes = encodeBitmap(bitmap, Bitmap.CompressFormat.JPEG, 92)
        val contentStream = String.format(
            java.util.Locale.US,
            "q\n%.2f 0 0 %.2f %.2f %.2f cm\n/Im0 Do\nQ\n",
            drawW, drawH, xPos, yPos
        ).toByteArray(Charsets.US_ASCII)

        val out = ByteArrayOutputStream()
        val offsets = IntArray(6)

        fun writeAscii(s: String) {
            out.write(s.toByteArray(Charsets.US_ASCII))
        }

        writeAscii("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n")

        offsets[1] = out.size()
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        offsets[2] = out.size()
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n")

        offsets[3] = out.size()
        writeAscii("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageW $pageH] /Resources << /XObject << /Im0 4 0 R >> >> /Contents 5 0 R >>\nendobj\n")

        offsets[4] = out.size()
        writeAscii("4 0 obj\n<< /Type /XObject /Subtype /Image /Width ${bitmap.width} /Height ${bitmap.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpgBytes.size} >>\nstream\n")
        out.write(jpgBytes)
        writeAscii("\nendstream\nendobj\n")

        offsets[5] = out.size()
        writeAscii("5 0 obj\n<< /Length ${contentStream.size} >>\nstream\n")
        out.write(contentStream)
        writeAscii("endstream\nendobj\n")

        val xrefStart = out.size()
        writeAscii("xref\n0 6\n")
        writeAscii("0000000000 65535 f \n")
        for (i in 1..5) {
            writeAscii(String.format(java.util.Locale.US, "%010d 00000 n \n", offsets[i]))
        }
        writeAscii("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        return out.toByteArray()
    }

    private fun resolveCalendarYmd(event: AgriEventItem): Triple<Int, Int, Int> {
        val parts = event.confirmedDateIso.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
            val m = parts[1].toIntOrNull() ?: 1
            val d = parts[2].toIntOrNull() ?: 1
            return Triple(y, m, d)
        }
        val year = Calendar.getInstance().get(Calendar.YEAR)
        return Triple(year, event.recurringMonth.coerceIn(1, 12), event.recurringDay.coerceIn(1, 31))
    }

    private fun escapeIcsText(input: String): String = input
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\n", "\\n")
}
