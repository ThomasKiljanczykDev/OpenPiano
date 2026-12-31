package dev.thomas_kiljanczyk.openpiano.core.midi

import android.content.Context

private const val PREFERENCES = "ble_midi"
private const val KEY_SUBSCRIBERS = "subscribed_hosts"

/** Addresses of the hosts with an enabled subscription, which a bonded host expects to survive restarts. */
internal class BleMidiSubscribers(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    operator fun contains(address: String): Boolean = address in stored()

    fun set(address: String, subscribed: Boolean) {
        val updated = if (subscribed) stored() + address else stored() - address
        preferences.edit().putStringSet(KEY_SUBSCRIBERS, updated).apply()
    }

    private fun stored(): Set<String> = preferences.getStringSet(KEY_SUBSCRIBERS, null).orEmpty()
}
