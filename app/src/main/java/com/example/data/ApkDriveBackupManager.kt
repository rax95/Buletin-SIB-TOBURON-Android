package com.example.data

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import com.example.BuildConfig
import com.example.ui.i18n.AppLanguageManager
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal const val APK_BACKUP_ALLOWED_UID = "VafbBwDBmNSOQfRZevYXDSY9p3j2"
internal const val APK_BACKUP_ALLOWED_EMAIL = "raxxon47@gmail.com"
internal const val DRIVE_FILE_SCOPE = "https://www.googleapis.com/auth/drive.file"
private const val BACKUP_FOLDER_NAME = "SIB Toburon APK Backups"

internal fun isApkBackupAuthorizedAccount(uid: String?, email: String?): Boolean {
    val cleanUid = uid?.trim().orEmpty()
    val cleanEmail = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return cleanUid == APK_BACKUP_ALLOWED_UID || cleanEmail == APK_BACKUP_ALLOWED_EMAIL
}

internal fun isApkBackupAvailableForSession(isGuest: Boolean, uid: String?, email: String?): Boolean {
    return isGuest || isApkBackupAuthorizedAccount(uid, email)
}

internal fun buildDriveBackupFileName(
    versionName: String = BuildConfig.VERSION_NAME,
    versionCode: Int = BuildConfig.VERSION_CODE,
    timestampMillis: Long = System.currentTimeMillis()
): String {
    val safeVersion = versionName.trim().ifBlank { "1.0" }.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(timestampMillis))
    return "SIB-Toburon-v$safeVersion-b$versionCode-$stamp.apk"
}

internal fun isTrustedGoogleDriveUploadUrl(rawUrl: String): Boolean {
    return runCatching {
        val parsed = URL(rawUrl.trim())
        parsed.protocol.equals("https", ignoreCase = true) &&
            parsed.host.equals("www.googleapis.com", ignoreCase = true)
    }.getOrDefault(false)
}

internal fun formatApkByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

data class InstalledApkInfo(
    val file: File,
    val fileName: String,
    val sizeBytes: Long,
    val versionName: String,
    val versionCode: Int,
    val hasSplitApks: Boolean
)

sealed interface ApkDriveBackupState {
    data object Idle : ApkDriveBackupState
    data object Authorizing : ApkDriveBackupState
    data class Uploading(
        val fileName: String,
        val bytesUploaded: Long,
        val totalBytes: Long
    ) : ApkDriveBackupState {
        val progress: Float
            get() = if (totalBytes > 0L) {
                (bytesUploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data class Success(
        val fileId: String,
        val fileName: String,
        val sizeBytes: Long,
        val webViewLink: String?,
        val folderName: String,
        val completedAtMillis: Long
    ) : ApkDriveBackupState

    data class Error(val message: String) : ApkDriveBackupState
}

object ApkDriveBackupManager {

    tailrec fun findActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> findActivity(context.baseContext)
        else -> null
    }

    fun resolveInstalledApkInfo(context: Context): Result<InstalledApkInfo> {
        return runCatching {
            val appInfo = context.applicationInfo
            val apkPath = appInfo.publicSourceDir?.takeIf { it.isNotBlank() }
                ?: appInfo.sourceDir?.takeIf { it.isNotBlank() }
                ?: context.packageCodePath
            val apkFile = File(apkPath)
            if (!apkFile.exists() || !apkFile.canRead() || apkFile.length() <= 0L) {
                error(
                    AppLanguageManager.tr(
                        "Fail APK aplikasi tidak dapat dibaca pada peranti ini.",
                        "Unable to read the installed app APK file on this device."
                    )
                )
            }
            val hasSplits = !appInfo.splitPublicSourceDirs.isNullOrEmpty() ||
                !appInfo.splitSourceDirs.isNullOrEmpty()
            InstalledApkInfo(
                file = apkFile,
                fileName = buildDriveBackupFileName(),
                sizeBytes = apkFile.length(),
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                hasSplitApks = hasSplits
            )
        }
    }

    fun requestDriveAuthorization(
        activity: Activity,
        onAuthorized: (accessToken: String) -> Unit,
        onResolutionRequired: (PendingIntent) -> Unit,
        onError: (String) -> Unit
    ) {
        val requestedScopes = listOf(Scope(DRIVE_FILE_SCOPE))
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(requestedScopes)
            .build()

        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                val pendingIntent = result.pendingIntent
                if (result.hasResolution() && pendingIntent != null) {
                    onResolutionRequired(pendingIntent)
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onAuthorized(token)
                    } else {
                        onError(
                            AppLanguageManager.tr(
                                "Token capaian Google Drive tidak diterima.",
                                "Google Drive access token was not returned."
                            )
                        )
                    }
                }
            }
            .addOnFailureListener { err ->
                onError(
                    err.localizedMessage ?: AppLanguageManager.tr(
                        "Gagal mengesahkan kebenaran Google Drive.",
                        "Failed to authorize Google Drive access."
                    )
                )
            }
    }

