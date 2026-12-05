package com.kihra.maker.data

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Asks GitHub for the newest release (needs a public repo) and compares its build number with this app's. */
object UpdateCheck {
    const val REPO = "Kihra09/KihraMaker"
    const val PAGE = "https://github.com/$REPO/releases/latest"

    data class Result(val title: String, val build: Int, val url: String)

    /** The newest release when it is newer than [installedBuild], else null. Run on a background thread. */
    fun newer(installedBuild: Int): Result? = runCatching {
        val c = (URL("https://api.github.com/repos/$REPO/releases/latest").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000; readTimeout = 8_000
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        val text = try {
            if (c.responseCode != 200) return null else c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
        val j = JSONObject(text)
        val build = Regex("Build (\\d+)").find(j.optString("body"))?.groupValues?.get(1)?.toIntOrNull() ?: return null
        if (build <= installedBuild) null else Result(j.optString("name"), build, j.optString("html_url", PAGE))
    }.getOrNull()
}
