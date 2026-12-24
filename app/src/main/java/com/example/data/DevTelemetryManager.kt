package com.example.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DevDeviceSnapshot(
    val installUuid: String,
    val installSource: InstallSourceType,
    val installerPackage: String?,
    val initiatingPackage: String?,
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceModel: String,
    val osVersion: String,
    val firstInstallTimeMs: Long
)

data class AuditDateGroup(
    val dateKey: String,
    val displayDate: String,
    val totalEvents: Int,
    val adminGroups: List<AuditAdminGroup>
)

data class AuditAdminGroup(
    val actorKey: String,
    val actorUid: String,
    val actorName: String,
    val actorEmail: String?,
    val logs: List<AdminAuditLog>
)

object DevTelemetryManager {
    private const val PREFS_NAME = "sib_dev_telemetry_prefs"
    private const val KEY_INSTALL_UUID = "install_uuid"
    private const val KEY_GUEST_DOC_CREATED_PREFIX = "guest_doc_created_"
    private const val MAX_ID_LEN = 120
    const val GUEST_USER_ID = "guest"
    const val ACTIVE_NOW_THRESHOLD_MS = 3 * 60 * 1000L
    const val ACTIVE_TODAY_THRESHOLD_MS = 24 * 60 * 60 * 1000L
    const val ACTIVE_7D_THRESHOLD_MS = 7 * 24 * 60 * 60 * 1000L

    private val invalidIdChars = Regex("[^a-zA-Z0-9_\\-]")

    /**
     * Generates or loads a privacy-safe, app-scoped random UUID (no IMEI/MAC/SSAID).
     */
    fun getOrCreateInstallUuid(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_INSTALL_UUID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString().replace("-", "").take(20)
        prefs.edit().putString(KEY_INSTALL_UUID, created).apply()
        return created
    }

