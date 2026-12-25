package kekmech.ru.feature_onboarding_impl.presentation.screen

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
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
            val isEnglish = remember(appSettings.languageCode, configLocaleLanguage) {
                when {
                    appSettings.languageCode.startsWith("en", ignoreCase = true) -> true
                    appSettings.languageCode.startsWith("ru", ignoreCase = true) -> false
                    else -> configLocaleLanguage.equals("en", ignoreCase = true)
                }
            }

            val scheduleTitle = stringResource(Strings.onboarding_welcome_title_schedule).trim()
            val scheduleSubtitle = stringResource(Strings.onboarding_welcome_subtitle_schedule).trim()
            val mapTitle = stringResource(Strings.onboarding_welcome_title_map).trim()
            val mapSubtitle = stringResource(Strings.onboarding_welcome_subtitle_map).trim()
            val barsTitle = stringResource(Strings.onboarding_welcome_title_bars).trim()
            val barsSubtitle = stringResource(Strings.onboarding_welcome_subtitle_bars).trim()
            val notesTitle = stringResource(Strings.onboarding_welcome_title_notes).trim()
            val notesSubtitle = stringResource(Strings.onboarding_welcome_subtitle_notes).trim()

            val pages = remember(
                scheduleTitle,
                scheduleSubtitle,
                mapTitle,
                mapSubtitle,
                barsTitle,
                barsSubtitle,
                notesTitle,
                notesSubtitle,
            ) {
                listOf(
                    OnboardingPage(
                        kind = OnboardingPageKind.SCHEDULE,
                        title = scheduleTitle,
                        subtitle = scheduleSubtitle,
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.MAP,
                        title = mapTitle,
                        subtitle = mapSubtitle,
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.BARS,
                        title = barsTitle,
                        subtitle = barsSubtitle,
                    ),
                    OnboardingPage(
                        kind = OnboardingPageKind.NOTES,
                        title = notesTitle,
                        subtitle = notesSubtitle,
                    ),
                )
            }

            MpeixTheme(themeStyle = themeStyle) {
                OnboardingScreen(
                    pages = pages,
                    isEnglish = isEnglish,
                    onFinish = ::openScheduleSearch,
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
