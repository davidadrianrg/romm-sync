package es.davidadrianrg.atril

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import es.davidadrianrg.atril.data.local.SettingsDataStore
import es.davidadrianrg.atril.ui.navigation.AtrilApp
import es.davidadrianrg.atril.ui.theme.AtrilTheme
import es.davidadrianrg.atril.util.LocaleController
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Idioma guardado ("" = sistema) antes de componer la primera pantalla.
        val languageTag = runBlocking {
            SettingsDataStore(applicationContext).getLanguageBlocking()
        }
        LocaleController.apply(languageTag)

        setContent {
            val revision by LocaleController.revision.collectAsState()
            key(revision) {
                AtrilTheme {
                    AtrilApp()
                }
            }
        }
    }
}
