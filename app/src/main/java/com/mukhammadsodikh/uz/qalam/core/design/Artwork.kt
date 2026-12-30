package com.mukhammadsodikh.uz.qalam.core.design

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.*
import com.mukhammadsodikh.uz.qalam.R

private val decodeLock = Any()
private val covers = android.util.LruCache<Int, ImageBitmap>(3)

fun coverArt(context: Context, id: Int): ImageBitmap =
    synchronized(decodeLock) {
        covers.get(id)
            ?: android.graphics.BitmapFactory.decodeResource(context.resources, id)
                .asImageBitmap()
                .also {
                    it.prepareToDraw()
                    covers.put(id, it)
                }
    }

@Composable
fun Art(which: Int, mod: Modifier) {
    val context = LocalContext.current
    val resource =
        when (which) {
            1,
            2,
            3 -> R.drawable.journal
            4,
            5 -> R.drawable.paper
            else -> R.drawable.day
        }
    var image by remember(resource) { mutableStateOf(covers.get(resource)) }
    val img = image
    if (img == null) {
        LaunchedEffect(resource) {
            image =
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    coverArt(context.applicationContext, resource)
                }
        }
        Spacer(mod.background(if (which == 3) ink else noteColors[0]))
        return
    }
    val count =
        when (which) {
            1,
            2,
            3 -> 3
            4,
            5 -> 2
            else -> 1
        }
    val start =
        when (which) {
            2,
            5 -> 1
            3 -> 2
            else -> 0
        }
    val painter =
        remember(img, which) {
            BitmapPainter(
                img,
                IntOffset(0, img.height / count * start + 3),
                IntSize(img.width, img.height / count - 6),
            )
        }
    Image(
        painter,
        null,
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) mod.scale(-1f, 1f) else mod,
        contentScale = ContentScale.Crop,
    )
}
