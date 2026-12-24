package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class InstallSourceType(val code: String) {
    GOOGLE_PLAY("GOOGLE_PLAY"),
    DRIVE_APK("DRIVE_APK"),
    SIDELOAD_BROWSER("SIDELOAD_BROWSER"),
    PACKAGE_INSTALLER("PACKAGE_INSTALLER"),
    DIRECT_APK("DIRECT_APK"),
    ADB_DEV("ADB_DEV"),
    OTHER("OTHER"),
    UNKNOWN("UNKNOWN");

    fun label(isEnglish: Boolean): String = when (this) {
        GOOGLE_PLAY -> "Google Play"
        DRIVE_APK -> if (isEnglish) "Google Drive APK" else "APK Google Drive"
        SIDELOAD_BROWSER -> if (isEnglish) "Browser Download" else "Muat Turun Pelayar"
        PACKAGE_INSTALLER -> if (isEnglish) "File / APK Installer" else "Pemasang Fail / APK"
        DIRECT_APK -> if (isEnglish) "Messaging App APK" else "APK Aplikasi Mesej"
        ADB_DEV -> if (isEnglish) "ADB / Developer" else "ADB / Pembangun"
        OTHER -> if (isEnglish) "Other Source" else "Sumber Lain"
        UNKNOWN -> if (isEnglish) "Unknown" else "Tidak Diketahui"
    }

    val isSideload: Boolean
        get() = this != GOOGLE_PLAY && this != ADB_DEV && this != UNKNOWN

    companion object {
        fun fromCode(raw: String?): InstallSourceType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UNKNOWN
    }
}

enum class AdminAuditAction(val code: String) {
    CREATE("CREATE"),
    UPDATE("UPDATE"),
    DELETE("DELETE");

    fun label(isEnglish: Boolean): String = when (this) {
        CREATE -> if (isEnglish) "Added" else "Tambah"
        UPDATE -> if (isEnglish) "Updated" else "Kemas Kini"
        DELETE -> if (isEnglish) "Deleted" else "Padam"
    }

    companion object {
        fun fromCode(raw: String?): AdminAuditAction =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UPDATE
    }
}

enum class AdminAuditEntityType(val code: String) {
    NEWS("NEWS"),
    SCHEDULE("SCHEDULE"),
    GALLERY("GALLERY"),
    MEMBER("MEMBER"),
    ADMIN("ADMIN"),
    INFO_SECTION("INFO_SECTION"),
    INFO_ENTRY("INFO_ENTRY"),
    CHECKLIST("CHECKLIST"),
    CONFIG("CONFIG"),
    CATEGORY("CATEGORY"),
    PRESET("PRESET"),
    DISCUSSION("DISCUSSION");

    fun label(isEnglish: Boolean): String = when (this) {
        NEWS -> if (isEnglish) "News" else "Berita"
        SCHEDULE -> if (isEnglish) "Schedule" else "Jadual"
        GALLERY -> if (isEnglish) "Gallery" else "Galeri"
        MEMBER -> if (isEnglish) "Member" else "Ahli"
        ADMIN -> "Admin"
        INFO_SECTION -> if (isEnglish) "Info Section" else "Seksyen Info"
        INFO_ENTRY -> if (isEnglish) "Info Entry" else "Entri Info"
        CHECKLIST -> "Checklist"
        CONFIG -> if (isEnglish) "Config" else "Konfigurasi"
        CATEGORY -> if (isEnglish) "Category" else "Kategori"
        PRESET -> if (isEnglish) "Preset" else "Praset"
        DISCUSSION -> if (isEnglish) "Discussion" else "Perbincangan"
    }

    companion object {
        fun fromCode(raw: String?): AdminAuditEntityType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: CONFIG
    }
}

@Keep
@IgnoreExtraProperties
data class DevInstallRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String? = null,
    val userName: String = "",
    val installSource: String = InstallSourceType.UNKNOWN.code,
    val installerPackage: String? = null,
    val initiatingPackage: String? = null,
    val appVersionName: String = "",
    val appVersionCode: Int = 1,
    val deviceModel: String = "",
    val osVersion: String = "",
    val firstInstallTimeMs: Long = 0L,
    val sessionCount: Int = 0,
    val totalActiveSeconds: Long = 0L,
    val lastSessionSeconds: Long = 0L,
    val activeNow: Boolean = false,
    val lastScreen: String = "main",
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val sourceType: InstallSourceType
        get() = InstallSourceType.fromCode(installSource)

    val isGuestRecord: Boolean
        get() = userId == DevTelemetryManager.GUEST_USER_ID
}

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorEmail: String? = null,
    val action: String = AdminAuditAction.UPDATE.code,
    val entityType: String = AdminAuditEntityType.CONFIG.code,
    val entityId: String = "",
    val entityTitle: String = "",
    val details: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val actionType: AdminAuditAction
        get() = AdminAuditAction.fromCode(action)

    val entity: AdminAuditEntityType
        get() = AdminAuditEntityType.fromCode(entityType)
}

data class DevAdminDirectoryEntry(
    val actorKey: String,
    val uid: String,
    val displayName: String,
    val email: String?,
    val roleTitle: String,
    val isOwner: Boolean,
    val isCurrentAdmin: Boolean,
    val isActiveNow: Boolean,
    val lastActiveAt: Timestamp?,
    val totalActiveSeconds: Long,
    val createCount: Int,
    val updateCount: Int,
    val deleteCount: Int,
    val lastActionAt: Timestamp?,
    val lastActionTitle: String?
) {
    val totalActions: Int
        get() = createCount + updateCount + deleteCount
}

