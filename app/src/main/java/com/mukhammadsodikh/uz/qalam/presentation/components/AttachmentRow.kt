package com.mukhammadsodikh.uz.qalam.presentation.components

import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.*
import androidx.core.content.FileProvider
import com.mukhammadsodikh.uz.qalam.core.design.Glyph
import com.mukhammadsodikh.uz.qalam.core.design.mid
import com.mukhammadsodikh.uz.qalam.core.design.purple
import com.mukhammadsodikh.uz.qalam.data.media.media
import com.mukhammadsodikh.uz.qalam.domain.model.Attachment
import com.mukhammadsodikh.uz.qalam.presentation.Ui
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun Ui.viewFile(file: Attachment) {
    runCatching {
            val uri = FileProvider.getUriForFile(a, a.packageName + ".files", a.media(file.key))
            a.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, file.mime)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        }
        .onFailure { b.notice = "error" }
}

@Composable
fun Ui.AttachmentRow(file: Attachment, remove: (() -> Unit)? = null) {
    val image by
        produceState<ImageBitmap?>(initialValue = null, file.key) {
            if (file.mime.startsWith("image/"))
                value =
                    withContext(Dispatchers.IO) {
                        runCatching {
                                val path = a.media(file.key).path
                                val opt =
                                    android.graphics.BitmapFactory.Options().apply {
                                        inJustDecodeBounds = true
                                    }
                                android.graphics.BitmapFactory.decodeFile(path, opt)
                                opt.inJustDecodeBounds = false
                                while (
                                    maxOf(opt.outWidth, opt.outHeight) / opt.inSampleSize > 900
                                ) opt.inSampleSize *= 2
                                android.graphics.BitmapFactory.decodeFile(path, opt)
                                    ?.asImageBitmap()
                            }
                            .getOrNull()
                    }
        }
    Column(
        press(Modifier.fillMaxWidth().clip(mid)) { viewFile(file) }.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        image?.let {
            Image(
                it,
                null,
                Modifier.fillMaxWidth().heightIn(max = 230.dp).clip(mid),
                contentScale = ContentScale.Crop,
            )
        }
        Line {
            Badge(if (file.mime.startsWith("audio/")) "audiolines" else "paperclip", purple)
            Tx(file.name, 14, true, m = Modifier.weight(1f), lines = 2)
            if (remove != null) Round("x", "remove", action = remove)
            else Glyph("chevronright", sub, 18)
        }
    }
}
