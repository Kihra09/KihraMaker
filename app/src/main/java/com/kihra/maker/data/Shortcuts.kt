package com.kihra.maker.data

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.kihra.maker.MainActivity
import com.kihra.maker.R

/** "Add to home screen": a launcher icon that starts one game straight away. */
object Shortcuts {
    const val EXTRA_PLAY = "kihra_play_game"

    fun pin(context: Context, game: Game): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val bmp = runCatching {
            GameArt.coverFile(context, game)?.let { android.graphics.BitmapFactory.decodeFile(it.path) }
        }.getOrNull()
        val icon = if (bmp != null) {
            val size = 192
            run {
                val m = minOf(bmp.width, bmp.height)
                val sq = android.graphics.Bitmap.createBitmap(bmp, (bmp.width - m) / 2, (bmp.height - m) / 2, m, m)
                IconCompat.createWithAdaptiveBitmap(android.graphics.Bitmap.createScaledBitmap(sq, size, size, true))
            }
        } else IconCompat.createWithResource(context, R.mipmap.ic_launcher)
        val intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .putExtra(EXTRA_PLAY, game.id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val info = ShortcutInfoCompat.Builder(context, "game_" + game.id)
            .setShortLabel(game.title.take(24))
            .setLongLabel(game.title)
            .setIcon(icon)
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }
}
