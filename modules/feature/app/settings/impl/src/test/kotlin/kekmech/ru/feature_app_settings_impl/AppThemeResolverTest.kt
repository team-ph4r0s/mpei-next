package kekmech.ru.feature_app_settings_impl

import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import kekmech.ru.feature_app_settings_api.domain.model.AppSettings
import kekmech.ru.feature_app_settings_api.domain.model.AppTheme
import kekmech.ru.feature_app_settings_api.domain.model.isDarkTheme
import kekmech.ru.feature_app_settings_api.domain.model.isOledTheme

class AppThemeResolverTest : BehaviorSpec({

    fun settings(theme: AppTheme) = AppSettings(
        isDarkThemeEnabled = theme == AppTheme.Dark || theme == AppTheme.Oled,
        appTheme = theme,
        isSnowEnabled = false,
        languageCode = "ru_RU",
        showNavigationButton = true,
        autoHideBottomSheet = true,
        mapAppearanceType = "scheme",
    )

    Given("Light theme") {
        Then("it is never dark or OLED") {
            settings(AppTheme.Light).isDarkTheme(isSystemInDarkTheme = true) shouldBe false
            settings(AppTheme.Light).isDarkTheme(isSystemInDarkTheme = false) shouldBe false
            settings(AppTheme.Light).isOledTheme() shouldBe false
        }
    }

    Given("Dark theme") {
        Then("it is always dark and not OLED") {
            settings(AppTheme.Dark).isDarkTheme(isSystemInDarkTheme = true) shouldBe true
            settings(AppTheme.Dark).isDarkTheme(isSystemInDarkTheme = false) shouldBe true
            settings(AppTheme.Dark).isOledTheme() shouldBe false
        }
    }

    Given("OLED theme") {
        Then("it is always dark and OLED") {
            settings(AppTheme.Oled).isDarkTheme(isSystemInDarkTheme = true) shouldBe true
            settings(AppTheme.Oled).isDarkTheme(isSystemInDarkTheme = false) shouldBe true
            settings(AppTheme.Oled).isOledTheme() shouldBe true
        }
    }

    Given("System theme") {
        Then("it follows the system night mode and is not OLED") {
            settings(AppTheme.System).isDarkTheme(isSystemInDarkTheme = true) shouldBe true
            settings(AppTheme.System).isDarkTheme(isSystemInDarkTheme = false) shouldBe false
            settings(AppTheme.System).isOledTheme() shouldBe false
        }
    }
})
