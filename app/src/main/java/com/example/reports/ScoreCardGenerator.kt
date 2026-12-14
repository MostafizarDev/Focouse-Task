package com.example.reports

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.example.model.TaskStatus
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.paletteFor
import com.example.viewmodel.MainUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ScoreCardGenerator {

    suspend fun generateAndShareScoreCard(
        context: Context,
        state: MainUiState,
        strings: AppStrings
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val width = 1080
            val height = 1350
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val palette = paletteFor(state.settings.appThemeStyle)

            val bgStart = palette.canvas.toArgb()
            val bgEnd = palette.card.toArgb()
            val accentTeal = palette.tealPrimary.toArgb()
            val accentBlue = palette.blueSecondary.toArgb()
            val accentGreen = palette.emeraldSuccess.toArgb()
            val accentAmber = palette.amberWarning.toArgb()
            val textPrimary = palette.textPrimary.toArgb()
            val textSecondary = palette.textSecondary.toArgb()
            val outlineColor = palette.outline.toArgb()

            // Background Gradient
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    bgStart, bgEnd, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Outer Frame
            val cardRect = RectF(48f, 48f, width - 48f, height - 48f)
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = accentTeal
                alpha = 140
            }
            canvas.drawRoundRect(cardRect, 44f, 44f, framePaint)

            // Header Title
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 54f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("FOCUS MASTER", 96f, 150f, titlePaint)

            val dateStr = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(Date())
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 32f
            }
            canvas.drawText("${strings.scoreCardHeading} • $dateStr", 96f, 200f, subPaint)

            // Focus Score Circle
            val cx = width / 2f
            val cy = 470f
            val radius = 190f
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 34f
                color = outlineColor
            }
            canvas.drawCircle(cx, cy, radius, trackPaint)

            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 34f
                strokeCap = Paint.Cap.ROUND
                color = accentTeal
            }
            val scorePct = (state.focusScore.totalScore / 100f).coerceIn(0f, 1f)
            canvas.drawArc(
                RectF(cx - radius, cy - radius, cx + radius, cy + radius),
                -90f,
                scorePct * 360f,
                false,
                arcPaint
            )

            val scoreNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textPrimary
                textSize = 110f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("${state.focusScore.totalScore}", cx, cy + 24f, scoreNumPaint)

            val scoreCapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentTeal
                textSize = 32f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("/ 100", cx, cy + 78f, scoreCapPaint)

            // 4 Metrics Bento Boxes
            val doneTasks = state.tasks.count { it.status == TaskStatus.COMPLETED.name }
            val metrics = listOf(
                Triple(strings.doneLabel, "$doneTasks / ${state.tasks.size}", accentGreen),
                Triple(strings.focusToday, "${state.todayFocusMinutes}m", accentTeal),
                Triple(strings.socialUsage, "${state.todaySocialMinutes}m", accentAmber),
                Triple(strings.currentStreak, "${state.streakDays}d", accentBlue)
            )
            val boxW = 420f
            val boxH = 190f
            val startX = 96f
            val startY = 740f
            val gapX = 48f
            val gapY = 36f

            val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgStart
                alpha = 180
            }
            val boxBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            val metricValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 58f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val metricLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 30f
            }

            metrics.forEachIndexed { idx, (lbl, value, colorInt) ->
                val col = idx % 2
                val row = idx / 2
                val x = startX + col * (boxW + gapX)
                val y = startY + row * (boxH + gapY)
                val r = RectF(x, y, x + boxW, y + boxH)
                canvas.drawRoundRect(r, 28f, 28f, boxBgPaint)
                boxBorderPaint.color = colorInt
                boxBorderPaint.alpha = 160
                canvas.drawRoundRect(r, 28f, 28f, boxBorderPaint)

                metricValPaint.color = colorInt
                canvas.drawText(value, x + 32f, y + 92f, metricValPaint)
                canvas.drawText(lbl, x + 32f, y + 144f, metricLblPaint)
            }

            // Footer Badge
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = textSecondary
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("${state.settings.disciplineMode.title} • ${strings.scoreCardFooter}", cx, height - 105f, footerPaint)

            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val outFile = File(dir, "focus_score_card_${System.currentTimeMillis()}.png")
            outFile.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "FOCUS MASTER — ${state.focusScore.totalScore}/100")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, strings.shareScoreCardBtn).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }
}
