package com.farmbook.app.data.reports

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.farmbook.app.BuildConfig
import com.farmbook.app.R
import com.farmbook.app.domain.model.ReportDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class FarmReportExporter @Inject constructor(@ApplicationContext private val context: Context) {

    private data class PdfPaints(
        val title: TextPaint,
        val subtitle: TextPaint,
        val header: TextPaint,
        val cell: TextPaint
    )

    private fun buildPaints(): PdfPaints {
        val regularFont = ResourcesCompat.getFont(context, R.font.hind_siliguri_regular)
            ?: ResourcesCompat.getFont(context, R.font.noto_sans_bengali)
            ?: Typeface.DEFAULT
        val boldFont = ResourcesCompat.getFont(context, R.font.hind_siliguri_bold)
            ?: ResourcesCompat.getFont(context, R.font.anek_bangla)
            ?: regularFont

        return PdfPaints(
            title = textPaint(size = 15f, color = Color.BLACK, face = boldFont),
            subtitle = textPaint(size = 10f, color = Color.DKGRAY, face = regularFont),
            header = textPaint(size = 9.5f, color = Color.BLACK, face = boldFont),
            cell = textPaint(size = 9f, color = Color.BLACK, face = regularFont)
        )
    }

    private fun textPaint(size: Float, color: Int, face: Typeface): TextPaint = TextPaint().apply {
        this.color = color
        this.textSize = size
        this.typeface = face
        isAntiAlias = true
        isSubpixelText = true
    }

    suspend fun exportPdf(document: ReportDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "farmbook_${document.template.name.lowercase()}_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        val paints = buildPaints()
        var pageNum = 1
        var rowIndex = 0
        do {
            rowIndex = drawPdfPage(pdf, document, paints, pageNum, rowIndex)
            pageNum++
        } while (rowIndex < document.rows.size)
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        file
    }

    private fun drawPdfPage(
        pdf: PdfDocument,
        document: ReportDocument,
        paints: PdfPaints,
        pageNum: Int,
        startRow: Int
    ): Int {
        val isWide = document.headers.size >= 6
        val pageWidth = if (isWide) 842 else 595
        val pageHeight = if (isWide) 595 else 842
        val margin = 32f
        val contentWidth = (pageWidth - margin * 2f).toInt().coerceAtLeast(100)
        val colCount = document.headers.size.coerceAtLeast(1)
        val colWidthPx = ((pageWidth - margin * 2f) / colCount).toInt().coerceAtLeast(40)
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        val canvas = page.canvas
        var y = 36f
        if (pageNum == 1) {
            y += drawWrappedText(canvas, document.title, margin, y, contentWidth, paints.title, maxLines = 2) + 4f
            y += drawWrappedText(canvas, document.subtitle, margin, y, contentWidth, paints.subtitle, maxLines = 2) + 2f
            document.fxRateNote?.let { rate ->
                y += drawWrappedText(canvas, rate, margin, y, contentWidth, paints.subtitle, maxLines = 2) + 4f
            }
            y += 6f
        }
        val headerHeight = drawTableRow(canvas, document.headers, margin, y, colWidthPx, paints.header)
        y += headerHeight + 8f

        var rowIndex = startRow
        while (rowIndex < document.rows.size && y < pageHeight - 72f) {
            val rowH = drawTableRow(canvas, document.rows[rowIndex], margin, y, colWidthPx, paints.cell)
            y += rowH + 6f
            rowIndex++
        }
        var activePage = page
        var activeCanvas = canvas
        var activePageNum = pageNum
        if (rowIndex >= document.rows.size && document.summaryLines.isNotEmpty()) {
            y += 8f
            for (summary in document.summaryLines) {
                if (y > pageHeight - 56f) {
                    pdf.finishPage(activePage)
                    activePageNum++
                    activePage = pdf.startPage(
                        PdfDocument.PageInfo.Builder(pageWidth, pageHeight, activePageNum).create()
                    )
                    activeCanvas = activePage.canvas
                    y = 36f
                }
                y += drawWrappedText(
                    activeCanvas,
                    summary,
                    margin,
                    y,
                    contentWidth,
                    paints.header,
                    maxLines = 3
                ) + 4f
            }
        }
        pdf.finishPage(activePage)
        return rowIndex
    }

    private fun drawTableRow(
        canvas: Canvas,
        cells: List<String>,
        startX: Float,
        y: Float,
        colWidthPx: Int,
        paint: TextPaint
    ): Float {
        var maxH = 0f
        val cellWidth = (colWidthPx - 6).coerceAtLeast(24)
        cells.forEachIndexed { colIdx, text ->
            val h = drawWrappedText(
                canvas = canvas,
                text = text,
                x = startX + colIdx * colWidthPx,
                y = y,
                widthPx = cellWidth,
                paint = paint,
                maxLines = 3
            )
            maxH = max(maxH, h)
        }
        return maxH
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        widthPx: Int,
        paint: TextPaint,
        maxLines: Int
    ): Float {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
        return layout.height.toFloat()
    }

    suspend fun exportCsv(document: ReportDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "farmbook_${document.template.name.lowercase()}_${System.currentTimeMillis()}.csv")
        val content = buildString {
            append('\uFEFF')
            appendCsvRow(listOf(document.title, document.subtitle))
            document.fxRateNote?.let { appendCsvRow(listOf(it)) }
            appendCsvRow(document.headers)
            document.rows.forEach { appendCsvRow(it) }
            if (document.summaryLines.isNotEmpty()) {
                appendLine()
                document.summaryLines.forEach { appendCsvRow(listOf(it)) }
            }
        }
        file.writeText(content, Charsets.UTF_8)
        file
    }

    fun shareUri(file: File): Uri =
        FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)

    fun buildShareIntent(file: File, mimeType: String, chooserTitle: String): Intent {
        val uri = shareUri(file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, chooserTitle)
    }

    private fun StringBuilder.appendCsvRow(cells: List<String>) {
        appendLine(
            cells.joinToString(",") { cell ->
                val escaped = cell.replace("\"", "\"\"")
                "\"$escaped\""
            }
        )
    }
}
