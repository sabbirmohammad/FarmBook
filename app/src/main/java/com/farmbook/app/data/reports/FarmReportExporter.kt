package com.farmbook.app.data.reports

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.farmbook.app.BuildConfig
import com.farmbook.app.domain.model.ReportDocument
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class FarmReportExporter @Inject constructor(@ApplicationContext private val context: Context) {

    private data class PdfPaints(
        val title: Paint = Paint().apply {
            color = Color.BLACK
            textSize = 15f
            isFakeBoldText = true
        },
        val subtitle: Paint = Paint().apply {
            color = Color.DKGRAY
            textSize = 10f
        },
        val header: Paint = Paint().apply {
            color = Color.BLACK
            textSize = 9.5f
            isFakeBoldText = true
        },
        val cell: Paint = Paint().apply {
            color = Color.BLACK
            textSize = 9f
        }
    )

    suspend fun exportPdf(document: ReportDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "farmbook_${document.template.name.lowercase()}_${System.currentTimeMillis()}.pdf")
        val pdf = PdfDocument()
        val paints = PdfPaints()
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
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val colWidth = (pageWidth - margin * 2f) / document.headers.size.coerceAtLeast(1)
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        val canvas = page.canvas
        var y = 44f
        if (pageNum == 1) {
            canvas.drawText(document.title, margin, y, paints.title)
            y += 16f
            canvas.drawText(document.subtitle, margin, y, paints.subtitle)
            y += 20f
        }
        document.headers.forEachIndexed { colIdx, head ->
            canvas.drawText(head.take(18), margin + colIdx * colWidth, y, paints.header)
        }
        y += 20f
        var rowIndex = startRow
        while (rowIndex < document.rows.size && y < pageHeight - 70f) {
            document.rows[rowIndex].forEachIndexed { colIdx, cell ->
                canvas.drawText(cell.take(18), margin + colIdx * colWidth, y, paints.cell)
            }
            y += 20f
            rowIndex++
        }
        if (rowIndex >= document.rows.size) {
            y += 10f
            document.summaryLines.takeWhile { y < pageHeight - 36f }.forEach { summary ->
                canvas.drawText(summary, margin, y, paints.header)
                y += 16f
            }
        }
        pdf.finishPage(page)
        return rowIndex
    }

    suspend fun exportCsv(document: ReportDocument): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "reports").apply { mkdirs() }
        val file = File(dir, "farmbook_${document.template.name.lowercase()}_${System.currentTimeMillis()}.csv")
        val content = buildString {
            append('\uFEFF')
            appendCsvRow(listOf(document.title, document.subtitle))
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
