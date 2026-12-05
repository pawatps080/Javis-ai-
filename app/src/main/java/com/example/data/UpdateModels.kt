package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubRelease(
    @param:Json(name = "tag_name") val tagName: String? = null,
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "body") val body: String? = null,
    @param:Json(name = "html_url") val htmlUrl: String? = null,
    @param:Json(name = "published_at") val publishedAt: String? = null,
    @param:Json(name = "prerelease") val prerelease: Boolean? = false,
    @param:Json(name = "assets") val assets: List<GitHubReleaseAsset>? = emptyList()
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseAsset(
    @param:Json(name = "name") val name: String? = null,
    @param:Json(name = "browser_download_url") val browserDownloadUrl: String? = null,
    @param:Json(name = "size") val size: Long? = 0L,
    @param:Json(name = "content_type") val contentType: String? = null,
    @param:Json(name = "download_count") val downloadCount: Int? = 0
)

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val hasUpdate: Boolean,
    val releaseTitle: String,
    val releaseNotes: String,
    val releaseUrl: String,
    val downloadApkUrl: String?,
    val publishedDate: String?,
    val apkSizeMb: Float
)

class UpdateChecker {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val releaseAdapter = moshi.adapter(GitHubRelease::class.java)

    suspend fun checkLatestRelease(repoOwnerAndName: String, currentVersionName: String): AppUpdateInfo = withContext(Dispatchers.IO) {
        val cleanRepo = repoOwnerAndName
            .replace("https://github.com/", "")
            .replace(".git", "")
            .trim('/')

        val url = "https://api.github.com/repos/$cleanRepo/releases/latest"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "JARVIS-HUD-MarkLXXXV-Android")
            .header("Accept", "application/vnd.github.v3+json")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                // If 404 or no releases yet, check releases list or return up-to-date fallback
                val msg = when (response.code) {
                    404 -> "No public releases tagged yet in $cleanRepo."
                    403 -> "GitHub API rate limit exceeded or repository private."
                    else -> "GitHub API response: HTTP ${response.code}"
                }
                return@withContext AppUpdateInfo(
                    currentVersion = currentVersionName,
                    latestVersion = currentVersionName,
                    hasUpdate = false,
                    releaseTitle = "All systems up to date",
                    releaseNotes = msg,
                    releaseUrl = "https://github.com/$cleanRepo",
                    downloadApkUrl = null,
                    publishedDate = null,
                    apkSizeMb = 0f
                )
            }

            val bodyString = response.body?.string() ?: ""
            val release = releaseAdapter.fromJson(bodyString)
                ?: throw IllegalStateException("Could not parse GitHub release JSON")

            val latestTag = (release.tagName ?: release.name ?: "v1.0.0").trimStart('v', 'V')
            val currentClean = currentVersionName.trimStart('v', 'V')

            val hasUpdate = compareVersionStrings(latestTag, currentClean) > 0

            // Locate APK asset in release
            val apkAsset = release.assets?.firstOrNull { it.name?.endsWith(".apk", ignoreCase = true) == true }
            val downloadUrl = apkAsset?.browserDownloadUrl ?: release.htmlUrl
            val sizeMb = ((apkAsset?.size ?: 0L) / (1024f * 1024f))

            AppUpdateInfo(
                currentVersion = currentVersionName,
                latestVersion = release.tagName ?: "v$latestTag",
                hasUpdate = hasUpdate,
                releaseTitle = release.name ?: "J.A.R.V.I.S. Mark LXXXV Update",
                releaseNotes = release.body ?: "New tactical improvements and optimizations.",
                releaseUrl = release.htmlUrl ?: "https://github.com/$cleanRepo",
                downloadApkUrl = downloadUrl,
                publishedDate = release.publishedAt?.take(10),
                apkSizeMb = sizeMb
            )
        }
    }

    private fun compareVersionStrings(v1: String, v2: String): Int {
        val parts1 = v1.split('.').mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        val parts2 = v2.split('.').mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }
        val maxLen = maxOf(parts1.size, parts2.size)

        for (i in 0 until maxLen) {
            val num1 = parts1.getOrElse(i) { 0 }
            val num2 = parts2.getOrElse(i) { 0 }
            if (num1 != num2) {
                return num1.compareTo(num2)
            }
        }
        return 0
    }
}
