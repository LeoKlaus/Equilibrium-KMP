package me.wehrfritz.equilibrium.storage

import android.content.Context
import android.content.SharedPreferences

/** [KeyValueStore] backed by [SharedPreferences]. */
class AndroidKeyValueStore(private val prefs: SharedPreferences) : KeyValueStore {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences("equilibrium", Context.MODE_PRIVATE),
    )

    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()
    override fun remove(key: String) = prefs.edit().remove(key).apply()
}
