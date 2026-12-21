package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.AdminAuditAction
import com.example.data.AdminAuditEntityType
import com.example.data.AdminAuditLog
import com.example.data.DevInstallRecord
import com.example.data.DevTelemetryManager
import com.example.data.GlobalUiThemeConfig
import com.example.data.InstallSourceType
import com.example.data.UiState
import com.example.ui.components.ChurchAdminViewDropdownPill
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.DevDashboardScreen
import com.example.ui.theme.BuletinSibTheme
import com.example.ui.theme.CustomThemeColors
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DevDashboardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun classifyInstallSource_detectsAllMajorInstallChannels() {
        assertEquals(
            InstallSourceType.GOOGLE_PLAY,
            DevTelemetryManager.classifyInstallSource("com.android.vending", null)
        )
        assertEquals(
            InstallSourceType.DRIVE_APK,
            DevTelemetryManager.classifyInstallSource(
                "com.google.android.packageinstaller",
                "com.google.android.apps.docs"
            )
        )
        assertEquals(
            InstallSourceType.SIDELOAD_BROWSER,
            DevTelemetryManager.classifyInstallSource(
                "com.google.android.packageinstaller",
                "com.android.chrome"
            )
        )
        assertEquals(
            InstallSourceType.DIRECT_APK,
            DevTelemetryManager.classifyInstallSource(
                "com.google.android.packageinstaller",
                "com.whatsapp"
            )
        )
        assertEquals(
            InstallSourceType.PACKAGE_INSTALLER,
            DevTelemetryManager.classifyInstallSource("com.google.android.packageinstaller", null)
        )
        assertEquals(
            InstallSourceType.ADB_DEV,
            DevTelemetryManager.classifyInstallSource("com.android.shell", null)
        )
        assertEquals(
            InstallSourceType.OTHER,
            DevTelemetryManager.classifyInstallSource("com.example.customstore", null)
        )
        assertEquals(
            InstallSourceType.UNKNOWN,
            DevTelemetryManager.classifyInstallSource(null, "")
        )
    }

    @Test
    fun buildInstallDocId_sanitizesAndCombinesUidAndUuid() {
        val docId = DevTelemetryManager.buildInstallDocId("user/123 abc", "uuid-999!@#")
        assertTrue(docId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))
        assertTrue(docId.startsWith("dev_user123abc_uuid-999"))

        val guestRegex = Regex("^guest_[a-zA-Z0-9_\\-]{12,48}$")
        assertTrue(DevTelemetryManager.buildGuestInstallDocId("abcdef1234567890abcd").matches(guestRegex))
        assertTrue(DevTelemetryManager.buildGuestInstallDocId("short").matches(guestRegex))
        assertTrue(DevTelemetryManager.buildGuestInstallDocId("").matches(guestRegex))
        assertTrue(DevTelemetryManager.buildGuestInstallDocId("a".repeat(80)).matches(guestRegex))

        assertTrue(DevInstallRecord(userId = DevTelemetryManager.GUEST_USER_ID).isGuestRecord)
        assertFalse(DevInstallRecord(userId = "u1").isGuestRecord)
    }

    @Test
    fun formatDurationCompact_formatsSecondsMinutesHoursAndDays() {
        assertEquals("45s", DevTelemetryManager.formatDurationCompact(45, isEnglish = true))
        assertEquals("2m 15s", DevTelemetryManager.formatDurationCompact(135, isEnglish = true))
        assertEquals("1h 30m", DevTelemetryManager.formatDurationCompact(5400, isEnglish = true))
        assertEquals("1j 30m", DevTelemetryManager.formatDurationCompact(5400, isEnglish = false))
        assertEquals("1d 2h", DevTelemetryManager.formatDurationCompact(93600, isEnglish = true))
    }

    @Test
    fun buildAuditHierarchy_groupsByDateThenAdminChronologically() {
        val now = 1_766_275_200_000L // Fixed UTC timestamp
        val logs = listOf(
            AdminAuditLog(
                id = "log1",
                actorUid = "adminA",
                actorName = "Alice Admin",
                action = AdminAuditAction.CREATE.code,
                entityType = AdminAuditEntityType.NEWS.code,
                entityId = "n1",
                entityTitle = "Sunday Service",
                createdAt = Timestamp(Date(now - 60_000L))
            ),
            AdminAuditLog(
                id = "log2",
                actorUid = "adminA",
                actorName = "Alice Admin",
                action = AdminAuditAction.UPDATE.code,
                entityType = AdminAuditEntityType.NEWS.code,
                entityId = "n1",
                entityTitle = "Sunday Service Updated",
                createdAt = Timestamp(Date(now - 10_000L))
            ),
            AdminAuditLog(
                id = "log3",
                actorUid = "adminB",
                actorName = "Bob Admin",
                action = AdminAuditAction.DELETE.code,
                entityType = AdminAuditEntityType.SCHEDULE.code,
                entityId = "s1",
                entityTitle = "Old Event",
                createdAt = Timestamp(Date(now - 90_000_000L))
            )
        )

        val hierarchy = DevTelemetryManager.buildAuditHierarchy(logs, isEnglish = true, nowMs = now)
        assertEquals(2, hierarchy.size)
        assertEquals(2, hierarchy[0].totalEvents)
        assertEquals("Alice Admin", hierarchy[0].adminGroups.first().actorName)
        assertEquals("Sunday Service Updated", hierarchy[0].adminGroups.first().logs.first().entityTitle)
        assertEquals(1, hierarchy[1].totalEvents)
        assertEquals("Bob Admin", hierarchy[1].adminGroups.first().actorName)
        assertFalse(DevTelemetryManager.isRecentlyActive(DevInstallRecord(activeNow = false), now))
    }

    @Test
    fun devDashboardScreen_displaysOverviewInstallsAndAuditHierarchy() {
        val now = System.currentTimeMillis()
        val installs = listOf(
            DevInstallRecord(
                id = "dev_u1_a",
                userId = "u1",
                userName = "John Doe",
                userEmail = "john@example.com",
                installSource = InstallSourceType.DRIVE_APK.code,
                installerPackage = "com.google.android.packageinstaller",
                initiatingPackage = "com.google.android.apps.docs",
                appVersionName = "1.2.0",
                appVersionCode = 12,
                deviceModel = "Samsung SM-A556E",
                osVersion = "Android 15 (API 35)",
                firstInstallTimeMs = now - 86_400_000L,
                sessionCount = 7,
                totalActiveSeconds = 3_900L,
                lastSessionSeconds = 420L,
                activeNow = true,
                lastScreen = "news",
                lastActiveAt = Timestamp(Date(now - 30_000L))
            ),
            DevInstallRecord(
                id = "guest_abcdef1234567890abcd",
                userId = DevTelemetryManager.GUEST_USER_ID,
                userName = "Guest",
                userEmail = null,
                installSource = InstallSourceType.GOOGLE_PLAY.code,
                installerPackage = "com.android.vending",
                appVersionName = "1.2.0",
                appVersionCode = 12,
                deviceModel = "Pixel 8",
                osVersion = "Android 15 (API 35)",
                firstInstallTimeMs = now - 43_200_000L,
                sessionCount = 2,
                totalActiveSeconds = 240L,
                lastSessionSeconds = 120L,
                activeNow = false,
                lastScreen = "main",
                lastActiveAt = Timestamp(Date(now - 600_000L))
            )
        )
        val auditLogs = listOf(
            AdminAuditLog(
                id = "a1",
                actorUid = "adm1",
                actorName = "Elder Daniel",
                actorEmail = "daniel@example.com",
                action = AdminAuditAction.CREATE.code,
                entityType = AdminAuditEntityType.MEMBER.code,
                entityId = "m1",
                entityTitle = "Added Sarah Ling",
                details = "Baptism: DIBAPTIS",
                createdAt = Timestamp(Date(now - 120_000L))
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    DevDashboardScreen(
                        ownerEmail = "raxxon47@gmail.com",
                        installsState = UiState.Success(installs),
                        auditLogsState = UiState.Success(auditLogs),
                        registeredUsersCount = 5,
                        onDeleteInstallRecord = {},
                        onDeleteAuditLog = {},
                        onClearAllAuditLogs = {}
                    )
                }
            }
        }

        // Overview shows console header, owner email, and install source breakdown
        composeTestRule.onNodeWithText("dev/ console").assertIsDisplayed()
        composeTestRule.onNodeWithText("raxxon47@gmail.com").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(hasText("Install Sources"))
        composeTestRule.onNodeWithText("Install Sources").assertIsDisplayed()

        // Switch to Installs sub-tab and verify both signed-in and guest badge + Guest filter chip
        composeTestRule.onNodeWithTag("dev_dashboard_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("dev_subtab_installs").performClick()
        composeTestRule.onNodeWithText("John Doe").assertIsDisplayed()
        composeTestRule.onNodeWithText("Google Drive APK").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_filter_guest").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(hasText("Guest Device"))
        composeTestRule.onNodeWithText("Guest Device").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_install_guest_badge_guest_abcdef1234567890abcd").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dev_dashboard_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("dev_filter_all").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dev_install_search").performTextInput("nobody")
        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(hasText("No matching installs"))
        composeTestRule.onNodeWithText("No matching installs").assertIsDisplayed()

        // Switch to Audit sub-tab and verify hierarchical timeline node
        composeTestRule.onNodeWithTag("dev_dashboard_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("dev_subtab_audit").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(hasText("Added Sarah Ling"))
        composeTestRule.onNodeWithText("Elder Daniel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Added Sarah Ling").assertIsDisplayed()
    }

    @Test
    fun customThemeColors_normalizesHexRoundTripsHslAndBuildsSchemes() {
        assertEquals("#0F4C81", CustomThemeColors.normalizeHex("0f4c81", "#000000"))
        assertEquals("#165B50", CustomThemeColors.normalizeHex("not-a-hex", "#165B50"))
        assertTrue(CustomThemeColors.isValidHex("#AABBCC"))
        assertTrue(CustomThemeColors.isValidHex("aabbcc"))
        assertFalse(CustomThemeColors.isValidHex("#12345"))
        assertFalse(CustomThemeColors.isValidHex("blue"))

        val source = CustomThemeColors.parseColor("#0F4C81", androidx.compose.ui.graphics.Color.Black)
        val hsl = CustomThemeColors.colorToHsl(source)
        val roundTripped = CustomThemeColors.hslToColor(hsl[0], hsl[1], hsl[2])
        assertEquals("#0F4C81", CustomThemeColors.toHex(roundTripped))

        val darkDerived = CustomThemeColors.deriveDarkColor("#0F4C81", isAccent = true)
        assertTrue(CustomThemeColors.isValidHex(darkDerived))

        val presets = CustomThemeColors.starterPresets()
        assertTrue(presets.size >= 6)
        assertTrue(presets.any { it.id == "starter_ocean" && it.name == "Ocean Sapphire" })

        val config = presets.first { it.id == "starter_ocean" }.toGlobalConfig(enabled = true)
        val light = CustomThemeColors.buildLightColorScheme(config)
        val dark = CustomThemeColors.buildDarkColorScheme(config)
        assertEquals("#0F4C81", CustomThemeColors.toHex(light.primary))
        assertEquals(config.darkPrimaryHex, CustomThemeColors.toHex(dark.primary))
    }

    @Test
    fun devDashboardScreen_themeStudioSelectsStarterAndPushesGlobally() {
        var savedPreset: com.example.data.CustomUiThemePreset? = null
        var pushedGlobally = false

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    DevDashboardScreen(
                        ownerEmail = "raxxon47@gmail.com",
                        installsState = UiState.Success(emptyList()),
                        auditLogsState = UiState.Success(emptyList()),
                        registeredUsersCount = 3,
                        onDeleteInstallRecord = {},
                        onDeleteAuditLog = {},
                        onClearAllAuditLogs = {},
                        onSaveThemePreset = { preset, alsoPush ->
                            savedPreset = preset
                            pushedGlobally = alsoPush
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("dev_subtab_theme").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dev_theme_preview_card"))
        composeTestRule.onNodeWithTag("dev_theme_preview_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dev_theme_name_input"))
        composeTestRule.onNodeWithTag("dev_theme_name_input").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dev_theme_starter_starter_ocean"))
        composeTestRule.onNodeWithTag("dev_theme_starter_starter_ocean").performClick()

        composeTestRule.onNodeWithTag("dev_dashboard_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dev_theme_push_global_btn"))
        composeTestRule.onNodeWithTag("dev_theme_push_global_btn").performClick()

        assertEquals("Ocean Sapphire", savedPreset?.name)
        assertTrue(pushedGlobally)
        assertEquals("#0F4C81", savedPreset?.lightPrimaryHex)
    }

    @Test
    fun churchAdminViewDropdownPill_opensAndSwitchesAdminAndUserView() {
        var selectedMode = "ADMIN"

        composeTestRule.setContent {
            CompositionLocalProvider(LocalAppLanguage provides AppLanguage.EN) {
                BuletinSibTheme {
                    ChurchAdminViewDropdownPill(
                        isViewingAsNormalUser = false,
                        testTag = "hero_admin_pill",
                        onSelectAdminView = { selectedMode = "ADMIN" },
                        onSelectUserView = { selectedMode = "USER" }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("hero_admin_pill").performClick()
        composeTestRule.onNodeWithTag("header_dropdown_user_view").assertIsDisplayed().performClick()
        assertEquals("USER", selectedMode)

        composeTestRule.onNodeWithTag("hero_admin_pill").performClick()
        composeTestRule.onNodeWithTag("header_dropdown_admin_view").assertIsDisplayed().performClick()
        assertEquals("ADMIN", selectedMode)
    }
}