    suspend fun uploadApkToGoogleDrive(
        accessToken: String,
        apkInfo: InstalledApkInfo,
        onProgress: suspend (bytesUploaded: Long, totalBytes: Long) -> Unit
    ): Result<ApkDriveBackupState.Success> = withContext(Dispatchers.IO) {
        runCatching {
            require(accessToken.isNotBlank()) {
                AppLanguageManager.tr(
                    "Token Google Drive kosong.",
                    "Google Drive access token is empty."
                )
            }
            require(apkInfo.file.exists() && apkInfo.file.canRead() && apkInfo.sizeBytes > 0L) {
                AppLanguageManager.tr(
                    "Fail APK tidak sah atau tidak boleh dibaca.",
                    "APK file is invalid or unreadable."
                )
            }

            val folderId = findOrCreateBackupFolder(accessToken)
            val sessionUrl = initiateResumableUpload(
                accessToken = accessToken,
                apkInfo = apkInfo,
                folderId = folderId
            )

            if (!isTrustedGoogleDriveUploadUrl(sessionUrl)) {
                error(
                    AppLanguageManager.tr(
                        "URL sesi muat naik Google Drive tidak sah.",
                        "Invalid Google Drive upload session URL."
                    )
                )
            }

            uploadApkStreamToSession(
                sessionUrl = sessionUrl,
                apkInfo = apkInfo,
                onProgress = onProgress
            )
        }
    }

