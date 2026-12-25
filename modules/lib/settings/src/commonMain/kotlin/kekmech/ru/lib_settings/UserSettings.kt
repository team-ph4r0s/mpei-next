package kekmech.ru.lib_settings

/** Primary role selected by the user during onboarding or in settings. */
public enum class UserRole { STUDENT, STAFF }

/** Preferred display language for the application UI. */
public enum class AppLanguage { SYSTEM, RU, EN }

/**
 * User preferences kept in [store]: selected [role], preferred [language], and whether onboarding was completed.
 * Missing or unrecognized stored values fall back to [UserRole.STUDENT], [AppLanguage.SYSTEM], and `false`.
 */
public class UserSettings(store: KeyValueStore) {

    public var role: UserRole by store.typed(
        key = KEY_USER_ROLE,
        toString = { it.name },
        fromString = { saved -> UserRole.entries.first { it.name == saved } },
        defaultValue = UserRole.STUDENT,
    )

    public var language: AppLanguage by store.typed(
        key = KEY_APP_LANGUAGE,
        toString = { it.name },
        fromString = { saved -> AppLanguage.entries.first { it.name == saved } },
        defaultValue = AppLanguage.SYSTEM,
    )

    public var onboardingCompleted: Boolean by store.boolean(
        key = KEY_ONBOARDING_COMPLETED,
        defaultValue = false,
    )

    private companion object {
        const val KEY_USER_ROLE = "mpeix_user_role"
        const val KEY_APP_LANGUAGE = "mpeix_app_language"
        const val KEY_ONBOARDING_COMPLETED = "mpeix_onboarding_completed"
    }
}
