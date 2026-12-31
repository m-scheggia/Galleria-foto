package it.locale.galleria.ui.editor

import android.net.Uri
import androidx.compose.runtime.Composable
import it.locale.galleria.data.MediaItem
import it.locale.galleria.ui.editor.photo.PhotoEditor
import it.locale.galleria.ui.editor.video.VideoEditor

/**
 * Editor integrato: foto (ritaglio, raddrizzamento, regolazioni, filtri, disegno) e
 * video (tagli multipli, ritaglio dei bordi, audio, rotazione, fotogrammi).
 * Le modifiche non toccano mai l'originale finché non si sceglie di sovrascriverlo.
 */
@Composable
fun MediaEditor(item: MediaItem, onClose: () -> Unit, onSaved: (Uri?) -> Unit, onError: (String) -> Unit) {
    EditorTheme {
        if (item.isVideo) {
            VideoEditor(item, onClose, onSaved, onError)
        } else {
            PhotoEditor(item, onClose, onSaved, onError)
        }
    }
}
