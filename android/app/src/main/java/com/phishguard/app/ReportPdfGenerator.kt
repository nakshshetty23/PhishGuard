package com.phishguard.app

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.Date
import java.util.Locale

/**
 * Generates an A4 (595 x 842 pt) PDF security scan report using Android's built-in
 * [PdfDocument] and [StaticLayout] so long URLs and guidance wrap cleanly without clipping.
 */
object ReportPdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()
    private const val FOOTER_RESERVED = 44f

    private val COLOR_INK = Color.rgb(28, 27, 25)
    private val COLOR_PAPER = Color.rgb(244, 242, 236)
    private val COLOR_MUTED = Color.rgb(107, 103, 94)
    private val COLOR_BORDER = Color.argb(55, 28, 27, 25)
    private val COLOR_TRACK = Color.argb(24, 28, 27, 25)
    private val COLOR_SAFE = Color.rgb(47, 111, 79)
    private val COLOR_CAUTION = Color.rgb(201, 138, 30)
    private val COLOR_DANGER = Color.rgb(178, 58, 46)

    suspend fun writePdf(
        response: CheckResponse,
        outputStream: OutputStream,
        generatedAt: Date = Date(),
    ) = withContext(Dispatchers.IO) {
        val doc = buildDocument(response, generatedAt)
        try {
            doc.writeTo(outputStream)
            outputStream.flush()
        } finally {
            doc.close()
        }
    }

    fun buildDocument(response: CheckResponse, generatedAt: Date = Date()): PdfDocument {
        val doc = PdfDocument()
        val writer = PageWriter(doc)
        writer.startPage()

        drawHeaderBanner(writer, generatedAt)
        drawVerdictSummary(writer, response)
        drawTargetUrlBox(writer, response.url)

        val impersonated = response.impersonates?.trim()?.takeIf { it.isNotEmpty() }
        if (impersonated != null) {
            drawImpersonationAlert(writer, impersonated)
        }

        drawFactorsSection(writer, response)
        drawGuidanceSection(writer, response)

        writer.finishCurrentPage()
        return doc
    }

    private fun drawHeaderBanner(writer: PageWriter, generatedAt: Date) {
        val bannerHeight = 68f
        val rect = RectF(MARGIN, writer.y, PAGE_WIDTH - MARGIN, writer.y + bannerHeight)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_INK }
        writer.canvas.drawRoundRect(rect, 4f, 4f, bg)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PAPER
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }

        writer.canvas.drawText("PhishGuard Security Scan Report", MARGIN + 16f, writer.y + 28f, titlePaint)
        writer.canvas.drawText(
            "SCANNED ${ReportFileHelper.formatScanTimestamp(generatedAt)}",
            MARGIN + 16f,
            writer.y + 49f,
            datePaint,
        )
        writer.y += bannerHeight + 18f
    }

    private fun drawVerdictSummary(writer: PageWriter, response: CheckResponse) {
        val verdictLabel = ReportFileHelper.verdictDisplayLabel(response.verdict)
        val verdictColor = when (verdictLabel) {
            "SAFE" -> COLOR_SAFE
            "MALICIOUS" -> COLOR_DANGER
            else -> COLOR_CAUTION
        }

        val boxHeight = 64f
        writer.ensureSpace(boxHeight + 16f)
        val top = writer.y
        val box = RectF(MARGIN, top, PAGE_WIDTH - MARGIN, top + boxHeight)

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_BORDER
        }
        writer.canvas.drawRoundRect(box, 3f, 3f, cardBg)
        writer.canvas.drawRoundRect(box, 3f, 3f, cardBorder)

        // Left status accent stripe
        val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = verdictColor }
        writer.canvas.drawRect(MARGIN, top, MARGIN + 6f, top + boxHeight, stripe)

        // Verdict pill
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val pillTextWidth = pillTextPaint.measureText(verdictLabel)
        val pillRect = RectF(MARGIN + 18f, top + 16f, MARGIN + 18f + pillTextWidth + 24f, top + 46f)
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = verdictColor }
        writer.canvas.drawRoundRect(pillRect, 4f, 4f, pillBg)
        writer.canvas.drawText(verdictLabel, pillRect.left + 12f, pillRect.top + 20f, pillTextPaint)

        // Score, Tier, Latency columns
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        val col1X = pillRect.right + 24f
        val col2X = col1X + 98f
        val col3X = col2X + 148f

        writer.canvas.drawText("RISK SCORE", col1X, top + 24f, labelPaint)
        writer.canvas.drawText(ReportFileHelper.formatScorePercentage(response.score), col1X, top + 42f, valuePaint)

        writer.canvas.drawText("DETECTION TIER", col2X, top + 24f, labelPaint)
        writer.canvas.drawText(ReportFileHelper.sourceDisplayName(response.source), col2X, top + 42f, valuePaint)

        writer.canvas.drawText("LATENCY", col3X, top + 24f, labelPaint)
        writer.canvas.drawText(ReportFileHelper.formatLatencyMs(response.checkedMs), col3X, top + 42f, valuePaint)

        writer.y += boxHeight + 16f
    }

    private fun drawTargetUrlBox(writer: PageWriter, url: String) {
        drawSectionHeading(writer, "TARGET URL")
        val urlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val layout = createStaticLayout(url, urlPaint, CONTENT_WIDTH - 24)
        val boxHeight = layout.height + 20f
        writer.ensureSpace(boxHeight + 14f)

        val rect = RectF(MARGIN, writer.y, PAGE_WIDTH - MARGIN, writer.y + boxHeight)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_PAPER }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_BORDER
        }
        writer.canvas.drawRoundRect(rect, 3f, 3f, bg)
        writer.canvas.drawRoundRect(rect, 3f, 3f, border)

        writer.canvas.save()
        writer.canvas.translate(MARGIN + 12f, writer.y + 10f)
        layout.draw(writer.canvas)
        writer.canvas.restore()

        writer.y += boxHeight + 16f
    }

    private fun drawImpersonationAlert(writer: PageWriter, brand: String) {
        val brandName = brand.replaceFirstChar { it.titlecase(Locale.US) }
        val alertText = "Brand Impersonation Alert: This URL appears to imitate $brandName without matching its official domain."
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DANGER
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val layout = createStaticLayout(alertText, textPaint, CONTENT_WIDTH - 24)
        val boxHeight = layout.height + 20f
        writer.ensureSpace(boxHeight + 14f)

        val rect = RectF(MARGIN, writer.y, PAGE_WIDTH - MARGIN, writer.y + boxHeight)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(18, 178, 58, 46) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_DANGER
        }
        writer.canvas.drawRoundRect(rect, 3f, 3f, bg)
        writer.canvas.drawRoundRect(rect, 3f, 3f, border)

        writer.canvas.save()
        writer.canvas.translate(MARGIN + 12f, writer.y + 10f)
        layout.draw(writer.canvas)
        writer.canvas.restore()

        writer.y += boxHeight + 16f
    }

    private fun drawFactorsSection(writer: PageWriter, response: CheckResponse) {
        val factors = response.factors.orEmpty()
        val isSafe = response.verdict.equals("safe", ignoreCase = true)
        val heading = if (isSafe && factors.isNotEmpty()) {
            "MINOR SIGNALS CONSIDERED (SHAP)"
        } else {
            "TOP SHAP RISK FACTORS"
        }
        drawSectionHeading(writer, heading)

        if (factors.isEmpty()) {
            val note = when (response.source.lowercase(Locale.US)) {
                "allowlist" -> "Resolved early via the Trusted Allowlist tier — ML scoring and SHAP explainability were not required."
                "blocklist" -> "Resolved early via the Threat-Feed Blocklist tier — ML scoring and SHAP explainability were not required."
                else -> "No individual risk factors crossed the reporting threshold for this URL."
            }
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            }
            val layout = createStaticLayout(note, notePaint, CONTENT_WIDTH)
            writer.ensureSpace(layout.height + 16f)
            writer.canvas.save()
            writer.canvas.translate(MARGIN, writer.y)
            layout.draw(writer.canvas)
            writer.canvas.restore()
            writer.y += layout.height + 16f
            return
        }

        val barColor = when {
            isSafe -> COLOR_MUTED
            response.verdict.equals("malicious", ignoreCase = true) -> COLOR_DANGER
            else -> COLOR_CAUTION
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val weightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_TRACK }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = barColor }

        for (factor in factors) {
            val weightText = String.format(Locale.US, "%.2f", factor.weight.coerceIn(0.0, 1.0))
            val weightWidth = weightPaint.measureText(weightText) + 12f
            val labelLayout = createStaticLayout(
                factor.label,
                labelPaint,
                (CONTENT_WIDTH - weightWidth).toInt().coerceAtLeast(120),
            )
            val rowHeight = labelLayout.height + 16f
            writer.ensureSpace(rowHeight + 6f)

            writer.canvas.save()
            writer.canvas.translate(MARGIN, writer.y)
            labelLayout.draw(writer.canvas)
            writer.canvas.restore()

            writer.canvas.drawText(
                weightText,
                PAGE_WIDTH - MARGIN - weightPaint.measureText(weightText),
                writer.y + 11f,
                weightPaint,
            )

            val barTop = writer.y + labelLayout.height + 4f
            val barBottom = barTop + 6f
            val trackRect = RectF(MARGIN, barTop, PAGE_WIDTH - MARGIN, barBottom)
            writer.canvas.drawRoundRect(trackRect, 2f, 2f, trackPaint)

            val fillWidth = (CONTENT_WIDTH * factor.weight.toFloat().coerceIn(0f, 1f)).coerceAtLeast(3f)
            val fillRect = RectF(MARGIN, barTop, MARGIN + fillWidth, barBottom)
            writer.canvas.drawRoundRect(fillRect, 2f, 2f, fillPaint)

            writer.y = barBottom + 10f
        }
        writer.y += 6f
    }

    private fun drawGuidanceSection(writer: PageWriter, response: CheckResponse) {
        drawSectionHeading(writer, "RECOMMENDED GUIDANCE")
        val guidance = response.guidance?.trim()?.takeIf { it.isNotEmpty() }
            ?: ReportFileHelper.defaultGuidance(response.verdict)

        val guidancePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val layout = createStaticLayout(guidance, guidancePaint, CONTENT_WIDTH - 24)
        val boxHeight = layout.height + 20f
        writer.ensureSpace(boxHeight + 12f)

        val rect = RectF(MARGIN, writer.y, PAGE_WIDTH - MARGIN, writer.y + boxHeight)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_BORDER
        }
        writer.canvas.drawRoundRect(rect, 3f, 3f, bg)
        writer.canvas.drawRoundRect(rect, 3f, 3f, border)

        writer.canvas.save()
        writer.canvas.translate(MARGIN + 12f, writer.y + 10f)
        layout.draw(writer.canvas)
        writer.canvas.restore()

        writer.y += boxHeight + 14f
    }

    private fun drawSectionHeading(writer: PageWriter, title: String) {
        writer.ensureSpace(22f)
        val headingPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9.5f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        writer.canvas.drawText(title, MARGIN, writer.y + 10f, headingPaint)
        writer.y += 16f
    }

    private fun createStaticLayout(text: CharSequence, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1.1f)
            .setIncludePad(false)
            .build()

    private class PageWriter(private val doc: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
        var y: Float = MARGIN

        fun startPage() {
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = doc.startPage(info)
            canvas = currentPage!!.canvas
            y = MARGIN
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - FOOTER_RESERVED) {
                finishCurrentPage()
                startPage()
            }
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            drawFooter(page.canvas, pageNumber)
            doc.finishPage(page)
            currentPage = null
        }

        private fun drawFooter(c: Canvas, pageNum: Int) {
            val footerTop = PAGE_HEIGHT - 30f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_BORDER
                strokeWidth = 0.8f
            }
            c.drawLine(MARGIN, footerTop - 8f, PAGE_WIDTH - MARGIN, footerTop - 8f, linePaint)

            val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_MUTED
                textSize = 8f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            c.drawText(
                "PhishGuard Pipeline: Allowlist -> Threat-Feed Blocklist -> LightGBM + SHAP",
                MARGIN,
                footerTop + 4f,
                footerPaint,
            )
            val pageText = "Page $pageNum"
            c.drawText(
                pageText,
                PAGE_WIDTH - MARGIN - footerPaint.measureText(pageText),
                footerTop + 4f,
                footerPaint,
            )
        }
    }
}
