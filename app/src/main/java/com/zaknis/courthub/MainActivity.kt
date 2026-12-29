package com.zaknis.courthub

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.zaknis.courthub.navigation.AppNavHost
import com.zaknis.courthub.ui.component.LocalBuktiImageLoader
import com.zaknis.courthub.ui.component.LocalSumberFoto
import com.zaknis.courthub.ui.component.SumberFoto
import com.zaknis.courthub.ui.theme.CourtHubTheme
import com.zaknis.courthub.util.LOCALE_INDONESIA
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val container by lazy { (application as CourtHubApp).container }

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
        tahanSplashSampaiSesiTerbaca(installSplashScreen())
        super.onCreate(savedInstanceState)
        // Saat layar diputar atau dibuka lagi dari Recents, intent lamanya ikut terkirim.
        val dariRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !dariRecents) periksaIntent(intent)
        enableEdgeToEdge()
        setContent {
            CourtHubTheme {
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

    /**
     * Layar yang butuh login belum menggambar apa pun sebelum sesi terbaca dari disk. Terlihat kalau
     * aplikasi dibuka lagi langsung di layar itu, setelah sistem mematikannya di latar.
     */
    private fun tahanSplashSampaiSesiTerbaca(splash: SplashScreen) {
        val pembacaan = lifecycleScope.launch { container.authRepository.currentUser.first() }
        splash.setKeepOnScreenCondition { pembacaan.isActive }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        periksaIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        container.notificationWork.sinkronSekarang()
    }

    private fun periksaIntent(intent: Intent) {
        if (intent.getBooleanExtra(EXTRA_BUKA_NOTIFIKASI, false)) {
            container.bukaNotifikasi.value = true
        }
    }

    companion object {
        const val EXTRA_BUKA_NOTIFIKASI = "buka_notifikasi"
    }
}
