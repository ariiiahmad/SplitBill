package com.ariiiahmad.splitbill.export

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.ariiiahmad.splitbill.domain.BillResult
import java.io.File

object Sharing {
    private const val WHATSAPP = "com.whatsapp"
    private const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    /** Kirim teks ke WhatsApp; jika tidak terpasang, tampilkan pilihan aplikasi lain. */
    fun shareToWhatsApp(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent(send).setPackage(WHATSAPP).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            context.startActivity(Intent.createChooser(send, "Bagikan").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareExcel(context: Context, title: String, result: BillResult) =
        shareSheets(context, title, XlsxWriter.sheetsFor(result))

    fun shareSheets(context: Context, title: String, sheets: List<Sheet>) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val safe = title.ifBlank { "tagihan" }.replace(Regex("[^A-Za-z0-9_-]+"), "_").trim('_').ifBlank { "tagihan" }
        val file = File(dir, "splitbill_$safe.xlsx")
        file.outputStream().use { XlsxWriter.write(sheets, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = XLSX_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Ekspor Excel").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
