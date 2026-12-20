package io.github.erenkng.vhscam.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** A newer version on the app's releases page, with its APK. */
data class Release(val version: String, val apkUrl: String, val notes: String = "")

/** Where the update in Settings has got to. */
sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data class Available(val release: Release) : UpdateState

    /** [progress] is 0..1, or null while the size is unknown. */
    data class Downloading(val release: Release, val progress: Float?) : UpdateState

    data object Failed : UpdateState
}

/**
 * Updates the app from its GitHub releases: asks for the latest one, downloads its APK and
 * hands it to the system's installer. The release is signed with the same key, so it installs
 * over this one and keeps every setting and shot.
 */
object Updater {
    private const val LATEST = "https://api.github.com/repos/Erenkng/Vhs-cam-and-record/releases/latest"

    /** The latest release when it is newer than [current], otherwise null. */
    suspend fun check(current: String): Release? = withContext(Dispatchers.IO) {
        val json = open(LATEST, "application/vnd.github+json").use { it.inputStream.bufferedReader().readText() }
        val release = JSONObject(json)
        val version = release.getString("tag_name").removePrefix("v")
        val assets = release.getJSONArray("assets")
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .firstOrNull { it.getString("name").endsWith(".apk") }
            ?: return@withContext null
        Release(version, apk.getString("browser_download_url"), release.optString("body"))
            .takeIf { isNewer(version, current) }
    }

    /** Downloads [release]'s APK into the cache, reporting progress (0..1, or null). */
    suspend fun download(context: Context, release: Release, onProgress: (Float?) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "VHS-Cam-v${release.version}.apk")
        open(release.apkUrl, "application/octet-stream").use { connection ->
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        onProgress(if (total > 0) done.toFloat() / total else null)
                    }
                }
            }
        }
        file
    }

    /**
     * Opens the system's installer for [apk]. The first time, Android asks to allow installs
     * from this app instead; returns false then, so the user can tap again once allowed.
     */
    fun install(context: Context, apk: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val allow = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(allow) }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /** The version of the app that is installed, such as "1.8". */
    fun installedVersion(context: Context): String {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return info.versionName.orEmpty()
    }

    /** Whether version [latest] ("1.5", "1.4.1") comes after [current]. */
    fun isNewer(latest: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").split('.', '-').map { it.toIntOrNull() ?: 0 }
        val a = parts(latest)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun open(url: String, accept: String): HttpURLConnection {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", accept)
        connection.setRequestProperty("User-Agent", "VHS-Cam")
        if (connection.responseCode !in 200..299) {
            connection.disconnect()
            error("HTTP ${connection.responseCode}")
        }
        return connection
    }
}

private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T = try {
    block(this)
} finally {
    disconnect()
}
