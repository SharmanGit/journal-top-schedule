package ru.topacademy.journal.domain.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import ru.topacademy.journal.domain.model.AppUpdateInfo
import java.util.concurrent.TimeUnit

object AppUpdateChecker {
    // Replace with the actual GitHub repo slug once created.
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/SharmanGit/journal-top-schedule/releases/latest"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string() ?: return@withContext null
                val json = JSONObject(body)
                val tag = json.optString("tag_name").removePrefix("v").trim()
                val htmlUrl = json.optString("html_url").trim()
                val notes = json.optString("body").trim()
                if (tag.isNotEmpty() && isNewerVersion(tag, currentVersion)) {
                    AppUpdateInfo(latestVersion = tag, releaseUrl = htmlUrl, notes = notes)
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val r = remote.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val c = current.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }
}
