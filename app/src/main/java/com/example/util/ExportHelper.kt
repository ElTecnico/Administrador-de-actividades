package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import com.example.ui.state.PaymentExportRow
import java.io.File
import java.io.FileOutputStream

object ExportHelper {

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Reporte Pilates Saavedra", text))
    }

    fun openWhatsApp(context: Context, phone: String?, message: String): Boolean {
        val encoded = Uri.encode(message)
        val url = if (!phone.isNullOrBlank()) {
            "https://wa.me/$phone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrElse {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Enviar mensaje"))
                true
            }.getOrDefault(false)
        }
    }

    fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String
    ): Boolean {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportDir, fileName)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
            true
        }.getOrDefault(false)
    }

    fun generateAndSharePdf(
        context: Context,
        monthKey: String,
        studioName: String,
        rows: List<PaymentExportRow>,
        collected: Int,
        pending: Int,
        paidCount: Int,
        totalCount: Int
    ): Boolean {
        return runCatching {
            val doc = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 40f

            val titlePaint = Paint().apply {
                color = Color.parseColor("#064E3B")
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#475569")
                textSize = 11f
            }
            val headerPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 10f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#0F172A")
                textSize = 10f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 1f
            }

            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas = page.canvas
            var y = 48f

            canvas.drawText("$studioName · Reporte Mensual", margin, y, titlePaint)
            y += 18f
            canvas.drawText(
                "Período: ${StudioDomain.prettyMonth(monthKey)}   |   Al día: $paidCount/$totalCount   |   Recaudado: ${StudioDomain.formatARS(collected)}   |   Por cobrar: ${StudioDomain.formatARS(pending)}",
                margin,
                y,
                subPaint
            )
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 18f

            fun drawTableHeader() {
                canvas.drawText("Alumno", margin, y, headerPaint)
                canvas.drawText("Plan / Combo", margin + 150f, y, headerPaint)
                canvas.drawText("Cuota", margin + 375f, y, headerPaint)
                canvas.drawText("Estado", margin + 445f, y, headerPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 14f
            }

            drawTableHeader()

            for (row in rows) {
                if (y > pageHeight - 48f) {
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    y = 48f
                    drawTableHeader()
                }
                val statusColor = when (row.trafficCode) {
                    TrafficLightCode.GREEN -> Color.parseColor("#064E3B")
                    TrafficLightCode.YELLOW -> Color.parseColor("#92400E")
                    TrafficLightCode.RED -> Color.parseColor("#EF4444")
                    TrafficLightCode.PENDING_EARLY -> Color.parseColor("#475569")
                }
                val statusPaint = Paint(headerPaint).apply { color = statusColor }

                canvas.drawText(row.name.take(24), margin, y, bodyPaint)
                canvas.drawText(row.planLabel.take(36), margin + 150f, y, bodyPaint)
                canvas.drawText(StudioDomain.formatARS(row.amount), margin + 375f, y, bodyPaint)
                canvas.drawText(row.statusLabel, margin + 445f, y, statusPaint)
                y += 16f
            }

            doc.finishPage(page)

            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val pdfFile = File(exportDir, "reporte-pagos-$monthKey.pdf")
            FileOutputStream(pdfFile).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir o guardar PDF"))
            true
        }.getOrDefault(false)
    }
}
