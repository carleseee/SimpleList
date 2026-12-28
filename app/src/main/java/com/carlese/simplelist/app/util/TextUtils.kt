package com.carlese.simplelist.app.util

import java.util.Locale

/** Text helpers shared by list, to-do and note flows. */
object TextUtils {
    fun capitalizeName(raw: String): String {
        val clean = raw.trim().replace(Regex("\\s+"), " ").take(80)
        if (clean.isEmpty()) return clean
        return clean.substring(0, 1).uppercase(Locale.getDefault()) + clean.substring(1)
    }

    fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.ROOT)

    fun isValidEmail(email: String): Boolean =
        Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(normalizeEmail(email))
}
