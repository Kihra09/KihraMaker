package com.kihra.maker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kihra.maker.data.AppSettings
import com.kihra.maker.data.Rtp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    hasWallpaper: Boolean,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    rtpPath: String,
    onImportRtpZip: () -> Unit,
    onPickRtpFolder: () -> Unit,
    onClearRtp: () -> Unit,
    logs: List<java.io.File>,
    onOpenLog: (java.io.File) -> Unit,
    onCaptureLog: () -> Unit,
    onExportAll: () -> Unit,
    onRestoreAll: () -> Unit,
    onOpenDefaults: (com.kihra.maker.data.Rgss) -> Unit = {},
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Section("Settings for each RPG Maker version")
            Text(
                "Every version has its own settings. They are used for new games of that version, and for all of its games when sharing is on.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            var warn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Pair<com.kihra.maker.data.Rgss, String>?>(null) }
            val reps = mapOf(
                "XP" to com.kihra.maker.data.Rgss.XP, "VX" to com.kihra.maker.data.Rgss.VX, "VXACE" to com.kihra.maker.data.Rgss.VX_ACE,
                "WEB" to com.kihra.maker.data.Rgss.MV, "OLD" to com.kihra.maker.data.Rgss.EASYRPG,
            )
            com.kihra.maker.data.ENGINE_FAMILIES.forEach { (key, name) ->
                val r = reps.getValue(key)
                val prof = settings.profile(r)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        OutlinedButton(onClick = { onOpenDefaults(r) }, modifier = Modifier.fillMaxWidth()) { Text("$name settings") }
                        SwitchRow("Same settings for all $name games", prof.shareSettings) {
                            if (it) warn = r to "settings" else onChange(settings.withProfile(r, prof.copy(shareSettings = false)))
                        }
                        SwitchRow("One button layout for all $name games", prof.shareLayout) {
                            if (it) warn = r to "layout" else onChange(settings.withProfile(r, prof.copy(shareLayout = false)))
                        }
                    }
                }
            }
            Text(
                "Wallpaper is shared by every game of every RPG Maker version. RPG Maker 2000/2003 runs in its own engine app, so only FPS options reach it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            warn?.let { (r, kind) ->
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { warn = null },
                    title = { Text("Before you share") },
                    text = {
                        Text(
                            if (kind == "layout")
                                "Every ${r.label} game will use the same buttons, positions, sizes and keys, and moving a button in one game moves it in all of them. " +
                                    "Risk: a game that needs a key your layout doesn't have. Each game's own layout is kept and comes back if you switch this off."
                            else
                                "Display, controls and advanced settings (frame rate, fast forward speed, internal resolution, opacity, size) will be the same for every ${r.label} game. " +
                                    "Risk: a setting that suits one game may be wrong for another (a low internal resolution, a frame cap). " +
                                    "Your per-game choices are ignored until you switch this off, not deleted.",
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val prof = settings.profile(r)
                            onChange(settings.withProfile(r, if (kind == "layout") prof.copy(shareLayout = true) else prof.copy(shareSettings = true)))
                            warn = null
                        }) { Text("I understand, turn on") }
                    },
                    dismissButton = { TextButton(onClick = { warn = null }) { Text("Cancel") } },
                )
            }

            Section("Theme")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppThemes.chunked(4).forEach { rowThemes ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            rowThemes.forEach { t ->
                                val selected = settings.theme == t.id
                                Column(
                                    Modifier.clickable { onChange(settings.copy(theme = t.id)) }.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        Modifier
                                            .size(46.dp)
                                            .background(t.preview, CircleShape)
                                            .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(t.label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            repeat(4 - rowThemes.size) { Spacer(Modifier.size(54.dp)) }
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToggleRow("Light mode", settings.light) { onChange(settings.copy(light = it)) }
                    Text("Daily play goal", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 30 to "30 min", 60 to "1 h", 120 to "2 h").forEach { (m, label) ->
                            FilterChip(
                                selected = settings.goalMinutes == m,
                                onClick = { onChange(settings.copy(goalMinutes = m)) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            Section("Wallpaper")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "A picture behind the app. In games it fills the space beside the game screen instead of black bars.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onPickWallpaper) { Text(if (hasWallpaper) "Change" else "Choose picture") }
                        if (hasWallpaper) OutlinedButton(onClick = onClearWallpaper) { Text("Remove") }
                    }
                    if (hasWallpaper) {
                        ToggleRow("Show in the app", settings.wallpaperInApp) { onChange(settings.copy(wallpaperInApp = it)) }
                        ToggleRow("Show in games", settings.wallpaperInGame) { onChange(settings.copy(wallpaperInGame = it)) }
                    }
                }
            }

            Section("RTP (RPG Maker runtime package)")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val ok = Rtp.isValid(rtpPath)
                    Text(
                        when {
                            rtpPath.isBlank() -> "Not installed. Games that use the RTP can't find their default graphics and sounds."
                            ok -> "Installed: $rtpPath"
                            else -> "This folder has no Graphics and Audio inside, so it can't be used: $rtpPath"
                        },
                        color = if (rtpPath.isNotBlank() && !ok) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "The RTP can't be bundled with the app (it belongs to its makers). Import your own copy: " +
                            "a .zip of the RPG Maker VX Ace RTP, or its folder (the one with Graphics and Audio).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onImportRtpZip) { Text("Import zip") }
                        OutlinedButton(onClick = onPickRtpFolder) { Text("Choose folder") }
                    }
                    if (rtpPath.isNotBlank()) TextButton(onClick = onClearRtp) { Text("Remove RTP setting") }
                }
            }

            Section("Logs")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "A log is saved each time a game closes. If a game shows an error, open the newest log " +
                            "and send it to get it fixed.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onCaptureLog) { Text("Save a log now") }
                    logs.take(6).forEach { f ->
                        TextButton(onClick = { onOpenLog(f) }, modifier = Modifier.fillMaxWidth()) {
                            Text(f.nameWithoutExtension, maxLines = 1)
                        }
                    }
                }
            }

            Section("Backup")
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "One zip with your library, settings, saves, control layouts, play time and screenshots. " +
                            "Unpacked games are not included.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportAll) { Text("Export to Downloads") }
                        OutlinedButton(onClick = onRestoreAll) { Text("Restore from zip") }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
