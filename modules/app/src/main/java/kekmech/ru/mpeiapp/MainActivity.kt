package kekmech.ru.mpeiapp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import kekmech.ru.ext_android.AppLocales
import kekmech.ru.lib_settings.AppLanguage
import kekmech.ru.shared.MpeiHubApp
import kekmech.ru.shared.navigation.DeepLinkQueue
import kekmech.ru.shared.platform.initAndroidShare

/**
 * Single Android entry point hosting the unified Compose Multiplatform [MpeiHubApp] shell.
 */
class MainActivity : AppCompatActivity() {

    private var isReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Native AndroidX splash: dismiss with a fast alpha fade once the first frame is ready
        splashScreen.setKeepOnScreenCondition { !isReady }
        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_DURATION_MS)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .withEndAction {
                    splashScreenViewProvider.remove()
                }
                .start()
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = Color.TRANSPARENT,
                darkScrim = Color.TRANSPARENT,
            ),
        )

        initAndroidShare(applicationContext)
        val appGraph = AndroidAppGraph.dependencies(applicationContext)
        if (savedInstanceState == null) {
            enqueueDeepLink(intent)
        }

        setContent {
            MpeiHubApp(
                dependencies = appGraph,
                onLanguageChanged = ::applyLanguage,
            )
        }
        isReady = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        enqueueDeepLink(intent)
    }

    private fun enqueueDeepLink(intent: Intent?) {
        val rawUri = intent?.data?.toString() ?: return
        DeepLinkQueue.enqueue(rawUri)
    }

    private fun applyLanguage(language: AppLanguage) {
        val code = when (language) {
            AppLanguage.SYSTEM -> null
            AppLanguage.RU -> LOCALE_RU
            AppLanguage.EN -> LOCALE_EN
        }
        val prefs = getSharedPreferences(LOCALE_PREFS_NAME, MODE_PRIVATE)
        if (prefs.getString(KEY_APP_LANGUAGE, null) != code) {
            prefs.edit().apply {
                if (code == null) {
                    remove(KEY_APP_LANGUAGE)
                } else {
                    putString(KEY_APP_LANGUAGE, code)
                }
            }.apply()
        }
        AppLocales.apply(code)
    }

    private companion object {
        const val SPLASH_EXIT_DURATION_MS = 200L
        const val LOCALE_PREFS_NAME = "mpeix"
        const val KEY_APP_LANGUAGE = "app_lang"
        const val LOCALE_RU = "ru_RU"
        const val LOCALE_EN = "en_US"
    }
}
