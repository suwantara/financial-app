package id.pribadi.keuanganv2.report

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal enum class ReportFormat(val extension: String, val mime: String) {
    CSV("csv", "text/csv"),
    EXCEL("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("pdf", "application/pdf"),
}

internal fun writeReport(format: ReportFormat, output: OutputStream, rows: List<List<String>>) {
    when (format) {
        ReportFormat.CSV -> {
            val writer = output.bufferedWriter(Charsets.UTF_8)
            writer.write("\uFEFF")
            rows.forEach { row ->
                writer.write(row.joinToString(";") { cell ->
                    // Spreadsheet apps can interpret cell text as a formula.
                    val safe = if (cell.trimStart().firstOrNull() in listOf('=', '+', '-', '@') &&
                        cell.toLongOrNull() == null) "'$cell" else cell
                    "\""+ safe.replace("\"", "\"\"") + "\""
                })
                writer.write("\r\n")
            }
            writer.flush()
        }
        ReportFormat.EXCEL -> writeSpreadsheet(output, rows)
        ReportFormat.PDF -> writePdf(output, rows)
    }
}

private fun writeSpreadsheet(output: OutputStream, rows: List<List<String>>) {
    val main = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    val packageRelationships = "http://schemas.openxmlformats.org/package/2006/relationships"
    val officeRelationships = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    ZipOutputStream(output).use { zip ->
        fun entry(name: String, contents: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(contents.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        entry(
            "[Content_Types].xml",
            """<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
            <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
            <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
            <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>""",
        )
        entry(
            "_rels/.rels",
            """<Relationships xmlns="$packageRelationships"><Relationship Id="rId1" Type="$officeRelationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""",
        )
        entry(
            "xl/workbook.xml",
            """<workbook xmlns="$main" xmlns:r="$officeRelationships"><sheets><sheet name="Transaksi" sheetId="1" r:id="rId1"/></sheets></workbook>""",
        )
        entry(
            "xl/_rels/workbook.xml.rels",
            """<Relationships xmlns="$packageRelationships"><Relationship Id="rId1" Type="$officeRelationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>""",
        )
        zip.putNextEntry(ZipEntry("xl/worksheets/sheet1.xml"))
        val writer = zip.bufferedWriter(Charsets.UTF_8)
        writer.write("""<worksheet xmlns="$main"><sheetData>""")
        rows.forEachIndexed { index, row ->
            val number = index + 1
            writer.write("""<row r="$number">""")
            row.forEachIndexed { column, cell ->
                val coordinate = "${'A' + column}$number"
                val wholeNumber = if (column == 4 || column == 8) cell.toLongOrNull() else null
                if (wholeNumber != null && wholeNumber in -999_999_999_999_999L..999_999_999_999_999L) {
                    writer.write("""<c r="$coordinate"><v>$wholeNumber</v></c>""")
                } else {
                    writer.write("""<c r="$coordinate" t="inlineStr"><is><t xml:space="preserve">${escapeXml(cell)}</t></is></c>""")
                }
            }
            writer.write("</row>")
        }
        writer.write("</sheetData></worksheet>")
        writer.flush()
        zip.closeEntry()
    }
}

private fun escapeXml(value: String): String = value.filter { it == '\n' || it == '\t' || it == '\r' || it >= ' ' }
    .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

private fun writePdf(output: OutputStream, rows: List<List<String>>) {
    val document = PdfDocument()
    try {
        val width = 595
        val height = 842
        val margin = 32f
        val body = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11f
        }
        val title = TextPaint(body).apply {
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }
        var pageNumber = 0
        fun newPage(): PdfDocument.Page {
            pageNumber += 1
            return document.startPage(PdfDocument.PageInfo.Builder(width, height, pageNumber).create()).also {
                it.canvas.drawText("Kendali · Laporan transaksi", margin, 48f, title)
                it.canvas.drawText(pageNumber.toString(), width - margin, height - 24f, body)
            }
        }
        var page = newPage()
        var y = 75f
        rows.drop(1).forEach { row ->
            val content = "${row[0]} · ${row[1]} · ${row[3]} · ${row[4]} IDR"
            val detail = listOf(row[2], row[6], row[7], row[5], row.getOrElse(9) { "" })
                .filter(String::isNotBlank).joinToString(" · ")
            val record = if (detail.isEmpty()) content else "$content\n$detail"
            val layout = StaticLayout.Builder.obtain(record, 0, record.length, body, width - 2 * margin.toInt())
                .setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            for (line in 0 until layout.lineCount) {
                val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                if (y + lineHeight > height - 42f) {
                    document.finishPage(page)
                    page = newPage()
                    y = 75f
                }
                page.canvas.drawText(
                    record.substring(layout.getLineStart(line), layout.getLineEnd(line)).trimEnd(),
                    margin, y + lineHeight - 3f, body,
                )
                y += lineHeight
            }
            y += 8f
        }
        document.finishPage(page)
        document.writeTo(output)
    } finally {
        document.close()
    }
}
