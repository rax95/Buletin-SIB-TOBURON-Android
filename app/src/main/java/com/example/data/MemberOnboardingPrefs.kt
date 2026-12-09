package com.example.data

import android.content.Context
import androidx.core.content.edit

/**
 * Tracks per-UID prompt preferences and cooldown state for the
 * "Member of SIB Toburon?" regular onboarding reminder dialog.
 */
object MemberOnboardingPrefs {
    private const val PREFS_NAME = "prefs_sib_member_onboarding"
    private const val KEY_NEVER_ASK_PREFIX = "never_ask_"
    private const val KEY_LAST_DISMISSED_PREFIX = "last_dismissed_ms_"

    /** Regular reminder cooldown on ON_RESUME (4 hours); also prompts on every cold launch. */
    const val REGULAR_REMIND_INTERVAL_MS: Long = 4L * 60L * 60L * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isNeverAsk(context: Context, uid: String?): Boolean {
        val cleanUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return prefs(context).getBoolean("$KEY_NEVER_ASK_PREFIX$cleanUid", false)
    }

    fun markNeverAsk(context: Context, uid: String?) {
        val cleanUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return
        prefs(context).edit(commit = true) {
            putBoolean("$KEY_NEVER_ASK_PREFIX$cleanUid", true)
            remove("$KEY_LAST_DISMISSED_PREFIX$cleanUid")
        }
    }

    fun recordDismissedForLater(
        context: Context,
        uid: String?,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val cleanUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return
        prefs(context).edit(commit = true) {
            putLong("$KEY_LAST_DISMISSED_PREFIX$cleanUid", nowMs.coerceAtLeast(1L))
        }
    }

    fun isCooldownElapsed(
        context: Context,
        uid: String?,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val cleanUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        val lastDismissedMs = prefs(context).getLong("$KEY_LAST_DISMISSED_PREFIX$cleanUid", 0L)
        if (lastDismissedMs <= 0L) return true
        return (nowMs - lastDismissedMs) >= REGULAR_REMIND_INTERVAL_MS
    }

    fun clearForMemberCompleted(context: Context, uid: String?) {
        val cleanUid = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return
        prefs(context).edit(commit = true) {
            remove("$KEY_NEVER_ASK_PREFIX$cleanUid")
            remove("$KEY_LAST_DISMISSED_PREFIX$cleanUid")
        }
    }
}
