# Changelog

Notes per update (newest at the bottom). The README has the overview.

## Update 12 notes
- MV/MZ games use the same on-screen controls, layout editor, gestures, menu (Screenshot, Fast forward, Edit layout, Exit game), FPS counter and wallpaper as the other games.
- Games that stay on the loading screen show a dialog with the errors the game reported (also in the log).
- Achievements pop up top-left in the launcher and in games; MV/MZ icons and covers come from the game's title picture.
- Update 13: the start-up script is lean (cheat code loads only when used, DLL stubs only for games with their own DLLs); a game that never draws a frame switches to safe mode automatically; live "Loading Ns" status for every game; MV/MZ serve files with range support.
- Game assistant follows game_assistant_spec.pdf: hero card, daily/weekly goals, streak card (5 min/day, one missed day per week forgiven, restore, milestone claims, Sunday weeks), search and status filters, per-game streaks, recently played, favourite, last 12 weeks, not played yet. Game tags, metadata fetch and share-as-picture from the spec are not built yet.
- Update 14: logs drop FPS spam and show start-up time marks; games whose Game.ini lists no RTP no longer mount it; MV/MZ files are read through a 256 KB buffer.
- Update 15: pathCache off by default (engine no longer lists every game file at start; setting "Index all files at start"). MV/MZ: own NW.js/Node stand-in (require fs/path/os, process, nw) injected when plugins use it, saves then live as files in the game folder; loading dialog can retry with/without it.
- Update 16: game assistant rebuilt to the spec PDFs (Play Games streak card states/tokens, profile pills under the card, status incl. Dropped, tags with filters, per-game 14-day/12-week charts, 560dp column cap). File index turns on automatically when top-level folders differ in case.
- Update 17: share stats as a picture, daily-goal notification, FileProvider.
- Update 18: MV/MZ games write their own log (missing files, errors, loading state) into the game log.
- Update 19: MV/MZ files with "%" in the name load (no double decoding); NW.js layer handles latin1/binary/hex encodings and more Buffer methods; log shows the last scripts served before an error plus column and stack.

## RPG Maker 2000/2003 (built into the app since update 28)

EasyRPG runs inside KihraMaker on the same game screen as the other versions (your controls, layout, wallpaper,
menu, achievement pop-up and play time). Its own options are in the in-game menu: "2000/2003 engine settings".

- One-time setup: GitHub -> Actions -> "Build EasyRPG engine" (starts by itself when its file is pushed, 40-70 min).
  It publishes the release `easyrpg-libs` and then starts the app build, which unpacks the libraries into `app/easylibs`.
  Without that release the app still builds, but 2000/2003 games can't start.
- SDL2 (XP/VX/VX Ace) and SDL3 (EasyRPG) Java classes would clash, so SDL2 lives in package `kihra.sdl2`
  (`scripts/build-engine.sh` renames it in the SDL2 C sources too).
- Saves go to `kihra_saves/` inside the game folder.

## Update 20

- **RPG Maker 2000/2003** now starts through a companion engine app (EasyRPG, package `kihra.easyrpg`).
  Build it once: GitHub -> Actions -> "Build EasyRPG engine (RPG Maker 2000/2003)" -> Run workflow (40-70 min).
  Download the artifact `easyrpg-engine`, install `KihraMaker-2000-2003-Engine.apk`, allow "all files access" for it.
  Saves go to `kihra_saves/` inside the game folder; the engine's log is `kihra_easyrpg_log.txt`.
- **MV/MZ patch layer**: `assets/web_patches.json` (built in) and an optional `kihra_patches.json` inside a game folder
  rewrite text in the game's JS while it is served (files on disk stay untouched). Entry:
  `{"id":"x","files":["rpg_core.js"],"find":"old","replace":"new"}`. Built in: "Header is wrong" no longer stops loading.
- Game logs now start with a **Game profile** (engine, RTP, plugin count, Game.ini, DLLs, top-level files).
- 2000/2003: play time is recorded (the engine app writes `kihra_play.txt`, imported on return) and the show-FPS / FPS-cap settings are passed to the engine. Rebuild the engine app to get this.

## Update 22

- Settings > "Settings for each RPG Maker version": XP, VX, VX Ace, MV/MZ and 2000/2003 each have their own defaults,
  "same settings for all games" and "one button layout for all games" switches. Old global values are the starting point.
- Tap a game to play it; long-press opens its page with settings. First time still opens setup.

## Update 31

- **One set of settings for all engines** (Settings > "All RPG Maker engines"): controls, display, gestures, FPS, fast-forward, wallpaper and
  one button layout are shared by XP, VX, VX Ace, MV/MZ and 2000/2003. Switches turn sharing off per setting group.
- Engine-only options (resolution, path cache, safe mode, font, custom Ruby; NW.js layer; EasyRPG's own options) stay per engine.
- Unit tests run in the quick compile check (`app/src/test`). Reference-game checklist: `docs/TEST-GAMES.md`.

## Update 33
- Game card: swipe the icon strip on top (or the card) to switch games; card shows cover, About text, screenshots gallery.
- Fast-forward is now an on-screen draggable button in every engine.
- Shared settings no longer touch FPS cap, frame skip or smoothing (fixes lag). Controls layout and the fast-forward button are shared by every engine.
- Pictures with different capital letters (Iconset vs IconSet.png) are now found automatically instead of crashing.
- Same lookup for sounds and MV/MZ files (also tries a sibling format like .m4a for .ogg). A missing picture becomes blank and is logged as MISSING instead of crashing.
- Add to home screen (game page) starts that game directly; Keyboard item in every game menu.
- Save backups now also cover 2000/2003 (.lsd), MV/MZ (.rpgsave) saves, keeping their folders.
- Menu > Touch as mouse (XP/VX/VX Ace): touches reach the game as mouse clicks for mouse-driven games.

## Updates 37-40
- Update 37: save backups also cover 2000/2003 and MV/MZ saves; home-screen icon is cropped square.
- Update 38: Menu > Touch as mouse (XP/VX/VX Ace).
- Update 39: README rewrite, automatic GitHub release for commits titled "update N".
- Update 40: game volume (XP/VX/VX Ace) and text encoding (2000/2003) per game; "Find info online" (RAWG key in Settings) fills
  description, genres and cover; "Check this game" lists problems before you play; start-up check for a newer GitHub release.
