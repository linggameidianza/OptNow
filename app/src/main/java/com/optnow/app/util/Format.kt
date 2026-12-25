package com.optnow.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val english: Locale = Locale.ENGLISH

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var v = bytes / 1024.0
    var i = 0
    while (v >= 1024 && i < units.size - 1) {
        v /= 1024
        i++
    }
    val pattern = if (v >= 100) "%.0f %s" else "%.1f %s"
    return String.format(english, pattern, v, units[i])
}

fun formatCount(n: Int): String = String.format(english, "%,d", n)

/** "1 file", "2 files". */
fun countOf(n: Int, noun: String): String = "${formatCount(n)} $noun${if (n == 1) "" else "s"}"

fun formatDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", english).format(Date(millis))

fun formatDateTime(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", english).format(Date(millis))

fun openFile(context: Context, path: String) {
    val file = File(path)
    try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mime = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase()) ?: "*/*"
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(
            Intent.createChooser(view, "Open with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app can open this file", Toast.LENGTH_SHORT).show()
    } catch (e: IllegalArgumentException) {
        Toast.makeText(context, "This file can't be opened", Toast.LENGTH_SHORT).show()
    }
}
