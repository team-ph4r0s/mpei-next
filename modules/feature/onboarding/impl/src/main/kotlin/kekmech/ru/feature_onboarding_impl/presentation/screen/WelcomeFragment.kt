package kekmech.ru.feature_onboarding_impl.presentation.screen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.fragment.app.Fragment
import kekmech.ru.ext_android.AppLocales
import kekmech.ru.feature_app_settings_api.data.AppSettingsRepository
import kekmech.ru.feature_app_settings_api.domain.model.AppTheme
import kekmech.ru.feature_onboarding_impl.R
import kekmech.ru.feature_onboarding_impl.di.OnboardingDependencies
import kekmech.ru.feature_schedule_api.ScheduleFeatureApi.ContinueTo.DASHBOARD
import kekmech.ru.lib_navigation.AddScreenForward
import kekmech.ru.lib_navigation.Router
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.koin.android.ext.android.inject
import kekmech.ru.res_strings.R.string as Strings

internal class WelcomeFragment : Fragment() {

    private val dependencies by inject<OnboardingDependencies>()
    private val appSettingsRepository by inject<AppSettingsRepository>()
    private val router by inject<Router>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val appSettings = remember { appSettingsRepository.getAppSettings() }
            val isSystemDark = isSystemInDarkTheme()
            val themeStyle = remember(appSettings.appTheme, isSystemDark) {
                when (appSettings.appTheme) {
                    AppTheme.Light -> MpeixThemeStyle.LIGHT
                    AppTheme.Dark -> MpeixThemeStyle.DARK
                    AppTheme.Oled -> MpeixThemeStyle.OLED
                    AppTheme.System -> {
                        if (isSystemDark) MpeixThemeStyle.DARK else MpeixThemeStyle.LIGHT
                    }
                }
            }
            val configLocaleLanguage = LocalConfiguration.current.locales.get(0)?.language
            var languageCode by remember(appSettings.languageCode) {
                mutableStateOf(
                    when {
                        appSettings.languageCode.startsWith("en", ignoreCase = true) -> "en_US"
                        appSettings.languageCode.startsWith("ru", ignoreCase = true) -> "ru_RU"
                        configLocaleLanguage.equals("en", ignoreCase = true) -> "en_US"
                        else -> "ru_RU"
                    }
                )
            }
            val isEnglish = languageCode.startsWith("en", ignoreCase = true)
            val context = requireContext()
            val localizedContext = remember(languageCode) {
                val cfg = android.content.res.Configuration(context.resources.configuration)
                cfg.setLocale(java.util.Locale.forLanguageTag(if (isEnglish) "en" else "ru"))
                context.createConfigurationContext(cfg)
            }

            val pages = remember(isEnglish) {
                listOf(
                    OnboardingPage(
                        kind = OnboardingPageKind.SCHEDULE,
                        title = localizedContext.getString(Strings.onboarding_welcome_title_schedule).trim(),
                        subtitle = localizedContext.getString(Strings.onboarding_welcome_subtitle_schedule).trim(),
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.MAP,
                        title = localizedContext.getString(Strings.onboarding_welcome_title_map).trim(),
                        subtitle = localizedContext.getString(Strings.onboarding_welcome_subtitle_map).trim(),
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.BARS,
                        title = localizedContext.getString(Strings.onboarding_welcome_title_bars).trim(),
                        subtitle = localizedContext.getString(Strings.onboarding_welcome_subtitle_bars).trim(),
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.NOTES,
                        title = localizedContext.getString(Strings.onboarding_welcome_title_notes).trim(),
                        subtitle = localizedContext.getString(Strings.onboarding_welcome_subtitle_notes).trim(),
                    ),
                )
            }

            MpeixTheme(themeStyle = themeStyle) {
                OnboardingScreen(
                    pages = pages,
                    isEnglish = isEnglish,
                    onFinish = ::openScheduleSearch,
                    onToggleLanguage = {
                        val nextCode = if (isEnglish) "ru_RU" else "en_US"
                        languageCode = nextCode
                        appSettingsRepository.updateAppSettings { copy(languageCode = nextCode) }
                        AppLocales.apply(nextCode)
                    },
                    logo = {
                        Image(
                            painter = painterResource(R.drawable.ic_welcome_logo),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                )
            }
        }
    }

    private fun openScheduleSearch() {
        router.executeCommand(
            AddScreenForward {
                dependencies.scheduleFeatureApi.getSearchGroupScreen(DASHBOARD, resultKey = "")
            },
        )
    }
}
