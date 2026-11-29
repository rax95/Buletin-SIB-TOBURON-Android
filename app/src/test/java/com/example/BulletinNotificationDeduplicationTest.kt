package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import com.example.notifications.BulletinNotificationManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BulletinNotificationDeduplicationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        val prefs = InMemorySharedPreferences()
        context = object : ContextWrapper(null) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String?, mode: Int): SharedPreferences = prefs
        }
    }

    @Test
    fun `baseline seeding prevents historical spam and deduplicates new events`() {
        assertFalse(BulletinNotificationManager.isBaselineInitialized(context))

        val seeded = BulletinNotificationManager.seedBaselineIfNeeded(
            context,
            listOf("evt_old_1" to 1_000L, "evt_old_2" to 2_000L)
        )
        assertTrue(seeded)
        assertTrue(BulletinNotificationManager.isBaselineInitialized(context))

        assertFalse(BulletinNotificationManager.tryMarkEventAsNewAndSeen(context, "evt_old_1", 1_000L))
        assertFalse(BulletinNotificationManager.tryMarkEventAsNewAndSeen(context, "evt_older", 1_500L))

        assertTrue(BulletinNotificationManager.tryMarkEventAsNewAndSeen(context, "evt_new_1", 3_000L))
        assertFalse(BulletinNotificationManager.tryMarkEventAsNewAndSeen(context, "evt_new_1", 3_000L))
    }

    @Test
    fun `admin baseline and admin cached flag work independently`() {
        assertFalse(BulletinNotificationManager.isAdminCached(context))
        BulletinNotificationManager.setAdminCached(context, true)
        assertTrue(BulletinNotificationManager.isAdminCached(context))

        BulletinNotificationManager.seedBaselineIfNeeded(context, listOf("news_1" to 5_000L))
        assertFalse(BulletinNotificationManager.isAdminBaselineInitialized(context))

        assertTrue(
            BulletinNotificationManager.seedAdminBaselineIfNeeded(
                context,
                listOf("member_evt_old" to 4_000L)
            )
        )
        assertTrue(BulletinNotificationManager.isAdminBaselineInitialized(context))
        assertFalse(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context,
                "member_evt_old",
                4_000L,
                isMemberRegistration = true
            )
        )

        assertTrue(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context,
                "member_evt_new",
                6_000L,
                isMemberRegistration = true
            )
        )
        assertFalse(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context,
                "member_evt_new",
                6_000L,
                isMemberRegistration = true
            )
        )
    }

    @Test
    fun `fcm markEventSeen prevents subsequent worker duplicate`() {
        BulletinNotificationManager.seedBaselineIfNeeded(context, listOf("news_1" to 1_000L))
        BulletinNotificationManager.markEventSeen(context, "news_fcm_2")

        assertFalse(BulletinNotificationManager.tryMarkEventAsNewAndSeen(context, "news_fcm_2", 2_000L))
    }

    @Test
    fun `empty admin baseline seeds positive timestamp and self-heals zero baseline`() {
        // Simulate legacy broken prefs where initialized=true but baselineMs=0L
        context.getSharedPreferences("prefs_bulletin_notifications", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("notif_admin_baseline_initialized", true)
            .putLong("notif_last_admin_baseline_ms", 0L)
            .commit()

        assertFalse(BulletinNotificationManager.isAdminBaselineInitialized(context))
        assertFalse(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context,
                "legacy_deleted_member_evt",
                1_500L,
                isMemberRegistration = true
            )
        )

        assertTrue(
            BulletinNotificationManager.seedAdminBaselineIfNeeded(
                context,
                emptyList(),
                fallbackBaselineMs = 5_000L
            )
        )
        assertTrue(BulletinNotificationManager.isAdminBaselineInitialized(context))
        assertFalse(
            BulletinNotificationManager.shouldCheckNewEvent(
                context,
                "old_evt_before_signin",
                4_000L,
                isMemberRegistration = true
            )
        )
        assertTrue(
            BulletinNotificationManager.shouldCheckNewEvent(
                context,
                "brand_new_evt",
                6_000L,
                isMemberRegistration = true
            )
        )
    }

    @Test
    fun `prepareSessionForUser resets baseline on new sign-in and keeps it across same-user restarts`() {
        BulletinNotificationManager.prepareSessionForUser(context, "user_1")
        BulletinNotificationManager.seedAdminBaselineIfNeeded(context, listOf("evt_1" to 1_000L))
        assertTrue(BulletinNotificationManager.isAdminBaselineInitialized(context))

        // Same user reopening app preserves baseline so background registrations still notify
        BulletinNotificationManager.prepareSessionForUser(context, "user_1")
        assertTrue(BulletinNotificationManager.isAdminBaselineInitialized(context))

        // Signing out to guest and signing back in as admin resets baseline to re-seed silently
        BulletinNotificationManager.prepareSessionForUser(context, null)
        BulletinNotificationManager.prepareSessionForUser(context, "user_1")
        assertFalse(BulletinNotificationManager.isAdminBaselineInitialized(context))
    }

    private class InMemorySharedPreferences : SharedPreferences {
        private val values = mutableMapOf<String, Any?>()

        override fun getAll(): MutableMap<String, *> = values.toMutableMap()
        override fun getString(key: String?, defValue: String?): String? =
            (values[key] as? String) ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (values[key] as? Set<String>)?.toMutableSet() ?: defValues
        override fun getInt(key: String?, defValue: Int): Int =
            (values[key] as? Int) ?: defValue
        override fun getLong(key: String?, defValue: Long): Long =
            (values[key] as? Long) ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float =
            (values[key] as? Float) ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (values[key] as? Boolean) ?: defValue
        override fun contains(key: String?): Boolean = values.containsKey(key)
        override fun edit(): SharedPreferences.Editor = EditorImpl(values)
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {}

        private class EditorImpl(
            private val target: MutableMap<String, Any?>
        ) : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = values?.toSet()
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = value
            }
            override fun remove(key: String?): SharedPreferences.Editor = apply {
                if (key != null) pending[key] = null
            }
            override fun clear(): SharedPreferences.Editor = apply { clearAll = true }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) target.clear()
                pending.forEach { (k, v) ->
                    if (v == null) target.remove(k) else target[k] = v
                }
            }
        }
    }
}
