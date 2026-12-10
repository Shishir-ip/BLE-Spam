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
    data class Failed(val title: String, val message: String) : UpdateState
}

/**
 * Reads the published releases and installs the downloaded build.
 *
 * The JSON API is tried first because it is the cleanest source, but it is
 * rate limited per IP address and a phone on a shared mobile network can hit
 * that limit. When the API is unavailable the same information is read from
 * the public release pages instead, which are not rate limited.
 */
class UpdateManager(private val context: Context) {

    private data class Release(
        val version: String,
        val notes: String,
        val downloadUrl: String,
        val sizeBytes: Long
    )

    suspend fun check(): UpdateState = withContext(Dispatchers.IO) {
        val release = runCatching { latestFromApi() }.getOrNull()
            ?: runCatching { latestFromWeb() }.getOrNull()
            ?: return@withContext UpdateState.Failed(
                title = "Could not check for updates",
                message = "The release feed could not be reached. Check your connection and try again."
            )

        if (!isNewer(release.version, BuildConfig.VERSION_NAME)) {
            return@withContext UpdateState.UpToDate(BuildConfig.VERSION_NAME)
        }
        if (release.downloadUrl.isEmpty()) {
            return@withContext UpdateState.Failed(
                title = "No build attached",
                message = "Version ${release.version} does not include an Android package."
            )
        }

        UpdateState.Available(
            version = release.version,
            notes = release.notes,
            downloadUrl = release.downloadUrl,
            sizeBytes = release.sizeBytes
        )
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

    private fun latestFromApi(): Release {
        val release = JSONObject(read(LATEST_RELEASE_URL, accept = "application/vnd.github+json"))
        val version = release.optString("tag_name").trim().removePrefix("v").removePrefix("V")
        require(version.isNotEmpty()) { "The release has no version tag" }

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
        return Release(
            version = version,
            notes = release.optString("body").trim(),
            downloadUrl = downloadUrl,
            sizeBytes = size
        )
    }

    /** Same information, read from the public pages when the API is throttled. */
    private fun latestFromWeb(): Release {
        val tag = latestTag()
        val version = tag.removePrefix("v").removePrefix("V")
        require(version.isNotEmpty()) { "The release has no version tag" }

        val downloadUrl = assetUrl(tag).orEmpty()
        return Release(
            version = version,
            notes = notesFor(tag),
            downloadUrl = downloadUrl,
            sizeBytes = if (downloadUrl.isEmpty()) 0L else contentLength(downloadUrl)
        )
    }

    /** The latest release page redirects to its tag, so the tag is the redirect target. */
    private fun latestTag(): String {
        val connection = open("$REPO_URL/releases/latest", followRedirects = false)
        try {
            val code = connection.responseCode
            if (code !in 300..399) throw IllegalStateException("Server replied with $code")
            val location = connection.getHeaderField("Location").orEmpty()
            val index = location.indexOf(TAG_MARKER)
            if (index < 0) throw IllegalStateException("The release page moved somewhere unexpected")
            return location.substring(index + TAG_MARKER.length).substringAfterLast('/').trim()
        } finally {
            connection.disconnect()
        }
    }

    private fun assetUrl(tag: String): String? {
        val page = read("$REPO_URL/releases/expanded_assets/$tag")
        val match = APK_LINK.find(page) ?: return null
        return "https://github.com" + match.groupValues[1]
    }

    private fun contentLength(url: String): Long {
        val connection = open(url, method = "HEAD")
        return try {
            if (connection.responseCode !in 200..299) 0L
            else connection.contentLengthLong.takeIf { it > 0 } ?: 0L
        } finally {
            connection.disconnect()
        }
    }

    private fun notesFor(tag: String): String {
        val feed = runCatching { read("$REPO_URL/releases.atom") }.getOrNull() ?: return ""
        val entry = feed.split("<entry>").firstOrNull { it.contains("<title>$tag</title>") } ?: return ""
        val content = entry
            .substringAfter("<content type=\"html\">", missingDelimiterValue = "")
            .substringBefore("</content>", missingDelimiterValue = "")
        return plainText(content)
    }

    private fun plainText(escaped: String): String {
        val html = escaped
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
        val spaced = html
            .replace("</li>", "\n")
            .replace("</p>", "\n\n")
            .replace("</h1>", "\n\n")
            .replace("</h2>", "\n\n")
            .replace("</h3>", "\n\n")
            .replace("<br>", "\n")
            .replace("<br/>", "\n")
        return HTML_TAG.replace(spaced, "")
            .lines()
            .joinToString("\n") { it.trim() }
            .replace(BLANK_RUN, "\n")
            .trim()
    }

    private fun open(
        url: String,
        method: String = "GET",
        followRedirects: Boolean = true
    ): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = 15_000
        readTimeout = 20_000
        instanceFollowRedirects = followRedirects
        setRequestProperty("User-Agent", USER_AGENT)
    }

    private fun read(url: String, accept: String = "text/html"): String {
        val connection = open(url)
        try {
            connection.setRequestProperty("Accept", accept)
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
        const val LATEST_RELEASE_PAGE = "$REPO_URL/releases/latest"
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"
        private const val USER_AGENT = "BLE-Spam"
        private const val TAG_MARKER = "/releases/tag/"
        private val APK_LINK = Regex("href=\"(/[^\"]+\\.apk)\"")
        private val HTML_TAG = Regex("<[^>]*>")
        private val BLANK_RUN = Regex("\n{2,}")
    }
}
