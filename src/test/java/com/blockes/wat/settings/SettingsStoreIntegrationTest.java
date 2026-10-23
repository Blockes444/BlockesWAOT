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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SettingsStoreIntegrationTest {

    @Test
    void initializeSettingsStoreFromScratch(@TempDir Path dir) {
        Path file = dir.resolve("integration-test-settings.json");
        SettingsStore store = new SettingsStore(file);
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
        store.save(original);

        Settings reloaded = new SettingsStore(file).load();
        assertEquals("light", reloaded.theme);
        assertEquals(5, reloaded.overlayMaxDigits);
        assertTrue(reloaded.overlayEnabled);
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
