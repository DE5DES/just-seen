package com.de5des.justseen

import android.content.ContentValues
import android.graphics.*
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

class ReportExporterModule(private val reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  override fun getName(): String = "ReportExporter"

  @ReactMethod
  fun exportReportImage(payloadJson: String, promise: Promise) {
    Thread {
      try {
        val data = JSONObject(payloadJson)
        val bitmap = renderReportBitmap(data)
        val savedLabel = saveBitmapToGallery(bitmap)
        bitmap.recycle()
        promise.resolve(savedLabel)
      } catch (e: Exception) {
        promise.reject("EXPORT_ERROR", e.message ?: "Failed to export report image", e)
      }
    }.start()
  }

  private fun renderReportBitmap(data: JSONObject): Bitmap {
    val w = 1080
    val h = 1920
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    // Frameless Black Concrete ("无框黑水泥 · 克制黑红") palette — micro-rounded square geometry,
    // default Android bold typography, zero boxed grids, zero decorative red squares.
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

    val generatedDate = data.optString("generated_date", "")
    if (generatedDate.isNotBlank()) {
      sansMed.color = cTert
      sansMed.textSize = 24f
      drawRightText(generatedDate, padX + contentW, y + 34f, sansMed)
    }

    y += 76f
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)

    // Period Heading
    y += 78f
    sansBold.color = cWhite
    sansBold.textSize = 64f
    val periodTitle = data.optString("period_title", "观影报告")
    canvas.drawText(periodTitle, padX, y, sansBold)

    y += 44f
    sansMed.color = cTert
    sansMed.textSize = 26f
    val movieCount = data.optInt("movie_count", 0)
    val tvCount = data.optInt("tv_count", 0)
    val totalWatches = data.optInt("total_watches", 0)
    canvas.drawText("电影 $movieCount · 剧集 $tvCount · 共 $totalWatches 次记录", padX, y, sansMed)

    // 2. Frameless Bold Dual KPI Pair (Zero outer box, zero vertical bar)
    y += 66f
    val midX = padX + contentW / 2f + 16f

    // Left KPI
    sansMed.color = cTert
    sansMed.textSize = 24f
    canvas.drawText("总计观看", padX, y, sansMed)

    val totalCount = data.optInt("total_count", 0)
    val countStr = "$totalCount"
    sansBold.color = cWhite
    sansBold.textSize = 84f
    canvas.drawText(countStr, padX, y + 88f, sansBold)
    val countW = sansBold.measureText(countStr)
    sansBold.color = cSub
    sansBold.textSize = 28f
    canvas.drawText("部", padX + countW + 10f, y + 86f, sansBold)

    sansMed.color = cTert
    sansMed.textSize = 23f
    canvas.drawText("累计观看 $totalWatches 次", padX, y + 132f, sansMed)

    // Right KPI
    sansMed.color = cTert
    sansMed.textSize = 24f
    canvas.drawText("累计时长", midX, y, sansMed)

    val totalMin = data.optLong("total_minutes", 0L)
    val durMain = data.optString("duration_main", "").ifBlank { formatDurationMain(totalMin) }
    val durSub = data.optString("duration_sub", "").ifBlank { formatDurationSub(totalMin, totalCount) }
    sansBold.color = cWhite
    sansBold.textSize = if (durMain.length > 8) 48f else 58f
    canvas.drawText(durMain, midX, y + 84f, sansBold)

    sansMed.color = cTert
    sansMed.textSize = 23f
    canvas.drawText(durSub, midX, y + 132f, sansMed)

    y += 174f
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)

    // 3. Top Genres (Slim micro-rounded bars, Crimson Top 1, zero red squares)
    y += 50f
    sansBold.color = cTert
    sansBold.textSize = 24f
    canvas.drawText("类型分布", padX, y, sansBold)

    val genres = data.optJSONArray("top_genres") ?: JSONArray()
    val genreRows = min(genres.length(), 5)
    y += 46f
    if (genreRows == 0) {
      sansMed.color = cTert
      sansMed.textSize = 24f
      canvas.drawText("暂无类型统计数据", padX, y, sansMed)
      y += 44f
    } else {
      val maxVal = max(1, genres.optJSONObject(0)?.optInt("count", 1) ?: 1)
      for (i in 0 until genreRows) {
        val obj = genres.optJSONObject(i) ?: continue
        val label = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)

        if (i < 2) {
          sansBold.color = cWhite
          sansBold.textSize = 26f
          canvas.drawText(label, padX, y, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 26f
          canvas.drawText(label, padX, y, sansMed)
        }

        sansBold.color = if (i == 0) cWhite else cTert
        sansBold.textSize = 24f
        drawRightText("$cnt", padX + contentW, y, sansBold)

        val barTop = y + 16f
        val barH = 10f
        val barRadius = 5f
        fillPaint.color = cPanel
        canvas.drawRoundRect(RectF(padX, barTop, padX + contentW, barTop + barH), barRadius, barRadius, fillPaint)

        val ratio = cnt.toFloat() / maxVal.toFloat()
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

    // 4. Frameless 2-Column List: Directors & Decades (Zero outer box, zero center rule)
    val directors = data.optJSONArray("top_directors") ?: JSONArray()
    val decades = data.optJSONArray("top_decades") ?: JSONArray()
    val subRows = max(1, max(min(directors.length(), 4), min(decades.length(), 4)))
    val colRightEdgeLeft = midX - 44f

    y += 50f
    // Left: Directors
    sansBold.color = cTert
    sansBold.textSize = 24f
    canvas.drawText("高频导演", padX, y, sansBold)
    if (directors.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 24f
      canvas.drawText("暂无记录", padX, y + 50f, sansMed)
    } else {
      var dy = y + 50f
      for (i in 0 until min(directors.length(), 4)) {
        val obj = directors.optJSONObject(i) ?: continue
        val name = truncateText(obj.optString("label", ""), 10)
        val cnt = obj.optInt("count", 0)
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
        drawRightText("$cnt", colRightEdgeLeft, dy, sansBold)
        dy += 48f
      }
    }

    // Right: Decades
    sansBold.color = cTert
    sansBold.textSize = 24f
    canvas.drawText("年代分布", midX, y, sansBold)
    if (decades.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 24f
      canvas.drawText("暂无记录", midX, y + 50f, sansMed)
    } else {
      var dy = y + 50f
      for (i in 0 until min(decades.length(), 4)) {
        val obj = decades.optJSONObject(i) ?: continue
        val dec = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          sansBold.color = cWhite
          sansBold.textSize = 25f
          canvas.drawText(dec, midX, dy, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 25f
          canvas.drawText(dec, midX, dy, sansMed)
        }
        sansBold.color = if (i == 0) cWhite else cTert
        sansBold.textSize = 24f
        drawRightText("$cnt", padX + contentW, dy, sansBold)
        dy += 48f
      }
    }

    y += 42f + subRows * 48f + 16f

    // 5. Featured Micro-Rounded Poster Wall (12px corners ≈ 4dp on phone, 16px seams)
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)
    y += 48f
    sansBold.color = cTert
    sansBold.textSize = 24f
    canvas.drawText("精选海报墙", padX, y, sansBold)

    val posters = data.optJSONArray("posters") ?: JSONArray()
    val gridTop = y + 28f
    val footerLineY = h - 94f
    val availH = footerLineY - gridTop - 26f
    val countToDraw = min(posters.length(), 6)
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
      val item = posters.optJSONObject(i)
      val localUri = item?.optString("local_uri", "") ?: ""
      val remoteUri = item?.optString("display_uri", "") ?: ""
      val title = item?.optString("title", "") ?: ""

      val drawn = drawRoundedPoster(canvas, localUri, rect, posterRadius) ||
        drawRoundedPoster(canvas, remoteUri, rect, posterRadius)
      if (!drawn) {
        fillPaint.color = cWell
        canvas.drawRoundRect(rect, posterRadius, posterRadius, fillPaint)
        sansBold.color = cSub
        sansBold.textSize = 22f
        canvas.drawText(truncateText(title, 8), left + 18f, top + tileH / 2f, sansBold)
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

    if (generatedDate.isNotBlank()) {
      sansMed.color = cMuted
      sansMed.textSize = 21f
      drawRightText(generatedDate, padX + contentW, footerY, sansMed)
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
    val resolver = reactContext.contentResolver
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

  private fun formatDurationMain(totalMinutes: Long): String {
    if (totalMinutes <= 0L) return "0 分钟"
    val h = totalMinutes / 60L
    val m = totalMinutes % 60L
    return when {
      h >= 100L -> "${h} 小时"
      h > 0L -> if (m == 0L) "${h} 小时" else "${h} 小时 ${m} 分"
      else -> "${m} 分钟"
    }
  }

  private fun formatDurationSub(totalMinutes: Long, totalCount: Int): String {
    if (totalMinutes <= 0L) return "暂无时长数据"
    if (totalMinutes >= 1440L) {
      val tenths = (totalMinutes * 10L + 720L) / 1440L
      val whole = tenths / 10L
      val frac = tenths % 10L
      return if (frac == 0L) "折合 ${whole} 天" else "折合 ${whole}.${frac} 天"
    }
    if (totalCount > 1) {
      val avg = (totalMinutes + totalCount / 2L) / totalCount
      return "片均 ${avg} 分钟"
    }
    if (totalMinutes >= 60L) return "共 ${totalMinutes} 分钟"
    return "不足 1 小时"
  }

  private fun truncateText(text: String, maxChars: Int): String {
    if (text.length <= maxChars) return text
    return text.substring(0, maxChars) + "…"
  }
}
