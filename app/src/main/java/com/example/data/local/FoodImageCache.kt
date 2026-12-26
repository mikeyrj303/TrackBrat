package com.example.data.local

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Caches remote Open Food Facts product images to app-internal storage so online
 * foods keep displaying their real photo offline forever.
 */
class FoodImageCache(private val context: Context) {
    private val cacheDir: File by lazy {
        File(context.filesDir, "food_images").apply {
            if (!exists()) mkdirs()
        }
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun cacheImageIfRemote(foodId: String, rawUrl: String?): String? = withContext(Dispatchers.IO) {
        val url = rawUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return@withContext null
        if (!isRemoteUrl(url)) return@withContext url

        val safeName = sha256Short("${foodId}_$url")
        val ext = when {
            url.contains(".webp", ignoreCase = true) -> "webp"
            url.contains(".png", ignoreCase = true) -> "png"
            else -> "jpg"
        }
        val destFile = File(cacheDir, "$safeName.$ext")
        if (destFile.exists() && destFile.length() > 128L) {
            return@withContext destFile.toURI().toString()
        }

        return@withContext try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TrackBratAndroid/1.0 (OpenFoodFacts image cache)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use url
                val bytes = resp.body?.bytes() ?: return@use url
                if (bytes.size < 128) return@use url
                val tmpFile = File(cacheDir, "$safeName.$ext.tmp")
                tmpFile.writeBytes(bytes)
                if (tmpFile.renameTo(destFile)) {
                    destFile.toURI().toString()
                } else {
                    destFile.writeBytes(bytes)
                    tmpFile.delete()
                    destFile.toURI().toString()
                }
            }
        } catch (t: Throwable) {
            Log.w("FoodImageCache", "Failed to cache image for $foodId: ${t.message}")
            url
        }
    }

    companion object {
        const val RES_PREFIX = "res://"
        const val ASSET_PREFIX = "file:///android_asset/"

        fun isRemoteUrl(url: String?): Boolean {
            if (url.isNullOrBlank()) return false
            return url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        }

        fun isBundledRes(url: String?): Boolean =
            url != null && url.startsWith(RES_PREFIX)

        fun isBundledAsset(url: String?): Boolean =
            url != null && url.startsWith(ASSET_PREFIX, ignoreCase = true)

        fun resName(url: String): String = url.removePrefix(RES_PREFIX)

        fun resolveLocalFile(url: String?): File? {
            if (url.isNullOrBlank() || isBundledAsset(url)) return null
            val path = when {
                url.startsWith("file://", ignoreCase = true) -> {
                    // v1.1: be robust with file URIs — File(URI) is strict about
                    // encoding, so fall back to stripping the scheme manually.
                    runCatching { File(java.net.URI(url)) }.getOrNull()
                        ?: File(url.removePrefix("file://").removePrefix("file:").let { p ->
                            if (p.startsWith("//localhost")) p.removePrefix("//localhost") else p
                        })
                }
                url.startsWith("/") -> File(url)
                else -> null
            }
            return path?.takeIf { it.exists() && it.length() > 0L }
        }

        private fun sha256Short(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
