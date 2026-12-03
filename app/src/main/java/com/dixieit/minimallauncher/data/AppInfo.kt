package com.dixieit.minimallauncher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import java.text.Normalizer

/** Simbolo della vista preferiti nella barra laterale. */
const val STAR = "☆"

/** Gruppo usato per le app il cui nome non inizia con una lettera. */
const val OTHER = "#"

@Immutable
data class AppInfo(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    /** true se l'icona è già un livello monocromatico (icone a tema Android 13+). */
    val isMonochromeLayer: Boolean,
) {
    /** Chiave stabile, usata per i preferiti e come key delle liste. */
    val key: String = "${component.flattenToString()}|${user.hashCode()}"

    /** Lettera iniziale normalizzata (À → A), oppure "#". */
    val initial: String = initialOf(label)

    companion object {
        fun initialOf(label: String): String {
            val first = label.trim().firstOrNull() ?: return OTHER
            val base = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
                .firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
                ?: first
            return if (base.isLetter()) base.uppercaseChar().toString() else OTHER
        }
    }
}
