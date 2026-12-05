package com.kihra.maker.ui

import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.graphics.Color
import com.kihra.maker.data.KeyNames
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kihra.maker.data.Game
import com.kihra.maker.data.GameSettings
import com.kihra.maker.data.PlayLog
import com.kihra.maker.data.ScaleMode
import kotlin.math.roundToInt

class DetailActions(
    val onFavorite: () -> Unit,
    val onStatus: (String) -> Unit,
    val onRename: (String) -> Unit,
    val onPickIcon: () -> Unit,
    val onResetIcon: () -> Unit,
    val onOpenBackups: () -> Unit,
    val onExportSaves: () -> Unit,
    val onImportSaves: () -> Unit,
    val onOpenSetup: () -> Unit = {},
    val onTags: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onFetchInfo: () -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameDetailScreen(
    game: Game,
    onBack: () -> Unit,
    onSettingsChange: (GameSettings) -> Unit,
    onPlay: () -> Unit,
    onUnpack: () -> Unit,
    onRemove: () -> Unit,
    playedMs: Long,
    rtpInstalled: Boolean,
    actions: DetailActions,
    backupCount: Int,
    segments: List<PlayLog.Segment> = emptyList(),
    shots: List<com.kihra.maker.data.Shots.Shot> = emptyList(),
) {
    var confirmRemove by remember { mutableStateOf(false) }
    var editDialog by remember { mutableStateOf(false) }
    val s = game.settings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
            GameHero(
                game = game,
                playedMs = playedMs,
                onPlay = onPlay,
                onFavorite = actions.onFavorite,
                onEdit = { editDialog = true },
                onStatus = actions.onStatus,
            )

            val desc = game.description.trim()
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (desc.isNotEmpty()) desc else "No description yet. Tap Edit to write one.",
                        color = if (desc.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${game.rgss.label}" + (if (game.lastPlayed > 0) "  \u00B7  last played " + PlayLog.ago(game.lastPlayed) else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            ScreenshotsCard(game, shots)

            val notes by androidx.compose.runtime.produceState(emptyList<com.kihra.maker.data.Compat.Note>(), game.id, rtpInstalled) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.kihra.maker.data.Compat.check(game, rtpInstalled)
                }
            }
            notes.forEach { n -> InfoCard(n.text, isError = n.blocking) }

            if (game.fromZip) {
                InfoCard(
                    "Playing straight from the zip, nothing is unpacked. Saves and settings are in " +
                        "Android/data/kihra.kihramaker.app/files/saves.",
                    isError = false,
                )
                if (game.zipCompressed) {
                    InfoCard(
                        "This zip is compressed, so loading and music can be slower than from an " +
                            "unpacked copy.",
                        isError = false,
                    )
                }
            }

            // Tags
            var tagInput by remember { mutableStateOf("") }
            val tagList = game.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Tags", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tagList.forEach { t ->
                        FilterChip(selected = true, onClick = { actions.onTags(tagList.filter { it != t }.joinToString(",")) }, label = { Text("#$t  \u2715") })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = tagInput, onValueChange = { tagInput = it.filter { c -> c.isLetterOrDigit() || c == '-' || c == '_' }.take(20) },
                        label = { Text("New tag") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        val t = tagInput.trim().lowercase()
                        if (t.isNotEmpty() && t !in tagList) actions.onTags((tagList + t).joinToString(","))
                        tagInput = ""
                    }) { Text("Add") }
                }
            }

            // Charts
            val days14 = remember(segments, game.id) {
                val t = com.kihra.maker.data.Streaks.dayTotals(segments, game.id)
                val today = java.time.LocalDate.now()
                (13 downTo 0).map { t[today.minusDays(it.toLong())] ?: 0L }
            }
            val weeks12 = remember(segments, game.id) { PlayLog.perWeek(segments.filter { it.gameId == game.id }, 12) }
            Text("Last 14 days", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            MiniBars(days14, "14 days ago", "today", 15 * 60_000L)
            Text("Last 12 weeks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            MiniBars(weeks12, "12 weeks ago", "this week", 60 * 60_000L)

            OutlinedButton(onClick = actions.onOpenSetup, modifier = Modifier.fillMaxWidth()) {
                Text("Game setup (display, controls, saves, advanced)")
            }

            if (game.fromZip) {
                OutlinedButton(onClick = onUnpack, modifier = Modifier.fillMaxWidth()) {
                    Text("Unpack game (faster, uses more storage)")
                }
            }

            var checkDialog by remember(game.id) { mutableStateOf<List<com.kihra.maker.data.Compat.Note>?>(null) }
            val ctxHome = androidx.compose.ui.platform.LocalContext.current
            TextButton(onClick = actions.onFetchInfo) { Text("Find info online") }
            TextButton(onClick = {
                val free = runCatching { android.os.StatFs(java.io.File(game.path).let { if (it.exists()) it.path else ctxHome.filesDir.path }).availableBytes }.getOrDefault(0L)
                checkDialog = com.kihra.maker.data.Compat.deepCheck(game, rtpInstalled, free)
            }) { Text("Check this game") }
            checkDialog?.let { notes ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { checkDialog = null },
                    title = { Text("Game check") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            notes.forEach { n -> Text((if (n.blocking) "\u26A0 " else "\u2022 ") + n.text) }
                        }
                    },
                    confirmButton = { TextButton(onClick = { checkDialog = null }) { Text("OK") } },
                )
            }
            TextButton(onClick = {
                if (!com.kihra.maker.data.Shortcuts.pin(ctxHome, game)) android.widget.Toast.makeText(ctxHome, "Your launcher can't add shortcuts", android.widget.Toast.LENGTH_SHORT).show()
            }) {
                Text("Add to home screen")
            }
            TextButton(onClick = { confirmRemove = true }) {
                Text("Remove from library", color = MaterialTheme.colorScheme.error)
            }
    }

    if (editDialog) {
        var title by remember(game.id) { mutableStateOf(game.title) }
        var descText by remember(game.id) { mutableStateOf(game.description) }
        AlertDialog(
            onDismissRequest = { editDialog = false },
            title = { Text("Edit game") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = descText, onValueChange = { descText = it.take(600) }, label = { Text("Description") }, minLines = 3, maxLines = 6)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        GameIcon(game, 48.dp)
                        OutlinedButton(onClick = { editDialog = false; actions.onPickIcon() }) { Text("Choose icon") }
                        TextButton(onClick = { editDialog = false; actions.onResetIcon() }) { Text("Reset") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) actions.onRename(title.trim())
                    if (descText != game.description) actions.onDescription(descText.trim())
                    editDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editDialog = false }) { Text("Cancel") } },
        )
    }

    if (confirmRemove) {
        AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text("Remove game?") },
            text = {
                Text(
                    when {
                        game.extracted -> "This deletes the unpacked copy made from your zip, including its save files. The zip itself is not touched."
                        game.fromZip -> "This only removes it from the library. The zip and your saves stay where they are."
                        else -> "This only removes it from the library. Your game files stay untouched."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmRemove = false; onRemove() }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun InfoCard(text: String, isError: Boolean) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Text(
            text,
            modifier = Modifier.padding(16.dp),
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** Cover picture, title, play time, Play button and status. */
@Composable
private fun GameHero(
    game: Game,
    playedMs: Long,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onEdit: () -> Unit,
    onStatus: (String) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val coverFile by androidx.compose.runtime.produceState<java.io.File?>(null, game.id, IconVersion.value) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.kihra.maker.data.GameArt.coverFile(context, game)
        }
    }
    val cover = rememberImage(coverFile, 900)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(190.dp)) {
                if (cover != null) {
                    androidx.compose.foundation.Image(
                        bitmap = cover,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xAA000000)),
                            )
                        )
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GameIcon(game, 96.dp) }
                }
                Row(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    IconButton(onClick = onFavorite) {
                        Icon(
                            if (game.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (game.favorite) MaterialTheme.colorScheme.primary else Color.White,
                        )
                    }
                    IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit game", tint = Color.White) }
                }
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(
                        game.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (cover != null) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (playedMs > 0) "Played " + PlayLog.format(playedMs) else "Not played yet",
                        color = if (cover != null) Color(0xDDFFFFFF) else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onPlay,
                    enabled = game.rgss.supported,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Play", fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("" to "No status", "playing" to "Playing", "finished" to "Finished", "hold" to "Backlog", "dropped" to "Dropped").forEach { (key, label) ->
                        FilterChip(selected = game.status == key, onClick = { onStatus(key) }, label = { Text(label) })
                    }
                }
            }
        }
    }
}

