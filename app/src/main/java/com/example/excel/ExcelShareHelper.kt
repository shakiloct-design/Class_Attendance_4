package com.example.excel

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.R
import com.example.util.CalendarUtils
import java.io.File

object ExcelShareHelper {

    fun getExportFile(context: Context, fileName: String): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, fileName)
    }

    fun buildShareChooserIntent(
        context: Context,
        excelFile: File,
        siteName: String,
        month: Int,
        year: Int
    ): Intent {
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, excelFile)
        val monthName = CalendarUtils.monthName(month)
        val shareText = context.getString(
            R.string.export_share_text,
            siteName,
            monthName,
            year,
            excelFile.name
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = ExcelGenerator.MIME_TYPE_XLSX
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, excelFile.name)
            putExtra(Intent.EXTRA_TEXT, shareText)
            clipData = ClipData.newRawUri(excelFile.name, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooserTitle = context.getString(R.string.export_share_chooser_title)
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
