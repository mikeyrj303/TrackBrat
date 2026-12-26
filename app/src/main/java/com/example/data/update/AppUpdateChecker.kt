package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * v1.1: in-app updater backed by the public GitHub releases API.
 * Checks the latest release tag, downloads the APK into app cache storage and
 * fires the system install prompt (or falls back to opening the release page).
 */
class AppUpdateChecker(private val context: Context) {

    val repoApiUrl = RELEASES_API
    val releasePageUrl = RELEASES_PAGE

    data class UpdateInfo(
        val latestVersion: String,      // e.g. "1.1.0" (from tag "v1.1.0")
        val currentVersion: String,      // BuildConfig.VERSION_NAME
        val updateAvailable: Boolean,
        val apkUrl: String?,             // direct APK download URL
        val apkSizeBytes: Long,
        val releaseNotes: String,
        val htmlUrl: String               // release page for "open in browser"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /** Compares "1.2.0"-style semver strings; returns true when remote is newer. */
    fun isRemoteNewer(remote: String, current: String): Boolean {
        val r = remote.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        val c = current.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrNull(i) ?: 0
            val cv = c.getOrNull(i) ?: 0
            if (rv != cv) return rv > cv
        }
        return false
    }

    suspend fun checkForUpdate(currentVersion: String): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(repoApiUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("GitHub API error ${resp.code}"))
                }
                val body = resp.body?.string() ?: return@withContext Result.failure(IllegalStateException("Empty body"))
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "")
                val htmlUrl = json.optString("html_url", releasePageUrl)
                val notes = json.optString("body", "").take(600)
                val assets = json.optJSONArray("assets") ?: run {
                    return@withContext Result.failure(IllegalStateException("No assets in release"))
                }
                var apkUrl: String? = null
                var apkSize = 0L
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        apkSize = a.optLong("size", 0L)
                    }
                }
                val latest = tag.removePrefix("v")
                val updateAvailable = isRemoteNewer(latest, currentVersion)
                Result.success(
                    UpdateInfo(
                        latestVersion = latest,
                        currentVersion = currentVersion,
                        updateAvailable = updateAvailable,
                        apkUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        releaseNotes = notes,
                        htmlUrl = htmlUrl
                    )
                )
            }
        } catch (t: Throwable) {
            Log.w("AppUpdateChecker", "Update check failed: ${t.message}")
            Result.failure(t)
        }
    }

    /** Streams the APK into cache/updates and returns the file for installing. */
    suspend fun downloadApk(apkUrl: String, onProgress: (Float) -> Unit = {}): Result<File> =
        withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                // clear older downloads first
                dir.listFiles()?.forEach { it.delete() }
                val dest = File(dir, "trackbrat-update.apk")
                val req = Request.Builder().url(apkUrl).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(IllegalStateException("Download failed: ${resp.code}"))
                    }
                    val total = resp.body?.contentLength() ?: -1L
                    val input = resp.body?.byteStream() ?: return@withContext Result.failure(
                        IllegalStateException("Empty stream")
                    )
                    dest.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } != -1) {
                            out.write(buf, 0, read)
                            done += read
                            if (total > 0) onProgress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                    if (dest.length() < 100_000L) {
                        dest.delete()
                        return@withContext Result.failure(IllegalStateException("Downloaded file too small"))
                    }
                    Result.success(dest)
                }
            } catch (t: Throwable) {
                Log.w("AppUpdateChecker", "APK download failed: ${t.message}")
                Result.failure(t)
            }
        }

    /**
     * Launches the system installer for the downloaded APK. Requires the
     * REQUEST_INSTALL_PACKAGES permission on Android 8+, which the manifest requests.
     */
    fun installApk(file: File): Boolean {
        return try {
            val uri: Uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } else {
                Uri.fromFile(file)
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                openReleasePage()
                false
            } else {
                context.startActivity(intent)
                true
            }
        } catch (t: Throwable) {
            Log.w("AppUpdateChecker", "Install launch failed: ${t.message}")
            openReleasePage()
            false
        }
    }

    /** Fallback: opens the GitHub release page in the browser. */
    fun openReleasePage(): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(releasePageUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (t: Throwable) {
        Log.w("AppUpdateChecker", "Could not open release page: ${t.message}")
        false
    }

    companion object {
        private const val OWNER_REPO = "mikeyrj303/TrackBrat"
        private const val RELEASES_API = "https://api.github.com/repos/$OWNER_REPO/releases/latest"
        private const val RELEASES_PAGE = "https://github.com/$OWNER_REPO/releases/latest"
    }
}
