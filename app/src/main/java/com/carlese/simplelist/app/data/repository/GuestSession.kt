package com.carlese.simplelist.app.data.repository
import androidx.core.content.edit

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local-only guest profile: nothing is ever sent to Firebase and the Firestore
 * network is disabled while a guest session is active.
 */
object GuestSession {
    private const val PREFS = "simplelist_guest_session"
    private const val KEY_ACTIVE = "active"
    private const val GUEST_UID = "local_guest"

    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active.asStateFlow()

    fun initialize(context: Context) {
        val active = prefs(context).getBoolean(KEY_ACTIVE, false)
        _active.value = active
        if (active) {
            GuestStore.initialize(context)
            runCatching { Firebase.firestore.disableNetwork() }
        } else {
            runCatching { Firebase.firestore.enableNetwork() }
        }
    }

    fun isActive(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ACTIVE, false)

    fun uid(): String = GUEST_UID

    fun uidOrNull(context: Context): String? =
        if (isActive(context)) GUEST_UID else null

    fun start(context: Context) {
        runCatching { Firebase.auth.signOut() }
        GuestStore.initialize(context)
        prefs(context).edit { putBoolean(KEY_ACTIVE, true) }
        _active.value = true
        applyNetworkMode()
    }

    fun stop(context: Context) {
        prefs(context).edit { putBoolean(KEY_ACTIVE, false) }
        _active.value = false
        applyNetworkMode()
    }

    private fun applyNetworkMode() {
        if (isActiveValue()) {
            runCatching { Firebase.firestore.disableNetwork() }
        } else {
            runCatching { Firebase.firestore.enableNetwork() }
        }
    }

    private fun isActiveValue(): Boolean = _active.value

    private fun prefs(context: Context) = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
