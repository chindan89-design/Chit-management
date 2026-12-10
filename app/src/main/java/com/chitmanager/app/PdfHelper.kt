package com.chitmanager.app

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

object PdfHelper {
    fun shareReceiptPdf(context: Context, entry: CollectionEntry) {
        val lines = listOf(
            "CHIT MANAGER - PAYMENT RECEIPT",
            "------------------------------------",
            "Receipt No : ${entry.receiptNo}",
            "Date       : ${entry.date}",
            "Member     : ${entry.memberName}",
            "Chit Group : ${entry.chitName}",
            "Installment: Month ${entry.monthNo}",
            "Pay Mode   : ${entry.mode}",
            "------------------------------------",
            "AMOUNT PAID: ₹${entry.amount.toInt()}"
        )
        createAndShare(context, "${entry.receiptNo}.pdf", lines, 320, 360)
    }

    fun shareReportPdf(context: Context, title: String, lines: List<String>) {
        val allLines = listOf(title, "============================================") + lines
        createAndShare(context, "ChitReport_${System.currentTimeMillis()}.pdf", allLines, 595, 842)
    }

    private fun createAndShare(context: Context, fileName: String, lines: List<String>, w: Int, h: Int) {
        val pdf = PdfDocument()
        val page = pdf.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val canvas = page.canvas
        val paint = Paint().apply { textSize = 12f }

        var y = 35f
        lines.forEachIndexed { idx, line ->
            paint.isFakeBoldText = (idx == 0 || line.startsWith("AMOUNT") || line.startsWith("TOTAL"))
            canvas.drawText(line, 24f, y, paint)
            y += 20f
        }
        pdf.finishPage(page)

        val file = File(context.cacheDir, fileName)
        pdf.writeTo(FileOutputStream(file))
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF"))
    }
}
