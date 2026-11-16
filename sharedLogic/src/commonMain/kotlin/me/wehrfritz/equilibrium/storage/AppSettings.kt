package me.wehrfritz.equilibrium.storage

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppSettings(private val store: KeyValueStore) {

    private val _invertImagesInDarkMode =
        MutableStateFlow(store.getString(KEY_INVERT_IMAGES)?.toBooleanStrictOrNull() ?: true)
    val invertImagesInDarkMode: StateFlow<Boolean> = _invertImagesInDarkMode.asStateFlow()

    fun setInvertImagesInDarkMode(value: Boolean) {
        _invertImagesInDarkMode.value = value
        store.putString(KEY_INVERT_IMAGES, value.toString())
    }

    private companion object {
        const val KEY_INVERT_IMAGES = "invertImagesInDarkMode"
    }
}
