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

    // Obsidian Cinema ("放映室") palette — deep obsidian canvas, top-lit cards, optical translucent hairlines
    val cBg = Color.parseColor("#070709")
    val cGlowTop = Color.parseColor("#16161F")
    val cCardTop = Color.parseColor("#17171D")
    val cCardBot = Color.parseColor("#111115")
    val cTrack = Color.parseColor("#212129")
    val cBorder = Color.argb(20, 255, 255, 255)
    val cBorderPoster = Color.argb(28, 255, 255, 255)
    val cWhite = Color.parseColor("#F5F5F7")
    val cSub = Color.parseColor("#A1A1AA")
    val cTert = Color.parseColor("#71717A")
    val cRed = Color.parseColor("#E5191A")
    val cRedBright = Color.parseColor("#F23A3B")

    // Deep obsidian canvas + subtle cinema projector top ambient falloff
    canvas.drawColor(cBg)
    val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        w * 0.5f, 0f, w * 0.85f,
        intArrayOf(cGlowTop, cBg),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP
      )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), 620f, ambientPaint)

    val padX = 64f
    val contentW = w - padX * 2f
    val cardR = 32f
    val cardGap = 24f

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cBorder
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val posterBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cBorderPoster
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
    val serifItalic = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
    }
    val monoBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cWhite
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }
    val monoReg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = cTert
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }

    fun drawObsidianCard(rect: RectF, radius: Float = cardR) {
      val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = LinearGradient(
          rect.left, rect.top, rect.left, rect.bottom,
          cCardTop, cCardBot, Shader.TileMode.CLAMP
        )
      }
      canvas.drawRoundRect(rect, radius, radius, cardPaint)
      canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    fun drawRightText(text: String, rightX: Float, baselineY: Float, paint: Paint) {
      val tw = paint.measureText(text)
      canvas.drawText(text, rightX - tw, baselineY, paint)
    }

    // 1. Clean Masthead (no AI dot eyebrow)
    var y = 104f
    serifItalic.color = cSub
    serifItalic.textSize = 36f
    canvas.drawText("Just Seen", padX, y, serifItalic)

    val generatedDate = data.optString("generated_date", "")
    if (generatedDate.isNotBlank()) {
      monoReg.color = cTert
      monoReg.textSize = 23f
      drawRightText(generatedDate, padX + contentW, y - 2f, monoReg)
    }

    y += 78f
    sansBold.color = cWhite
    sansBold.textSize = 62f
    val periodTitle = data.optString("period_title", "观影报告")
    canvas.drawText(periodTitle, padX, y, sansBold)

    y += 46f
    sansMed.color = cSub
    sansMed.textSize = 26f
    val movieCount = data.optInt("movie_count", 0)
    val tvCount = data.optInt("tv_count", 0)
    val totalWatches = data.optInt("total_watches", 0)
    canvas.drawText("电影 $movieCount 部  ·  剧集 $tvCount 部  ·  累计 $totalWatches 次", padX, y, sansMed)

    // 2. Dual Obsidian Bento KPI Cards
    y += 38f
    val kpiH = 206f
    val kpiW = (contentW - cardGap) / 2f
    val leftRect = RectF(padX, y, padX + kpiW, y + kpiH)
    val rightRect = RectF(padX + kpiW + cardGap, y, padX + contentW, y + kpiH)
    drawObsidianCard(leftRect)
    drawObsidianCard(rightRect)

    val cardPad = 34f
    // Left KPI
    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("总计观看", leftRect.left + cardPad, leftRect.top + 52f, sansBold)

    val totalCount = data.optInt("total_count", 0)
    val countStr = "$totalCount"
    monoBold.color = cWhite
    monoBold.textSize = 74f
    canvas.drawText(countStr, leftRect.left + cardPad, leftRect.top + 134f, monoBold)
    val countW = monoBold.measureText(countStr)
    sansMed.color = cSub
    sansMed.textSize = 28f
    canvas.drawText("部", leftRect.left + cardPad + countW + 10f, leftRect.top + 132f, sansMed)

    sansMed.color = cTert
    sansMed.textSize = 22f
    canvas.drawText("累计观看 $totalWatches 次", leftRect.left + cardPad, leftRect.top + 176f, sansMed)

    // Right KPI
    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("累计时长", rightRect.left + cardPad, rightRect.top + 52f, sansBold)

    val totalMin = data.optLong("total_minutes", 0L)
    val durMain = data.optString("duration_main", "").ifBlank { formatDurationMain(totalMin) }
    val durSub = data.optString("duration_sub", "").ifBlank { formatDurationSub(totalMin, totalCount) }
    sansBold.color = cWhite
    sansBold.textSize = if (durMain.length > 8) 44f else 54f
    canvas.drawText(durMain, rightRect.left + cardPad, rightRect.top + 130f, sansBold)

    sansMed.color = cTert
    sansMed.textSize = 22f
    canvas.drawText(durSub, rightRect.left + cardPad, rightRect.top + 176f, sansMed)

    y += kpiH + cardGap

    // 3. Top Genres Card (Plush Pill Progress Bars)
    val genres = data.optJSONArray("top_genres") ?: JSONArray()
    val genreRows = min(genres.length(), 5)
    val genCardH = if (genreRows == 0) 136f else 84f + genreRows * 60f + 16f
    val genRect = RectF(padX, y, padX + contentW, y + genCardH)
    drawObsidianCard(genRect)

    val innerL = genRect.left + cardPad
    val innerR = genRect.right - cardPad
    val innerW = innerR - innerL
    var gy = genRect.top + 52f
    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("类型分布", innerL, gy, sansBold)

    gy += 44f
    if (genreRows == 0) {
      sansMed.color = cTert
      sansMed.textSize = 24f
      canvas.drawText("暂无类型统计数据", innerL, gy, sansMed)
    } else {
      val maxVal = max(1, genres.optJSONObject(0)?.optInt("count", 1) ?: 1)
      for (i in 0 until genreRows) {
        val obj = genres.optJSONObject(i) ?: continue
        val label = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)

        if (i < 2) {
          sansBold.color = cWhite
          sansBold.textSize = 25f
          canvas.drawText(label, innerL, gy, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 25f
          canvas.drawText(label, innerL, gy, sansMed)
        }

        monoBold.color = if (i == 0) cWhite else cSub
        monoBold.textSize = 23f
        drawRightText("$cnt", innerR, gy, monoBold)

        val barTop = gy + 14f
        val barH = 12f
        val barR = barH / 2f
        fillPaint.shader = null
        fillPaint.color = cTrack
        canvas.drawRoundRect(RectF(innerL, barTop, innerR, barTop + barH), barR, barR, fillPaint)

        val ratio = cnt.toFloat() / maxVal.toFloat()
        val fillW = max(18f, innerW * ratio)
        val fillRect = RectF(innerL, barTop, innerL + fillW, barTop + barH)
        if (i == 0) {
          fillPaint.shader = LinearGradient(fillRect.left, fillRect.top, fillRect.right, fillRect.top, cRed, cRedBright, Shader.TileMode.CLAMP)
        } else {
          fillPaint.shader = null
          fillPaint.color = when (i) {
            1 -> cWhite
            2 -> Color.argb(170, 245, 245, 247)
            else -> Color.argb(115, 245, 245, 247)
          }
        }
        canvas.drawRoundRect(fillRect, barR, barR, fillPaint)
        fillPaint.shader = null

        gy += 60f
      }
    }

    y += genCardH + cardGap

    // 4. Dual Bento Cards: Directors & Decades
    val directors = data.optJSONArray("top_directors") ?: JSONArray()
    val decades = data.optJSONArray("top_decades") ?: JSONArray()
    val subRows = max(1, max(min(directors.length(), 4), min(decades.length(), 4)))
    val dualH = 90f + subRows * 48f + 16f
    val dirRect = RectF(padX, y, padX + kpiW, y + dualH)
    val decRect = RectF(padX + kpiW + cardGap, y, padX + contentW, y + dualH)
    drawObsidianCard(dirRect)
    drawObsidianCard(decRect)

    // Left: Directors
    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("高频导演 / 主创", dirRect.left + cardPad, dirRect.top + 52f, sansBold)

    if (directors.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 23f
      canvas.drawText("暂无记录", dirRect.left + cardPad, dirRect.top + 108f, sansMed)
    } else {
      var dy = dirRect.top + 106f
      for (i in 0 until min(directors.length(), 4)) {
        val obj = directors.optJSONObject(i) ?: continue
        val name = truncateText(obj.optString("label", ""), 10)
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          sansBold.color = cWhite
          sansBold.textSize = 24f
          canvas.drawText(name, dirRect.left + cardPad, dy, sansBold)
        } else {
          sansMed.color = cSub
          sansMed.textSize = 24f
          canvas.drawText(name, dirRect.left + cardPad, dy, sansMed)
        }
        monoBold.color = if (i == 0) cRedBright else cTert
        monoBold.textSize = 23f
        drawRightText("$cnt", dirRect.right - cardPad, dy, monoBold)
        dy += 48f
      }
    }

    // Right: Decades
    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("年代分布", decRect.left + cardPad, decRect.top + 52f, sansBold)

    if (decades.length() == 0) {
      sansMed.color = cTert
      sansMed.textSize = 23f
      canvas.drawText("暂无记录", decRect.left + cardPad, decRect.top + 108f, sansMed)
    } else {
      var dy = decRect.top + 106f
      for (i in 0 until min(decades.length(), 4)) {
        val obj = decades.optJSONObject(i) ?: continue
        val dec = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        if (i == 0) {
          monoBold.color = cWhite
          monoBold.textSize = 23f
          canvas.drawText(dec, decRect.left + cardPad, dy, monoBold)
        } else {
          monoReg.color = cSub
          monoReg.textSize = 23f
          canvas.drawText(dec, decRect.left + cardPad, dy, monoReg)
        }
        monoBold.color = if (i == 0) cWhite else cTert
        monoBold.textSize = 23f
        drawRightText("$cnt", decRect.right - cardPad, dy, monoBold)
        dy += 48f
      }
    }

    y += dualH + cardGap

    // 5. Featured Poster Gallery Card
    val posters = data.optJSONArray("posters") ?: JSONArray()
    val footerTop = h - 88f
    val wallRect = RectF(padX, y, padX + contentW, footerTop - 16f)
    drawObsidianCard(wallRect)

    sansBold.color = cTert
    sansBold.textSize = 23f
    canvas.drawText("精选海报墙", wallRect.left + cardPad, wallRect.top + 50f, sansBold)

    val gridTop = wallRect.top + 74f
    val gridPadX = cardPad
    val gridW = wallRect.width() - gridPadX * 2f
    val availH = wallRect.bottom - gridTop - 28f
    val countToDraw = min(posters.length(), 6)
    val cols = max(1, min(countToDraw, 3))
    val pGap = 18f
    val rowsToShow = if (countToDraw > 3) 2 else 1
    val maxTileWByWidth = (gridW - pGap * (3 - 1)) / 3f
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
      val rowStartX = wallRect.left + gridPadX + (gridW - rowGridW) / 2f
      val left = rowStartX + col * (tileW + pGap)
      val top = startY + row * (tileH + pGap)
      val rect = RectF(left, top, left + tileW, top + tileH)
      val item = posters.optJSONObject(i)
      val localUri = item?.optString("local_uri", "") ?: ""
      val remoteUri = item?.optString("display_uri", "") ?: ""
      val title = item?.optString("title", "") ?: ""

      val drawn = drawRoundedPoster(canvas, localUri, rect, 16f) ||
        drawRoundedPoster(canvas, remoteUri, rect, 16f)
      if (!drawn) {
        fillPaint.color = cTrack
        canvas.drawRoundRect(rect, 16f, 16f, fillPaint)
        sansMed.color = cSub
        sansMed.textSize = 21f
        canvas.drawText(truncateText(title, 8), left + 16f, top + tileH / 2f, sansMed)
      }
      canvas.drawRoundRect(rect, 16f, 16f, posterBorderPaint)
    }

    // 6. Quiet Cinema Footer
    val footerY = h - 38f
    monoReg.color = cTert
    monoReg.textSize = 19f
    monoReg.letterSpacing = 0.14f
    val footText = "JUST SEEN  ·  PERSONAL FILM ARCHIVE"
    val footW = monoReg.measureText(footText)
    canvas.drawText(footText, (w - footW) / 2f, footerY, monoReg)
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
