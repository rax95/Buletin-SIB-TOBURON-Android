package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.data.APK_BACKUP_ALLOWED_EMAIL
import com.example.data.APK_BACKUP_ALLOWED_UID
import com.example.data.ApkDriveBackupState
import com.example.data.UiState
import com.example.data.buildDriveBackupFileName
import com.example.data.formatApkByteSize
import com.example.data.isApkBackupAuthorizedAccount
import com.example.data.isApkBackupAvailableForSession
import com.example.data.isTrustedGoogleDriveUploadUrl
import com.example.ui.components.AdminApkDriveBackupCard
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ProfileAdminScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ApkDriveBackupTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `isApkBackupAuthorizedAccount allows only designated UID or raxxon47 email`() {
        assertTrue(isApkBackupAuthorizedAccount(APK_BACKUP_ALLOWED_UID, null))
        assertTrue(isApkBackupAuthorizedAccount("  $APK_BACKUP_ALLOWED_UID  ", ""))
        assertTrue(isApkBackupAuthorizedAccount("other-uid", APK_BACKUP_ALLOWED_EMAIL))
        assertTrue(isApkBackupAuthorizedAccount(null, "  Raxxon47@GMAIL.com "))

        assertFalse(isApkBackupAuthorizedAccount("another-admin-uid", "admin@example.com"))
        assertFalse(isApkBackupAuthorizedAccount(null, null))
        assertFalse(isApkBackupAuthorizedAccount("", ""))
        assertFalse(isApkBackupAuthorizedAccount("VafbBwDBmNSOQfRZevYXDSY9p3j2_extra", "other@gmail.com"))
    }

    @Test
    fun `isApkBackupAvailableForSession allows Guest Mode or designated account only`() {
        assertTrue(isApkBackupAvailableForSession(isGuest = true, uid = null, email = null))
        assertTrue(isApkBackupAvailableForSession(isGuest = false, uid = APK_BACKUP_ALLOWED_UID, email = null))
        assertTrue(isApkBackupAvailableForSession(isGuest = false, uid = "any", email = APK_BACKUP_ALLOWED_EMAIL))
        assertFalse(isApkBackupAvailableForSession(isGuest = false, uid = "other_uid", email = "user@example.com"))
    }

    @Test
    fun `isTrustedGoogleDriveUploadUrl validates HTTPS googleapis host strictly`() {
        assertTrue(
            isTrustedGoogleDriveUploadUrl(
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&upload_id=abc123"
            )
        )
        assertFalse(
            isTrustedGoogleDriveUploadUrl(
                "http://www.googleapis.com/upload/drive/v3/files?uploadType=resumable"
            )
        )
        assertFalse(isTrustedGoogleDriveUploadUrl("https://evil.example.com/upload"))
        assertFalse(isTrustedGoogleDriveUploadUrl("https://www.googleapis.com.evil.com/upload"))
        assertFalse(isTrustedGoogleDriveUploadUrl("not a url"))
        assertFalse(isTrustedGoogleDriveUploadUrl(""))
    }

    @Test
    fun `buildDriveBackupFileName and formatApkByteSize produce clean readable values`() {
        val name = buildDriveBackupFileName(
            versionName = "1.4.2-beta",
            versionCode = 24,
            timestampMillis = 1_700_000_000_000L
        )
        assertTrue(name.startsWith("SIB-Toburon-v1.4.2-beta-b24-"))
        assertTrue(name.endsWith(".apk"))

        assertEquals("0 B", formatApkByteSize(0L))
        assertEquals("512 B", formatApkByteSize(512L))
        assertEquals("5 KB", formatApkByteSize(5L * 1024L))
        assertEquals("12.5 MB", formatApkByteSize((12.5 * 1024.0 * 1024.0).toLong()))
    }

    @Test
    fun `AdminScreen hides APK Drive backup card for other admins`() {
        renderAdminScreen(
            uid = "other_admin_uid_123",
            email = "otheradmin@sibtoburon.org"
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_card").assertDoesNotExist()
        composeRule.onNodeWithTag("admin_backup_apk_drive_button").assertDoesNotExist()
    }

    @Test
    fun `AdminScreen shows APK Drive backup card for target UID and triggers callback`() {
        var clicked = 0
        renderAdminScreen(
            uid = APK_BACKUP_ALLOWED_UID,
            email = "",
            onBackupApkToDrive = { clicked++ }
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_backup_apk_drive_button").performScrollTo().performClick()
        assertEquals(1, clicked)
    }

    @Test
    fun `AdminScreen shows APK Drive backup card for raxxon47 email`() {
        renderAdminScreen(
            uid = "different_device_uid",
            email = "Raxxon47@gmail.com"
        )
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_backup_apk_drive_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `AdminApkDriveBackupCard displays upload progress state`() {
        composeRule.setContent {
            MaterialTheme {
                AdminApkDriveBackupCard(
                    backupState = ApkDriveBackupState.Uploading(
                        fileName = "SIB-Toburon-v1.0-b1.apk",
                        bytesUploaded = 5_242_880L,
                        totalBytes = 10_485_760L
                    ),
                    onBackupClick = {},
                    onOpenDriveLink = {},
                    onCopyDriveLink = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_progress").assertIsDisplayed()
    }

    @Test
    fun `AdminApkDriveBackupCard displays success banner and triggers link actions`() {
        var copiedUrl: String? = null
        var openedUrl: String? = null

        composeRule.setContent {
            MaterialTheme {
                AdminApkDriveBackupCard(
                    backupState = ApkDriveBackupState.Success(
                        fileId = "drive-file-1",
                        fileName = "SIB-Toburon-v1.0-b1.apk",
                        sizeBytes = 10_485_760L,
                        webViewLink = "https://drive.google.com/file/d/drive-file-1/view",
                        folderName = "SIB Toburon APK Backups",
                        completedAtMillis = 1_700_000_000_000L
                    ),
                    onBackupClick = {},
                    onOpenDriveLink = { openedUrl = it },
                    onCopyDriveLink = { copiedUrl = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_success").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_apk_drive_copy_link").performClick()
        composeRule.onNodeWithTag("admin_apk_drive_open_link").performClick()
        assertEquals("https://drive.google.com/file/d/drive-file-1/view", copiedUrl)
        assertEquals("https://drive.google.com/file/d/drive-file-1/view", openedUrl)
    }

    @Test
    fun `AdminApkDriveBackupCard displays error banner`() {
        composeRule.setContent {
            MaterialTheme {
                AdminApkDriveBackupCard(
                    backupState = ApkDriveBackupState.Error("Drive upload failed"),
                    onBackupClick = {},
                    onOpenDriveLink = {},
                    onCopyDriveLink = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_apk_drive_backup_error").assertIsDisplayed()
    }

    @Test
    fun `Guest Mode shows APK Drive backup button and triggers callback without sign-in`() {
        var clicked = 0
        composeRule.setContent {
            MaterialTheme {
                ProfileAdminScreen(
                    isGuest = true,
                    uid = null,
                    email = null,
                    googleDisplayName = null,
                    userProfile = null,
                    ownMemberDetail = null,
                    bookmarks = emptyList(),
                    isAdmin = false,
                    appVersionConfig = null,
                    newsCount = 4,
                    schedulesCount = 2,
                    galleryCount = 6,
                    isBusy = false,
                    onSaveProfile = { _, _, _ -> },
                    onFillOrEditMemberDetails = {},
                    onUpdateProfilePhoto = { _, _ -> },
                    onProfilePhotoError = {},
                    onOpenBookmark = {},
                    onRemoveBookmark = { _, _ -> },
                    onOpenUpdateNotice = {},
                    onUidCopied = {},
                    onNotificationPrefsUpdated = { _, _, _, _ -> },
                    onGoogleSignInSuccess = {},
                    onExitGuestMode = {},
                    onSignOutClick = {},
                    apkBackupState = ApkDriveBackupState.Idle,
                    onBackupApkToDrive = { clicked++ }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("guest_account_list")
            .performScrollToNode(hasTestTag("guest_backup_apk_drive_button"))
        composeRule.onNodeWithTag("guest_apk_drive_backup_card").assertIsDisplayed()
        composeRule.onNodeWithTag("guest_backup_apk_drive_button").assertIsDisplayed().performClick()
        assertEquals(1, clicked)
    }

    private fun renderAdminScreen(
        uid: String,
        email: String,
        onBackupApkToDrive: () -> Unit = {}
    ) {
        composeRule.setContent {
            MaterialTheme {
                AdminScreen(
                    newsCount = 3,
                    schedulesCount = 2,
                    galleryCount = 5,
                    membersCount = 10,
                    membersState = UiState.Success(emptyList()),
                    searchQuery = "",
                    isBusy = false,
                    selectedMemberDetail = null,
                    isLoadingDetail = false,
                    adminMembers = emptyList(),
                    registeredUsers = emptyList(),
                    currentAdminUid = uid,
                    appVersionConfig = null,
                    memberRegistrationConfig = null,
                    mainThemeConfig = null,
                    newsCoverPresets = emptyList(),
                    onSearchQueryChange = {},
                    onMemberClick = {},
                    onDismissMemberDetail = {},
                    onAddMember = {},
                    onEditMember = {},
                    onDeleteMember = {},
                    onScanMemberQrClick = {},
                    onExportMembersClick = {},
                    onSaveMainTheme = { _, _, _, _, _ -> },
                    onToggleChristmasMode = {},
                    onResetMainTheme = {},
                    onSaveNewsCoverPreset = { _, _, _, _, _, _, _ -> },
                    onDeleteNewsCoverPreset = { _, _ -> },
                    onOpenAddAdminDialog = {},
                    onRemoveAdminMember = { _, _ -> },
                    onCopyUid = {},
                    onManageAppVersionClick = {},
                    onEnsureMemberRegistrationConfig = {},
                    onSaveMemberRegistrationConfig = { _, _, _ -> },
                    onRegenerateMemberRegistrationToken = {},
                    onCopyRegistrationLink = {},
                    currentAdminEmail = email,
                    apkBackupState = ApkDriveBackupState.Idle,
                    onBackupApkToDrive = onBackupApkToDrive
                )
            }
        }
    }
}
