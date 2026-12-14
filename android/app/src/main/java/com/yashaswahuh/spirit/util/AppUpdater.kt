package com.yashaswahuh.spirit.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.yashaswahuh.spirit.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

@Serializable
data class RemoteVersionManifest(
    val version: String? = null,
    val appVersion: String? = null,
    val siteVersion: String? = null,
    val build: Int = 0,
    val apkUrl: String? = null,
    val apkSha256: String? = null,
    val releaseNotes: String? = null
)

@Serializable
data class GitHubAsset(
    val name: String,
    val browser_download_url: String
)

@Serializable
data class GitHubRelease(
    val tag_name: String,
    val body: String? = null,
    val assets: List<GitHubAsset> = emptyList()
)

data class UpdateCheckOutcome(
    val hasUpdate: Boolean,
    val currentVersion: String,
    val latestVersion: String,
    val releaseNotes: String? = null,
    val apkDownloadUrl: String? = null,
    val expectedSha256: String? = null,
    val error: String? = null
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progressPercent: Int) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

/**
 * Native Android in-app APK Self-Updater via GitHub Releases / version.json.
 * Native Kotlin bytecode cannot hot-swap JS bundles like Capacitor, so this
 * downloads the signed/debug APK directly with SHA-256 verification and launches
 * Android's native PackageInstaller sheet.
 */
object AppUpdater {
    private const val VERSION_JSON_URL = "https://raw.githubusercontent.com/yashaswahuh/spirit/main/public/version.json"
    private const val GITHUB_LATEST_RELEASE_API = "https://api.github.com/repos/yashaswahuh/spirit/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun checkForUpdate(): UpdateCheckOutcome = withContext(Dispatchers.IO) {
        val currentVersion = BuildConfig.VERSION_NAME
        val currentBuild = BuildConfig.VERSION_CODE

        var manifestApkUrl: String? = null
        var manifestSha256: String? = null
        var manifestVersion: String? = null
        var manifestBuild = 0
        var manifestNotes: String? = null

        runCatching {
            val raw = fetchString("$VERSION_JSON_URL?_t=${System.currentTimeMillis()}")
            val m = json.decodeFromString<RemoteVersionManifest>(raw)
            manifestVersion = m.appVersion ?: m.version
            manifestBuild = m.build
            manifestApkUrl = m.apkUrl
            manifestSha256 = m.apkSha256
            manifestNotes = m.releaseNotes
        }

        var releaseTag: String? = null
        var releaseBody: String? = null
        var releaseApkUrl: String? = null

        runCatching {
            val raw = fetchString(GITHUB_LATEST_RELEASE_API)
            val rel = json.decodeFromString<GitHubRelease>(raw)
            releaseTag = rel.tag_name.removePrefix("v")
            releaseBody = rel.body
            releaseApkUrl = rel.assets.firstOrNull { it.name.endsWith(".apk") }?.browser_download_url
        }

        val remoteVersion = listOfNotNull(releaseTag, manifestVersion)
            .maxWithOrNull { a, b -> compareSemver(a, b) } ?: currentVersion
        val bestApkUrl = releaseApkUrl ?: manifestApkUrl

        val hasNewer = (manifestBuild > currentBuild || compareSemver(remoteVersion, currentVersion) > 0) &&
            !bestApkUrl.isNullOrBlank()

        if (releaseTag == null && manifestVersion == null) {
            return@withContext UpdateCheckOutcome(
                hasUpdate = false,
                currentVersion = currentVersion,
                latestVersion = currentVersion,
                error = "Unable to reach GitHub Releases or version manifest."
            )
        }

        UpdateCheckOutcome(
            hasUpdate = hasNewer,
            currentVersion = currentVersion,
            latestVersion = remoteVersion,
            releaseNotes = releaseBody ?: manifestNotes,
            apkDownloadUrl = bestApkUrl,
            expectedSha256 = manifestSha256
        )
    }

    fun downloadApk(context: Context, url: String, expectedSha256: String?): Flow<UpdateDownloadState> = flow {
        emit(UpdateDownloadState.Downloading(0))
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updatesDir, "spirit-update.apk")
        if (apkFile.exists()) apkFile.delete()

        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                emit(UpdateDownloadState.Error("Download failed (HTTP $code)"))
                return@flow
            }
            val totalBytes = conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            val buffer = ByteArray(16 * 1024)

            conn.inputStream.use { input ->
                FileOutputStream(apkFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0) {
                            val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                            emit(UpdateDownloadState.Downloading(pct))
                        }
                    }
                }
            }

            if (!expectedSha256.isNullOrBlank()) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expectedSha256.trim(), ignoreCase = true)) {
                    apkFile.delete()
                    emit(UpdateDownloadState.Error("SHA-256 checksum mismatch. Download aborted for safety."))
                    return@flow
                }
            }

            emit(UpdateDownloadState.ReadyToInstall(apkFile))
        } catch (e: Exception) {
            emit(UpdateDownloadState.Error(e.message ?: "Download error"))
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun launchApkInstaller(context: Context, apkFile: File) {
        if (!context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            return
        }

        val apkUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    private fun fetchString(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            require(code in 200..299) { "HTTP $code" }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun compareSemver(a: String, b: String): Int {
        val pa = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        for (i in 0..2) {
            val na = pa.getOrElse(i) { 0 }
            val nb = pb.getOrElse(i) { 0 }
            if (na != nb) return na.compareTo(nb)
        }
        return 0
    }
}
