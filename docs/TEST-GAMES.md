# Reference games (run after every engine change)

Keep one small game per engine on the phone and tick these after a new build. Send the game log when a line fails.

| Engine | Check |
|---|---|
| XP | boots < 5 s, Save then Load, controller mapping, quick save/load, close and reopen from the library |
| VX | same as XP, plus an RTP-less game and one with a custom font |
| VX Ace | same as XP, plus a game with DLL scripts (FFI stub) and a large game (path cache off) |
| MV | boots without "Retry" dialog, Save/Load, audio on first tap, a plugin-heavy game (NW.js layer on) |
| MZ | same as MV |
| 2000 | title -> new game -> save/load, text with Japanese encoding, in-game "2000/2003 engine settings" |
| 2003 | same, plus a game that uses RTP |

Every engine: landscape, shared controls layout, wallpaper, Menu > Screenshot, Exit game, play time counted in the Assistant,
auto backup visible under the game's Saves tab, home button and back to the game (no freeze).
