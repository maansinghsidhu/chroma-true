package io.appfactory.chromatruelab.platform

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import io.appfactory.chromatruelab.domain.export.ExportSwatchItem
import java.io.File
import java.io.FileOutputStream

/**
 * Generates printable A4/Letter calibration swatch board PDFs offline using Android's PdfDocument.
 */
object PdfSwatchCardPrinter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    fun writeSwatchBoardPdf(
        context: Context,
        boardTitle: String,
        swatches: List<ExportSwatchItem>,
        fileName: String,
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        val document = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            drawBoardPage(page.canvas, boardTitle, swatches)
            document.finishPage(page)
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }
        } finally {
            runCatching { document.close() }
        }
        return outFile
    }

    internal fun drawBoardPage(
        canvas: Canvas,
        boardTitle: String,
        swatches: List<ExportSwatchItem>,
    ) {
        val bgPaint = Paint().apply { color = Color.rgb(247, 247, 245) }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(22, 22, 24)
                textSize = 22f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val subtitlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(77, 77, 82)
                textSize = 11f
                typeface = Typeface.MONOSPACE
            }

        val safeTitle = boardTitle.trim().ifBlank { "ChromaTrue Swatch Board" }.take(42)
        canvas.drawText(safeTitle, MARGIN, 52f, titlePaint)
        canvas.drawText(
            "ChromaTrue Calibrated Studio • ${swatches.size} specimen(s) • D65 Proofing Card",
            MARGIN,
            72f,
            subtitlePaint,
        )

        val cols = 3
        val gap = 14f
        val cardW = (PAGE_WIDTH - MARGIN * 2 - gap * (cols - 1)) / cols
        val cardH = 148f
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(198, 198, 193)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val labelPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(22, 22, 24)
                textSize = 11f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
        val monoPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 98, 254)
                textSize = 10f
                typeface = Typeface.MONOSPACE
            }

        swatches.take(12).forEachIndexed { idx, item ->
            val col = idx % cols
            val row = idx / cols
            val x = MARGIN + col * (cardW + gap)
            val y = 96f + row * (cardH + gap)
            val cardRect = RectF(x, y, x + cardW, y + cardH)
            canvas.drawRoundRect(cardRect, 10f, 10f, cardPaint)
            canvas.drawRoundRect(cardRect, 10f, 10f, borderPaint)

            fillPaint.color = item.argb
            val swatchRect = RectF(x + 8f, y + 8f, x + cardW - 8f, y + 92f)
            canvas.drawRoundRect(swatchRect, 6f, 6f, fillPaint)

            canvas.drawText(item.name.take(20), x + 10f, y + 110f, labelPaint)
            canvas.drawText(item.hex, x + 10f, y + 125f, monoPaint)
            val matchInfo =
                if (item.ralCode.isNotBlank()) {
                    "${item.ralCode} ΔE ${"%.1f".format(item.deltaE)}"
                } else {
                    item.lightingTag
                }
            canvas.drawText(matchInfo, x + 10f, y + 139f, subtitlePaint)
        }
    }
}
