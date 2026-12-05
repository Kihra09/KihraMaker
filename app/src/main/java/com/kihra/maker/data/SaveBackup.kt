package com.kihra.maker.data

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Copies of a game's save files, kept in files/backups/<game>/<time>/ (the last few only). */
object SaveBackup {
    private const val KEEP = 5
    private val saveName = Regex("^(save.*\\.(rvdata2|rvdata|rxdata|lsd)|.*\\.(rpgsave|rmmzsave))$", RegexOption.IGNORE_CASE)

    /** Folders (relative to the game) that hold saves of the other engines: EasyRPG, MV and MZ. */
    private val saveDirs = listOf("", "kihra_saves", "save", "www/save")

    data class Backup(val dir: File, val time: Long, val files: Int)

    /** Save files with their path relative to the game folder (so they go back to the same place). */
    fun saveEntries(game: Game): List<Pair<String, File>> {
        val base = File(game.path)
        return saveDirs.flatMap { d ->
            val dir = if (d.isEmpty()) base else File(base, d)
            (dir.listFiles { f -> f.isFile && saveName.matches(f.name) } ?: emptyArray())
                .map { f -> (if (d.isEmpty()) f.name else "$d/${f.name}") to f }
        }
    }

    fun saveFiles(game: Game): List<File> = saveEntries(game).map { it.second }

    private fun root(context: Context, game: Game) =
        File(File(AppPaths.base(context), "backups"), Shots.key(game.id))

    fun list(context: Context, game: Game): List<Backup> =
        (root(context, game).listFiles { f -> f.isDirectory } ?: emptyArray())
            .mapNotNull { d ->
                val t = d.name.toLongOrNull() ?: return@mapNotNull null
                Backup(d, t, d.walkTopDown().count { it.isFile })
            }
            .sortedByDescending { it.time }

    /** Makes a backup when the saves changed since the last one. Returns true when one was made. */
    fun backup(context: Context, game: Game): Boolean = runCatching {
        val entries = saveEntries(game)
        val files = entries.map { it.second }
        if (files.isEmpty()) return false
        val newest = files.maxOf { it.lastModified() }
        val latest = list(context, game).firstOrNull()
        val latestSaved = latest?.dir?.walkTopDown()?.filter { it.isFile }?.maxOfOrNull { it.lastModified() } ?: 0L
        // Copies keep the original time, so "unchanged" means nothing is newer than the last copy.
        if (latest != null && newest <= latestSaved) return false
        val dir = File(root(context, game), System.currentTimeMillis().toString()).apply { mkdirs() }
        entries.forEach { (rel, f) -> File(dir, rel).also { it.parentFile?.mkdirs() }.let { t -> f.copyTo(t, overwrite = true).setLastModified(f.lastModified()) } }
        list(context, game).drop(KEEP).forEach { it.dir.deleteRecursively() }
        true
    }.getOrDefault(false)

    /** Puts a backup's files back into the game's save folder (the current saves are backed up first). */
    fun restore(context: Context, game: Game, backup: Backup): Boolean = runCatching {
        backup(context, game)
        val target = File(game.path)
        backup.dir.walkTopDown().filter { it.isFile }.forEach { f ->
            val t = File(target, f.relativeTo(backup.dir).path)
            t.parentFile?.mkdirs()
            f.copyTo(t, overwrite = true)
        }
        true
    }.getOrDefault(false)

    fun exportZip(game: Game, out: OutputStream): Int {
        val files = saveEntries(game)
        ZipOutputStream(out).use { z ->
            files.forEach { (rel, f) ->
                z.putNextEntry(ZipEntry(rel))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        return files.size
    }

    /** Takes the save files out of a zip (any folder inside it) and puts them in the game's save folder. */
    fun importZip(context: Context, game: Game, input: InputStream): Int {
        backup(context, game)
        val target = File(game.path).apply { mkdirs() }
        var n = 0
        ZipInputStream(input).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (e.isDirectory) continue
                val path = e.name.replace('\\', '/')
                val name = path.substringAfterLast('/')
                if (!saveName.matches(name)) continue
                // Keep a known save sub-folder (kihra_saves, save, www/save); anything else goes to the game folder.
                val dir = saveDirs.filter { it.isNotEmpty() }.firstOrNull { path.contains("$it/") && path.substringBeforeLast('/').endsWith(it) }.orEmpty()
                val out = if (dir.isEmpty()) File(target, name) else File(File(target, dir), name)
                out.parentFile?.mkdirs()
                out.outputStream().use { z.copyTo(it) }
                n++
            }
        }
        return n
    }
}
