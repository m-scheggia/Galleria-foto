package it.locale.galleria

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import it.locale.galleria.ui.ExternalRequest
import it.locale.galleria.ui.GalleryRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val external = intent
            ?.takeIf { it.action == Intent.ACTION_VIEW }
            ?.data
            ?.let { ExternalRequest(it, intent.type) }
        setContent {
            GalleryRoot(external = external, onFinish = { finish() })
        }
    }
}
