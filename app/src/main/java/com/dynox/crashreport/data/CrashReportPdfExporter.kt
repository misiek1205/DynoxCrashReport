package com.dynox.crashreport.data

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.dynox.crashreport.domain.CollisionSketchState
import com.dynox.crashreport.domain.CrashReportPdfContent
import com.dynox.crashreport.domain.CrashStatementDraft
import com.dynox.crashreport.domain.RoadPreset
import com.dynox.crashreport.domain.SketchCar
import java.io.File
import java.io.FileOutputStream

object CrashReportPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 34f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val FOOTER_RESERVED = 40f

    fun exportPdf(
        context: Context,
        draft: CrashStatementDraft,
        sketch: CollisionSketchState,
    ): Result<File> = runCatching {
        val content = CrashReportPdfContent.build(draft)
        val doc = PdfDocument()
        try {
            val headerPaint = Paint().apply { color = Color.rgb(4, 120, 87) }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 15.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(209, 250, 229)
                textSize = 9f
            }
            val metaBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
            val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(4, 120, 87)
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 9.2f
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 0.8f
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(100, 116, 139)
                textSize = 8f
            }
            val pages = mutableListOf<PdfDocument.Page>()
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            var canvas = page.canvas
            var y = 0f

            fun newPage() {
                doc.finishPage(page)
                pages.add(page)
                page = doc.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pages.size + 1).create(),
                )
                canvas = page.canvas
                y = MARGIN
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_HEIGHT - FOOTER_RESERVED) {
                    newPage()
                }
            }

            fun drawWrapped(text: String, paint: TextPaint, width: Float): Float {
                val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, width.toInt())
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(2f, 1f)
                    .build()
                ensureSpace(layout.height.toFloat() + 6f)
                canvas.save()
                canvas.translate(MARGIN, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height.toFloat() + 4f
                return layout.height.toFloat()
            }

            // Header banner
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 74f, headerPaint)
            canvas.drawText(content.title, MARGIN, 34f, titlePaint)
            canvas.drawText(content.subtitle, MARGIN, 54f, subPaint)
            y = 86f

            // Meta strip
            canvas.drawRoundRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 26f, 6f, 6f, metaBgPaint)
            canvas.drawText(content.headerMeta, MARGIN + 8f, y + 16.5f, bodyPaint)
            y += 38f

            // Sections 1–3
            for (section in content.sections) {
                ensureSpace(44f)
                canvas.drawText(section.title, MARGIN, y + 10f, sectionTitlePaint)
                y += 16f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
                y += 7f
                for (line in section.lines) {
                    drawWrapped(line, bodyPaint, CONTENT_WIDTH)
                }
                y += 8f
            }

            // Section 4: Admission of fault
            val admPaint = TextPaint(bodyPaint).apply {
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            ensureSpace(58f)
            canvas.drawText(content.admissionTitle, MARGIN, y + 10f, sectionTitlePaint)
            y += 16f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, linePaint)
            y += 7f
            drawWrapped(content.admissionText, admPaint, CONTENT_WIDTH)
            y += 8f

            // Section 5: Embedded vector collision sketch
            val sketchH = 148f
            ensureSpace(sketchH + 34f)
            canvas.drawText(content.sketchTitle, MARGIN, y + 10f, sectionTitlePaint)
            y += 16f
            drawSketchOnPdf(canvas, RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + sketchH), sketch)
            y += sketchH + 18f

            // Signatures
            ensureSpace(72f)
            val sigW = (CONTENT_WIDTH - 36f) * 0.5f
            val sigLineY = y + 36f
            canvas.drawLine(MARGIN, sigLineY, MARGIN + sigW, sigLineY, linePaint)
            canvas.drawText(content.signatureA, MARGIN, sigLineY + 13f, footerPaint)
            val sigBX = MARGIN + sigW + 36f
            canvas.drawLine(sigBX, sigLineY, sigBX + sigW, sigLineY, linePaint)
            canvas.drawText(content.signatureB, sigBX, sigLineY + 13f, footerPaint)

            // Footer page marker (simple & accurate on last + single page)
            val totalPages = pages.size + 1
            canvas.drawText(
                "${content.footerPrefix}  ·  Strona $totalPages / $totalPages",
                MARGIN,
                PAGE_HEIGHT - 16f,
                footerPaint,
            )
            doc.finishPage(page)

            val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(exportsDir, content.fileName)
            FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
            outFile
        } finally {
            doc.close()
        }
    }

    private fun drawSketchOnPdf(canvas: Canvas, rect: RectF, sketch: CollisionSketchState) {
        val bgPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val borderPaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val roadPaint = Paint().apply { color = Color.rgb(226, 232, 240) }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
        canvas.save()
        canvas.clipRect(rect)

        val w = rect.width()
        val h = rect.height()
        val cx = rect.centerX()
        val cy = rect.centerY()

        when (sketch.road) {
            RoadPreset.STRAIGHT -> {
                val rTop = cy - h * 0.24f
                val rBot = cy + h * 0.24f
                canvas.drawRect(rect.left, rTop, rect.right, rBot, roadPaint)
                canvas.drawLine(rect.left, cy, rect.right, cy, dashPaint)
            }
            RoadPreset.CROSSROADS -> {
                canvas.drawRect(rect.left, cy - h * 0.22f, rect.right, cy + h * 0.22f, roadPaint)
                canvas.drawRect(cx - w * 0.16f, rect.top, cx + w * 0.16f, rect.bottom, roadPaint)
                canvas.drawLine(rect.left, cy, rect.right, cy, dashPaint)
                canvas.drawLine(cx, rect.top, cx, rect.bottom, dashPaint)
            }
            RoadPreset.ROUNDABOUT -> {
                val outer = minOf(w, h) * 0.42f
                val inner = minOf(w, h) * 0.18f
                canvas.drawCircle(cx, cy, outer, roadPaint)
                canvas.drawRect(rect.left, cy - h * 0.14f, rect.right, cy + h * 0.14f, roadPaint)
                canvas.drawCircle(cx, cy, inner, bgPaint)
                canvas.drawCircle(cx, cy, inner, borderPaint)
            }
            RoadPreset.PARKING -> {
                canvas.drawRect(rect.left, rect.top + 8f, rect.right, rect.bottom - 8f, roadPaint)
                for (i in 1..4) {
                    val x = rect.left + (w / 5f) * i
                    canvas.drawLine(x, rect.top + 8f, x, cy - 16f, borderPaint)
                    canvas.drawLine(x, cy + 16f, x, rect.bottom - 8f, borderPaint)
                }
            }
        }

        // Freehand strokes
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 38, 38)
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (stroke in sketch.strokes) {
            if (stroke.size < 2) continue
            val path = Path()
            path.moveTo(rect.left + stroke[0].x * w, rect.top + stroke[0].y * h)
            for (i in 1 until stroke.size) {
                path.lineTo(rect.left + stroke[i].x * w, rect.top + stroke[i].y * h)
            }
            canvas.drawPath(path, strokePaint)
        }

        drawPdfCar(canvas, rect, sketch.carA, "A", Color.rgb(220, 38, 38))
        drawPdfCar(canvas, rect, sketch.carB, "B", Color.rgb(4, 120, 87))
        canvas.restore()
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)
    }

    private fun drawPdfCar(canvas: Canvas, rect: RectF, car: SketchCar, label: String, color: Int) {
        val px = rect.left + car.x * rect.width()
        val py = rect.top + car.y * rect.height()
        val carPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            textSize = 11f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.save()
        canvas.translate(px, py)
        canvas.rotate(car.angleDeg)
        canvas.drawRoundRect(-22f, -12f, 22f, 12f, 5f, 5f, carPaint)
        val ty = -(textPaint.descent() + textPaint.ascent()) * 0.5f
        canvas.drawText(label, 0f, ty, textPaint)
        canvas.restore()
    }

    fun openPdf(context: Context, file: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun sharePdf(context: Context, file: File, chooserTitle: String): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