    /**
     * Tracks locally whether the write-only guest install document has been created,
     * avoiding disallowed guest get() reads against Firestore.
     */
    fun isGuestDocCreated(context: Context, installUuid: String): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean("$KEY_GUEST_DOC_CREATED_PREFIX$installUuid", false)
    }

    fun markGuestDocCreated(context: Context, installUuid: String, created: Boolean) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean("$KEY_GUEST_DOC_CREATED_PREFIX$installUuid", created).apply()
    }

    /**
     * Builds a deterministic, Firestore-rule-safe document ID combining user UID and per-install UUID.
     */
    fun buildInstallDocId(uid: String, installUuid: String): String {
        val safeUid = uid.replace(invalidIdChars, "").take(28).ifBlank { "user" }
        val safeUuid = installUuid.replace(invalidIdChars, "").take(24).ifBlank { "install" }
        return "dev_${safeUid}_${safeUuid}".take(MAX_ID_LEN)
    }

    /**
     * Builds a Firestore-rule-safe write-only guest install doc ID matching ^guest_[a-zA-Z0-9_\-]{12,48}$.
     */
    fun buildGuestInstallDocId(installUuid: String): String {
        val cleaned = installUuid.replace(invalidIdChars, "")
        val safeUuid = when {
            cleaned.length >= 12 -> cleaned.take(48)
            cleaned.isEmpty() -> "guestinstall01"
            else -> cleaned.padEnd(12, '0')
        }
        return "guest_$safeUuid"
    }

    /**
     * Classifies where the app was installed from using Android's installer package metadata.
     */
    fun classifyInstallSource(
        installerPackage: String?,
        initiatingPackage: String?
    ): InstallSourceType {
        val candidates = listOfNotNull(initiatingPackage, installerPackage)
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }

        if (candidates.isEmpty()) return InstallSourceType.UNKNOWN

        for (pkg in candidates) {
            if (pkg == "com.android.vending" || pkg == "com.google.android.feedback") {
                return InstallSourceType.GOOGLE_PLAY
            }
            if (pkg == "com.google.android.apps.docs" || pkg.contains("googledrive")) {
                return InstallSourceType.DRIVE_APK
            }
            if (pkg == "com.android.shell" || pkg.contains("adb")) {
                return InstallSourceType.ADB_DEV
            }
            if (isBrowserPackage(pkg)) {
                return InstallSourceType.SIDELOAD_BROWSER
            }
            if (isMessagingPackage(pkg)) {
                return InstallSourceType.DIRECT_APK
            }
        }

        if (candidates.any { it.contains("packageinstaller") || it.contains("filemanager") || it.contains("documentsui") || it.contains("myfiles") }) {
            return InstallSourceType.PACKAGE_INSTALLER
        }

        return InstallSourceType.OTHER
    }

    private fun isBrowserPackage(pkg: String): Boolean {
        return pkg.contains("chrome") ||
            pkg.contains("browser") ||
            pkg.contains("firefox") ||
            pkg.contains("mozilla") ||
            pkg.contains("opera") ||
            pkg.contains("emmx") ||
            pkg.contains("duckduckgo") ||
            pkg.contains("brave") ||
            pkg.contains("vivaldi") ||
            pkg.contains("samsunginternet") ||
            pkg.contains("sbrowser")
    }

    private fun isMessagingPackage(pkg: String): Boolean {
        return pkg.contains("whatsapp") ||
            pkg.contains("telegram") ||
            pkg.contains("messenger") ||
            pkg.contains("orca") ||
            pkg.contains("viber") ||
            pkg.contains("line.android") ||
            pkg.contains("wechat") ||
            pkg.contains("signal") ||
            pkg.contains("nearby") ||
            pkg.contains("shareit") ||
            pkg.contains("xender") ||
            pkg.contains("zapya")
    }

    @Suppress("DEPRECATION")
    fun collectDeviceSnapshot(context: Context): DevDeviceSnapshot {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkgName = appContext.packageName

        var installerPackage: String? = null
        var initiatingPackage: String? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val info = pm.getInstallSourceInfo(pkgName)
                installerPackage = info.installingPackageName?.take(120)
                initiatingPackage = info.initiatingPackageName?.take(120)
            } else {
                installerPackage = pm.getInstallerPackageName(pkgName)?.take(120)
            }
        } catch (_: Exception) {
            // Leave null if system denies package query
        }

        var versionName = "1.0"
        var versionCode = 1
        var firstInstallTimeMs = System.currentTimeMillis()
        try {
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(pkgName, 0)
            }
            versionName = (pkgInfo.versionName ?: "1.0").trim().ifBlank { "1.0" }.take(32)
            versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode.coerceIn(1L, 1_000_000L).toInt()
            } else {
                pkgInfo.versionCode.coerceIn(1, 1_000_000)
            }
            firstInstallTimeMs = pkgInfo.firstInstallTime.coerceIn(0L, 9_999_999_999_999L)
        } catch (_: Exception) {
            // Fallback values above
        }

        val manufacturer = (Build.MANUFACTURER ?: "").trim()
        val model = (Build.MODEL ?: "Android").trim()
        val deviceModel = when {
            manufacturer.isBlank() -> model
            model.lowercase(Locale.ROOT).startsWith(manufacturer.lowercase(Locale.ROOT)) -> model
            else -> "$manufacturer $model"
        }.ifBlank { "Android Device" }.take(80)

        val release = (Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT.toString()).trim()
        val osVersion = "Android $release (API ${Build.VERSION.SDK_INT})".take(32)

        return DevDeviceSnapshot(
            installUuid = getOrCreateInstallUuid(appContext),
            installSource = classifyInstallSource(installerPackage, initiatingPackage),
            installerPackage = installerPackage?.takeIf { it.isNotBlank() },
            initiatingPackage = initiatingPackage?.takeIf { it.isNotBlank() },
            appVersionName = versionName,
            appVersionCode = versionCode,
            deviceModel = deviceModel,
            osVersion = osVersion,
            firstInstallTimeMs = firstInstallTimeMs
        )
    }

    fun isRecentlyActive(record: DevInstallRecord, nowMs: Long = System.currentTimeMillis()): Boolean {
        val lastMs = record.lastActiveAt?.toDate()?.time ?: return false
        return record.activeNow && (nowMs - lastMs) <= ACTIVE_NOW_THRESHOLD_MS
    }

    fun isActiveWithin(record: DevInstallRecord, windowMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        val lastMs = record.lastActiveAt?.toDate()?.time ?: return false
        return (nowMs - lastMs) <= windowMs
    }

    fun formatDurationCompact(totalSeconds: Long, isEnglish: Boolean): String {
        val clamped = totalSeconds.coerceAtLeast(0L)
        if (clamped < 60L) return "${clamped}s"
        val days = clamped / 86_400L
        val hours = (clamped % 86_400L) / 3_600L
        val minutes = (clamped % 3_600L) / 60L
        val seconds = clamped % 60L
        val h = if (isEnglish) "h" else "j"
        val d = if (isEnglish) "d" else "h"
        return when {
            days > 0 -> "${days}$d ${hours}$h"
            hours > 0 -> "${hours}$h ${minutes}m"
            minutes >= 10 -> "${minutes}m"
            seconds > 0 -> "${minutes}m ${seconds}s"
            else -> "${minutes}m"
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?, isEnglish: Boolean, nowMs: Long = System.currentTimeMillis()): String {
        val ms = timestamp?.toDate()?.time ?: return if (isEnglish) "Just now" else "Baru sahaja"
        val diff = (nowMs - ms).coerceAtLeast(0L)
        val seconds = diff / 1000L
        val minutes = seconds / 60L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            seconds < 45L -> if (isEnglish) "Just now" else "Baru sahaja"
            minutes < 60L -> if (isEnglish) "${minutes}m ago" else "${minutes}m lalu"
            hours < 24L -> if (isEnglish) "${hours}h ago" else "${hours}j lalu"
            days < 7L -> if (isEnglish) "${days}d ago" else "${days}h lalu"
            else -> {
                val fmt = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
                fmt.format(Date(ms))
            }
        }
    }

    fun formatDateTimeFull(ms: Long): String {
        if (ms <= 0L) return "-"
        val fmt = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())
        return fmt.format(Date(ms))
    }

    fun formatTimeOnly(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "--:--:--"
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(date)
    }

    /**
     * Groups audit logs into a timestamp hierarchy: Date -> Admin -> chronological timeline events (newest first).
     */
    fun buildAuditHierarchy(
        logs: List<AdminAuditLog>,
        isEnglish: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): List<AuditDateGroup> {
        if (logs.isEmpty()) return emptyList()
        val locale = Locale.getDefault()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = SimpleDateFormat("EEEE, d MMM yyyy", locale)
        val todayKey = keyFmt.format(Date(nowMs))
        val yesterdayKey = keyFmt.format(Date(nowMs - 86_400_000L))

        val sorted = logs.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }

        return sorted
            .groupBy { log ->
                val date = log.createdAt?.toDate() ?: Date(nowMs)
                keyFmt.format(date)
            }
            .entries
            .sortedByDescending { it.key }
            .map { (dateKey, dayLogs) ->
                val sampleDate = dayLogs.firstOrNull()?.createdAt?.toDate() ?: Date(nowMs)
                val formattedDate = displayFmt.format(sampleDate)
                val displayDate = when (dateKey) {
                    todayKey -> if (isEnglish) "Today · $formattedDate" else "Hari Ini · $formattedDate"
                    yesterdayKey -> if (isEnglish) "Yesterday · $formattedDate" else "Semalam · $formattedDate"
                    else -> formattedDate
                }

                val adminGroups = dayLogs
                    .groupBy { it.actorUid.ifBlank { it.actorEmail ?: it.actorName } }
                    .entries
                    .sortedByDescending { entry ->
                        entry.value.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
                    }
                    .map { (actorKey, actorLogs) ->
                        val newest = actorLogs.first()
                        AuditAdminGroup(
                            actorKey = actorKey,
                            actorUid = newest.actorUid,
                            actorName = newest.actorName.ifBlank { "Admin" },
                            actorEmail = newest.actorEmail,
                            logs = actorLogs.sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                        )
                    }

                AuditDateGroup(
                    dateKey = dateKey,
                    displayDate = displayDate,
                    totalEvents = dayLogs.size,
                    adminGroups = adminGroups
                )
            }
    }

    /**
     * Builds a complete directory of every admin: bootstrapped owner, all delegated admins in /admins,
     * and any former/removed admin appearing in auditLogs, enriched with profile emails and device telemetry.
     */
    fun buildAdminDirectory(
        ownerUid: String,
        ownerEmail: String,
        adminMembers: List<AdminMember>,
        registeredUsers: List<UserProfile>,
        installs: List<DevInstallRecord>,
        auditLogs: List<AdminAuditLog>,
        nowMs: Long = System.currentTimeMillis()
    ): List<DevAdminDirectoryEntry> {
        val normalizedOwnerEmail = ownerEmail.trim().lowercase(Locale.ROOT)
        val usersById = registeredUsers.filter { it.id.isNotBlank() }.associateBy { it.id }
        val usersByEmail = registeredUsers
            .filter { it.email.isNotBlank() }
            .associateBy { it.email.trim().lowercase(Locale.ROOT) }
        val adminsById = adminMembers.filter { it.id.isNotBlank() }.associateBy { it.id }

        val logsByActorKey = auditLogs.groupBy { it.actorUid.ifBlank { it.actorEmail ?: it.actorName } }
        val orderedKeys = linkedSetOf<String>()

        if (ownerUid.isNotBlank()) {
            orderedKeys.add(ownerUid)
        } else if (normalizedOwnerEmail.isNotBlank()) {
            orderedKeys.add(normalizedOwnerEmail)
        }
        adminMembers.forEach { member ->
            if (member.id.isNotBlank()) orderedKeys.add(member.id)
        }
        logsByActorKey.keys.forEach { key ->
            if (key.isNotBlank()) orderedKeys.add(key)
        }

        // Deduplicate if owner was added by email fallback while also present by UID in logs/admins
        val ownerUidFromLogsOrUsers = when {
            ownerUid.isNotBlank() -> ownerUid
            normalizedOwnerEmail.isNotBlank() -> {
                usersByEmail[normalizedOwnerEmail]?.id
                    ?: auditLogs.firstOrNull {
                        it.actorEmail?.trim()?.lowercase(Locale.ROOT) == normalizedOwnerEmail &&
                            it.actorUid.isNotBlank()
                    }?.actorUid
                    ?: ""
            }
            else -> ""
        }
        if (ownerUidFromLogsOrUsers.isNotBlank() && orderedKeys.contains(normalizedOwnerEmail)) {
            orderedKeys.remove(normalizedOwnerEmail)
            orderedKeys.add(ownerUidFromLogsOrUsers)
        }

        return orderedKeys.map { key ->
            val adminDoc = adminsById[key]
            val userDoc = usersById[key] ?: if (key == normalizedOwnerEmail) usersByEmail[key] else null
            val actorLogs = logsByActorKey[key].orEmpty()
                .sortedByDescending { it.createdAt?.toDate()?.time ?: Long.MIN_VALUE }
            val newestLog = actorLogs.firstOrNull()

            val resolvedEmail = userDoc?.email?.takeIf { it.isNotBlank() }
                ?: newestLog?.actorEmail?.takeIf { it.isNotBlank() }
                ?: if (key == ownerUidFromLogsOrUsers && ownerEmail.isNotBlank()) ownerEmail else null
            val normalizedEmail = resolvedEmail?.trim()?.lowercase(Locale.ROOT).orEmpty()

            val isOwner = (ownerUidFromLogsOrUsers.isNotBlank() && key == ownerUidFromLogsOrUsers) ||
                (normalizedOwnerEmail.isNotBlank() && normalizedEmail == normalizedOwnerEmail) ||
                (normalizedOwnerEmail.isNotBlank() && key == normalizedOwnerEmail)
            val isCurrentAdmin = isOwner || adminDoc != null

            val resolvedUid = when {
                adminDoc != null -> adminDoc.id
                userDoc != null -> userDoc.id
                newestLog?.actorUid?.isNotBlank() == true -> newestLog.actorUid
                isOwner && ownerUidFromLogsOrUsers.isNotBlank() -> ownerUidFromLogsOrUsers
                else -> key
            }

            val resolvedName = adminDoc?.displayName?.takeIf { it.isNotBlank() }
                ?: userDoc?.displayName?.takeIf { it.isNotBlank() }
                ?: newestLog?.actorName?.takeIf { it.isNotBlank() }
                ?: resolvedEmail?.substringBefore('@')?.takeIf { it.isNotBlank() }
                ?: if (isOwner) "Owner" else "Admin"

            val roleTitle = when {
                isOwner -> adminDoc?.roleTitle?.takeIf { it.isNotBlank() } ?: "Owner"
                adminDoc != null -> adminDoc.roleTitle.ifBlank { "Admin" }
                else -> "Former Admin"
            }

            val matchingInstalls = installs.filter { record ->
                !record.isGuestRecord && (
                    (resolvedUid.isNotBlank() && record.userId == resolvedUid) ||
                        (normalizedEmail.isNotBlank() && record.userEmail?.trim()?.lowercase(Locale.ROOT) == normalizedEmail)
                    )
            }
            val isActiveNow = matchingInstalls.any { isRecentlyActive(it, nowMs) }
            val lastActiveAt = matchingInstalls
                .mapNotNull { it.lastActiveAt }
                .maxByOrNull { it.toDate().time }
            val totalActiveSeconds = matchingInstalls.sumOf { it.totalActiveSeconds.coerceAtLeast(0L) }

            val createCount = actorLogs.count { it.actionType == AdminAuditAction.CREATE }
            val updateCount = actorLogs.count { it.actionType == AdminAuditAction.UPDATE }
            val deleteCount = actorLogs.count { it.actionType == AdminAuditAction.DELETE }

            DevAdminDirectoryEntry(
                actorKey = key,
                uid = resolvedUid,
                displayName = resolvedName,
                email = resolvedEmail,
                roleTitle = roleTitle,
                isOwner = isOwner,
                isCurrentAdmin = isCurrentAdmin,
                isActiveNow = isActiveNow,
                lastActiveAt = lastActiveAt,
                totalActiveSeconds = totalActiveSeconds,
                createCount = createCount,
                updateCount = updateCount,
                deleteCount = deleteCount,
                lastActionAt = newestLog?.createdAt,
                lastActionTitle = newestLog?.entityTitle?.takeIf { it.isNotBlank() }
            )
        }.sortedWith(
            compareByDescending<DevAdminDirectoryEntry> { it.isOwner }
                .thenByDescending { it.isCurrentAdmin }
                .thenByDescending { it.isActiveNow }
                .thenByDescending { it.totalActions }
                .thenByDescending { it.lastActionAt?.toDate()?.time ?: 0L }
                .thenByDescending { it.lastActiveAt?.toDate()?.time ?: 0L }
                .thenBy { it.displayName.lowercase(Locale.ROOT) }
        )
    }

    fun sanitizeEntityId(raw: String): String {
        val cleaned = raw.trim().replace(invalidIdChars, "_")
        return cleaned.take(120).ifBlank { "unknown" }
    }
}