    private fun findOrCreateBackupFolder(accessToken: String): String? {
        val escapedName = BACKUP_FOLDER_NAME.replace("'", "\\'")
        val query = "name = '$escapedName' and mimeType = 'application/vnd.google-apps.folder' and trashed = false"
        val encodedQuery = URLEncoder.encode(query, "UTF-8")
        val searchUrl = "https://www.googleapis.com/drive/v3/files?q=$encodedQuery&fields=files(id,name)&pageSize=1"

        val searchConn = (URL(searchUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
        }
        try {
            val code = searchConn.responseCode
            val body = readResponseBody(searchConn, isError = code !in 200..299)
            if (code !in 200..299) {
                throwDriveHttpException(code, body)
            }
            val files = JSONObject(body).optJSONArray("files")
            if (files != null && files.length() > 0) {
                val existingId = files.getJSONObject(0).optString("id")
                if (existingId.isNotBlank()) return existingId
            }
        } finally {
            searchConn.disconnect()
        }

        val createConn = (URL("https://www.googleapis.com/drive/v3/files?fields=id").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        return try {
            val payload = JSONObject()
                .put("name", BACKUP_FOLDER_NAME)
                .put("mimeType", "application/vnd.google-apps.folder")
                .toString()
            createConn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            }
            val code = createConn.responseCode
            val body = readResponseBody(createConn, isError = code !in 200..299)
            if (code !in 200..299) {
                throwDriveHttpException(code, body)
            }
            JSONObject(body).optString("id").takeIf { it.isNotBlank() }
        } finally {
            createConn.disconnect()
        }
    }

    private fun initiateResumableUpload(
        accessToken: String,
        apkInfo: InstalledApkInfo,
        folderId: String?
    ): String {
        val initUrl = "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,name,webViewLink,size"
        val conn = (URL(initUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Authorization", "Bearer $accessToken")
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("X-Upload-Content-Type", "application/vnd.android.package-archive")
            setRequestProperty("X-Upload-Content-Length", apkInfo.sizeBytes.toString())
        }
        return try {
            val metadata = JSONObject()
                .put("name", apkInfo.fileName)
                .put("mimeType", "application/vnd.android.package-archive")
                .put(
                    "description",
                    "SIB Toburon v${apkInfo.versionName} (Build ${apkInfo.versionCode}) APK backup"
                )
            if (!folderId.isNullOrBlank()) {
                metadata.put("parents", JSONArray().put(folderId))
            }
            conn.outputStream.use { out ->
                out.write(metadata.toString().toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readResponseBody(conn, isError = true)
                throwDriveHttpException(code, errBody)
            }
            conn.getHeaderField("Location")?.takeIf { it.isNotBlank() }
                ?: error(
                    AppLanguageManager.tr(
                        "Pelayan Google Drive tidak memulangkan lokasi muat naik.",
                        "Google Drive did not return an upload location URL."
                    )
                )
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun uploadApkStreamToSession(
        sessionUrl: String,
        apkInfo: InstalledApkInfo,
        onProgress: suspend (Long, Long) -> Unit
    ): ApkDriveBackupState.Success {
        val conn = (URL(sessionUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "PUT"
            doOutput = true
            connectTimeout = 20_000
            readTimeout = 120_000
            setFixedLengthStreamingMode(apkInfo.sizeBytes)
            setRequestProperty("Content-Type", "application/vnd.android.package-archive")
        }
        return try {
            val total = apkInfo.sizeBytes
            var uploaded = 0L
            var lastReported = 0L
            val buffer = ByteArray(64 * 1024)

            FileInputStream(apkInfo.file).use { input ->
                conn.outputStream.use { output ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        uploaded += read
                        if (uploaded - lastReported >= 128 * 1024 || uploaded >= total) {
                            lastReported = uploaded
                            withContext(Dispatchers.Main) {
                                onProgress(uploaded, total)
                            }
                        }
                    }
                    output.flush()
                }
            }

            val code = conn.responseCode
            val body = readResponseBody(conn, isError = code !in 200..299)
            if (code !in 200..299) {
                throwDriveHttpException(code, body)
            }

            val json = JSONObject(body)
            val fileId = json.optString("id")
            val uploadedName = json.optString("name").ifBlank { apkInfo.fileName }
            val webViewLink = json.optString("webViewLink").takeIf {
                it.startsWith("https://", ignoreCase = true)
            } ?: fileId.takeIf { it.isNotBlank() }?.let { "https://drive.google.com/file/d/$it/view" }

            ApkDriveBackupState.Success(
                fileId = fileId,
                fileName = uploadedName,
                sizeBytes = json.optLong("size", total),
                webViewLink = webViewLink,
                folderName = BACKUP_FOLDER_NAME,
                completedAtMillis = System.currentTimeMillis()
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun readResponseBody(conn: HttpURLConnection, isError: Boolean): String {
        val stream = if (isError) conn.errorStream ?: conn.inputStream else conn.inputStream
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun throwDriveHttpException(code: Int, body: String): Nothing {
        val apiMessage = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() }

        val friendly = when (code) {
            401, 403 -> AppLanguageManager.tr(
                "Akses Google Drive ditolak ($code). Sila log masuk akaun Google raxxon47@gmail.com dan benarkan akses Google Drive.",
                "Google Drive access denied ($code). Please use raxxon47@gmail.com and grant Google Drive permission."
            )
            else -> apiMessage ?: "Google Drive HTTP $code"
        }
        error(friendly)
    }
}
