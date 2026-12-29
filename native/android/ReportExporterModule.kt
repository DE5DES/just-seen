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

    // Raw Monolith ("黑水泥放映档案") palette — pure pitch black, solid 2px architectural grid lines,
    // 0px square geometry, crimson blood accent, crisp warm off-white ink. Zero gradients, zero glass.
    val cBg = Color.parseColor("#000000")
    val cPanel = Color.parseColor("#121214")
    val cLine = Color.parseColor("#242428")
    val cWhite = Color.parseColor("#F2F0EA")
    val cSub = Color.parseColor("#9A9AA0")
    val cTert = Color.parseColor("#66666C")
    val cRed = Color.parseColor("#E01A1A")

    canvas.drawColor(cBg)

    val padX = 64f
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
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val sansMed = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val monoReg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cTert
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    fun drawRightText(text: String, rightX: Float, baselineY: Float, paint: Paint) {
      val tw = paint.measureText(text)
      canvas.drawText(text, rightX - tw, baselineY, paint)
    }

    fun drawSectionTag(label: String, x: Float, baselineY: Float) {
      fillPaint.color = cRed
      canvas.drawRect(x, baselineY - 17f, x + 12f, baselineY - 5f, fillPaint)
      sansBold.color = cSub
      sansBold.textSize = 23f
      canvas.drawText(label, x + 24f, baselineY, sansBold)
    }

    // 1. Top Masthead: D1 35mm Wordmark + Generated Date + 2px Solid Formwork Seam
    var y = 66f
    val wmBmp = loadAssetBitmap("wordmark-d1.png")
    if (wmBmp != null) {
      val targetH = 54f
      val targetW = targetH * (wmBmp.width.toFloat() / wmBmp.height.toFloat())
      val dst = RectF(padX, y, padX + targetW, y + targetH)
      canvas.drawBitmap(wmBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      wmBmp.recycle()
    } else {
      sansBold.color = cWhite
      sansBold.textSize = 44f
      canvas.drawText("JUST SEEN", padX, y + 42f, sansBold)
    }

    val generatedDate = data.optString("generated_date", "")
    if (generatedDate.isNotBlank()) {
      monoBold.color = cSub
      monoBold.textSize = 24f
      val dateW = monoBold.measureText(generatedDate)
      drawRightText(generatedDate, padX + contentW, y + 36f, monoBold)
      fillPaint.color = cRed
      canvas.drawRect(padX + contentW - dateW - 26f, y + 21f, padX + contentW - dateW - 14f, y + 33f, fillPaint)
    }

    y += 78f
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)

    // Period Dossier Heading
    y += 76f
    sansBold.color = cWhite
    sansBold.textSize = 62f
    val periodTitle = data.optString("period_title", "观影报告")
    canvas.drawText(periodTitle, padX, y, sansBold)

    y += 44f
    sansMed.color = cSub
    sansMed.textSize = 25f
    val movieCount = data.optInt("movie_count", 0)
    val tvCount = data.optInt("tv_count", 0)
    val totalWatches = data.optInt("total_watches", 0)
    canvas.drawText("电影 $movieCount 部  /  剧集 $tvCount 部  /  累计 $totalWatches 次", padX, y, sansMed)

    // 2. Dual Architectural KPI Matrix (0px corners, single 2px outer frame + center divider)
    y += 38f
    val kpiH = 196f
    val midX = padX + contentW / 2f
    val kpiRect = RectF(padX, y, padX + contentW, y + kpiH)
    canvas.drawRect(kpiRect, linePaint)
    canvas.drawLine(midX, y, midX, y + kpiH, linePaint)

    val cellPad = 32f
    // Left KPI
    sansBold.color = cSub
    sansBold.textSize = 22f
    canvas.drawText("总计观看", padX + cellPad, y + 48f, sansBold)

    val totalCount = data.optInt("total_count", 0)
    val countStr = "$totalCount"
    monoBold.color = cWhite
    monoBold.textSize = 72f
    canvas.drawText(countStr, padX + cellPad, y + 128f, monoBold)
    val countW = monoBold.measureText(countStr)
    sansBold.color = cSub
    sansBold.textSize = 26f
    canvas.drawText("部", padX + cellPad + countW + 10f, y + 126f, sansBold)

    sansMed.color = cTert
    sansMed.textSize = 22f
    canvas.drawText("累计观看 $totalWatches 次", padX + cellPad, y + 168f, sansMed)

    // Right KPI
    sansBold.color = cSub
    sansBold.textSize = 22f
    canvas.drawText("累计时长", midX + cellPad, y + 48f, sansBold)

    val totalMin = data.optLong("total_minutes", 0L)
    val durMain = data.optString("duration_main", "").ifBlank { formatDurationMain(totalMin) }
    val durSub = data.optString("duration_sub", "").ifBlank { formatDurationSub(totalMin, totalCount) }
    sansBold.color = cWhite
    sansBold.textSize = if (durMain.length > 8) 44f else 54f
    canvas.drawText(durMain, midX + cellPad, y + 124f, sansBold)

    sansMed.color = cTert
    sansMed.textSize = 22f
    canvas.drawText(durSub, midX + cellPad, y + 168f, sansMed)

    y += kpiH + 40f

    // 3. Top Genres Section (0px square bars, solid Blood Red Top 1)
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)
    y += 46f
    drawSectionTag("类型分布", padX, y)

    val genres = data.optJSONArray("top_genres") ?: JSONArray()
    val genreRows = min(genres.length(), 5)
    y += 44f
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
          sansBold.textSize = 25f
          canvas.drawText(label, padX, y, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 25f
          canvas.drawText(label, padX, y, sansMed)
        }

        monoBold.color = if (i == 0) cRed else cSub
        monoBold.textSize = 23f
        drawRightText("$cnt", padX + contentW, y, monoBold)

        val barTop = y + 14f
        val barH = 11f
        fillPaint.color = cPanel
        canvas.drawRect(padX, barTop, padX + contentW, barTop + barH, fillPaint)

        val ratio = cnt.toFloat() / maxVal.toFloat()
        val fillW = max(14f, contentW * ratio)
        fillPaint.color = when (i) {
          0 -> cRed
          1 -> cWhite
          2 -> cSub
          else -> cTert
        }
        canvas.drawRect(padX, barTop, padX + fillW, barTop + barH, fillPaint)

        y += 58f
      }
    }

    y += 12f

    // 4. Dual Architectural Grid: Directors & Decades
    val directors = data.optJSONArray("top_directors") ?: JSONArray()
    val decades = data.optJSONArray("top_decades") ?: JSONArray()
    val subRows = max(1, max(min(directors.length(), 4), min(decades.length(), 4)))
    val dualH = 82f + subRows * 46f + 16f
    canvas.drawRect(RectF(padX, y, padX + contentW, y + dualH), linePaint)
    canvas.drawLine(midX, y, midX, y + dualH, linePaint)

    // Left: Directors
    drawSectionTag("高频导演", padX + cellPad, y + 48f)
    if (directors.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 23f
      canvas.drawText("暂无记录", padX + cellPad, y + 102f, sansMed)
    } else {
      var dy = y + 100f
      for (i in 0 until min(directors.length(), 4)) {
        val obj = directors.optJSONObject(i) ?: continue
        val name = truncateText(obj.optString("label", ""), 10)
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          sansBold.color = cWhite
          sansBold.textSize = 24f
          canvas.drawText(name, padX + cellPad, dy, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 24f
          canvas.drawText(name, padX + cellPad, dy, sansMed)
        }
        monoBold.color = if (i == 0) cRed else cTert
        monoBold.textSize = 23f
        drawRightText("$cnt", midX - cellPad, dy, monoBold)
        dy += 46f
      }
    }

    // Right: Decades
    drawSectionTag("年代分布", midX + cellPad, y + 48f)
    if (decades.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 23f
      canvas.drawText("暂无记录", midX + cellPad, y + 102f, sansMed)
    } else {
      var dy = y + 100f
      for (i in 0 until min(decades.length(), 4)) {
        val obj = decades.optJSONObject(i) ?: continue
        val dec = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          monoBold.color = cWhite
          monoBold.textSize = 23f
          canvas.drawText(dec, midX + cellPad, dy, monoBold)
        } else {
          monoReg.color = cSub
          monoReg.textSize = 23f
          canvas.drawText(dec, midX + cellPad, dy, monoReg)
        }
        monoBold.color = if (i == 0) cWhite else cTert
        monoBold.textSize = 23f
        drawRightText("$cnt", padX + contentW - cellPad, dy, monoBold)
        dy += 46f
      }
    }

    y += dualH + 38f

    // 5. Featured 0px Square Poster Wall (tight 12px black concrete seams)
    canvas.drawLine(padX, y, padX + contentW, y, linePaint)
    y += 44f
    drawSectionTag("精选海报墙", padX, y)

    val posters = data.optJSONArray("posters") ?: JSONArray()
    val gridTop = y + 26f
    val footerLineY = h - 94f
    val availH = footerLineY - gridTop - 26f
    val countToDraw = min(posters.length(), 6)
    val cols = max(1, min(countToDraw, 3))
    val pGap = 12f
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

      val drawn = drawSquarePoster(canvas, localUri, rect) ||
        drawSquarePoster(canvas, remoteUri, rect)
      if (!drawn) {
        fillPaint.color = cPanel
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect, linePaint)
        sansBold.color = cSub
        sansBold.textSize = 21f
        canvas.drawText(truncateText(title, 8), left + 16f, top + tileH / 2f, sansBold)
      }
    }

    // 6. Concrete Footer Stamp
    canvas.drawLine(padX, footerLineY, padX + contentW, footerLineY, linePaint)
    val footerY = h - 42f
    fillPaint.color = cRed
    canvas.drawRect(padX, footerY - 14f, padX + 12f, footerY - 2f, fillPaint)
    monoBold.color = cSub
    monoBold.textSize = 20f
    monoBold.letterSpacing = 0.12f
    canvas.drawText("JUST SEEN // FILM ARCHIVE", padX + 24f, footerY, monoBold)
    monoBold.letterSpacing = 0f

    monoReg.color = cTert
    monoReg.textSize = 20f
    drawRightText("35MM", padX + contentW, footerY, monoReg)

    return bmp
  }

  private fun loadAssetBitmap(assetName: String): Bitmap? {
    return try {
      reactContext.assets.open(assetName).use { BitmapFactory.decodeStream(it) }
    } catch (_: Exception) {
      null
    }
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

  private fun drawSquarePoster(canvas: Canvas, rawUri: String, dest: RectF): Boolean {
    val srcBmp = loadPosterBitmap(rawUri) ?: return false

    val saveCount = canvas.save()
    canvas.clipRect(dest)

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
