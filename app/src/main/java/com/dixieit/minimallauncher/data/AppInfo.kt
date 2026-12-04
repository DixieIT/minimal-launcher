package com.dixieit.minimallauncher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import java.text.Normalizer

/** Voce della barra laterale che mostra i preferiti. */
const val STAR = "☆"

/** Gruppo usato per le app il cui nome non inizia con una lettera. */
const val OTHER = "#"

@Immutable
data class AppInfo(
    val label: String,
    val component: ComponentName,
    val user: UserHandle,
    val icon: ImageBitmap,
    /** true se [icon] è la sagoma monocromatica (icone a tema), da disegnare chiara su fondo scuro. */
    val isMonochromeLayer: Boolean,
) {
    /** Etichetta normalizzata (minuscola, senza accenti) usata dalla ricerca. */
    val searchKey: String = normalize(label)

    /** Chiave stabile, usata per i preferiti e come key delle liste. */
    val key: String = "${component.flattenToString()}|${user.hashCode()}"

    /** Lettera iniziale normalizzata (À → A), oppure "#". */
    val initial: String = initialOf(label)

    companion object {
        fun normalize(text: String): String =
            Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
                .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }

        fun initialOf(label: String): String {
            val first = label.trim().firstOrNull() ?: return OTHER
            val base = Normalizer.normalize(first.toString(), Normalizer.Form.NFD)
                .firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
                ?: first
            return if (base.isLetter()) base.uppercaseChar().toString() else OTHER
        }
    }
}
