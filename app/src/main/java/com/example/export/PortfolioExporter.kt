package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.RateFormatters
import com.example.data.model.RateSyncStatus
import com.example.ui.viewmodel.PortfolioSummaryUi
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PortfolioExporter {

    fun defaultFileName(extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "RateToRate_Portfolio_$stamp.$extension"
    }

    fun writeCsv(
        outputStream: OutputStream,
        summary: PortfolioSummaryUi,
        syncStatus: RateSyncStatus
    ) {
        val nowFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val sb = StringBuilder()

        sb.appendLine("# Rate to Rate Global - FX Treasury Portfolio Export")
        sb.appendLine("# Generated:,$nowFormatted")
        sb.appendLine("# Base Currency:,${summary.baseCurrency.code} (${summary.baseCurrency.name})")
        sb.appendLine("# Rate Source:,\"${syncStatus.providerName} (${syncStatus.lastSyncedFormatted})\"")
        sb.appendLine("# Total Portfolio Value:,${RateFormatters.formatAmount(summary.totalValue).replace(",", "")} ${summary.baseCurrency.code}")
        sb.appendLine()
        sb.appendLine(
            "Currency Code,Currency Name,Region,Amount Held,Unit Rate to ${summary.baseCurrency.code},Value in ${summary.baseCurrency.code},Portfolio Weight (%),Notes"
        )

        summary.holdings.forEach { h ->
            val weightPct = String.format(Locale.US, "%.2f", h.shareFraction * 100f)
            val safeName = escapeCsv(h.currency.name)
            val safeRegion = escapeCsv(h.currency.region)
            val safeNote = escapeCsv(h.note)
            sb.appendLine(
                listOf(
                    h.currency.code,
                    safeName,
                    safeRegion,
                    String.format(Locale.US, "%.6f", h.holdingAmount),
                    String.format(Locale.US, "%.6f", h.unitRateToBase),
                    String.format(Locale.US, "%.4f", h.valueInBase),
                    weightPct,
                    safeNote
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine(
            "TOTAL,${summary.holdings.size} Positions,,,,${String.format(Locale.US, "%.4f", summary.totalValue)},100.00,Developed by tech with gowelo (twg)"
        )

        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(sb.toString())
        }
    }

    fun writePdf(
        outputStream: OutputStream,
        summary: PortfolioSummaryUi,
        syncStatus: RateSyncStatus
    ) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val doc = PdfDocument()

        val headerBgPaint = Paint().apply {
            color = Color.parseColor("#0B1528")
            style = Paint.Style.FILL
        }
        val accentPaint = Paint().apply {
            color = Color.parseColor("#10B981")
            style = Paint.Style.FILL
        }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subTitlePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 9.5f
            isAntiAlias = true
        }
        val cardPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
            style = Paint.Style.FILL
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val valueLargePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isAntiAlias = true
        }
        val tableHeaderPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            style = Paint.Style.FILL
        }
        val tableHeaderText = Paint().apply {
            color = Color.WHITE
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val rowStripePaint = Paint().apply {
            color = Color.parseColor("#F8FAFC")
            style = Paint.Style.FILL
        }
        val rowTextPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            isAntiAlias = true
        }
        val rowNotePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 8f
            isAntiAlias = true
        }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val footerPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
            isAntiAlias = true
        }

        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val rowsPerPage = 24
        val chunks = if (summary.holdings.isEmpty()) listOf(emptyList()) else summary.holdings.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIdx, pageRows ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            // Header Banner
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, headerBgPaint)
            canvas.drawRect(0f, 88f, pageWidth.toFloat(), 92f, accentPaint)
            canvas.drawText("Rate to Rate Global — FX Portfolio Statement", margin, 38f, titlePaint)
            canvas.drawText(
                "Generated: $generatedAt   •   Feed: ${syncStatus.providerName} (${syncStatus.lastSyncedFormatted})",
                margin,
                58f,
                subTitlePaint
            )
            canvas.drawText(
                "Base Valuation Currency: ${summary.baseCurrency.code} (${summary.baseCurrency.name})",
                margin,
                74f,
                subTitlePaint
            )

            var y = 114f
            if (pageIdx == 0) {
                // Summary Valuation Box
                canvas.drawRoundRect(margin, y, pageWidth - margin, y + 58f, 8f, 8f, cardPaint)
                canvas.drawText(
                    "TOTAL AGGREGATED VALUE (${summary.baseCurrency.code})   •   ${summary.holdings.size} POSITIONS",
                    margin + 14f,
                    y + 20f,
                    labelPaint
                )
                canvas.drawText(
                    "${summary.baseCurrency.symbol} ${RateFormatters.formatAmount(summary.totalValue)} ${summary.baseCurrency.code}",
                    margin + 14f,
                    y + 44f,
                    valueLargePaint
                )
                y += 76f
            }

            // Table Header
            val tableRight = pageWidth - margin
            canvas.drawRect(margin, y, tableRight, y + 24f, tableHeaderPaint)
            val colCcy = margin + 8f
            val colAmount = margin + 62f
            val colRate = margin + 170f
            val colValue = margin + 275f
            val colWeight = margin + 390f
            val colNotes = margin + 448f

            canvas.drawText("CCY", colCcy, y + 15f, tableHeaderText)
            canvas.drawText("AMOUNT HELD", colAmount, y + 15f, tableHeaderText)
            canvas.drawText("SPOT RATE", colRate, y + 15f, tableHeaderText)
            canvas.drawText("VALUE (${summary.baseCurrency.code})", colValue, y + 15f, tableHeaderText)
            canvas.drawText("WEIGHT", colWeight, y + 15f, tableHeaderText)
            canvas.drawText("NOTES", colNotes, y + 15f, tableHeaderText)
            y += 24f

            if (pageRows.isEmpty()) {
                canvas.drawText("No currency holdings recorded in portfolio.", margin + 10f, y + 24f, rowNotePaint)
            } else {
                pageRows.forEachIndexed { idx, h ->
                    if (idx % 2 == 1) {
                        canvas.drawRect(margin, y, tableRight, y + 24f, rowStripePaint)
                    }
                    val textY = y + 15.5f
                    canvas.drawText(h.currency.code, colCcy, textY, rowTextPaint)
                    canvas.drawText(RateFormatters.formatAmount(h.holdingAmount), colAmount, textY, rowTextPaint)
                    canvas.drawText(RateFormatters.formatRate(h.unitRateToBase), colRate, textY, rowTextPaint)
                    canvas.drawText(RateFormatters.formatAmount(h.valueInBase), colValue, textY, rowTextPaint)
                    canvas.drawText(
                        "${String.format(Locale.US, "%.1f", h.shareFraction * 100f)}%",
                        colWeight,
                        textY,
                        rowTextPaint
                    )
                    val noteTruncated = h.note.ifBlank { h.currency.name }.take(14)
                    canvas.drawText(noteTruncated, colNotes, textY, rowNotePaint)

                    canvas.drawLine(margin, y + 24f, tableRight, y + 24f, borderPaint)
                    y += 24f
                }
            }

            // Footer
            canvas.drawText(
                "Rate to Rate Global • Developed by tech with gowelo (twg)   |   Page ${pageIdx + 1} of ${chunks.size}",
                margin,
                pageHeight - 24f,
                footerPaint
            )

            doc.finishPage(page)
        }

        doc.writeTo(outputStream)
        doc.close()
    }

    fun sharePortfolioReport(
        context: Context,
        summary: PortfolioSummaryUi,
        syncStatus: RateSyncStatus,
        isPdf: Boolean
    ) {
        val ext = if (isPdf) "pdf" else "csv"
        val mime = if (isPdf) "application/pdf" else "text/csv"
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, defaultFileName(ext))

        FileOutputStream(file).use { out ->
            if (isPdf) {
                writePdf(out, summary, syncStatus)
            } else {
                writeCsv(out, summary, syncStatus)
            }
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Rate to Rate Global Portfolio Report (${summary.baseCurrency.code})"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "Attached is my Rate to Rate Global currency portfolio statement valued at ${summary.baseCurrency.symbol} ${RateFormatters.formatAmount(summary.totalValue)} ${summary.baseCurrency.code}."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Portfolio ${ext.uppercase()}"))
    }

    private fun escapeCsv(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
