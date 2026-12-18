package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.notifications.BulletinNotificationManager
import com.example.ui.components.NotificationSettingsCard
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BuletinSibTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationSettingsCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        context = app
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        context.getSharedPreferences("prefs_bulletin_notifications", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun `member can toggle individual notification types and disable master when all off`() {
        var lastCallback: List<Boolean>? = null

        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        NotificationSettingsCard(
                            isAdmin = false,
                            onPreferencesUpdated = { news, schedules, gallery, info ->
                                lastCallback = listOf(news, schedules, gallery, info)
                            }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("master_push_switch").assertIsDisplayed().assertIsOn()
        composeRule.onNodeWithText("5 of 5 notification types active").assertIsDisplayed()

        composeRule.onNodeWithTag("notif_toggle_news").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_schedules").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_gallery").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_info").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_discussions").performScrollTo().assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_admin_members").assertDoesNotExist()

        // Turn off Discussions and Photo Gallery only
        composeRule.onNodeWithTag("notif_toggle_discussions").performScrollTo().performClick()
        composeRule.onNodeWithTag("notif_toggle_gallery").performScrollTo().performClick()

        composeRule.onNodeWithTag("master_push_switch").assertIsOn()
        composeRule.onNodeWithTag("notif_toggle_discussions").assertIsOff()
        composeRule.onNodeWithTag("notif_toggle_gallery").assertIsOff()
        composeRule.onNodeWithTag("notif_toggle_news").assertIsOn()
        composeRule.onNodeWithText("3 of 5 notification types active").assertIsDisplayed()

        assertFalse(BulletinNotificationManager.isDiscussionNotificationsEnabled(context))
        assertFalse(BulletinNotificationManager.isGalleryNotificationsEnabled(context))
        assertTrue(BulletinNotificationManager.isNewsNotificationsEnabled(context))
        assertTrue(BulletinNotificationManager.isMasterPushEnabled(context))
        assertTrue(lastCallback == listOf(true, true, false, true))

        // Turn off remaining 3 categories -> master switch automatically turns off
        composeRule.onNodeWithTag("notif_toggle_news").performScrollTo().performClick()
        composeRule.onNodeWithTag("notif_toggle_schedules").performScrollTo().performClick()
        composeRule.onNodeWithTag("notif_toggle_info").performScrollTo().performClick()

        composeRule.onNodeWithTag("master_push_switch").performScrollTo().assertIsOff()
        composeRule.onNodeWithText("All notifications turned off").assertIsDisplayed()
        assertFalse(BulletinNotificationManager.isMasterPushEnabled(context))
        assertTrue(BulletinNotificationManager.hasUserOptedOut(context))
    }

    @Test
    fun `admin sees and can turn off new member registration notifications`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        NotificationSettingsCard(
                            isAdmin = true,
                            onPreferencesUpdated = { _, _, _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithText("6 of 6 notification types active").assertIsDisplayed()
        composeRule.onNodeWithTag("notif_toggle_admin_members")
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsOn()
            .performClick()

        composeRule.onNodeWithTag("notif_toggle_admin_members").assertIsOff()
        composeRule.onNodeWithTag("master_push_switch").performScrollTo().assertIsOn()
        composeRule.onNodeWithText("5 of 6 notification types active").assertIsDisplayed()
        assertFalse(BulletinNotificationManager.isAdminMemberNotificationsEnabled(context))
        assertFalse(
            BulletinNotificationManager.isAlertEnabledForType(
                context,
                BulletinNotificationManager.TYPE_MEMBER_REGISTERED
            )
        )
    }
}
