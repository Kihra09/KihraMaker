package com.kihra.maker.data

import android.content.Context
import org.json.JSONObject
import java.io.File

enum class ViewMode(val label: String) { LIST("List"), GRID("Grid"), CARDS("Cards") }

/** App-wide settings, stored in files/settings.json next to the library. */
data class AppSettings(
    val theme: String = "midnight",
    val view: ViewMode = ViewMode.LIST,
    /** Wallpaper behind the whole app. */
    val wallpaperInApp: Boolean = true,
    /** Wallpaper behind the game picture (fills the space beside the screen). */
    val wallpaperInGame: Boolean = true,
    val hintSeen: Boolean = false,
    /** Light colours instead of dark. */
    val light: Boolean = false,
    /** Daily play goal in minutes, 0 = none. */
    val goalMinutes: Int = 0,
    val weeklyGoalHours: Int = 0,
    /** RECENT, MOST_PLAYED, NAME or ADDED. */
    val sort: String = "RECENT",
    /** "", "favorite", "playing" or "finished". */
    val filter: String = "",
    /** Settings copied to every newly added game (display, controls, advanced). */
    val defaults: GameSettings = GameSettings(),
    /** One button layout (position, size, keys) for every game of every RPG Maker version. */
    val sharedLayout: Boolean = false,
    /** Display, controls and advanced settings come from the defaults for every game. */
    val sharedSettings: Boolean = false,
    /** One settings profile per RPG Maker family (see Rgss.family). */
    val engines: Map<String, EngineProfile> = emptyMap(),
    /** Settings shared by every RPG Maker engine (controls, display, gestures, FPS, ...). */
    val unified: GameSettings? = null,
    /** Every game uses [unified] for the shared options (default). */
    val unifiedOn: Boolean = true,
    /** Every engine uses one button layout (default). */
    val unifiedLayout: Boolean = true,
    /** Free RAWG API key used by "Find info online". */
    val metadataKey: String = "",
    /** Look for a newer GitHub release when the app starts. */
    val updateCheck: Boolean = true,
) {
    /** The shared settings; the old global defaults are the starting point. */
    val shared: GameSettings get() = unified ?: defaults

    /** The profile of an engine family; the old global defaults/switches are the starting point. */
    fun profile(r: Rgss): EngineProfile =
        engines[r.family] ?: EngineProfile(defaults, sharedSettings, sharedLayout)

    fun withProfile(r: Rgss, p: EngineProfile): AppSettings = copy(engines = engines + (r.family to p))


    companion object {
        private fun file(context: Context) = File(AppPaths.base(context), "settings.json")

        fun wallpaperFile(context: Context) = File(AppPaths.base(context), "wallpaper.jpg")

        fun load(context: Context): AppSettings = runCatching {
            val o = JSONObject(file(context).readText())
            AppSettings(
                theme = o.optString("theme", "midnight"),
                view = runCatching { ViewMode.valueOf(o.getString("view")) }.getOrDefault(ViewMode.LIST),
                wallpaperInApp = o.optBoolean("wallpaperInApp", true),
                wallpaperInGame = o.optBoolean("wallpaperInGame", true),
                metadataKey = o.optString("metadataKey", ""),
                updateCheck = o.optBoolean("updateCheck", true),
                hintSeen = o.optBoolean("hintSeen", false),
                light = o.optBoolean("light", false),
                goalMinutes = o.optInt("goalMinutes", 0),
                weeklyGoalHours = o.optInt("weeklyGoalHours", 0),
                sort = o.optString("sort", "RECENT"),
                filter = o.optString("filter", ""),
                defaults = o.optJSONObject("defaults")?.let { GameSettings.fromJson(it) } ?: GameSettings(),
                sharedLayout = o.optBoolean("sharedLayout", false),
                sharedSettings = o.optBoolean("sharedSettings", false),
                unified = o.optJSONObject("unified")?.let { GameSettings.fromJson(it) },
                unifiedOn = o.optBoolean("unifiedOn", true),
                unifiedLayout = o.optBoolean("unifiedLayout", true),
                engines = o.optJSONObject("engines")?.let { e ->
                    e.keys().asSequence().associateWith { k -> EngineProfile.fromJson(e.getJSONObject(k)) }
                } ?: emptyMap(),
            )
        }.getOrDefault(AppSettings())

        fun save(context: Context, s: AppSettings) {
            runCatching {
                file(context).writeText(
                    JSONObject()
                        .put("theme", s.theme)
                        .put("view", s.view.name)
                        .put("wallpaperInApp", s.wallpaperInApp)
                        .put("wallpaperInGame", s.wallpaperInGame)
                        .put("metadataKey", s.metadataKey)
                        .put("updateCheck", s.updateCheck)
                        .put("hintSeen", s.hintSeen)
                        .put("light", s.light)
                        .put("goalMinutes", s.goalMinutes)
                        .put("weeklyGoalHours", s.weeklyGoalHours)
                        .put("sort", s.sort)
                        .put("filter", s.filter)
                        .put("defaults", s.defaults.toJson())
                        .put("sharedLayout", s.sharedLayout)
                        .put("sharedSettings", s.sharedSettings)
                        .also { j -> s.unified?.let { u -> j.put("unified", u.toJson()) } }
                        .put("unifiedOn", s.unifiedOn)
                        .put("unifiedLayout", s.unifiedLayout)
                        .put("engines", JSONObject().also { e -> s.engines.forEach { (k, v) -> e.put(k, v.toJson()) } })
                        .toString(2)
                )
            }
        }
    }
}

/** Defaults for new games of one RPG Maker family, plus whether its games share settings / one button layout. */
data class EngineProfile(
    val defaults: GameSettings = GameSettings(),
    val shareSettings: Boolean = false,
    val shareLayout: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("defaults", defaults.toJson())
        .put("shareSettings", shareSettings)
        .put("shareLayout", shareLayout)

    companion object {
        fun fromJson(o: JSONObject) = EngineProfile(
            defaults = o.optJSONObject("defaults")?.let { GameSettings.fromJson(it) } ?: GameSettings(),
            shareSettings = o.optBoolean("shareSettings", false),
            shareLayout = o.optBoolean("shareLayout", false),
        )
    }
}
