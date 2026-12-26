package kekmech.ru.mpeiapp

import io.kotest.assertions.withClue
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import java.io.File

/**
 * Verifies that all Android and iOS release manifests declare the exact same
 * version name and numeric build code before store submission.
 */
class VersionConsistencyTest : StringSpec({

    val repoRoot = resolveRepoRoot()

    "app build gradle declares version 1 0 0 and versionCode 100" {
        val text = stripFullLineComments(readManifest(repoRoot, APP_BUILD_GRADLE_PATH), "//")
        val versionName = normalizeVersion(
            extractRequired(text, ANDROID_VERSION_NAME_REGEX, "versionName", APP_BUILD_GRADLE_PATH),
        )
        val versionCode = extractRequired(text, ANDROID_VERSION_CODE_REGEX, "versionCode", APP_BUILD_GRADLE_PATH)

        withClue("$APP_BUILD_GRADLE_PATH versionName") {
            versionName shouldBe EXPECTED_VERSION_NAME
        }
        withClue("$APP_BUILD_GRADLE_PATH versionCode") {
            versionCode shouldBe EXPECTED_BUILD_CODE
        }
    }

    "ios project yml declares MARKETING_VERSION 1 0 0 and CURRENT_PROJECT_VERSION 100" {
        val text = stripFullLineComments(readManifest(repoRoot, IOS_PROJECT_YML_PATH), "#")
        val marketingVersion = normalizeVersion(
            extractRequired(text, IOS_MARKETING_VERSION_REGEX, "MARKETING_VERSION", IOS_PROJECT_YML_PATH),
        )
        val projectVersion = extractRequired(
            text,
            IOS_PROJECT_VERSION_REGEX,
            "CURRENT_PROJECT_VERSION",
            IOS_PROJECT_YML_PATH,
        )

        withClue("$IOS_PROJECT_YML_PATH MARKETING_VERSION") {
            marketingVersion shouldBe EXPECTED_VERSION_NAME
        }
        withClue("$IOS_PROJECT_YML_PATH CURRENT_PROJECT_VERSION") {
            projectVersion shouldBe EXPECTED_BUILD_CODE
        }
    }

    "IosAppGraph declares APP_VERSION 1 0 0" {
        val text = stripFullLineComments(readManifest(repoRoot, IOS_APP_GRAPH_PATH), "//")
        val appVersion = normalizeVersion(
            extractRequired(text, APP_VERSION_CONST_REGEX, "APP_VERSION", IOS_APP_GRAPH_PATH),
        )

        withClue("$IOS_APP_GRAPH_PATH APP_VERSION") {
            appVersion shouldBe EXPECTED_VERSION_NAME
        }
    }

    "AndroidAppGraph declares APP_VERSION 1 0 0" {
        val text = stripFullLineComments(readManifest(repoRoot, ANDROID_APP_GRAPH_PATH), "//")
        val appVersion = normalizeVersion(
            extractRequired(text, APP_VERSION_CONST_REGEX, "APP_VERSION", ANDROID_APP_GRAPH_PATH),
        )

        withClue("$ANDROID_APP_GRAPH_PATH APP_VERSION") {
            appVersion shouldBe EXPECTED_VERSION_NAME
        }
    }

    "all four release manifests agree on identical version name and build code" {
        val androidGradle = stripFullLineComments(readManifest(repoRoot, APP_BUILD_GRADLE_PATH), "//")
        val iosProject = stripFullLineComments(readManifest(repoRoot, IOS_PROJECT_YML_PATH), "#")
        val iosGraph = stripFullLineComments(readManifest(repoRoot, IOS_APP_GRAPH_PATH), "//")
        val androidGraph = stripFullLineComments(readManifest(repoRoot, ANDROID_APP_GRAPH_PATH), "//")

        val declaredVersions = mapOf(
            APP_BUILD_GRADLE_PATH to normalizeVersion(
                extractRequired(androidGradle, ANDROID_VERSION_NAME_REGEX, "versionName", APP_BUILD_GRADLE_PATH),
            ),
            IOS_PROJECT_YML_PATH to normalizeVersion(
                extractRequired(iosProject, IOS_MARKETING_VERSION_REGEX, "MARKETING_VERSION", IOS_PROJECT_YML_PATH),
            ),
            IOS_APP_GRAPH_PATH to normalizeVersion(
                extractRequired(iosGraph, APP_VERSION_CONST_REGEX, "APP_VERSION", IOS_APP_GRAPH_PATH),
            ),
            ANDROID_APP_GRAPH_PATH to normalizeVersion(
                extractRequired(androidGraph, APP_VERSION_CONST_REGEX, "APP_VERSION", ANDROID_APP_GRAPH_PATH),
            ),
        )
        withClue("All four manifests must declare identical version names: $declaredVersions") {
            declaredVersions.values.toSet() shouldBe setOf(EXPECTED_VERSION_NAME)
        }

        val declaredBuildCodes = mapOf(
            APP_BUILD_GRADLE_PATH to extractRequired(
                androidGradle,
                ANDROID_VERSION_CODE_REGEX,
                "versionCode",
                APP_BUILD_GRADLE_PATH,
            ),
            IOS_PROJECT_YML_PATH to extractRequired(
                iosProject,
                IOS_PROJECT_VERSION_REGEX,
                "CURRENT_PROJECT_VERSION",
                IOS_PROJECT_YML_PATH,
            ),
        )
        withClue("Android and iOS manifests must declare identical build codes: $declaredBuildCodes") {
            declaredBuildCodes.values.toSet() shouldBe setOf(EXPECTED_BUILD_CODE)
        }
    }
}) {
    private companion object {
        const val APP_BUILD_GRADLE_PATH = "modules/app/build.gradle"
        const val IOS_PROJECT_YML_PATH = "iosApp/project.yml"
        const val IOS_APP_GRAPH_PATH = "modules/shared/src/iosMain/kotlin/kekmech/ru/shared/IosAppGraph.kt"
        const val ANDROID_APP_GRAPH_PATH = "modules/app/src/main/kotlin/kekmech/ru/mpeiapp/AndroidAppGraph.kt"

        const val EXPECTED_VERSION_NAME = "1.0.0"
        const val EXPECTED_BUILD_CODE = "100"

        val ANDROID_VERSION_NAME_REGEX = Regex(
            pattern = """^\s*versionName\s*(?:=\s*)?["']([^"']+)["']""",
            option = RegexOption.MULTILINE,
        )
        val ANDROID_VERSION_CODE_REGEX = Regex(
            pattern = """^\s*versionCode\s*(?:=\s*)?(\d+)\b""",
            option = RegexOption.MULTILINE,
        )
        val IOS_MARKETING_VERSION_REGEX = Regex(
            pattern = """^\s*MARKETING_VERSION\s*:\s*["']?([^"'\s#]+)["']?""",
            option = RegexOption.MULTILINE,
        )
        val IOS_PROJECT_VERSION_REGEX = Regex(
            pattern = """^\s*CURRENT_PROJECT_VERSION\s*:\s*["']?(\d+)["']?""",
            option = RegexOption.MULTILINE,
        )
        val APP_VERSION_CONST_REGEX = Regex(
            pattern = """^\s*(?:(?:private|internal|public)\s+)?const\s+val\s+APP_VERSION\s*=\s*["']([^"']+)["']""",
            option = RegexOption.MULTILINE,
        )

        fun resolveRepoRoot(): File {
            val startDir = File(System.getProperty("user.dir") ?: ".").absoluteFile.normalize()
            var current: File? = startDir
            while (current != null) {
                if (File(current, IOS_PROJECT_YML_PATH).isFile) {
                    return current
                }
                current = current.parentFile
            }
            error("Could not locate repository root containing $IOS_PROJECT_YML_PATH starting from $startDir")
        }

        fun readManifest(repoRoot: File, relativePath: String): String {
            val file = File(repoRoot, relativePath)
            withClue("Expected release manifest at ${file.path}") {
                file.isFile shouldBe true
            }
            return file.readText(Charsets.UTF_8)
        }

        fun stripFullLineComments(text: String, prefix: String): String =
            text.lineSequence()
                .filterNot { it.trimStart().startsWith(prefix) }
                .joinToString(separator = "\n")

        fun extractRequired(text: String, regex: Regex, label: String, filePath: String): String {
            val match = regex.find(text)
            withClue("Could not find $label in $filePath") {
                (match != null) shouldBe true
            }
            return checkNotNull(match).groupValues[1].trim()
        }

        fun normalizeVersion(raw: String): String {
            val trimmed = raw.trim()
            return if (trimmed.startsWith('v', ignoreCase = true)) {
                trimmed.substring(1)
            } else {
                trimmed
            }
        }
    }
}
