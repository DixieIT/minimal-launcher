package com.dixieit.minimallauncher.data

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.core.graphics.drawable.toBitmap

/** Converte l'icona originale (a colori) di un'app in bitmap. */
object IconRenderer {

    fun render(drawable: Drawable, sizePx: Int): Bitmap =
        drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
}
