package kekmech.ru.feature_app_update_impl.domain.models

import java.io.Serializable

data class AppVersion(
    val major: Int,
    val minor: Int,
    val build: Int,
) : Serializable, Comparable<AppVersion> {

    constructor(versionName: String) : this(parse(versionName))

    private constructor(parsed: Triple<Int, Int, Int>) : this(
        major = parsed.first,
        minor = parsed.second,
        build = parsed.third,
    )

    override fun compareTo(other: AppVersion): Int = when {
        other.major != major -> major.compareTo(other.major)
        other.minor != minor -> minor.compareTo(other.minor)
        other.build != build -> build.compareTo(other.build)
        else -> 0
    }

    companion object {
        private val LEADING_VERSION_REGEX = Regex("""^\d+(?:\.\d+)*""")

        private fun parse(versionName: String): Triple<Int, Int, Int> {
            val trimmed = versionName.trim()
            val withoutPrefix = if (trimmed.startsWith('v', ignoreCase = true)) {
                trimmed.substring(1)
            } else {
                trimmed
            }
            val match = LEADING_VERSION_REGEX.find(withoutPrefix)?.value
                ?: return Triple(0, 0, 0)
            val parts = match.split('.')
            return Triple(
                parts.getOrNull(0)?.toIntOrNull() ?: 0,
                parts.getOrNull(1)?.toIntOrNull() ?: 0,
                parts.getOrNull(2)?.toIntOrNull() ?: 0,
            )
        }
    }
}
