package com.kihra.maker.data

import java.io.File

/** Looks at a game's files before launch and explains, in plain words, what is likely to go wrong. */
object Compat {
    data class Note(val text: String, val blocking: Boolean)

    fun check(game: Game, rtpInstalled: Boolean): List<Note> {
        val out = mutableListOf<Note>()
        when (game.rgss) {
            Rgss.UNKNOWN -> out += Note("This doesn't look like a supported RPG Maker game, so it can't be started.", true)
            Rgss.EASYRPG -> out += Note(
                "RPG Maker 2000/2003 game: runs in the built-in EasyRPG engine with this app's controls and menu. " +
                    "The engine's own options are in the in-game menu (2000/2003 engine settings).",
                false,
            )
            else -> {}
        }
        if (game.rgss.isWeb || game.rgss == Rgss.UNKNOWN || game.rgss == Rgss.EASYRPG) return out
        if (game.rtp.isNotBlank() && !rtpInstalled) {
            out += Note(
                "This game uses the ${game.rtp} RTP and it isn't installed. If it can't find its default graphics or sounds, import the RTP in Settings.",
                false,
            )
        }
        if (!game.fromZip) {
            val dir = File(game.path)
            val dlls = dir.listFiles { f -> f.isFile && f.name.endsWith(".dll", true) }?.map { it.name }.orEmpty()
                .filterNot { it.startsWith("RGSS", true) || it.equals("System.dll", true) }
            if (dlls.any { it.contains("steam", true) }) {
                out += Note("This game has Steam files. They can't run on Android; the app skips them, but Steam-only features won't work.", false)
            }
            val other = dlls.filterNot { it.contains("steam", true) }
            if (other.isNotEmpty()) {
                out += Note(
                    "This game ships Windows plugin files (${other.take(3).joinToString()}). Features that rely on them may not work. " +
                        "If it crashes, send me the log.",
                    false,
                )
            }
        }
        return out
    }

    /** A longer look at the game's files, run by "Check this game". Fast: no file is read, only listed. */
    fun deepCheck(game: Game, rtpInstalled: Boolean, freeBytes: Long): List<Note> {
        val out = mutableListOf<Note>()
        out += check(game, rtpInstalled)
        if (game.fromZip) {
            if (game.zipCompressed) out += Note("This game is played from a compressed zip. Unpack it from its page for faster loading.", false)
            return out + Note("Zip game: file checks need the unpacked game.", false)
        }
        val dir = File(game.path)
        if (!dir.isDirectory) return out + Note("The game folder is missing.", true)
        val top = dir.list()?.toList().orEmpty()
        fun has(name: String) = top.any { it.equals(name, true) }
        fun exact(name: String) = top.contains(name)
        when (game.rgss) {
            Rgss.XP, Rgss.VX, Rgss.VX_ACE -> {
                if (!has("Game.ini")) out += Note("Game.ini is missing.", true)
                val data = if (has("Data")) "Data" else ""
                if (data.isEmpty() && !top.any { it.endsWith(".rgss3a", true) || it.endsWith(".rgss2a", true) || it.endsWith(".rgssad", true) }) {
                    out += Note("No Data folder and no encrypted archive (.rgss3a): the game has no data to run.", true)
                }
                listOf("Graphics", "Audio", "Data", "Fonts").forEach { f ->
                    if (has(f) && !exact(f)) out += Note("The folder is spelled \"${top.first { it.equals(f, true) }}\" (not \"$f\"). The app finds it automatically.", false)
                }
                if (game.rtp.isNotBlank() && !rtpInstalled) out += Note("Needs the ${game.rtp} RTP: import it in Settings.", false)
                if (top.any { it.endsWith(".rgss3a", true) }) out += Note("Encrypted archive: icon and cover can't be read, the game itself runs.", false)
            }
            Rgss.MV, Rgss.MZ -> {
                val www = if (has("www")) File(dir, top.first { it.equals("www", true) }) else dir
                if (!File(www, "index.html").isFile) out += Note("index.html is missing.", true)
                val plugins = File(www, "js/plugins").list()?.count { it.endsWith(".js", true) } ?: 0
                if (plugins > 25) out += Note("$plugins plugins: heavy game. If it hangs on loading, try the NW.js option in the loading dialog.", false)
                val audio = File(www, "audio").walkTopDown().filter { it.isFile }.map { it.extension.lowercase() }.toSet()
                if (audio.isNotEmpty() && "ogg" !in audio && "m4a" in audio) out += Note("Audio is m4a only. It works, but is the least tested format.", false)
            }
            Rgss.EASYRPG -> {
                if (!has("RPG_RT.ldb") && !has("RPG_RT.edb")) out += Note("RPG_RT.ldb is missing: not a complete 2000/2003 game.", true)
                if (!has("RPG_RT.lmt")) out += Note("RPG_RT.lmt (map tree) is missing.", true)
                if (!has("RPG_RT.ini")) out += Note("RPG_RT.ini is missing: the engine will guess the text encoding. If text is garbled, set it in the game's Advanced settings.", false)
                if (game.rtp.isBlank() && !top.any { it.equals("Backdrop", true) || it.equals("ChipSet", true) })
                    out += Note("No ChipSet folder: the game may need the 2000/2003 RTP.", false)
            }
            else -> {}
        }
        if (freeBytes in 1 until 300L * 1024 * 1024) out += Note("Less than 300 MB of free storage: saves may fail.", false)
        if (out.none { it.blocking } && out.size <= 1) out += Note("Nothing wrong found.", false)
        return out
    }
}
