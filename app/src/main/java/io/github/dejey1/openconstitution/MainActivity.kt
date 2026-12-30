package io.github.dejey1.openconstitution

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import io.github.dejey1.openconstitution.library.Library
import io.github.dejey1.openconstitution.ui.OpenTheme
import io.github.dejey1.openconstitution.ui.ReaderApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val library = Library.load { assets.open("library/$it") }
        val settings = ReaderSettings(getSharedPreferences("reader", MODE_PRIVATE))
        setContent {
            OpenTheme(settings.appearance) { dark ->
                LaunchedEffect(dark) {
                    val status = if (dark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.rgb(21, 51, 76))
                    }
                    // Keep the system's own contrast scrim behind three-button navigation.
                    enableEdgeToEdge(statusBarStyle = status)
                }
                ReaderApp(library, settings)
            }
        }
    }
}
