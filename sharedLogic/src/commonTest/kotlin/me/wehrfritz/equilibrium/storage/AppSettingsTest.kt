package me.wehrfritz.equilibrium.storage

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppSettingsTest {

    @Test
    fun invertsImagesInDarkModeByDefault() {
        assertTrue(AppSettings(InMemoryKeyValueStore()).invertImagesInDarkMode.value)
    }

    @Test
    fun persistsInvertImagesSetting() {
        val store = InMemoryKeyValueStore()

        AppSettings(store).setInvertImagesInDarkMode(false)

        assertFalse(AppSettings(store).invertImagesInDarkMode.value)
    }
}
