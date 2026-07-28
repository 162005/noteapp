package com.hsyn.noteapp.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Bir gorsel adresini kucultulerek Compose gorseline cevirir.
 *
 * Neden hazir bir gorsel kutuphanesi (Coil vb.) yok: projede sadece tek bir
 * onizleme gerekiyordu ve denenen kutuphane Kotlin surum catismasi yaratti.
 * Bu kadarlik is icin 20 satir kod, bir bagimliliktan ucuz.
 *
 * Kucultme sart: telefon kameralari 12+ megapiksel fotograf uretir; bunu
 * oldugu gibi bellege almak uygulamayi cokertir (OutOfMemoryError).
 */
@Composable
fun rememberImageFromUri(uri: Uri?, maxSizePx: Int = 1280): ImageBitmap? {
    val context = LocalContext.current
    var image by remember(uri) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(uri) {
        image = if (uri == null) {
            null
        } else {
            // Cozme islemi agir; ana is parcacigini bloklamamak icin IO'ya alindi.
            withContext(Dispatchers.IO) { decodeDownsampled(context, uri, maxSizePx) }
        }
    }

    return image
}

/**
 * Gorseli iki asamada okur:
 *  1. Sadece boyutlarini ogrenir (inJustDecodeBounds) - bellek harcamaz.
 *  2. Hedef boyuta sigacak kucultme oranini hesaplayip oyle okur.
 */
private fun decodeDownsampled(context: Context, uri: Uri, maxSizePx: Int): ImageBitmap? =
    runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        // inSampleSize 2'nin katlari olmali; her katta boyut yariya iner.
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSizePx ||
            bounds.outHeight / sampleSize > maxSizePx
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
        }
    }.getOrNull()
