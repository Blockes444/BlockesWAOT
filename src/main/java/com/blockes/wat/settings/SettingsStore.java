/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.blockes.wat.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
<<<<<<< Updated upstream
=======
import java.util.logging.Logger;
>>>>>>> Stashed changes

/** Загрузка и сохранение настроек в JSON (~/.blockeswat/settings.json). */
public final class SettingsStore {

<<<<<<< Updated upstream
=======
    private static final Logger LOG = Logger.getLogger(SettingsStore.class.getName());
>>>>>>> Stashed changes
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;

    public SettingsStore(Path file) {
        this.file = file;
    }

    public static SettingsStore inHome() {
<<<<<<< Updated upstream
        Path dir = Path.of(System.getProperty("user.home", "."), ".blockeswat");
=======
        String home = System.getProperty("user.home");
        if (home == null || home.isBlank()) {
            throw new IllegalStateException("user.home is unavailable");
        }
        Path dir = Path.of(home, ".blockeswat");
>>>>>>> Stashed changes
        return new SettingsStore(dir.resolve("settings.json"));
    }

    public Settings load() {
        if (!Files.exists(file)) {
            Settings fresh = new Settings();
            fresh.hotkeyDefaultsVersion = Settings.HOTKEY_DEFAULTS_VERSION;
            return fresh;
        }
        try {
            Settings settings = GSON.fromJson(Files.readString(file), Settings.class);
            if (settings == null) {
                Settings fresh = new Settings();
                fresh.hotkeyDefaultsVersion = Settings.HOTKEY_DEFAULTS_VERSION;
                return fresh;
            }
            if (settings.layerHotkeys == null) {
                settings.layerHotkeys = new Settings().layerHotkeys;
            } else {
                // Миграция: в старых конфигах нет слоя 0 — докладываем дефолты,
                // пользовательские комбо не трогаем.
                for (java.util.Map.Entry<Integer, String> e
                        : new Settings().layerHotkeys.entrySet()) {
                    settings.layerHotkeys.putIfAbsent(e.getKey(), e.getValue());
                }
            }
            if (settings.hotkeyDefaultsVersion < Settings.HOTKEY_DEFAULTS_VERSION) {
                // v1: дефолты Win+цифры конфликтовали с таскбаром Windows,
                // а хоткеи были выключены по умолчанию (потому «не работали»).
                // Нетронутые W+N меняем на CTRL+SHIFT+N, хоткеи включаем один раз.
                for (int layer = 0; layer <= 9; layer++) {
                    if (Settings.legacyDefaultCombo(layer).equals(
                            settings.layerHotkeys.get(layer))) {
                        settings.layerHotkeys.put(layer, Settings.defaultCombo(layer));
                    }
                }
                settings.layerHotkeysEnabled = true;
                settings.hotkeyDefaultsVersion = Settings.HOTKEY_DEFAULTS_VERSION;
            }
            if (settings.rules == null) {
                settings.rules = new java.util.ArrayList<>();
            }
            if (settings.theme != null && !settings.theme.isBlank()
                    && com.blockes.wat.ui.Theme.fromId(settings.theme).isEmpty()) {
                settings.theme = "dark";
            }
            if (!"right".equalsIgnoreCase(settings.sidebarSide)) {
                settings.sidebarSide = "left";
            } else {
                settings.sidebarSide = "right";
            }
<<<<<<< Updated upstream
            return settings;
        } catch (IOException | com.google.gson.JsonParseException e) {
            System.err.println("Не удалось прочитать настройки: " + e.getMessage());
=======
            settings.validate();
            return settings;
        } catch (IOException | com.google.gson.JsonParseException e) {
            LOG.warning("Не удалось прочитать настройки: " + e.getMessage());
>>>>>>> Stashed changes
            return new Settings();
        }
    }

    public void save(Settings settings) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(settings));
        } catch (IOException e) {
<<<<<<< Updated upstream
            System.err.println("Не удалось сохранить настройки: " + e.getMessage());
=======
            LOG.warning("Не удалось сохранить настройки: " + e.getMessage());
>>>>>>> Stashed changes
        }
    }
}