package io.github.suricatoaviones.spentztrackr

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import io.github.suricatoaviones.spentztrackr.data.widget.WidgetRefreshScheduler
import io.github.suricatoaviones.spentztrackr.navigation.RootApp
import io.github.suricatoaviones.spentztrackr.widget.DeepLinkRouter
import javax.inject.Inject

/**
 * Única Activity de la app: host de la UI de Compose.
 * El gating onboarding/módulos y el tema/idioma viven en [RootApp].
 *
 * Desde la Fase 10 también recibe los deep links de los widgets (`spentz://…`)
 * y programa el refresco del snapshot al abrir/cerrar la app.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var widgetRefresh: WidgetRefreshScheduler

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DeepLinkRouter.publish(intent?.data?.toString())
        setContent {
            RootApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        DeepLinkRouter.publish(intent.data?.toString())
    }

    override fun onStart() {
        super.onStart()
        widgetRefresh.refreshNow()
    }

    override fun onStop() {
        super.onStop()
        widgetRefresh.refreshNow()
    }
}