/** All screenshots of the game as a gallery; tap one to see it large. */
@Composable
private fun ScreenshotsCard(game: Game, all: List<com.kihra.maker.data.Shots.Shot>) {
    val key = com.kihra.maker.data.Shots.key(game.id)
    val mine = remember(all, key) { all.filter { it.gameKey == key } }
    var open by remember(game.id) { mutableStateOf<com.kihra.maker.data.Shots.Shot?>(null) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Screenshots (${mine.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (mine.isEmpty()) {
                Text(
                    "None yet. In a game, open the menu and choose Screenshot; they all show up here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                mine.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { shot ->
                            val img = rememberImage(shot.file, 420)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { open = shot },
                            ) {
                                if (img != null) {
                                    androidx.compose.foundation.Image(
                                        bitmap = img,
                                        contentDescription = null,
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    open?.let { shot ->
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { open = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val big = rememberImage(shot.file, 1600)
            Box(
                Modifier.fillMaxSize().background(Color.Black).clickable { open = null },
                contentAlignment = Alignment.Center,
            ) {
                if (big != null) {
                    androidx.compose.foundation.Image(
                        bitmap = big,
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/**
 * Full-screen card of one game. Top: a strip of game icons with titles; swipe it (or the card) to switch
 * games. Below: the card of the selected game ([page]).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GameCardHost(
    games: List<Game>,
    selectedId: String,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    page: @Composable (Game) -> Unit,
) {
    BackHandler(onBack = onBack)
    if (games.isEmpty()) return
    val start = remember { games.indexOfFirst { it.id == selectedId }.coerceAtLeast(0) }
    val strip = androidx.compose.foundation.pager.rememberPagerState(initialPage = start) { games.size }
    val cards = androidx.compose.foundation.pager.rememberPagerState(initialPage = start) { games.size }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.LaunchedEffect(strip.settledPage) {
        if (cards.currentPage != strip.settledPage) cards.animateScrollToPage(strip.settledPage)
    }
    androidx.compose.runtime.LaunchedEffect(cards.settledPage) {
        if (strip.currentPage != cards.settledPage) strip.animateScrollToPage(cards.settledPage)
        games.getOrNull(cards.settledPage)?.let { if (it.id != selectedId) onSelect(it.id) }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f)) {
                val itemW = 88.dp
                androidx.compose.foundation.pager.HorizontalPager(
                    state = strip,
                    pageSize = androidx.compose.foundation.pager.PageSize.Fixed(itemW),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = (maxWidth - itemW) / 2),
                    modifier = Modifier.fillMaxWidth(),
                ) { i ->
                    val g = games[i]
                    val selected = strip.currentPage == i
                    Column(
                        Modifier
                            .width(itemW)
                            .clickable { scope.launch { strip.animateScrollToPage(i) } }
                            .padding(vertical = 6.dp)
                            .alpha(if (selected) 1f else 0.55f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GameIcon(g, if (selected) 52.dp else 44.dp)
                        Text(
                            g.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        androidx.compose.foundation.pager.HorizontalPager(
            state = cards,
            modifier = Modifier.fillMaxSize(),
            key = { games[it].id },
        ) { i -> page(games[i]) }
    }
}
