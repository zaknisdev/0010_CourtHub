package com.zaknis.courthub

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaknis.courthub.navigation.AppNavHost
import com.zaknis.courthub.ui.component.LocalBuktiImageLoader
import com.zaknis.courthub.ui.component.LocalSumberFoto
import com.zaknis.courthub.ui.component.SumberFoto
import com.zaknis.courthub.ui.theme.CourtHubTheme
import com.zaknis.courthub.util.LOCALE_INDONESIA
import kotlinx.coroutines.flow.combine

class MainActivity : ComponentActivity() {

    /** Teks bawaan Material (mis. kalender dan pemilih jam) ikut berbahasa Indonesia. */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(
            Configuration().apply {
                fontScale = 0f // 0 = ikuti ukuran font sistem
                setLocale(LOCALE_INDONESIA)
            }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CourtHubTheme {
                val container = (application as CourtHubApp).container
                val sumberFoto by remember {
                    val settings = container.settingsRepository
                    combine(settings.serverUrl, settings.fotoDiubahPada, ::SumberFoto)
                }.collectAsStateWithLifecycle(initialValue = null)

                CompositionLocalProvider(
                    LocalSumberFoto provides sumberFoto,
                    LocalBuktiImageLoader provides container.buktiImageLoader,
                ) {
                    AppNavHost(container)
                }
            }
        }
    }
}
