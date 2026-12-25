// Localized Compose Multiplatform string resources (Res.string, Res.plurals) for shared screens.
// Default values/ contains Russian copy; values-en/ contains English copy with full key parity.
plugins {
    alias(mpeix.plugins.lib.kmp.android)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
}

compose.resources {
    packageOfResClass = "kekmech.ru.res_strings_cmp"
    generateResClass = always
    publicResClass = true
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.components.resources)
        }
    }
}
