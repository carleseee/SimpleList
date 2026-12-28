package com.carlese.simplelist.app.data.firebase

import androidx.core.content.edit
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

/** Debug-only App Check provider; excluded from release builds. */
internal fun configureDebugAppCheck(context: Context, intent: Intent?) {
    val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
    val resourceId = context.resources.getIdentifier(
        "app_check_debug_token",
        "string",
        context.packageName
    )
    val resourceToken = if (resourceId != 0) context.getString(resourceId) else null
    val debugToken = intentToken?.takeIf { it.isNotBlank() }
        ?: resourceToken?.takeIf { it.isNotBlank() }

    if (!debugToken.isNullOrEmpty()) {
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.edit { putString(DEBUG_SECRET_KEY, debugToken) }
        Log.d(TAG, "App Check debug secret configured successfully.")
    } else {
        Log.w(TAG, "No debug token found in Intent extra or debug resources.")
    }

    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        DebugAppCheckProviderFactory.getInstance()
    )
    Log.d(TAG, "DebugAppCheckProviderFactory installed.")
}
