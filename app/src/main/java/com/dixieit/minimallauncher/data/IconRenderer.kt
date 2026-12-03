package com.dixieit.minimallauncher.data

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap

/**
 * Converte l'icona di un'app in bitmap.
 * Su Android 13+ usa, se presente, il livello monocromatico dell'icona adattiva:
 * è una sagoma pulita che il ColorMatrix della UI rende bianca.
 */
object IconRenderer {

    fun render(drawable: Drawable, sizePx: Int): Pair<Bitmap, Boolean> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val monoIcon = AdaptiveIconDrawable(ColorDrawable(Color.TRANSPARENT), mono)
                return monoIcon.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888) to true
            }
        }
        return drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888) to false
    }
}
