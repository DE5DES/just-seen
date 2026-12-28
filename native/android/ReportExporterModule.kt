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

    // Colors
    val cBg = Color.parseColor("#000000")
    val cCard = Color.parseColor("#121215")
    val cBarBg = Color.parseColor("#222228")
    val cBorder = Color.parseColor("#27272C")
    val cWhite = Color.parseColor("#F5F5F7")
    val cSub = Color.parseColor("#98989F")
    val cMuted = Color.parseColor("#63636A")
    val cGold = Color.parseColor("#F5C518")
    val cRed = Color.parseColor("#E50914")

    canvas.drawColor(cBg)

    val padX = 64f
    val contentW = w - padX * 2f

    // Reusable paints
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cCard; style = Paint.Style.FILL }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cBorder; style = Paint.Style.STROKE; strokeWidth = 2f }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cWhite; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
    val medPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cSub; typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL) }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cGold; style = Paint.Style.FILL }
    val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cBarBg; style = Paint.Style.FILL }

    fun drawCard(left: Float, top: Float, right: Float, bottom: Float, radius: Float = 28f) {
      val rect = RectF(left, top, right, bottom)
      canvas.drawRoundRect(rect, radius, radius, cardPaint)
      canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    // 1. Header
    var y = 108f
    boldPaint.color = cGold
    boldPaint.textSize = 26f
    canvas.drawText("JUST SEEN · 观影报告", padX, y, boldPaint)

    y += 74f
    boldPaint.color = cWhite
    boldPaint.textSize = 62f
    val periodTitle = data.optString("period_title", "观影报告")
    canvas.drawText(periodTitle, padX, y, boldPaint)

    y += 46f
    medPaint.color = cSub
    medPaint.textSize = 28f
    val generatedDate = data.optString("generated_date", "")
    val movieCount = data.optInt("movie_count", 0)
    val tvCount = data.optInt("tv_count", 0)
    val totalWatches = data.optInt("total_watches", 0)
    canvas.drawText("$generatedDate · 电影 $movieCount 部 · 剧集 $tvCount 部", padX, y, medPaint)

    // 2. KPI Dual Cards
    y += 44f
    val kpiH = 196f
    val kpiGap = 24f
    val kpiW = (contentW - kpiGap) / 2f

    // Left KPI: Total works
    drawCard(padX, y, padX + kpiW, y + kpiH)
    medPaint.color = cSub
    medPaint.textSize = 26f
    canvas.drawText("总计观看", padX + 32f, y + 54f, medPaint)
    boldPaint.color = cWhite
    boldPaint.textSize = 72f
    val totalCount = data.optInt("total_count", 0)
    canvas.drawText("$totalCount 部", padX + 32f, y + 138f, boldPaint)
    medPaint.color = cMuted
    medPaint.textSize = 24f
    canvas.drawText("累计观看 $totalWatches 次", padX + 32f, y + 174f, medPaint)

    // Right KPI: Total duration
    val rx = padX + kpiW + kpiGap
    drawCard(rx, y, rx + kpiW, y + kpiH)
    medPaint.color = cSub
    medPaint.textSize = 26f
    canvas.drawText("累计时长", rx + 32f, y + 54f, medPaint)
    val totalMin = data.optLong("total_minutes", 0L)
    val durMain = data.optString("duration_main", "").ifBlank { formatDurationMain(totalMin) }
    val durSub = data.optString("duration_sub", "").ifBlank { formatDurationSub(totalMin, totalCount) }
    boldPaint.color = cGold
    boldPaint.textSize = if (durMain.length > 8) 50f else 58f
    canvas.drawText(durMain, rx + 32f, y + 134f, boldPaint)
    medPaint.color = cMuted
    medPaint.textSize = 24f
    canvas.drawText(durSub, rx + 32f, y + 174f, medPaint)

    y += kpiH + 28f

    // 3. Top Genres Bar Card
    val genres = data.optJSONArray("top_genres") ?: JSONArray()
    val genreRows = min(genres.length(), 5)
    val genreCardH = 92f + max(genreRows, 1) * 56f + 16f
    drawCard(padX, y, padX + contentW, y + genreCardH)
    boldPaint.color = cWhite
    boldPaint.textSize = 32f
    canvas.drawText("类型分布", padX + 32f, y + 58f, boldPaint)

    if (genreRows == 0) {
      medPaint.color = cMuted
      medPaint.textSize = 26f
      canvas.drawText("暂无类型统计数据", padX + 32f, y + 116f, medPaint)
    } else {
      val maxVal = max(1, genres.optJSONObject(0)?.optInt("count", 1) ?: 1)
      var gy = y + 110f
      for (i in 0 until genreRows) {
        val obj = genres.optJSONObject(i) ?: continue
        val label = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        boldPaint.color = cWhite
        boldPaint.textSize = 26f
        canvas.drawText(label, padX + 32f, gy, boldPaint)

        val barLeft = padX + 200f
        val barRight = padX + contentW - 120f
        val barTop = gy - 20f
        val barBottom = gy - 2f
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 9f, 9f, barBgPaint)

        val ratio = cnt.toFloat() / maxVal.toFloat()
        val fillRight = barLeft + max(18f, (barRight - barLeft) * ratio)
        accentPaint.color = if (i == 0) cGold else if (i == 1) cRed else cWhite
        canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barBottom), 9f, 9f, accentPaint)

        medPaint.color = cSub
        medPaint.textSize = 24f
        canvas.drawText("$cnt 部", barRight + 22f, gy, medPaint)
        gy += 56f
      }
    }

    y += genreCardH + 28f

    // 4. Dual Row: Top Directors + Top Decades
    val directors = data.optJSONArray("top_directors") ?: JSONArray()
    val decades = data.optJSONArray("top_decades") ?: JSONArray()
    val subRows = max(1, max(min(directors.length(), 4), min(decades.length(), 4)))
    val dualH = 92f + subRows * 48f + 16f

    // Left: Directors
    drawCard(padX, y, padX + kpiW, y + dualH)
    boldPaint.color = cWhite
    boldPaint.textSize = 30f
    canvas.drawText("高频导演 / 主创", padX + 28f, y + 56f, boldPaint)
    if (directors.length() == 0) {
      medPaint.color = cMuted
      medPaint.textSize = 24f
      canvas.drawText("暂无记录", padX + 28f, y + 112f, medPaint)
    } else {
      var dy = y + 108f
      for (i in 0 until min(directors.length(), 4)) {
        val obj = directors.optJSONObject(i) ?: continue
        val name = truncateText(obj.optString("label", ""), 11)
        val cnt = obj.optInt("count", 0)
        boldPaint.color = cWhite
        boldPaint.textSize = 25f
        canvas.drawText(name, padX + 28f, dy, boldPaint)
        medPaint.color = cGold
        medPaint.textSize = 24f
        canvas.drawText("${cnt}部", padX + kpiW - 86f, dy, medPaint)
        dy += 48f
      }
    }

    // Right: Decades
    drawCard(rx, y, rx + kpiW, y + dualH)
    boldPaint.color = cWhite
    boldPaint.textSize = 30f
    canvas.drawText("年代分布", rx + 28f, y + 56f, boldPaint)
    if (decades.length() == 0) {
      medPaint.color = cMuted
      medPaint.textSize = 24f
      canvas.drawText("暂无记录", rx + 28f, y + 112f, medPaint)
    } else {
      var dy = y + 108f
      for (i in 0 until min(decades.length(), 4)) {
        val obj = decades.optJSONObject(i) ?: continue
        val dec = obj.optString("label", "")
        val cnt = obj.optInt("count", 0)
        boldPaint.color = cWhite
        boldPaint.textSize = 25f
        canvas.drawText(dec, rx + 28f, dy, boldPaint)
        medPaint.color = cSub
        medPaint.textSize = 24f
        canvas.drawText("${cnt}部", rx + kpiW - 86f, dy, medPaint)
        dy += 48f
      }
    }

    y += dualH + 34f

    // 5. Featured Poster Wall (up to 6 posters in 3 columns x 2 rows)
    boldPaint.color = cWhite
    boldPaint.textSize = 32f
    canvas.drawText("精选海报墙", padX, y + 26f, boldPaint)
    y += 50f

    val posters = data.optJSONArray("posters") ?: JSONArray()
    val footerReserve = 104f
    val availH = h - y - footerReserve
    val countToDraw = min(posters.length(), 6)
    val cols = max(1, min(countToDraw, 3))
    val pGap = 20f
    val rowsToShow = if (countToDraw > 3) 2 else 1
    val maxTileWByWidth = (contentW - pGap * (3 - 1)) / 3
    val maxTileHByHeight = (availH - pGap * (rowsToShow - 1)) / rowsToShow
    val tileW = min(maxTileWByWidth, maxTileHByHeight / 1.5f)
    val tileH = tileW * 1.5f
    val totalGridW = tileW * cols + pGap * (cols - 1)
    val gridStartX = padX + (contentW - totalGridW) / 2f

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

      // Prefer the offline cached file; fall back to downloading the poster
      // (posters of freshly imported entries may not be cached yet).
      val drawn = drawRoundedPoster(canvas, localUri, rect, 18f) ||
        drawRoundedPoster(canvas, remoteUri, rect, 18f)
      if (!drawn) {
        drawCard(left, top, left + tileW, top + tileH, 18f)
        boldPaint.color = cSub
        boldPaint.textSize = 24f
        canvas.drawText(truncateText(title, 8), left + 18f, top + tileH / 2f, boldPaint)
      } else {
        canvas.drawRoundRect(rect, 18f, 18f, borderPaint)
      }
    }

    // 6. Footer
    val footerY = h - 52f
    medPaint.color = cMuted
    medPaint.textSize = 24f
    val footText = "Just Seen · 离线个人片库"
    val footW = medPaint.measureText(footText)
    canvas.drawText(footText, (w - footW) / 2f, footerY, medPaint)

    return bmp
  }

  private fun loadPosterBitmap(rawUri: String): Bitmap? {
    if (rawUri.isBlank()) return null
    if (rawUri.startsWith("http://") || rawUri.startsWith("https://")) {
      return try {
        // HttpURLConnection follows the Android system proxy settings.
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

    // Center-crop srcBmp into dest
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
