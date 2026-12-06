package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.max

data class ExportReportPayload(
    val title: String,
    val periodLabel: String,
    val totalCredit: Double,
    val totalDebit: Double,
    val netBalance: Double,
    val transactions: List<TransactionEntity>,
    val fileBaseName: String
)

object ReportExporter {

    private const val PDF_MIME = "application/pdf"
    private const val XLSX_MIME =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    private fun exportsDir(context: Context): File {
        return File(context.cacheDir, "exports").apply { mkdirs() }
    }

    fun exportPdf(context: Context, payload: ExportReportPayload): File {
        val file = File(exportsDir(context), "${payload.fileBaseName}.pdf")
        val pageWidth = 595
        val pageHeight = 842
        val margin = 28f
        val contentWidth = pageWidth - (margin * 2f)

        val document = PdfDocument()

        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0D6E52")
        }
        val creditBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#ECFDF5")
        }
        val debitBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FEF2F2")
        }
        val netBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EFF6FF")
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
        }
        val altRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            strokeWidth = 0.8f
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D1FAE5")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val summaryLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val creditValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val debitValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B91C1C")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val netValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val cellCreditPaint = TextPaint(cellPaint).apply {
            color = Color.parseColor("#047857")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val cellDebitPaint = TextPaint(cellPaint).apply {
            color = Color.parseColor("#B91C1C")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }

        // Columns arranged visually right-to-left (index 0 is rightmost)
        val colWidths = floatArrayOf(60f, 36f, 68f, 127f, 70f, 84f, 94f)
        val colTitles = arrayOf(
            "التاريخ",
            "القسم",
            "المبلغ",
            "البيان والتفاصيل",
            "التصنيف",
            "الشخص / الجهة",
            "ملاحظات"
        )
        // Compute left X coordinates from right edge (pageWidth - margin) moving leftward
        val colLefts = FloatArray(colWidths.size)
        var cursorRight = pageWidth - margin
        for (i in colWidths.indices) {
            cursorRight -= colWidths[i]
            colLefts[i] = cursorRight
        }

        var pageNumber = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = document.startPage(pageInfo)
        var canvas = page.canvas

        fun drawBannerAndSummary(c: Canvas): Float {
            var y = margin
            val bannerRect = RectF(margin, y, pageWidth - margin, y + 66f)
            c.drawRoundRect(bannerRect, 10f, 10f, bannerPaint)

            drawRtlText(
                canvas = c,
                text = "مصروفات براڤو — ${payload.title}",
                paint = titlePaint,
                left = margin + 14f,
                top = y + 12f,
                width = contentWidth - 28f
            )
            drawRtlText(
                canvas = c,
                text = "الفترة: ${payload.periodLabel}   |   عدد العمليات: ${payload.transactions.size}",
                paint = subtitlePaint,
                left = margin + 14f,
                top = y + 38f,
                width = contentWidth - 28f
            )
            y += 78f

            // Three summary cards (RTL: Credit right, Debit middle, Net left)
            val gap = 10f
            val boxW = (contentWidth - (gap * 2f)) / 3f
            val boxH = 52f
            val rightBoxLeft = pageWidth - margin - boxW
            val midBoxLeft = rightBoxLeft - gap - boxW
            val leftBoxLeft = midBoxLeft - gap - boxW

            c.drawRoundRect(RectF(rightBoxLeft, y, rightBoxLeft + boxW, y + boxH), 8f, 8f, creditBgPaint)
            drawRtlText(c, "إجمالي له", summaryLabelPaint, rightBoxLeft + 10f, y + 8f, boxW - 20f)
            drawRtlText(
                c,
                DateUtils.formatAmount(payload.totalCredit),
                creditValuePaint,
                rightBoxLeft + 10f,
                y + 26f,
                boxW - 20f
            )

            c.drawRoundRect(RectF(midBoxLeft, y, midBoxLeft + boxW, y + boxH), 8f, 8f, debitBgPaint)
            drawRtlText(c, "إجمالي عليه", summaryLabelPaint, midBoxLeft + 10f, y + 8f, boxW - 20f)
            drawRtlText(
                c,
                DateUtils.formatAmount(payload.totalDebit),
                debitValuePaint,
                midBoxLeft + 10f,
                y + 26f,
                boxW - 20f
            )

            c.drawRoundRect(RectF(leftBoxLeft, y, leftBoxLeft + boxW, y + boxH), 8f, 8f, netBgPaint)
            drawRtlText(c, "صافي الرصيد", summaryLabelPaint, leftBoxLeft + 10f, y + 8f, boxW - 20f)
            drawRtlText(
                c,
                DateUtils.formatAmount(payload.netBalance),
                netValuePaint,
                leftBoxLeft + 10f,
                y + 26f,
                boxW - 20f
            )

            return y + boxH + 14f
        }

        fun drawTableHeader(c: Canvas, startY: Float): Float {
            val headerH = 26f
            c.drawRoundRect(
                RectF(margin, startY, pageWidth - margin, startY + headerH),
                5f,
                5f,
                tableHeaderPaint
            )
            for (i in colTitles.indices) {
                drawRtlText(
                    canvas = c,
                    text = colTitles[i],
                    paint = headerCellPaint,
                    left = colLefts[i] + 4f,
                    top = startY + 6f,
                    width = colWidths[i] - 8f
                )
            }
            return startY + headerH
        }

        fun drawFooter(c: Canvas, pageNum: Int) {
            drawRtlText(
                canvas = c,
                text = "تاريخ الإنشاء: ${DateUtils.formatDate(System.currentTimeMillis())}   •   صفحة $pageNum",
                paint = footerPaint,
                left = margin,
                top = pageHeight - 24f,
                width = contentWidth
            )
        }

        var currentY = drawBannerAndSummary(canvas)
        currentY = drawTableHeader(canvas, currentY)

        if (payload.transactions.isEmpty()) {
            drawRtlText(
                canvas = canvas,
                text = "لا توجد عمليات مسجلة في هذه الفترة.",
                paint = cellPaint,
                left = margin,
                top = currentY + 18f,
                width = contentWidth
            )
        } else {
            payload.transactions.forEachIndexed { index, tx ->
                val values = arrayOf(
                    DateUtils.formatDate(tx.dateMillis),
                    if (tx.type == TransactionType.CREDIT) "له" else "عليه",
                    DateUtils.formatAmount(tx.amount),
                    tx.description.ifBlank { "-" },
                    tx.category.ifBlank { "-" },
                    tx.partyName.ifBlank { "-" },
                    tx.notes.ifBlank { "-" }
                )

                val layouts = Array(values.size) { colIdx ->
                    val paintForCell = when (colIdx) {
                        1, 2 -> if (tx.type == TransactionType.CREDIT) cellCreditPaint else cellDebitPaint
                        else -> cellPaint
                    }
                    buildRtlLayout(
                        text = values[colIdx],
                        paint = paintForCell,
                        width = max(12f, colWidths[colIdx] - 8f).toInt()
                    )
                }

                val maxLayoutHeight = layouts.maxOf { it.height.toFloat() }
                val rowHeight = max(24f, maxLayoutHeight + 10f)

                if (currentY + rowHeight > pageHeight - 36f) {
                    drawFooter(canvas, pageNumber)
                    document.finishPage(page)

                    pageNumber += 1
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas

                    currentY = margin
                    currentY = drawTableHeader(canvas, currentY)
                }

                if (index % 2 == 1) {
                    canvas.drawRect(
                        margin,
                        currentY,
                        pageWidth - margin,
                        currentY + rowHeight,
                        altRowPaint
                    )
                }

                for (colIdx in layouts.indices) {
                    canvas.save()
                    canvas.translate(colLefts[colIdx] + 4f, currentY + 5f)
                    layouts[colIdx].draw(canvas)
                    canvas.restore()
                }

                currentY += rowHeight
                canvas.drawLine(margin, currentY, pageWidth - margin, currentY, dividerPaint)
            }
        }

        drawFooter(canvas, pageNumber)
        document.finishPage(page)

        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }

    fun exportExcel(context: Context, payload: ExportReportPayload): File {
        val file = File(exportsDir(context), "${payload.fileBaseName}.xlsx")

        val sheetXml = buildWorksheetXml(payload)
        ZipOutputStream(BufferedOutputStream(FileOutputStream(file))).use { zos ->
            writeZipEntry(zos, "[Content_Types].xml", CONTENT_TYPES_XML)
            writeZipEntry(zos, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zos, "xl/workbook.xml", WORKBOOK_XML)
            writeZipEntry(zos, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS_XML)
            writeZipEntry(zos, "xl/styles.xml", STYLES_XML)
            writeZipEntry(zos, "xl/worksheets/sheet1.xml", sheetXml)
        }
        return file
    }

    fun sharePdf(context: Context, file: File) {
        shareFile(context, file, PDF_MIME, "مشاركة تقرير PDF")
    }

    fun shareExcel(context: Context, file: File) {
        shareFile(context, file, XLSX_MIME, "مشاركة ملف Excel")
    }

    private fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildRtlLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.05f)
            .setIncludePad(false)
            .build()
    }

    private fun drawRtlText(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        left: Float,
        top: Float,
        width: Float
    ) {
        val layout = buildRtlLayout(text, paint, max(10f, width).toInt())
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun writeZipEntry(zos: ZipOutputStream, path: String, content: String) {
        zos.putNextEntry(ZipEntry(path))
        zos.write(content.toByteArray(StandardCharsets.UTF_8))
        zos.closeEntry()
    }

    private fun buildWorksheetXml(payload: ExportReportPayload): String {
        val sb = StringBuilder(4096)
        sb.append(
            """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetViews>
    <sheetView tabSelected="1" rightToLeft="1" workbookViewId="0"/>
  </sheetViews>
  <sheetFormatPr defaultRowHeight="20"/>
  <cols>
    <col min="1" max="1" width="14" customWidth="1"/>
    <col min="2" max="2" width="10" customWidth="1"/>
    <col min="3" max="3" width="16" customWidth="1"/>
    <col min="4" max="4" width="28" customWidth="1"/>
    <col min="5" max="5" width="18" customWidth="1"/>
    <col min="6" max="6" width="22" customWidth="1"/>
    <col min="7" max="7" width="30" customWidth="1"/>
  </cols>
  <sheetData>
"""
        )

        var row = 1
        // Row 1: Title
        sb.append("""    <row r="$row" ht="26" customHeight="1">""")
        sb.append(inlineStringCell(0, row, "مصروفات براڤو — ${payload.title}", styleId = 2))
        sb.append("</row>\n")
        row++

        // Row 2: Period
        sb.append("""    <row r="$row">""")
        sb.append(inlineStringCell(0, row, "الفترة: ${payload.periodLabel}", styleId = 6))
        sb.append(inlineStringCell(2, row, "عدد العمليات: ${payload.transactions.size}", styleId = 6))
        sb.append("</row>\n")
        row++

        // Row 3: Summary Totals
        sb.append("""    <row r="$row">""")
        sb.append(inlineStringCell(0, row, "إجمالي له", styleId = 6))
        sb.append(numericCell(1, row, payload.totalCredit, styleId = 4))
        sb.append(inlineStringCell(2, row, "إجمالي عليه", styleId = 6))
        sb.append(numericCell(3, row, payload.totalDebit, styleId = 5))
        sb.append(inlineStringCell(4, row, "صافي الرصيد", styleId = 6))
        sb.append(numericCell(5, row, payload.netBalance, styleId = 3))
        sb.append("</row>\n")
        row += 2 // Blank row before table

        // Table Header
        val headers = listOf(
            "التاريخ",
            "القسم",
            "المبلغ",
            "البيان والتفاصيل",
            "التصنيف",
            "اسم الشخص أو الجهة",
            "ملاحظات"
        )
        sb.append("""    <row r="$row" ht="24" customHeight="1">""")
        headers.forEachIndexed { colIndex, header ->
            sb.append(inlineStringCell(colIndex, row, header, styleId = 1))
        }
        sb.append("</row>\n")
        row++

        // Data Rows
        payload.transactions.forEach { tx ->
            val typeLabel = if (tx.type == TransactionType.CREDIT) "له" else "عليه"
            val amountStyle = if (tx.type == TransactionType.CREDIT) 4 else 5
            sb.append("""    <row r="$row">""")
            sb.append(inlineStringCell(0, row, DateUtils.formatDate(tx.dateMillis), styleId = 0))
            sb.append(inlineStringCell(1, row, typeLabel, styleId = 0))
            sb.append(numericCell(2, row, tx.amount, styleId = amountStyle))
            sb.append(inlineStringCell(3, row, tx.description, styleId = 0))
            sb.append(inlineStringCell(4, row, tx.category, styleId = 0))
            sb.append(inlineStringCell(5, row, tx.partyName, styleId = 0))
            sb.append(inlineStringCell(6, row, tx.notes, styleId = 0))
            sb.append("</row>\n")
            row++
        }

        sb.append(
            """  </sheetData>
</worksheet>
"""
        )
        return sb.toString()
    }

    private fun cellRef(colIndex: Int, rowIndex: Int): String {
        val colChar = ('A'.code + colIndex).toChar()
        return "$colChar$rowIndex"
    }

    private fun inlineStringCell(
        colIndex: Int,
        rowIndex: Int,
        value: String,
        styleId: Int
    ): String {
        val escaped = escapeXml(value)
        return """<c r="${cellRef(colIndex, rowIndex)}" s="$styleId" t="inlineStr"><is><t>$escaped</t></is></c>"""
    }

    private fun numericCell(
        colIndex: Int,
        rowIndex: Int,
        value: Double,
        styleId: Int
    ): String {
        val formatted = String.format(Locale.US, "%.2f", value)
        return """<c r="${cellRef(colIndex, rowIndex)}" s="$styleId" t="n"><v>$formatted</v></c>"""
    }

    private fun escapeXml(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    val code = ch.code
                    if (code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString()
    }

    private const val CONTENT_TYPES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>
"""

    private const val ROOT_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>
"""

    private const val WORKBOOK_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="التقرير" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>
"""

    private const val WORKBOOK_RELS_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>
"""

    private const val STYLES_XML =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <numFmts count="1">
    <numFmt numFmtId="164" formatCode="#,##0.00"/>
  </numFmts>
  <fonts count="5">
    <font><sz val="11"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
    <font><b/><sz val="14"/><color rgb="FF0D6E52"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FF047857"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FFB91C1C"/><name val="Arial"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0D6E52"/></patternFill></fill>
  </fills>
  <borders count="2">
    <border><left/><right/><top/><bottom/><diagonal/></border>
    <border>
      <left style="thin"><color rgb="FFD1D5DB"/></left>
      <right style="thin"><color rgb="FFD1D5DB"/></right>
      <top style="thin"><color rgb="FFD1D5DB"/></top>
      <bottom style="thin"><color rgb="FFD1D5DB"/></bottom>
    </border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="7">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="1" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" applyFont="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
    <xf numFmtId="164" fontId="0" fillId="0" borderId="1" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="3" fillId="0" borderId="1" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="164" fontId="4" fillId="0" borderId="1" applyNumberFormat="1" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center"/></xf>
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
  </cellXfs>
</styleSheet>
"""
}
