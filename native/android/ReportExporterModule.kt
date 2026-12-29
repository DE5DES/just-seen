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

    // Cinema Archive ("暗房编目") palette — pure black + paper white + neutral grays + icon crimson
    val cBg = Color.parseColor("#000000")
    val cSurface = Color.parseColor("#121215")
    val cTrack = Color.parseColor("#1C1C20")
    val cRule = Color.parseColor("#232328")
    val cWhite = Color.parseColor("#F4F4F2")
    val cSub = Color.parseColor("#8E8E93")
    val cMuted = Color.parseColor("#58585F")
    val cRed = Color.parseColor("#E5191A")

    canvas.drawColor(cBg)

    val padX = 72f
    val contentW = w - padX * 2f

    // Reusable paints
    val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cRule
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cRed
      style = Paint.Style.FILL
    }
    val sansBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val sansReg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cSub
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val monoReg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cMuted
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    fun drawHairline(yPos: Float) {
      canvas.drawLine(padX, yPos, padX + contentW, yPos, rulePaint)
    }

    fun drawRightText(text: String, rightX: Float, baselineY: Float, paint: Paint) {
      val tw = paint.measureText(text)
      canvas.drawText(text, rightX - tw, baselineY, paint)
    }

    // 1. Editorial Masthead
    var y = 104f
    fillPaint.color = cRed
    canvas.drawCircle(padX + 6f, y - 8f, 6f, fillPaint)

    monoBold.color = cSub
    monoBold.textSize = 22f
    monoBold.letterSpacing = 0.08f
    canvas.drawText("JUST SEEN · 观影档案", padX + 24f, y, monoBold)
    monoBold.letterSpacing = 0f

    val generatedDate = data.optString("generated_date", "")
    if (generatedDate.isNotBlank()) {
      monoReg.color = cMuted
      monoReg.textSize = 22f
      drawRightText(generatedDate, padX + contentW, y, monoReg)
    }

    y += 84f
    sansBold.color = cWhite
    sansBold.textSize = 66f
    val periodTitle = data.optString("period_title", "观影报告")
    canvas.drawText(periodTitle, padX, y, sansBold)

    y += 46f
    sansReg.color = cSub
    sansReg.textSize = 26f
    val movieCount = data.optInt("movie_count", 0)
    val tvCount = data.optInt("tv_count", 0)
    val totalWatches = data.optInt("total_watches", 0)
    canvas.drawText("电影 $movieCount 部  ·  剧集 $tvCount 部  ·  累计 $totalWatches 次", padX, y, sansReg)

    // 2. Architectural Split KPI Band (no card boxes — hairlines only)
    y += 38f
    val kpiH = 192f
    val midX = padX + contentW / 2f
    drawHairline(y)
    drawHairline(y + kpiH)
    canvas.drawLine(midX, y + 24f, midX, y + kpiH - 24f, rulePaint)

    // Left KPI: Total works
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("总计观看", padX, y + 48f, sansBold)
    sansBold.letterSpacing = 0f

    val totalCount = data.optInt("total_count", 0)
    val countStr = "$totalCount"
    monoBold.color = cWhite
    monoBold.textSize = 76f
    canvas.drawText(countStr, padX, y + 132f, monoBold)
    val countW = monoBold.measureText(countStr)
    sansReg.color = cSub
    sansReg.textSize = 28f
    canvas.drawText("部", padX + countW + 12f, y + 130f, sansReg)

    sansReg.color = cMuted
    sansReg.textSize = 22f
    canvas.drawText("累计观看 $totalWatches 次", padX, y + 170f, sansReg)

    // Right KPI: Total duration
    val rx = midX + 38f
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("累计时长", rx, y + 48f, sansBold)
    sansBold.letterSpacing = 0f

    val totalMin = data.optLong("total_minutes", 0L)
    val durMain = data.optString("duration_main", "").ifBlank { formatDurationMain(totalMin) }
    val durSub = data.optString("duration_sub", "").ifBlank { formatDurationSub(totalMin, totalCount) }
    sansBold.color = cWhite
    sansBold.textSize = if (durMain.length > 8) 46f else 56f
    canvas.drawText(durMain, rx, y + 128f, sansBold)

    sansReg.color = cMuted
    sansReg.textSize = 22f
    canvas.drawText(durSub, rx, y + 170f, sansReg)

    y += kpiH + 46f

    // 3. Top Genres — Razor-Thin Architectural Bars
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("类型分布", padX, y, sansBold)
    sansBold.letterSpacing = 0f

    y += 40f
    val genres = data.optJSONArray("top_genres") ?: JSONArray()
    val genreRows = min(genres.length(), 5)
    if (genreRows == 0) {
      sansReg.color = cMuted
      sansReg.textSize = 24f
      canvas.drawText("暂无类型统计数据", padX, y + 12f, sansReg)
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
          sansReg.color = cSub
          sansReg.textSize = 26f
          canvas.drawText(label, padX, y, sansReg)
        }

        monoBold.color = if (i == 0) cWhite else cMuted
        monoBold.textSize = 24f
        drawRightText("$cnt", padX + contentW, y, monoBold)

        val barTop = y + 14f
        val barH = 5f
        fillPaint.color = cTrack
        canvas.drawRect(padX, barTop, padX + contentW, barTop + barH, fillPaint)

        val ratio = cnt.toFloat() / maxVal.toFloat()
        val fillW = max(12f, contentW * ratio)
        fillPaint.color = when (i) {
          0 -> cRed
          1 -> cWhite
          else -> cMuted
        }
        canvas.drawRect(padX, barTop, padX + fillW, barTop + barH, fillPaint)

        y += 60f
      }
    }

    y += 16f

    // 4. Dual Editorial Index: Directors | Decades
    drawHairline(y)
    val directors = data.optJSONArray("top_directors") ?: JSONArray()
    val decades = data.optJSONArray("top_decades") ?: JSONArray()
    val subRows = max(1, max(min(directors.length(), 4), min(decades.length(), 4)))
    val dualH = 68f + subRows * 48f + 16f
    canvas.drawLine(midX, y + 26f, midX, y + dualH - 22f, rulePaint)

    val leftColRight = midX - 36f

    // Left: Directors
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("高频导演 / 主创", padX, y + 48f, sansBold)
    sansBold.letterSpacing = 0f

    if (directors.length() == 0) {
      sansReg.color = cMuted
      sansReg.textSize = 24f
      canvas.drawText("暂无记录", padX, y + 104f, sansReg)
    } else {
      var dy = y + 102f
      for (i in 0 until min(directors.length(), 4)) {
        val obj = directors.optJSONObject(i) ?: continue
        val name = truncateText(obj.optString("label", ""), 11)
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          sansBold.color = cWhite
          sansBold.textSize = 25f
          canvas.drawText(name, padX, dy, sansBold)
        } else {
          sansReg.color = cSub
          sansReg.textSize = 25f
          canvas.drawText(name, padX, dy, sansReg)
        }
        monoBold.color = if (i == 0) cRed else cMuted
        monoBold.textSize = 24f
        drawRightText("$cnt", leftColRight, dy, monoBold)
        dy += 48f
      }
    }

    // Right: Decades
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("年代分布", rx, y + 48f, sansBold)
    sansBold.letterSpacing = 0f

    if (decades.length() == 0) {
      sansReg.color = cMuted
      sansReg.textSize = 24f
      canvas.drawText("暂无记录", rx, y + 104f, sansReg)
    } else {
      var dy = y + 102f
      for (i in 0 until min(decades.length(), 4)) {
        val obj = decades.optJSONObject(i) ?: continue
        val dec = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          monoBold.color = cWhite
          monoBold.textSize = 24f
          canvas.drawText(dec, rx, dy, monoBold)
        } else {
          monoReg.color = cSub
          monoReg.textSize = 24f
          canvas.drawText(dec, rx, dy, monoReg)
        }
        monoBold.color = if (i == 0) cWhite else cMuted
        monoBold.textSize = 24f
        drawRightText("$cnt", padX + contentW, dy, monoBold)
        dy += 48f
      }
    }

    y += dualH + 14f

    // 5. Featured Poster Matrix (borderless cinema gallery)
    drawHairline(y)
    y += 46f
    sansBold.color = cMuted
    sansBold.textSize = 22f
    sansBold.letterSpacing = 0.1f
    canvas.drawText("精选海报墙", padX, y, sansBold)
    sansBold.letterSpacing = 0f
    y += 28f

    val posters = data.optJSONArray("posters") ?: JSONArray()
    val footerTop = h - 98f
    val availH = footerTop - y - 24f
    val countToDraw = min(posters.length(), 6)
    val cols = max(1, min(countToDraw, 3))
    val pGap = 14f
    val rowsToShow = if (countToDraw > 3) 2 else 1
    val maxTileWByWidth = (contentW - pGap * (3 - 1)) / 3f
    val maxTileHByHeight = (availH - pGap * (rowsToShow - 1)) / rowsToShow
    val tileW = min(maxTileWByWidth, maxTileHByHeight / 1.5f)
    val tileH = tileW * 1.5f

    for (i in 0 until countToDraw) {
      val row = i / 3
      val col = i % 3
      val rowCols = if (row == 0) cols else countToDraw - 3
      val rowGridW = tileW * rowCols + pGap * (rowCols - 1)
      val rowStartX = padX + (contentW - rowGridW) / 2f
      val left = rowStartX + col * (tileW + pGap)
      val top = y + row * (tileH + pGap)
      val rect = RectF(left, top, left + tileW, top + tileH)
      val item = posters.optJSONObject(i)
      val localUri = item?.optString("local_uri", "") ?: ""
      val remoteUri = item?.optString("display_uri", "") ?: ""
      val title = item?.optString("title", "") ?: ""

      val drawn = drawRoundedPoster(canvas, localUri, rect, 6f) ||
        drawRoundedPoster(canvas, remoteUri, rect, 6f)
      if (!drawn) {
        fillPaint.color = cSurface
        canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
        canvas.drawRoundRect(rect, 6f, 6f, rulePaint)
        sansReg.color = cSub
        sansReg.textSize = 22f
        canvas.drawText(truncateText(title, 8), left + 16f, top + tileH / 2f, sansReg)
      }
    }

    // 6. Editorial Footer
    drawHairline(footerTop)
    val footerY = h - 46f
    monoReg.color = cMuted
    monoReg.textSize = 20f
    monoReg.letterSpacing = 0.12f
    val footText = "JUST SEEN · PERSONAL FILM ARCHIVE"
    val footW = monoReg.measureText(footText)
    val footStartX = (w - footW) / 2f + 10f
    fillPaint.color = cRed
    canvas.drawCircle(footStartX - 20f, footerY - 7f, 4.5f, fillPaint)
    canvas.drawText(footText, footStartX, footerY, monoReg)
    monoReg.letterSpacing = 0f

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
      } catch (e: Exception) {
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
    val clipPath = Path().apply { addRoundRect(dest, radius, radius, Path.Direction.CW) }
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
