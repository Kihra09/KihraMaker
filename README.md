<div align="center">

# Kihra Maker

**One Android app for every RPG Maker game: XP, VX, VX Ace, MV, MZ, 2000 and 2003.**

Play from a library, with the same controls, layout, menu and game assistant on every engine.

[![Build APK](https://github.com/Kihra09/KihraMaker/actions/workflows/android.yml/badge.svg)](https://github.com/Kihra09/KihraMaker/actions/workflows/android.yml)
[![Latest release](https://img.shields.io/github/v/release/Kihra09/KihraMaker?label=download)](https://github.com/Kihra09/KihraMaker/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![arm64](https://img.shields.io/badge/ABI-arm64--v8a-blue)
![License](https://img.shields.io/badge/license-GPL-orange)

</div>

## Download

Get the newest APK from **[Releases](https://github.com/Kihra09/KihraMaker/releases/latest)** and install it.
Every release is signed with the same key, so a new APK installs over the old one and keeps your library, saves and settings.

## Supported engines

| RPG Maker | Engine inside the app | Notes |
|---|---|---|
| XP, VX, VX Ace | [mkxp-z](https://github.com/mkxp-z/mkxp-z) (SDL2) via the Android port by [thehatkid](https://github.com/thehatkid/mkxp-z-android) | RTP support, Windows DLL calls skipped, cheats, quick save/load |
| MV, MZ | WebView, game served from a private per-game address | NW.js/Node stand-in for plugins, text patch layer for broken scripts |
| 2000, 2003 | [EasyRPG Player](https://easyrpg.org) (SDL3), built in | Needs the engine libraries release, see *Building* |

## Features

**Library**
- Add a game folder or a `.zip` (played straight from the zip when possible). Tap to play, long-press for the game page.
- Game page: swipe the icon strip to switch games; cover, description and a screenshot gallery for each game.
- List, grid and card views, themes, wallpaper, search, tags, status (playing / finished / backlog / dropped), favourites.
- Add a game to the home screen as a shortcut that starts it directly.
- "Find info online" (free RAWG key) fills description, genres and cover. "Check this game" lists problems before you play.
- Tells you when a newer release is on GitHub.

**Playing**
- Landscape on every game screen. One on-screen controls layout for all engines, with a layout editor
  (move, resize, reshape, re-key, D-pad or joystick), physical controller support and remapping, swipe and tap gestures.
- Menu button: screenshot, fast forward (also an on-screen button), cheats, quick save/load, keyboard, touch as mouse, layout, exit.
- Achievements pop up top-left, in the app and inside games.

**One app, separate engines**
- One set of settings for every engine (controls, display, gestures, wallpaper, layout). Options that only make sense for one
  engine stay per engine: XP/VX/VX Ace resolution, safe mode, path cache, font, custom Ruby; MV/MZ patches; EasyRPG's own menu.
- FPS cap, frame skip and smoothing always stay per game, so a shared setting can never slow another engine.

**Robust by design**
- File names with different capitals (`Iconset` vs `IconSet.png`) are found automatically; missing pictures become blank and
  missing sounds silent, and are written to the game log instead of crashing.
- Games that never draw a frame fall back to safe mode; every game gets a log with a game profile (engine, RTP, plugins, DLLs).
- Saves are backed up automatically (last 5), with export/import, for all engines.

**Game assistant** (swipe right in the library)
- Play-time charts, daily and weekly goals, streaks with forgiven days, achievements, per-game stats, share as a picture.

## Building (no PC needed)

1. Push to GitHub. **Actions > Build APK** builds and signs the app (first build 20-40 min, later ones use a cache).
2. A commit titled `update N` also publishes a **GitHub release** "Update N" with the APK attached.
3. For 2000/2003: run **Actions > Build EasyRPG engine** once (40-70 min). It publishes the `easyrpg-libs` release and then rebuilds the app with EasyRPG inside.
   Without it the app still builds, but 2000/2003 games can't start.
4. `quick-check.yml` compiles the code and runs unit tests (about 5 min) on every push.

## Project layout

| Path | What |
|---|---|
| `app/src/main/java/com/kihra/maker` | Launcher UI and data (Kotlin) |
| `app/src/main/java/com/kihra/maker/engine` | Game hosts: mkxp-z, WebView (MV/MZ), shared controls, menu |
| `app/src/easy/java` | EasyRPG host (only compiled when the engine libraries are present) |
| `app/src/main/java/kihra/sdl2` | SDL2 Java layer, renamed so it can live next to SDL3 |
| `scripts/build-engine.sh` | Builds the native mkxp-z engine |
| `docs/TEST-GAMES.md` | Checklist to run after every engine change |
| `docs/CHANGELOG.md` | Notes for every update |

## Data

Everything is stored under `Android/data/kihra.kihramaker.app/files/` (library, backups, screenshots, play time, logs).
Games added as a folder keep their saves in that folder; EasyRPG games use `kihra_saves/`.

## Notes

- arm64-v8a only (almost every phone since 2017).
- Folders and zips on shared storage need "All files access"; without it, zips are unpacked instead.
- MV/MZ patch files: `assets/web_patches.json` (built in) and `kihra_patches.json` inside a game folder,
  entries `{"id":"x","files":["rpg_core.js"],"find":"old","replace":"new"}`.

## Credits and license

mkxp-z and its Android port (GPL v2 or later), EasyRPG Player and liblcf (GPL v3 or later), SDL. Fonts: Fira Sans and M PLUS 1 Code (SIL OFL).
KihraMaker is free software under the GPL, see `COPYING`. RPG Maker is a trademark of its owners; this project is not affiliated with them.
Bring your own games; none are included.
