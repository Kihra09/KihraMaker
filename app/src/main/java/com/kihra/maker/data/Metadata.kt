package com.kihra.maker.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Looks a game up on RAWG (free API key from rawg.io/apidocs, paste it in Settings) and returns its description,
 * genres, release year and cover. Network work: call from a background thread.
 */
object Metadata {
    data class Info(val name: String, val description: String, val genres: List<String>, val year: String, val coverUrl: String)

    private fun get(url: String): String? {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000; readTimeout = 15_000
            setRequestProperty("User-Agent", "KihraMaker")
        }
        return try {
            if (c.responseCode != 200) null else c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    /** Null when nothing was found or the key was refused. */
    fun find(key: String, title: String): Info? = runCatching {
        val q = URLEncoder.encode(title, "UTF-8")
        val list = JSONObject(get("https://api.rawg.io/api/games?key=$key&search=$q&page_size=1&search_precise=true") ?: return null)
        val first = list.optJSONArray("results")?.optJSONObject(0) ?: return null
        val id = first.optInt("id")
        val d = JSONObject(get("https://api.rawg.io/api/games/$id?key=$key") ?: return null)
        val genres = d.optJSONArray("genres")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).optString("name") } }.orEmpty()
        Info(
            name = d.optString("name"),
            description = d.optString("description_raw").trim().take(600),
            genres = genres,
            year = d.optString("released").take(4),
            coverUrl = d.optString("background_image"),
        )
    }.getOrNull()

    /** Saves the picture as the game's cover (used on the game card). */
    fun saveCover(context: Context, game: Game, url: String): Boolean = runCatching {
        if (url.isBlank()) return false
        val out = File(File(AppPaths.base(context), "covers").apply { mkdirs() }, Shots.key(game.id) + ".jpg")
        val c = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 10_000; readTimeout = 20_000 }
        try {
            if (c.responseCode != 200) return false
            c.inputStream.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
        } finally {
            c.disconnect()
        }
        true
    }.getOrDefault(false)
}
