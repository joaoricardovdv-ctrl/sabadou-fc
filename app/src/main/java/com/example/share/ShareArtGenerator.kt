package com.example.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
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
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withSave
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

object ShareArtGenerator {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun sharePayloadAsImageAndText(
        context: Context,
        payload: ShareContentPayload,
        caption: String
    ) {
        val uri = withContext(Dispatchers.IO) {
            val bitmap = renderCardBitmap(context, payload)
            val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
            // Clean up older generated images to avoid cache bloat
            sharedDir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 3600_000L) {
                    old.delete()
                }
            }
            val outFile = File(sharedDir, "sabadou_fc_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            bitmap.recycle()
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            putExtra(Intent.EXTRA_SUBJECT, "${payload.badge} • Sabadou FC")
            clipData = ClipData.newUri(context.contentResolver, "Sabadou FC", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Compartilhar com a resenha").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        context.startActivity(chooser)
    }

    internal fun renderCardBitmap(context: Context, payload: ShareContentPayload): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val navyDeep = "#0B1333".toColorInt()
        val navyPrimary = "#132054".toColorInt()
        val cardSurface = "#192866".toColorInt()
        val cardElevated = "#21347E".toColorInt()
        val redClub = "#E11D2E".toColorInt()
        val iceBlue = "#94A7CE".toColorInt()
        val white = Color.WHITE
        val gold = "#F5B700".toColorInt()

        val condensedBase = runCatching {
            ResourcesCompat.getFont(context, R.font.barlow_condensed)
        }.getOrNull()
        val condensedBold = condensedBase?.let { Typeface.create(it, Typeface.BOLD) }
            ?: Typeface.DEFAULT_BOLD
        val bodyRegular = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.DEFAULT
        val bodySemiBold = Typeface.create(bodyRegular, Typeface.BOLD)

        // 1. Background gradient + subtle tactical pitch lines
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(navyPrimary, navyDeep, "#070D24".toColorInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val pitchLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(24, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRect(44f, 44f, width - 44f, height - 44f, pitchLinePaint)
        canvas.drawCircle(width / 2f, height / 2f, 170f, pitchLinePaint)
        canvas.drawLine(44f, height / 2f, width - 44f, height / 2f, pitchLinePaint)

        // Top red accent bar
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = redClub }
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, redPaint)

        // 2. Club Header (Crest + Club Title)
        val crestBitmap = loadBitmapFromSource(context, payload.customCrestUrl)
            ?: BitmapFactory.decodeResource(context.resources, R.drawable.sabadou_crest)
        if (crestBitmap != null) {
            val crestRect = RectF(68f, 64f, 168f, 164f)
            drawCircularBitmap(canvas, crestBitmap, crestRect)
            crestBitmap.recycle()
        }

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            typeface = condensedBold
            textSize = 46f
        }
        canvas.drawText("SABADOU FOOTBALL CLUB", 190f, 108f, headerTitlePaint)

        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iceBlue
            typeface = bodySemiBold
            textSize = 24f
        }
        canvas.drawText(payload.subtitle.uppercase(Locale.getDefault()), 190f, 144f, headerSubPaint)

        // 3. Badge Pill
        val badgeText = payload.badge.uppercase(Locale.getDefault())
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            typeface = condensedBold
            textSize = 30f
        }
        val badgeWidth = badgePaint.measureText(badgeText) + 52f
        val badgeRect = RectF(68f, 198f, 68f + badgeWidth, 252f)
        canvas.drawRoundRect(badgeRect, 14f, 14f, redPaint)
        canvas.drawText(badgeText, 94f, 236f, badgePaint)

        // 4. Hero Photo Area (or Stylized Club Card)
        val heroBitmap = loadBitmapFromSource(context, payload.heroPhotoUrl)
        var cursorY = 278f
        if (heroBitmap != null) {
            val heroHeight = if (payload.rows.isEmpty()) 580f else 430f
            val heroRect = RectF(68f, cursorY, width - 68f, cursorY + heroHeight)
            drawRoundedCenterCropBitmap(canvas, heroBitmap, heroRect, 28f)
            heroBitmap.recycle()

            // Dark vignette at bottom of photo for legibility
            val vignette = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, heroRect.bottom - 190f, 0f, heroRect.bottom,
                    Color.TRANSPARENT,
                    Color.argb(220, 11, 19, 51),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(heroRect, 28f, 28f, vignette)

            // Border around hero photo
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(70, 148, 167, 206)
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(heroRect, 28f, 28f, borderPaint)

            cursorY = heroRect.bottom + 46f
        } else {
            cursorY += 22f
        }

        // 5. Main Title + Stat Highlight
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = white
            typeface = condensedBold
            textSize = 68f
        }
        val clippedTitle = ellipsizeText(payload.title, titlePaint, width - 136f)
        canvas.drawText(clippedTitle, 68f, cursorY + 46f, titlePaint)
        cursorY += 76f

        if (!payload.statHighlight.isNullOrBlank()) {
            val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                typeface = condensedBold
                textSize = 36f
            }
            canvas.drawText(payload.statHighlight.uppercase(Locale.getDefault()), 68f, cursorY + 26f, statPaint)
            cursorY += 56f
        } else {
            cursorY += 16f
        }

        // 6. Rows (Leaderboard / Highlights / Teams)
        if (payload.rows.isNotEmpty()) {
            val rowCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardSurface }
            val rowBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardElevated }
            val rowRankTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                typeface = condensedBold
                textSize = 32f
                textAlign = Paint.Align.CENTER
            }
            val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = white
                typeface = bodySemiBold
                textSize = 30f
            }
            val rowValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = iceBlue
                typeface = condensedBold
                textSize = 34f
                textAlign = Paint.Align.RIGHT
            }
            val rowBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(50, 148, 167, 206)
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }

            payload.rows.take(5).forEach { row ->
                if (cursorY + 86f < height - 110f) {
                    val rowRect = RectF(68f, cursorY, width - 68f, cursorY + 84f)
                    canvas.drawRoundRect(rowRect, 18f, 18f, rowCardPaint)
                    canvas.drawRoundRect(rowRect, 18f, 18f, rowBorderPaint)

                    val badgeBox = RectF(84f, cursorY + 14f, 190f, cursorY + 70f)
                    canvas.drawRoundRect(badgeBox, 12f, 12f, rowBadgePaint)
                    canvas.drawText(
                        row.rankOrBadge,
                        badgeBox.centerX(),
                        badgeBox.centerY() + 11f,
                        rowRankTextPaint
                    )

                    val rightVal = row.trailingValue
                    val rightW = rowValuePaint.measureText(rightVal)
                    val maxTitleW = (width - 68f - 28f - rightW) - 216f
                    val rowTitle = ellipsizeText(row.title, rowTitlePaint, maxTitleW.coerceAtLeast(160f))
                    canvas.drawText(rowTitle, 212f, cursorY + 52f, rowTitlePaint)
                    canvas.drawText(rightVal, width - 92f, cursorY + 54f, rowValuePaint)

                    cursorY += 98f
                }
            }
        }

        // 7. Footer
        val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 148, 167, 206)
            strokeWidth = 2f
        }
        canvas.drawLine(68f, height - 96f, width - 68f, height - 96f, footerLinePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iceBlue
            typeface = bodyRegular
            textSize = 24f
        }
        canvas.drawText("SABADOU FC • GESTÃO OFICIAL DA PELADA", 68f, height - 54f, footerPaint)

        val hashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = redClub
            typeface = condensedBold
            textSize = 28f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("#SABADOUFC", width - 68f, height - 54f, hashPaint)

        return bitmap
    }

    private fun loadBitmapFromSource(context: Context, source: String?): Bitmap? {
        val clean = source?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return runCatching {
            when {
                clean.startsWith("http://", ignoreCase = true) ||
                    clean.startsWith("https://", ignoreCase = true) -> {
                    val req = Request.Builder().url(clean).get().build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return null
                        val bytes = resp.body?.bytes() ?: return null
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
                else -> {
                    val f = File(clean)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
                }
            }
        }.getOrNull()
    }

    private fun drawCircularBitmap(canvas: Canvas, src: Bitmap, dest: RectF) {
        canvas.withSave {
            val path = android.graphics.Path().apply {
                addOval(dest, android.graphics.Path.Direction.CW)
            }
            clipPath(path)
            drawCenterCrop(this, src, dest)
        }
    }

    private fun drawRoundedCenterCropBitmap(
        canvas: Canvas,
        src: Bitmap,
        dest: RectF,
        radius: Float
    ) {
        canvas.withSave {
            val path = android.graphics.Path().apply {
                addRoundRect(dest, radius, radius, android.graphics.Path.Direction.CW)
            }
            clipPath(path)
            drawCenterCrop(this, src, dest)
        }
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, dest: RectF) {
        val srcRatio = src.width.toFloat() / src.height.coerceAtLeast(1)
        val destRatio = dest.width() / dest.height().coerceAtLeast(1f)
        val srcRect = if (srcRatio > destRatio) {
            val targetW = (src.height * destRatio).toInt()
            val left = ((src.width - targetW) / 2).coerceAtLeast(0)
            Rect(left, 0, left + targetW, src.height)
        } else {
            val targetH = (src.width / destRatio).toInt()
            val top = ((src.height - targetH) / 2).coerceAtLeast(0)
            Rect(0, top, src.width, top + targetH)
        }
        canvas.drawBitmap(src, srcRect, dest, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun ellipsizeText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var trimmed = text
        while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxWidth) {
            trimmed = trimmed.dropLast(1)
        }
        return if (trimmed.isEmpty()) text.take(1) else "$trimmed…"
    }
}
