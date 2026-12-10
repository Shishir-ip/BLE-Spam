package com.shishirip.blespam.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.shishirip.blespam.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Every state the in-app updater can be in. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(
        val version: String,
        val notes: String,
        val downloadUrl: String,
        val sizeBytes: Long
    ) : UpdateState

    data class Downloading(val version: String, val progress: Float) : UpdateState
    data class Ready(val version: String, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

/** Talks to the GitHub releases API and installs the downloaded build. */
class UpdateManager(private val context: Context) {

    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        runCatching {
            val release = JSONObject(fetch(LATEST_RELEASE_URL))
            val version = release.optString("tag_name").removePrefix("v").removePrefix("V").trim()
            if (version.isEmpty()) return@runCatching UpdateState.Failed("The release has no version tag")
            if (!isNewer(version, BuildConfig.VERSION_NAME)) {
                return@runCatching UpdateState.UpToDate(BuildConfig.VERSION_NAME)
            }

            val assets = release.optJSONArray("assets")
            var downloadUrl = ""
            var size = 0L
            if (assets != null) {
                for (index in 0 until assets.length()) {
                    val asset = assets.getJSONObject(index)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        downloadUrl = asset.optString("browser_download_url")
                        size = asset.optLong("size")
                        break
                    }
                }
            }
            if (downloadUrl.isEmpty()) {
                return@runCatching UpdateState.Failed("The release has no Android build attached")
            }

            UpdateState.Available(
                version = version,
                notes = release.optString("body").trim(),
                downloadUrl = downloadUrl,
                sizeBytes = size
            )
        }.getOrElse { error ->
            UpdateState.Failed(error.message ?: "Could not reach the update server")
        }
    }

    suspend fun download(
        release: UpdateState.Available,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        directory.listFiles()?.forEach { it.delete() }
        val target = File(directory, "ble-spam-${release.version}.apk")

        val connection = (URL(release.downloadUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/octet-stream")
            setRequestProperty("User-Agent", USER_AGENT)
        }

        try {
            connection.connect()
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Download failed with code ${connection.responseCode}")
            }
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: release.sizeBytes
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        if (total > 0) {
                            val fraction = (copied.toFloat() / total).coerceIn(0f, 1f)
                            withContext(Dispatchers.Main) { onProgress(fraction) }
                        }
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
        target
    }

    /** Hands the downloaded file to the system package installer. */
    fun install(file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fetch(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (connection.responseCode !in 200..299) {
                throw IllegalStateException("Server replied with ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun isNewer(remote: String, local: String): Boolean {
        val remoteParts = remote.split('.', '-').mapNotNull { it.toIntOrNull() }
        val localParts = local.split('.', '-').mapNotNull { it.toIntOrNull() }
        val length = maxOf(remoteParts.size, localParts.size)
        for (index in 0 until length) {
            val remoteValue = remoteParts.getOrElse(index) { 0 }
            val localValue = localParts.getOrElse(index) { 0 }
            if (remoteValue != localValue) return remoteValue > localValue
        }
        return false
    }

    companion object {
        const val REPO_OWNER = "Shishir-ip"
        const val REPO_NAME = "BLE-Spam"
        const val REPO_URL = "https://github.com/$REPO_OWNER/$REPO_NAME"
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val USER_AGENT = "BLE-Spam"
    }
}
