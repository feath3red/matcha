package com.feath3red.matcha

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.feath3red.matcha.ui.MatchaApp
import com.feath3red.matcha.ui.MatchaTheme
import java.util.Locale

/** Applies the language chosen in MaTcha, which can differ from the phone's. */
fun localized(context: Context, settings: Settings): Context {
    val language = settings[Keys.language]
    if (language == "system") return context
    val configuration = Configuration(context.resources.configuration)
    configuration.setLocale(Locale.forLanguageTag(language))
    return context.createConfigurationContext(configuration)
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(localized(base, Settings.open(base)))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings.open(this)
        setContent {
            MatchaTheme(settings) {
                MatchaApp(settings, onLanguageChanged = ::recreate)
            }
        }
    }
}
