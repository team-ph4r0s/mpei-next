package kekmech.ru.lib_settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class UserSettingsTest {

    private val store = InMemoryKeyValueStore()

    @Test
    fun `defaults are student role system language and onboarding not completed`() {
        val settings = UserSettings(store)

        assertEquals(UserRole.STUDENT, settings.role)
        assertEquals(AppLanguage.SYSTEM, settings.language)
        assertFalse(settings.onboardingCompleted)
    }

    @Test
    fun `role update persists across instances`() {
        UserSettings(store).role = UserRole.STAFF

        assertEquals(UserRole.STAFF, UserSettings(store).role)
        assertEquals("STAFF", store.getString("mpeix_user_role"))

        UserSettings(store).role = UserRole.STUDENT

        assertEquals(UserRole.STUDENT, UserSettings(store).role)
        assertEquals("STUDENT", store.getString("mpeix_user_role"))
    }

    @Test
    fun `language update persists across instances`() {
        UserSettings(store).language = AppLanguage.EN

        assertEquals(AppLanguage.EN, UserSettings(store).language)
        assertEquals("EN", store.getString("mpeix_app_language"))

        UserSettings(store).language = AppLanguage.RU

        assertEquals(AppLanguage.RU, UserSettings(store).language)
        assertEquals("RU", store.getString("mpeix_app_language"))

        UserSettings(store).language = AppLanguage.SYSTEM

        assertEquals(AppLanguage.SYSTEM, UserSettings(store).language)
        assertEquals("SYSTEM", store.getString("mpeix_app_language"))
    }

    @Test
    fun `onboarding completed update persists across instances`() {
        UserSettings(store).onboardingCompleted = true

        assertTrue(UserSettings(store).onboardingCompleted)
        assertEquals(true, store.getBoolean("mpeix_onboarding_completed"))

        UserSettings(store).onboardingCompleted = false

        assertFalse(UserSettings(store).onboardingCompleted)
        assertEquals(false, store.getBoolean("mpeix_onboarding_completed"))
    }

    @Test
    fun `invalid stored role falls back to student`() {
        store.putString("mpeix_user_role", "GUEST")

        assertEquals(UserRole.STUDENT, UserSettings(store).role)

        store.putString("mpeix_user_role", "")

        assertEquals(UserRole.STUDENT, UserSettings(store).role)
    }

    @Test
    fun `invalid stored language falls back to system`() {
        store.putString("mpeix_app_language", "DE")

        assertEquals(AppLanguage.SYSTEM, UserSettings(store).language)

        store.putString("mpeix_app_language", "")

        assertEquals(AppLanguage.SYSTEM, UserSettings(store).language)
    }

    @Test
    fun `all settings roundtrip independently in the same store`() {
        val writer = UserSettings(store)
        writer.role = UserRole.STAFF
        writer.language = AppLanguage.EN
        writer.onboardingCompleted = true

        val reader = UserSettings(store)
        assertEquals(UserRole.STAFF, reader.role)
        assertEquals(AppLanguage.EN, reader.language)
        assertTrue(reader.onboardingCompleted)
    }
}
