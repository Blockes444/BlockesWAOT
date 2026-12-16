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

class SettingsTest {

    @Test
    void defaultsContainRescueLayerZero() {
        Settings settings = new Settings();
        assertFalse(settings.pixelStyle);
        assertTrue(settings.layerHotkeysEnabled);
        assertEquals("CTRL+SHIFT+0", settings.layerHotkeys.get(0));
        for (int i = 1; i <= 9; i++) {
            assertEquals("CTRL+SHIFT+" + i, settings.layerHotkeys.get(i));
        }
    }

    @Test
    void copiesRestoredSettingsIntoExistingInstanceWithoutSharingCollections() {
        Settings current = new Settings();
        Settings restored = new Settings();
        restored.theme = "gold";
        restored.pixelStyle = true;
        restored.language = "fr";
        restored.overlayEnabled = true;
        restored.rules.add(new Settings.WindowRule("app", "title", 3, true, 70, true));

        current.copyFrom(restored);

        assertEquals("gold", current.theme);
        assertTrue(current.pixelStyle);
        assertEquals("fr", current.language);
        assertTrue(current.overlayEnabled);
        assertEquals(restored.rules, current.rules);
        assertEquals(70, current.rules.get(0).priority);
        assertTrue(current.rules.get(0).exclude);
        assertNotSame(restored.layerHotkeys, current.layerHotkeys);
        assertNotSame(restored.rules, current.rules);
        assertNotSame(restored.rules.get(0), current.rules.get(0));
    }

    @Test
    void loadMigratesOldConfigWithoutLayerZero(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        // Старый конфиг: свой комбо плюс отсутствующий слой 0.
        Files.writeString(file, """
                {"overlayEnabled":false,"layerHotkeys":{"1":"ALT+F2"},"theme":"dark","rules":[]}
                """);
        Settings loaded = new SettingsStore(file).load();
        // Пользовательский комбо цел, спасательный слой 0 доложен.
        assertEquals("ALT+F2", loaded.layerHotkeys.get(1));
        assertEquals("CTRL+SHIFT+0", loaded.layerHotkeys.get(0));
    }

    @Test
    void loadMigratesLegacyWinDefaultsOnce(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("settings.json");
        // Конфиг эпохи Win-дефолтов: нетронутые W+N меняются, свои живут.
        Files.writeString(file, """
                {"layerHotkeysEnabled":false,"layerHotkeys":{"0":"W+0","1":"W+1","2":"ALT+F2"},"theme":"dark","rules":[]}
                """);
        Settings loaded = new SettingsStore(file).load();
        assertEquals("CTRL+SHIFT+0", loaded.layerHotkeys.get(0));
        assertEquals("CTRL+SHIFT+1", loaded.layerHotkeys.get(1));
        assertEquals("ALT+F2", loaded.layerHotkeys.get(2));
        assertTrue(loaded.layerHotkeysEnabled);
        assertEquals(Settings.HOTKEY_DEFAULTS_VERSION, loaded.hotkeyDefaultsVersion);
    }
}
