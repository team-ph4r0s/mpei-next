package kekmech.ru.mpeiapp

import android.app.Application
import kekmech.ru.ext_android.AppLocales
import kekmech.ru.feature_app_settings_api.data.AppEnvironmentRepository
import kekmech.ru.lib_app_lifecycle.AppLifecycleObserver
import kekmech.ru.lib_navigation.Router
import kekmech.ru.lib_navigation.di.RouterHolder
import kekmech.ru.lib_network.ServiceUrlResolver
import kekmech.ru.mpeiapp.di.AppModule
import kekmech.ru.ui_map.initAndroidLocationProvider
import kekmech.ru.ui_map.initAndroidTileCache
import money.vivid.elmslie.android.logger.strategy.Crash
import money.vivid.elmslie.core.config.ElmslieConfig
import org.koin.android.ext.android.getKoin
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import timber.log.Timber
import timber.log.Timber.DebugTree

class MpeixApp : Application(),
    RouterHolder {

    override val router by inject<Router>()
    private val appEnvironmentRepository by inject<AppEnvironmentRepository>()
    private val appLifecycleObservers: List<AppLifecycleObserver> by lazy { getKoin().getAll() }

    override fun onCreate() {
        super.onCreate()
        // the language chosen in the settings must be known before the first activity (and its splash) is created
        AppLocales.applySaved(this)
        initTimber()
        initAndroidTileCache(cacheDir)
        initAndroidLocationProvider(this)
        initKoin()
        // before anything can create the HTTP client: the log of the requests is on outside of the production environment
        ServiceUrlResolver.setAppEnvironment(appEnvironmentRepository.getAppEnvironment())
        appLifecycleObservers.forEach { it.onCreate(applicationContext) }
        getKoin().get<RepoRemoteConfig>().refresh()
    }

    private fun initKoin() = startKoin {
        if (BuildConfig.DEBUG) {
            androidLogger()
        }
        androidContext(this@MpeixApp)
        allowOverride(false)
        modules(listOf(AppModule))
        modules(DebugModules)
    }

    private fun initTimber() {
        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }
        ElmslieConfig.logger {
            if (BuildConfig.DEBUG) {
                fatal(Crash)
                nonfatal(TimberLogger.E)
                debug(TimberLogger.D)
            } else {
                fatal(TimberLogger.E)
            }
        }
    }
}

