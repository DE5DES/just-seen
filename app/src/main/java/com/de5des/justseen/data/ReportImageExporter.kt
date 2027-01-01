package com.de5des.justseen.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.de5des.justseen.domain.formatDurationMain
import com.de5des.justseen.domain.formatDurationSub
import com.de5des.justseen.model.ReportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * 1080x1920 (9:16) Frameless Black Concrete report poster renderer & MediaStore gallery exporter.
 * Ported 1:1 from ReportExporterModule.kt to preserve identical visual quality.
 */
class ReportImageExporter(
    private val context: Context,
) {
    suspend fun exportToGallery(summary: ReportSummary): String = withContext(Dispatchers.IO) {
        val bitmap = renderReportBitmap(summary)
        try {
            saveBitmapToGallery(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderReportBitmap(data: ReportSummary): Bitmap {
        val w = 1080
        val h = 1920
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val cBg = Color.parseColor("#060608")
        val cWell = Color.parseColor("#101014")
        val cPanel = Color.parseColor("#16161B")
        val cLine = Color.parseColor("#1D1D23")
        val cWhite = Color.parseColor("#F4F2ED")
        val cSub = Color.parseColor("#AEACA6")
        val cTert = Color.parseColor("#82807A")
        val cMuted = Color.parseColor("#5A5854")
        val cRed = Color.parseColor("#D92332")

        canvas.drawColor(cBg)

        val padX = 68f
        val contentW = w - padX * 2f

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cLine
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val sansBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cWhite
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val sansMed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cSub
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            isFakeBoldText = true
        }

        fun drawRightText(text: String, rightX: Float, baselineY: Float, paint: Paint) {
            val tw = paint.measureText(text)
            canvas.drawText(text, rightX - tw, baselineY, paint)
        }

        // 1. Quiet Masthead: Clean Default Bold "JUST SEEN" + Generated Date
        var y = 72f
        sansBold.color = cWhite
        sansBold.textSize = 42f
        sansBold.letterSpacing = 0.14f
        canvas.drawText("JUST SEEN", padX, y + 36f, sansBold)
        sansBold.letterSpacing = 0f

        if (data.generatedDate.isNotBlank()) {
            sansMed.color = cTert
            sansMed.textSize = 24f
            drawRightText(data.generatedDate, padX + contentW, y + 34f, sansMed)
        }

        y += 76f
        canvas.drawLine(padX, y, padX + contentW, y, linePaint)

        // Period Heading
        y += 78f
        sansBold.color = cWhite
        sansBold.textSize = 64f
        canvas.drawText(data.periodTitle.ifBlank { "观影报告" }, padX, y, sansBold)

        y += 44f
        sansMed.color = cTert
        sansMed.textSize = 26f
        canvas.drawText("电影 ${data.movieCount} · 剧集 ${data.tvCount} · 共 ${data.totalWatches} 次记录", padX, y, sansMed)

        // 2. Frameless Bold Dual KPI Pair
        y += 66f
        val midX = padX + contentW / 2f + 16f

        sansMed.color = cTert
        sansMed.textSize = 24f
        canvas.drawText("总计观看", padX, y, sansMed)

        val countStr = "${data.totalCount}"
        sansBold.color = cWhite
        sansBold.textSize = 84f
        canvas.drawText(countStr, padX, y + 88f, sansBold)
        val countW = sansBold.measureText(countStr)
        sansBold.color = cSub
        sansBold.textSize = 28f
        canvas.drawText("部", padX + countW + 10f, y + 86f, sansBold)

        sansMed.color = cTert
        sansMed.textSize = 23f
        canvas.drawText("累计观看 ${data.totalWatches} 次", padX, y + 132f, sansMed)

        sansMed.color = cTert
        sansMed.textSize = 24f
        canvas.drawText("累计时长", midX, y, sansMed)

        val durMain = data.durationMain.ifBlank { formatDurationMain(data.totalMinutes) }
        val durSub = data.durationSub.ifBlank { formatDurationSub(data.totalMinutes, data.totalCount) }
        sansBold.color = cWhite
        sansBold.textSize = if (durMain.length > 8) 48f else 58f
        canvas.drawText(durMain, midX, y + 84f, sansBold)

        sansMed.color = cTert
        sansMed.textSize = 23f
        canvas.drawText(durSub, midX, y + 132f, sansMed)

        y += 174f
        canvas.drawLine(padX, y, padX + contentW, y, linePaint)

        // 3. Top Genres
        y += 50f
        sansBold.color = cTert
        sansBold.textSize = 24f
        canvas.drawText("类型分布", padX, y, sansBold)

        val genreRows = min(data.topGenres.size, 5)
        y += 46f
        if (genreRows == 0) {
            sansMed.color = cTert
            sansMed.textSize = 24f
            canvas.drawText("暂无类型统计数据", padX, y, sansMed)
            y += 44f
        } else {
            val maxVal = max(1, data.topGenres[0].count)
            for (i in 0 until genreRows) {
                val item = data.topGenres[i]
                if (i < 2) {
                    sansBold.color = cWhite
                    sansBold.textSize = 26f
                    canvas.drawText(item.label, padX, y, sansBold)
                } else {
                    sansMed.color = cSub
                    sansMed.textSize = 26f
                    canvas.drawText(item.label, padX, y, sansMed)
                }

                sansBold.color = if (i == 0) cWhite else cTert
                sansBold.textSize = 24f
                drawRightText("${item.count}", padX + contentW, y, sansBold)

                val barTop = y + 16f
                val barH = 10f
                val barRadius = 5f
                fillPaint.color = cPanel
                canvas.drawRoundRect(RectF(padX, barTop, padX + contentW, barTop + barH), barRadius, barRadius, fillPaint)

                val ratio = item.count.toFloat() / maxVal.toFloat()
                val fillW = max(16f, contentW * ratio)
                fillPaint.color = when (i) {
                    0 -> cRed
                    1 -> cWhite
                    2 -> cSub
                    else -> cTert
                }
                canvas.drawRoundRect(RectF(padX, barTop, padX + fillW, barTop + barH), barRadius, barRadius, fillPaint)

                y += 60f
            }
        }

        y += 14f
        canvas.drawLine(padX, y, padX + contentW, y, linePaint)

        // 4. Frameless 2-Column List: Directors & Decades
        val subRows = max(1, max(min(data.topDirectors.size, 4), min(data.topDecades.size, 4)))
        val colRightEdgeLeft = midX - 44f

        y += 50f
        sansBold.color = cTert
        sansBold.textSize = 24f
        canvas.drawText("高频导演", padX, y, sansBold)
        if (data.topDirectors.isEmpty()) {
            sansMed.color = cTert
            sansMed.textSize = 24f
            canvas.drawText("暂无记录", padX, y + 50f, sansMed)
        } else {
            var dy = y + 50f
            for (i in 0 until min(data.topDirectors.size, 4)) {
                val item = data.topDirectors[i]
                val name = truncateText(item.label, 10)
                if (i == 0) {
                    sansBold.color = cWhite
                    sansBold.textSize = 25f
                    canvas.drawText(name, padX, dy, sansBold)
                } else {
                    sansMed.color = cSub
                    sansMed.textSize = 25f
                    canvas.drawText(name, padX, dy, sansMed)
                }
                sansBold.color = if (i == 0) cWhite else cTert
                sansBold.textSize = 24f
                drawRightText("${item.count}", colRightEdgeLeft, dy, sansBold)
                dy += 48f
            }
        }

        sansBold.color = cTert
        sansBold.textSize = 24f
        canvas.drawText("年代分布", midX, y, sansBold)
        if (data.topDecades.isEmpty()) {
            sansMed.color = cTert
            sansMed.textSize = 24f
            canvas.drawText("暂无记录", midX, y + 50f, sansMed)
        } else {
            var dy = y + 50f
            for (i in 0 until min(data.topDecades.size, 4)) {
                val item = data.topDecades[i]
                if (i == 0) {
                    sansBold.color = cWhite
                    sansBold.textSize = 25f
                    canvas.drawText(item.label, midX, dy, sansBold)
                } else {
                    sansMed.color = cSub
                    sansMed.textSize = 25f
                    canvas.drawText(item.label, midX, dy, sansMed)
                }
                sansBold.color = if (i == 0) cWhite else cTert
                sansBold.textSize = 24f
                drawRightText("${item.count}", padX + contentW, dy, sansBold)
                dy += 48f
            }
        }

        y += 42f + subRows * 48f + 16f

        // 5. Featured Micro-Rounded Poster Wall
        canvas.drawLine(padX, y, padX + contentW, y, linePaint)
        y += 48f
        sansBold.color = cTert
        sansBold.textSize = 24f
        canvas.drawText("精选海报墙", padX, y, sansBold)

        val gridTop = y + 28f
        val footerLineY = h - 94f
        val availH = footerLineY - gridTop - 26f
        val countToDraw = min(data.posters.size, 6)
        val cols = max(1, min(countToDraw, 3))
        val pGap = 16f
        val posterRadius = 12f
        val rowsToShow = if (countToDraw > 3) 2 else 1
        val maxTileWByWidth = (contentW - pGap * 2f) / 3f
        val maxTileHByHeight = (availH - pGap * (rowsToShow - 1)) / rowsToShow
        val tileW = min(maxTileWByWidth, maxTileHByHeight / 1.5f)
        val tileH = tileW * 1.5f
        val totalGridH = rowsToShow * tileH + (rowsToShow - 1) * pGap
        val startY = gridTop + max(0f, (availH - totalGridH) / 2f)

        for (i in 0 until countToDraw) {
            val row = i / 3
            val col = i % 3
            val rowCols = if (row == 0) cols else countToDraw - 3
            val rowGridW = tileW * rowCols + pGap * (rowCols - 1)
            val rowStartX = padX + (contentW - rowGridW) / 2f
            val left = rowStartX + col * (tileW + pGap)
            val top = startY + row * (tileH + pGap)
            val rect = RectF(left, top, left + tileW, top + tileH)
            val item = data.posters[i]

            val drawn = drawRoundedPoster(canvas, item.localUri, rect, posterRadius) ||
                drawRoundedPoster(canvas, item.displayUri, rect, posterRadius)
            if (!drawn) {
                fillPaint.color = cWell
                canvas.drawRoundRect(rect, posterRadius, posterRadius, fillPaint)
                sansBold.color = cSub
                sansBold.textSize = 22f
                canvas.drawText(truncateText(item.title, 8), left + 18f, top + tileH / 2f, sansBold)
            }
        }

        // 6. Quiet Minimal Footer
        canvas.drawLine(padX, footerLineY, padX + contentW, footerLineY, linePaint)
        val footerY = h - 40f
        sansBold.color = cMuted
        sansBold.textSize = 21f
        sansBold.letterSpacing = 0.10f
        canvas.drawText("JUST SEEN", padX, footerY, sansBold)
        sansBold.letterSpacing = 0f

        if (data.generatedDate.isNotBlank()) {
            sansMed.color = cMuted
            sansMed.textSize = 21f
            drawRightText(data.generatedDate, padX + contentW, footerY, sansMed)
        }

        return bmp
    }

    private fun loadPosterBitmap(rawUri: String): Bitmap? {
        if (rawUri.isBlank()) return null
        if (rawUri.startsWith("http://") || rawUri.startsWith("https://")) {
            return try {
                val conn = URL(rawUri).openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 12000
                conn.instanceFollowRedirects = true
                try {
                    if (conn.responseCode !in 200..299) null
                    else conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally {
                    conn.disconnect()
                }
            } catch (_: Exception) {
                null
            }
        }
        val path = if (rawUri.startsWith("file://")) Uri.parse(rawUri).path ?: rawUri.removePrefix("file://") else rawUri
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun drawRoundedPoster(canvas: Canvas, rawUri: String, dest: RectF, radius: Float): Boolean {
        val srcBmp = loadPosterBitmap(rawUri) ?: return false

        val saveCount = canvas.save()
        val clipPath = Path().apply {
            addRoundRect(dest, radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(clipPath)

        val srcW = srcBmp.width.toFloat()
        val srcH = srcBmp.height.toFloat()
        val dstW = dest.width()
        val dstH = dest.height()
        val scale = max(dstW / srcW, dstH / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val dx = dest.left + (dstW - drawW) / 2f
        val dy = dest.top + (dstH - drawH) / 2f
        val drawRect = RectF(dx, dy, dx + drawW, dy + drawH)
        canvas.drawBitmap(srcBmp, null, drawRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        canvas.restoreToCount(saveCount)
        srcBmp.recycle()
        return true
    }

    private fun saveBitmapToGallery(bitmap: Bitmap): String {
        val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val fileName = "just-seen-report-$ts.png"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/JustSeen")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw RuntimeException("无法写入系统相册 MediaStore")

        resolver.openOutputStream(uri)?.use { out ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw RuntimeException("PNG 编码失败")
            }
        } ?: throw RuntimeException("无法打开相册输出流")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }

        return "Pictures/JustSeen/$fileName"
    }

    private fun truncateText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.substring(0, maxChars) + "…"
}
