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
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Загрузка и сохранение настроек в JSON (~/.blockeswat/settings.json). */
public final class SettingsStore {

    private static final Logger LOG = Logger.getLogger(SettingsStore.class.getName());
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int BACKUPS_TO_KEEP = 5;

    private final Path file;
    private boolean recoveredFromBackup;

    public record BackupInfo(int number, FileTime modifiedTime, boolean valid) {
    }

    public SettingsStore(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public static SettingsStore inHome() {
        String home = System.getProperty("user.home");
        if (home == null || home.isBlank()) {
            throw new IllegalStateException("user.home is unavailable");
        }
        Path dir = Path.of(home, ".blockeswat");
        return new SettingsStore(dir.resolve("settings.json"));
    }

    public boolean isFirstRun() {
        if (Files.exists(file)) {
            return false;
        }
        for (int i = 1; i <= BACKUPS_TO_KEEP; i++) {
            if (Files.exists(backupFile(i))) {
                return false;
            }
        }
        return true;
    }

    public boolean wasRecoveredFromBackup() {
        return recoveredFromBackup;
    }

    public List<BackupInfo> listBackups() throws IOException {
        List<BackupInfo> backups = new ArrayList<>();
        for (int i = 1; i <= BACKUPS_TO_KEEP; i++) {
            Path backup = backupFile(i);
            if (!Files.exists(backup)) {
                continue;
            }
            boolean valid;
            try {
                valid = readSettings(backup) != null;
            } catch (com.google.gson.JsonParseException e) {
                valid = false;
            }
            backups.add(new BackupInfo(i, Files.getLastModifiedTime(backup), valid));
        }
        return List.copyOf(backups);
    }

    public Settings restoreBackup(int number) throws IOException {
        if (number < 1 || number > BACKUPS_TO_KEEP) {
            throw new IllegalArgumentException("Invalid backup number: " + number);
        }
        Path backup = backupFile(number);
        Settings restored;
        try {
            restored = readSettings(backup);
        } catch (com.google.gson.JsonParseException e) {
            throw new IOException("Backup is not valid JSON: " + backup.getFileName(), e);
        }
        if (restored == null) {
            throw new IOException("Backup does not contain settings: " + backup.getFileName());
        }

        String current = Files.exists(file) ? Files.readString(file) : null;
        if (current != null) {
            rotateBackups();
            Files.copy(file, backupFile(1), StandardCopyOption.REPLACE_EXISTING);
        }
        writeAtomically(GSON.toJson(restored));
        recoveredFromBackup = false;
        return restored;
    }

    public Settings load() {
        recoveredFromBackup = false;
        if (Files.exists(file)) {
            try {
                Settings settings = readSettings(file);
                if (settings != null) {
                    return settings;
                }
                LOG.warning("Файл настроек пуст; проверяются резервные копии.");
            } catch (IOException | com.google.gson.JsonParseException e) {
                LOG.log(Level.WARNING, "Не удалось прочитать файл настроек; проверяются резервные копии.", e);
            }
        }

        for (int i = 1; i <= BACKUPS_TO_KEEP; i++) {
            Path backup = backupFile(i);
            if (!Files.exists(backup)) {
                continue;
            }
            try {
                Settings settings = readSettings(backup);
                if (settings != null) {
                    recoveredFromBackup = true;
                    LOG.warning("Настройки восстановлены из резервной копии " + backup.getFileName());
                    return settings;
                }
            } catch (IOException | com.google.gson.JsonParseException e) {
                LOG.log(Level.WARNING, "Не удалось прочитать резервную копию " + backup.getFileName(), e);
            }
        }

        Settings fresh = new Settings();
        fresh.hotkeyDefaultsVersion = Settings.HOTKEY_DEFAULTS_VERSION;
        return fresh;
    }

    public boolean save(Settings settings) {
        if (settings == null) {
            LOG.warning("Не удалось сохранить настройки: объект настроек равен null.");
            return false;
        }
        try {
            Files.createDirectories(file.getParent());
            String json = GSON.toJson(settings);
            if (Files.exists(file) && Files.readString(file).equals(json)) {
                return true;
            }

            if (Files.exists(file)) {
                rotateBackups();
                Files.copy(file, backupFile(1), StandardCopyOption.REPLACE_EXISTING);
            }

            writeAtomically(json);
            return true;
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Не удалось сохранить настройки.", e);
            return false;
        }
    }

    private void writeAtomically(String json) throws IOException {
        Files.createDirectories(file.getParent());
        String temporaryPrefix = file.getFileName().toString();
        if (temporaryPrefix.length() < 3) {
            temporaryPrefix = (temporaryPrefix + "___").substring(0, 3);
        }
        Path temporaryFile = Files.createTempFile(file.getParent(), temporaryPrefix, ".tmp");
        try {
            Files.writeString(temporaryFile, json, StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(temporaryFile, file, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporaryFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
    }

    private Settings readSettings(Path source) throws IOException {
        Settings settings = GSON.fromJson(Files.readString(source), Settings.class);
        if (settings == null) {
            return null;
        }
        if (settings.layerHotkeys == null) {
            settings.layerHotkeys = new Settings().layerHotkeys;
        } else {
            for (java.util.Map.Entry<Integer, String> entry : new Settings().layerHotkeys.entrySet()) {
                settings.layerHotkeys.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }
        if (settings.hotkeyDefaultsVersion < Settings.HOTKEY_DEFAULTS_VERSION) {
            for (int layer = 0; layer <= 9; layer++) {
                if (Settings.legacyDefaultCombo(layer).equals(settings.layerHotkeys.get(layer))) {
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
        settings.sidebarSide = "right".equalsIgnoreCase(settings.sidebarSide) ? "right" : "left";
        settings.validate();
        return settings;
    }

    private void rotateBackups() throws IOException {
        for (int i = BACKUPS_TO_KEEP; i >= 2; i--) {
            Path previous = backupFile(i - 1);
            if (Files.exists(previous)) {
                Files.copy(previous, backupFile(i), StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private Path backupFile(int number) {
        return file.resolveSibling(file.getFileName() + ".bak." + number);
    }
}