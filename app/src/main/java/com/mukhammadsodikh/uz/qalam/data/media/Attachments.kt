package com.mukhammadsodikh.uz.qalam.data.media

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.mukhammadsodikh.uz.qalam.core.config.AppConfig
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.domain.model.id
import java.io.File

fun Context.media(key: String): File {
    require(key.matches(Regex("[0-9a-fA-F-]{36}")))
    return File(File(filesDir, "sumori-media").apply { mkdirs() }, key)
}

fun importFile(c: Context, uri: Uri): Attachment {
    val cr = c.contentResolver
    val mime = cr.getType(uri) ?: "application/octet-stream"
    val name =
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: AppConfig.name(c)
    val key = id()
    val f = c.media(key)
    try {
        cr.openInputStream(uri)!!.use { input ->
            f.outputStream().use { output ->
                val buf = ByteArray(16384)
                var size = 0
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    size += n
                    require(size <= 12 * 1024 * 1024)
                    output.write(buf, 0, n)
                }
            }
        }
    } catch (e: Exception) {
        f.delete()
        throw e
    }
    return Attachment(key, name, mime)
}
