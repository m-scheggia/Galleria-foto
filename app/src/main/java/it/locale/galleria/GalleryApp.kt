package it.locale.galleria

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import it.locale.galleria.data.AppSettings
import it.locale.galleria.data.HideStore
import it.locale.galleria.data.MediaRepository
import it.locale.galleria.data.PrivateArea
import it.locale.galleria.data.SamsungTrash
import it.locale.galleria.data.SmartIndex
import it.locale.galleria.data.SubjectCutter
import it.locale.galleria.data.TextReader
import it.locale.galleria.data.ThumbFetcher
import it.locale.galleria.data.ThumbKeyer
import okio.Path.Companion.toOkioPath
import java.io.File

class GalleryApp : Application(), SingletonImageLoader.Factory {

    lateinit var settings: AppSettings
        private set
    lateinit var repository: MediaRepository
        private set
    lateinit var samsungTrash: SamsungTrash
        private set
    lateinit var smartIndex: SmartIndex
        private set

    val subjectCutter by lazy { SubjectCutter(this) }
    val textReader by lazy { TextReader(this) }
    val privateArea by lazy { PrivateArea(this) }

    /** Alla prima richiesta: HideProvider può servirlo prima ancora di [onCreate]. */
    val hideStore by lazy { HideStore(this) }

    override fun onCreate() {
        super.onCreate()
        settings = AppSettings(this)
        samsungTrash = SamsungTrash(this)
        repository = MediaRepository(this, samsungTrash)
        smartIndex = SmartIndex(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                // Miniature dalla cache di sistema di MediaStore: velocissime e condivise col sistema.
                add(ThumbFetcher.Factory())
                add(ThumbKeyer())
                add(AnimatedImageDecoder.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.35)
                    .build()
            }
            // Nessun contenuto di rete: su disco vanno solo le miniature con i colori corretti (ThumbFetcher).
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "miniature").toOkioPath())
                    .maxSizeBytes(150L * 1024 * 1024)
                    .build()
            }
            .crossfade(false)
            .build()
}
