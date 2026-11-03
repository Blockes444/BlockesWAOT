/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.blockes.waot.settings;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SettingsStoreIntegrationTest {

    @Test
    void initializeSettingsStoreFromScratch(@TempDir Path dir) {
        Path file = dir.resolve("integration-test-settings.json");
        SettingsStore store = new SettingsStore(file);
        assertTrue(store.isFirstRun());
        Settings settings = assertDoesNotThrow(store::load);
        assertNotNull(settings);
        assertNotNull(settings.layerHotkeys);
        assertFalse(settings.layerHotkeys.isEmpty());
        assertEquals(Settings.defaultCombo(0), settings.layerHotkeys.get(0));
    }

    @Test
    void saveAndReloadPreservesState(@TempDir Path dir) {
        Path file = dir.resolve("round-trip.json");
        SettingsStore store = new SettingsStore(file);

        Settings original = new Settings();
        original.theme = "light";
        original.overlayMaxDigits = 5;
        original.overlayEnabled = true;
        original.rules.add(new Settings.WindowRule("editor", "draft", 4, true, 80, true));
        store.save(original);

        assertFalse(store.isFirstRun());
        Settings reloaded = new SettingsStore(file).load();
        assertEquals("light", reloaded.theme);
        assertEquals(5, reloaded.overlayMaxDigits);
        assertTrue(reloaded.overlayEnabled);
        assertEquals(80, reloaded.rules.get(0).priority);
        assertTrue(reloaded.rules.get(0).exclude);
    }

    @Test
    void loadDoesNotResetNewThemeIds(@TempDir Path dir) {
        Path file = dir.resolve("theme.json");
        Settings original = new Settings();
        original.theme = "gold";
        assertTrue(new SettingsStore(file).save(original));

        assertEquals("gold", new SettingsStore(file).load().theme);
    }

    @Test
    void savesRotateFivePreviousVersionsWithoutDuplicatingUnchangedFiles(@TempDir Path dir) {
        Path file = dir.resolve("settings.json");
        SettingsStore store = new SettingsStore(file);
        Settings settings = new Settings();

        assertTrue(store.save(settings));
        settings.theme = "light";
        assertTrue(store.save(settings));
        settings.theme = "indigo";
        assertTrue(store.save(settings));
        assertEquals("light", new SettingsStore(dir.resolve("settings.json.bak.1")).load().theme);
        assertEquals("dark", new SettingsStore(dir.resolve("settings.json.bak.2")).load().theme);

        assertTrue(store.save(settings));
        assertFalse(Files.exists(dir.resolve("settings.json.bak.3")));

        for (String theme : new String[]{"velvet", "green", "gold", "navy", "dark", "light"}) {
            settings.theme = theme;
            assertTrue(store.save(settings));
        }
        assertTrue(Files.exists(dir.resolve("settings.json.bak.5")));
        assertFalse(Files.exists(dir.resolve("settings.json.bak.6")));
    }

    @Test
    void listsValidAndInvalidBackupsInRotationOrder(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        SettingsStore store = new SettingsStore(file);
        Settings settings = new Settings();
        assertTrue(store.save(settings));
        settings.theme = "light";
        assertTrue(store.save(settings));
        settings.theme = "indigo";
        assertTrue(store.save(settings));
        Files.writeString(dir.resolve("settings.json.bak.2"), "{ invalid");

        var backups = store.listBackups();

        assertEquals(2, backups.size());
        assertEquals(1, backups.get(0).number());
        assertTrue(backups.get(0).valid());
        assertEquals(2, backups.get(1).number());
        assertFalse(backups.get(1).valid());
    }

    @Test
    void restoresBackupAndPreservesCurrentSettingsAsNewestBackup(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        SettingsStore store = new SettingsStore(file);
        Settings settings = new Settings();
        assertTrue(store.save(settings));
        settings.theme = "light";
        assertTrue(store.save(settings));
        settings.theme = "indigo";
        assertTrue(store.save(settings));

        Settings restored = store.restoreBackup(2);

        assertEquals("dark", restored.theme);
        assertEquals("dark", new SettingsStore(file).load().theme);
        assertEquals("indigo", new SettingsStore(dir.resolve("settings.json.bak.1")).load().theme);
        assertThrows(IllegalArgumentException.class, () -> store.restoreBackup(0));
    }

    @Test
    void recoversSettingsFromNewestValidBackupWhenPrimaryIsCorrupt(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        SettingsStore store = new SettingsStore(file);
        Settings settings = new Settings();
        settings.theme = "dark";
        assertTrue(store.save(settings));
        settings.theme = "light";
        assertTrue(store.save(settings));

        Files.writeString(file, "{ invalid json");
        Settings recovered = store.load();

        assertEquals("dark", recovered.theme);
        assertTrue(store.wasRecoveredFromBackup());
        assertFalse(store.isFirstRun());
    }

    @Test
    void detectsExistingBackupWhenPrimaryIsMissing(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        Files.writeString(dir.resolve("settings.json.bak.1"), "{\"theme\":\"navy\"}");
        SettingsStore store = new SettingsStore(file);

        assertFalse(store.isFirstRun());
        assertEquals("navy", store.load().theme);
        assertTrue(store.wasRecoveredFromBackup());
    }

    @Test
    void reportsSaveFailure(@TempDir Path dir) throws Exception {
        Path blockingFile = dir.resolve("not-a-directory");
        Files.writeString(blockingFile, "block");
        SettingsStore store = new SettingsStore(blockingFile.resolve("settings.json"));

        assertFalse(store.save(new Settings()));
    }

    @Test
    void loadReturnsDefaultsForMissingFile(@TempDir Path dir) {
        Path file = dir.resolve("subdir/new-settings.json");
        SettingsStore store = new SettingsStore(file);
        Settings settings = store.load();
        assertNotNull(settings);
        assertEquals(Settings.HOTKEY_DEFAULTS_VERSION, settings.hotkeyDefaultsVersion);
    }

    @Test
    void existingSettingsDoNotTriggerFirstRunSetup(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        java.nio.file.Files.writeString(file, "{\"theme\":\"dark\"}");

        assertFalse(new SettingsStore(file).isFirstRun());
    }

    @Test
    void loadMigratesLegacyWinDefaults(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        java.nio.file.Files.writeString(file,
                "{\"layerHotkeys\":{\"0\":\"W+0\",\"1\":\"W+1\",\"2\":\"ALT+F2\"},\"theme\":\"dark\",\"rules\":[]}");
        Settings loaded = new SettingsStore(file).load();
        assertEquals(Settings.defaultCombo(0), loaded.layerHotkeys.get(0));
        assertEquals(Settings.defaultCombo(1), loaded.layerHotkeys.get(1));
        assertEquals("ALT+F2", loaded.layerHotkeys.get(2));
        assertTrue(loaded.layerHotkeysEnabled);
        assertEquals(Settings.HOTKEY_DEFAULTS_VERSION, loaded.hotkeyDefaultsVersion);
    }
}
