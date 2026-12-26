import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

// The KMP shared umbrella: the code of the feature modules that is shared between Android and iOS
// is collected here. Exported to iOS (iosApp/) as the static framework "Shared" and consumed by Android.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    id("com.android.library")
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.coreKtx)
            implementation(libs.compose.activity)
            implementation(libs.ktor.client.okhttp)
        }
        commonMain.dependencies {
            implementation(project(":lib_bars_client"))
            implementation(project(":feature_bars_shared"))
            implementation(project(":feature_schedule_shared"))
            implementation(project(":feature_notes_shared"))
            implementation(project(":feature_map_shared"))
            implementation(project(":ui_map"))
            implementation(project(":lib_http"))
            implementation(project(":lib_mpei_api"))
            implementation(project(":lib_settings"))
            implementation(project(":ui_theme"))
            implementation(project(":ui_icons"))
            implementation(project(":ui_kit_buttons"))
            implementation(project(":ui_kit_navigationbar"))
            implementation(project(":ui_kit_topappbar"))
            implementation(project(":ui_kit_switch"))
            implementation(project(":ui_kit_segmented"))
            implementation(libs.cmp.material.icons.core)
            implementation(project(":ui_shimmer"))
            implementation(project(":res_strings_cmp"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "kekmech.ru.shared"
    compileSdk = 36
    buildToolsVersion = "35.0.0"
    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

androidComponents {
    beforeVariants(selector().all()) { builder ->
        builder.enable = builder.buildType == "debug"
    }
}
