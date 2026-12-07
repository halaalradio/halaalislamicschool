package com.halaalradio.app.screens

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.OutputStream

object HalaalRadioFileExporter {

    fun buildExportContent(
        homeSummary: String,
        nearbyMosquesSummary: String,
        aboutUsText: String = "Halaal Radio FM — Sagalee barnootaa, oduu, fi tajaajila hawaasaa.",
        contactUsText: String = "Nu qunnamaa: Halaal Radio FM"
    ): String {
        return buildString {
            appendLine("=== HOME ===")
            appendLine(homeSummary.trim())
            appendLine()
            appendLine("=== MASJIIDOOTA DHIHOO ===")
            appendLine(nearbyMosquesSummary.trim())
            appendLine()
            appendLine("=== WAA'EE KEENYA ===")
            appendLine(aboutUsText.trim())
            appendLine()
            appendLine("=== NU QUNNAMAA ===")
            appendLine(contactUsText.trim())
        }
    }

    fun exportTextFile(
        context: Context,
        fileName: String,
        content: String
    ): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/HalaalRadio"
                    )
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                resolver.openOutputStream(uri)?.use { out: OutputStream ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: return false
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "HalaalRadio"
                )
                if (!dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                outFile.writeText(content, Charsets.UTF_8)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
