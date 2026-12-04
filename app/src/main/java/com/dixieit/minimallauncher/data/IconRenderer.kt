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
 *
 * Su Android 13+ prova a usare il livello monocromatico dell'icona adattiva (la sagoma
 * delle "icone a tema"), che la UI disegna chiara su un tassello scuro arrotondato.
 * Alcuni produttori (es. Samsung) forniscono livelli monocromatici "pieni" che
 * diventerebbero un riquadro uniforme: in quel caso si ripiega sull'icona a colori.
 */
object IconRenderer {

    /** Oltre questa frazione di pixel opachi il livello non è una sagoma ma un riquadro pieno. */
    private const val MAX_MONO_COVERAGE = 0.55f

    fun render(drawable: Drawable, sizePx: Int): Pair<Bitmap, Boolean> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            val mono = drawable.monochrome
            if (mono != null) {
                val bitmap = AdaptiveIconDrawable(ColorDrawable(Color.TRANSPARENT), mono)
                    .toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                if (opaqueCoverage(bitmap) <= MAX_MONO_COVERAGE) return bitmap to true
            }
        }
        return drawable.toBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888) to false
    }

    private fun opaqueCoverage(bitmap: Bitmap): Float {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val opaque = pixels.count { (it ushr 24) > 128 }
        return opaque.toFloat() / pixels.size
    }
}
