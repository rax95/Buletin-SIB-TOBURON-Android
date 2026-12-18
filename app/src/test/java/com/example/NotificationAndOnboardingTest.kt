package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MemberOnboardingPrefs
import com.example.notifications.BulletinNotificationManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationAndOnboardingTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("prefs_bulletin_notifications", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("prefs_sib_member_onboarding", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `public baseline and seen ids survive guest to signed in and sign out transitions`() {
        // 1. Start in Guest mode and seed baseline
        BulletinNotificationManager.prepareSessionForUser(context, null)
        val seeded = BulletinNotificationManager.seedBaselineIfNeeded(
            context = context,
            events = listOf("evt_old" to 1_000L),
            fallbackBaselineMs = 1_000L
        )
        assertTrue(seeded)
        assertTrue(BulletinNotificationManager.isBaselineInitialized(context))

        // Admin baseline initialized during an admin session
        BulletinNotificationManager.prepareSessionForUser(context, "admin_uid")
        assertTrue(
            BulletinNotificationManager.seedAdminBaselineIfNeeded(
                context = context,
                memberEvents = listOf("member_evt_1" to 2_000L),
                fallbackBaselineMs = 2_000L
            )
        )
        assertTrue(BulletinNotificationManager.isAdminBaselineInitialized(context))

        // Public baseline remains intact when switching to another user or signing out to Guest
        assertTrue(BulletinNotificationManager.isBaselineInitialized(context))
        assertTrue(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context = context,
                eventId = "evt_gallery_1",
                createdAtMs = 3_000L,
                isMemberRegistration = false
            )
        )

        // Sign out back to Guest mode
        BulletinNotificationManager.clearSessionOnSignOut(context)

        // Public baseline & seen IDs MUST survive sign-out so Guest still gets only new updates
        assertTrue(BulletinNotificationManager.isBaselineInitialized(context))
        assertTrue(BulletinNotificationManager.isEventAlreadySeen(context, "evt_gallery_1", isMemberRegistration = false))
        assertFalse(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context = context,
                eventId = "evt_gallery_1",
                createdAtMs = 3_000L,
                isMemberRegistration = false
            )
        )
        // New event published after baseline while in Guest mode MUST be detected
        assertTrue(
            BulletinNotificationManager.tryMarkEventAsNewAndSeen(
                context = context,
                eventId = "evt_info_2",
                createdAtMs = 4_000L,
                isMemberRegistration = false
            )
        )
        // Admin baseline MUST reset on sign-out
        assertFalse(BulletinNotificationManager.isAdminBaselineInitialized(context))
        assertFalse(BulletinNotificationManager.isEventAlreadySeen(context, "member_evt_1", isMemberRegistration = true))
    }

    @Test
    fun `gallery, info, and discussion notification toggles filter alert delivery properly`() {
        assertTrue(BulletinNotificationManager.isDiscussionNotificationsEnabled(context))
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_DISCUSSION))

        BulletinNotificationManager.savePreferences(
            context = context,
            newsEnabled = true,
            schedulesEnabled = false,
            galleryEnabled = true,
            infoEnabled = false,
            discussionsEnabled = true,
            masterEnabled = true,
            optedOut = false
        )

        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_NEWS))
        assertFalse(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_SCHEDULE))
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_GALLERY))
        assertFalse(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_INFO))
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_DISCUSSION))
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_APP_UPDATE))

        BulletinNotificationManager.savePreferences(
            context = context,
            newsEnabled = true,
            schedulesEnabled = true,
            galleryEnabled = true,
            infoEnabled = true,
            discussionsEnabled = false,
            masterEnabled = true,
            optedOut = false
        )
        assertFalse(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_DISCUSSION))

        BulletinNotificationManager.optInPushNotifications(context = context, isAdmin = false)
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_DISCUSSION))

        BulletinNotificationManager.savePreferences(
            context = context,
            newsEnabled = true,
            schedulesEnabled = true,
            galleryEnabled = true,
            infoEnabled = true,
            discussionsEnabled = true,
            adminMembersEnabled = false,
            masterEnabled = true,
            optedOut = false
        )
        assertFalse(BulletinNotificationManager.isAdminMemberNotificationsEnabled(context))
        assertFalse(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_MEMBER_REGISTERED))
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_NEWS))

        BulletinNotificationManager.optInPushNotifications(context = context, isAdmin = true)
        assertTrue(BulletinNotificationManager.isAlertEnabledForType(context, BulletinNotificationManager.TYPE_MEMBER_REGISTERED))

        assertFalse(
            BulletinNotificationManager.anyPublicCategoryEnabled(
                newsEnabled = false,
                schedulesEnabled = false,
                galleryEnabled = false,
                infoEnabled = false,
                discussionsEnabled = false
            )
        )
        assertTrue(
            BulletinNotificationManager.anyPublicCategoryEnabled(
                newsEnabled = false,
                schedulesEnabled = false,
                galleryEnabled = false,
                infoEnabled = true
            )
        )
        assertTrue(
            BulletinNotificationManager.anyPublicCategoryEnabled(
                newsEnabled = false,
                schedulesEnabled = false,
                galleryEnabled = false,
                infoEnabled = false,
                discussionsEnabled = true
            )
        )
    }

    @Test
    fun `member onboarding prefs tracks never ask and regular cooldown per uid`() {
        val uidA = "user_alpha"
        val uidB = "user_beta"
        val t0 = 1_700_000_000_000L

        assertFalse(MemberOnboardingPrefs.isNeverAsk(context, uidA))
        assertTrue(MemberOnboardingPrefs.isCooldownElapsed(context, uidA, nowMs = t0))

        // Dismissed for later -> cooldown not elapsed until REGULAR_REMIND_INTERVAL_MS passes
        MemberOnboardingPrefs.recordDismissedForLater(context, uidA, nowMs = t0)
        assertFalse(
            MemberOnboardingPrefs.isCooldownElapsed(
                context,
                uidA,
                nowMs = t0 + MemberOnboardingPrefs.REGULAR_REMIND_INTERVAL_MS - 1_000L
            )
        )
        assertTrue(
            MemberOnboardingPrefs.isCooldownElapsed(
                context,
                uidA,
                nowMs = t0 + MemberOnboardingPrefs.REGULAR_REMIND_INTERVAL_MS
            )
        )
        // Separate user uidB is unaffected
        assertTrue(MemberOnboardingPrefs.isCooldownElapsed(context, uidB, nowMs = t0 + 1_000L))

        // Mark not a member / don't ask again for uidA
        MemberOnboardingPrefs.markNeverAsk(context, uidA)
        assertTrue(MemberOnboardingPrefs.isNeverAsk(context, uidA))
        assertFalse(MemberOnboardingPrefs.isNeverAsk(context, uidB))

        // Completing member registration clears uidA state without affecting uidB
        MemberOnboardingPrefs.markNeverAsk(context, uidB)
        MemberOnboardingPrefs.clearForMemberCompleted(context, uidA)
        assertFalse(MemberOnboardingPrefs.isNeverAsk(context, uidA))
        assertTrue(MemberOnboardingPrefs.isNeverAsk(context, uidB))
    }
}
