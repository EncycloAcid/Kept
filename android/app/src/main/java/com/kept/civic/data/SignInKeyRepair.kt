package com.kept.civic.data

import android.content.Context

/**
 * Repairs Firebase's browser sign-in key on this phone.
 *
 * Firebase Auth's Google sign-in (the browser flow) keeps a small encryption key in its own
 * preferences file, locked with an Android Keystore key. Keystore keys are never backed up or
 * copied to a new phone, so a restored or stale copy of that file can't be opened, and sign-in
 * fails with "Failed to generate/retrieve public encryption key for Generic IDP flow".
 *
 * The file only protects a sign-in while it is in progress, so clearing it is safe: Firebase
 * makes a new one the next time sign-in starts, and nobody is signed out. Firebase loads the key
 * once per app process, so clearing it only helps before the first sign-in of a launch.
 */
object SignInKeyRepair {
    private const val OWN_PREFS = "kept_sign_in_repair"
    private const val LAST_INSTALL = "lastInstallTime"

    /** The preferences file Firebase Auth (23.x) keeps the key in, for a Firebase app name. */
    fun firebaseKeyFile(appName: String): String = "com.google.firebase.auth.api.crypto.$appName"

    /** True for the error a stale or unreadable key causes. */
    fun isKeyError(error: Throwable): Boolean =
        error.message?.contains("public encryption key", ignoreCase = true) == true

    /** Clears the key now. The next launch of Kept starts sign-in with a fresh one. */
    fun clear(context: Context, appName: String): Boolean =
        runCatching { context.deleteSharedPreferences(firebaseKeyFile(appName)) }.getOrDefault(false)

    /**
     * Once after each install or update, before any sign-in in this launch, clears whatever key
     * an earlier install or a restore left behind.
     */
    fun clearAfterInstall(context: Context, appName: String) {
        runCatching {
            val installed = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            val prefs = context.getSharedPreferences(OWN_PREFS, Context.MODE_PRIVATE)
            if (prefs.getLong(LAST_INSTALL, -1L) != installed) {
                clear(context, appName)
                prefs.edit().putLong(LAST_INSTALL, installed).apply()
            }
        }
    }
}
