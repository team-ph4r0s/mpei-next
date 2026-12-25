// The theme of the app (palette, typography, MpeixTheme) for Android and iOS. The fonts are Compose resources
// (src/commonMain/composeResources/font); RobotoFontFamily in androidMain uses FontFamily.SansSerif.
plugins {
    alias(mpeix.plugins.lib.kmp.android)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

compose.resources {
    packageOfResClass = "kekmech.ru.ui_theme.resources"
    generateResClass = always
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        androidMain.dependencies {
            implementation(libs.androidx.coreKtx)
            implementation(compose.preview)
        }
    }
}
