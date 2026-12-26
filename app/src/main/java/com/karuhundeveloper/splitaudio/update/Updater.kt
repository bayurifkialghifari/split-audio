package com.karuhundeveloper.splitaudio.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.karuhundeveloper.splitaudio.BuildConfig
import com.karuhundeveloper.splitaudio.core.Prefs
import com.karuhundeveloper.splitaudio.engine.SemverComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseAsset(
    val name: String,
    val url: String,
    val size: Long,
    val digest: String?,
)

data class AppRelease(
    val tag: String,
    val name: String,
    val notes: String,
    val publishedAt: String,
    val prerelease: Boolean,
    val assets: List<ReleaseAsset>,
) {
    val version: String get() = tag.removePrefix("v").removePrefix("V")
    val apk: ReleaseAsset? get() = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
}

/**
 * Checks GitHub Releases, downloads APK assets with real progress and SHA-256 verification,
 * and hands off installation through FileProvider.
 */
class Updater(
    private val context: Context,
    private val prefs: Prefs,
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    suspend fun fetchReleases(limit: Int = 10): List<AppRelease> = withContext(Dispatchers.IO) {
        val body = get("$API_BASE/releases?per_page=$limit", "application/vnd.github+json")
        prefs.saveReleaseCache(body)
        parseReleases(body)
    }

    fun cachedReleases(): List<AppRelease> =
        runCatching { parseReleases(prefs.loadReleaseCache()) }.getOrDefault(emptyList())

    fun isNewer(tag: String): Boolean = SemverComparator.isNewer(tag, currentVersion)

    suspend fun download(release: AppRelease, onProgress: (Float) -> Unit): File =
        withContext(Dispatchers.IO) {
            val asset = release.apk ?: error("This release has no APK file.")
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, asset.name)
            val temp = File(dir, "${asset.name}.part")
            temp.delete()

            val request = Request.Builder()
                .url(asset.url)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", userAgent())
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
                val body = response.body ?: error("Download failed: empty body")
                val total = body.contentLength().takeIf { it > 0 } ?: asset.size
                var read = 0L
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            output.write(buffer, 0, count)
                            read += count
                            if (total > 0) onProgress((read.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }

            if (asset.size > 0 && temp.length() != asset.size) {
                temp.delete()
                error("Download incomplete (${temp.length()} of ${asset.size} bytes).")
            }

            asset.digest
                ?.removePrefix("sha256:")
                ?.takeIf { it.length == 64 }
                ?.let { expected ->
                    val actual = sha256(temp)
                    if (!actual.equals(expected, ignoreCase = true)) {
                        temp.delete()
                        error("Checksum mismatch. Download again.")
                    }
                }

            target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            onProgress(1f)
            target
        }

    fun canInstallPackages(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings() {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun install(apk: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun get(url: String, accept: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", accept)
            .header("User-Agent", userAgent())
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub returned HTTP ${response.code}")
            return response.body?.string() ?: error("Empty response from GitHub")
        }
    }

    private fun userAgent(): String =
        "SplitAudio/$currentVersion (${context.packageName}; Android)"

    companion object {
        const val REPO_URL = "https://github.com/bayurifkialghifari/split-audio"
        private const val API_BASE = "https://api.github.com/repos/bayurifkialghifari/split-audio"

        fun parseReleases(json: String): List<AppRelease> {
            if (json.isBlank()) return emptyList()
            val array = JSONArray(json)
            return buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    if (item.optBoolean("draft")) continue
                    val assets = mutableListOf<ReleaseAsset>()
                    val rawAssets = item.optJSONArray("assets") ?: JSONArray()
                    for (j in 0 until rawAssets.length()) {
                        val a = rawAssets.optJSONObject(j) ?: continue
                        assets += ReleaseAsset(
                            name = a.optString("name"),
                            url = a.optString("browser_download_url"),
                            size = a.optLong("size"),
                            digest = a.optString("digest").takeIf { it.isNotBlank() && it != "null" },
                        )
                    }
                    add(
                        AppRelease(
                            tag = item.optString("tag_name"),
                            name = item.optString("name").ifBlank { item.optString("tag_name") },
                            notes = item.optString("body").trim(),
                            publishedAt = item.optString("published_at"),
                            prerelease = item.optBoolean("prerelease"),
                            assets = assets,
                        ),
                    )
                }
            }
        }

        private fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
