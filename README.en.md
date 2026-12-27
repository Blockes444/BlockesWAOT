<!--
  Copyright (C) 2026 MrBlockes444

  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, version 3 of the License.

  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.

  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://gnu.org>.

  SPDX-License-Identifier: GPL-3.0-only
-->

# BlockesWAOT — Blockes Windows Always on Top

English | [Русский](README.md)

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Runtime](https://img.shields.io/badge/release-runtime%20included-green)](https://github.com/Blockes444/BlockesWAOT/releases)
[![JavaFX](https://img.shields.io/badge/JavaFX-21%20(macOS)%20%7C%2017%20(Windows)-green)](https://github.com/Blockes444/BlockesWAOT/releases)
[![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20macOS-lightgrey)](https://github.com/Blockes444/BlockesWAOT/releases)

Manage window layers ("always on top") on Windows 10/11 and macOS.
JavaFX interface, global hotkeys, automatic rules, system tray, and animated light and dark themes.
The Windows build targets Windows 10 and 11 x64 and uses JavaFX 17 for compatibility with older
Windows releases. x86 and native ARM64 packages are not currently provided.
Official builds are provided only for Windows and macOS. The macOS build is distributed as a ZIP
and will always remain beta; the Windows installer and ZIP include a runtime, so Java does not
need to be installed.

> SPDX-License-Identifier: `GPL-3.0-only`. See [LICENSE](LICENSE) for the full text.

## Features

- Window table of visible windows, including BlockesWAOT, File Explorer, dialogs, and system windows; hidden and minimized windows and windows without a size are filtered out; search; automatic refresh every 5 seconds
- Double-click a row to pin/unpin (layer 1/0); press `Delete` to unpin the selected window
- Layers `0..2_147_483_646` (`0` means a normal window; `1+` means always on top)
- Pin the active window, reset all layers, and export to CSV
- Option to remove all layers on exit (Settings → Shutdown)
- Interface language: automatic detection or English (Global/US), Belarusian, Russian, French (France/Canada), Italian, German (Germany/Austria/Switzerland), Kazakh, Dutch, Swedish, Norwegian Bokmål, Danish, Finnish, and Polish
- Interface scaling (80–160%), close to system tray, and optional per-user startup
- Record global hotkey combinations by pressing keys; detect conflicts between layers
- Search and duplicate automatic rules; import/export rules as JSON with confirmation before replacing the list
- Search by window title or process, with a clear button and distinct no-results message; `Ctrl+F` focuses search, `F5` refreshes, and `Esc` clears it
- Logs: `~/.blockeswaot/blockeswaot.log` (3 × 512 KB rotation); settings: `~/.blockeswaot/settings.json`
- Settings are saved automatically after a short editing pause. Before replacement, the previous version is copied to `settings.json.bak.1`–`settings.json.bak.5`. In Settings, you can choose a backup by date and restore it after confirmation; current settings are rotated into the backup set. If the main JSON file is corrupted, the app attempts to restore the most recent readable backup and reports the result.
- Global layer hotkeys `0..9` are enabled by default (`Ctrl+Shift+0` unpins the active window; `Ctrl+Shift+1..9` selects a layer); customize combinations in Settings
- Automatic rules based on process or title (checked every 2 seconds and enforced every 250 ms)
- Clean application and system tray icon; the tray can show/hide the app, list pinned windows (click to unpin), and quit
- Themes: light, dark, indigo, red velvet, green, gold (bronze-gold, not yellow), and navy; theme changes are animated
- Animations: circular theme transition and status/table fades
- Single-instance mode (port `127.0.0.1:49789`); settings at `~/.blockeswaot/settings.json`

## Quick start

Requirements: JDK 17+ and Maven 3.9+.

```sh
# Build the JAR (without jpackage) and run tests
mvn -B package -DskipJpackage=true

# Full build: JAR + app image; Windows also creates an EXE installer
mvn -B package

# Run from the JAR
java -jar target/blockeswaot.jar
```

## Versioning

Version format: `YEAR.UPDATE.FIX`, for example `2026.0.0`.
Increment the update number when adding features and the fix number when fixing bugs.
When the update number is incremented, reset the fix number to `0`. At the start of a new year,
reset both counters; for example, after `2026.4.7`, the first version of the new year is `2027.0.0`.

## Usage

On first launch, choose an interface language and one of the seven themes. Your choices are saved
and can be changed later in Settings.

1. Select a window in the table and set its layer with the spinner.
2. Use a global hotkey on the active window (`Ctrl+Shift+1` selects layer 1 by default; combinations can be customized).
3. To keep a layer on specific windows, add an automatic rule in Settings → Save.

In Settings → Appearance, theme changes use an animated circular transition.

Settings → Appearance also lets you choose the interface language and scale (80–160%). Settings panels
reflow when the available width is reduced; the main actions are keyboard-accessible and include
accessibility labels. Press the desired key combination in the hotkey field; global hotkeys require
at least one modifier. Regional language variants are listed separately; English for regions other
than the US uses the Global variant. Startup is disabled by default and creates a per-user startup
entry for Windows or macOS (LaunchAgent); it is available when running the
packaged app or JAR. "Close to system tray" works only when a system tray is available.

## License

GPL-3.0-only. See [LICENSE](LICENSE). If you use this code, preserve the copyright and license notices;
publish modifications under GPL-3.0-only.
