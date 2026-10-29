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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SettingsValidationTest {

    private static final Gson GSON = new GsonBuilder().create();

    @Test
    void defaultOverlayEnabledIsFalse() {
        Settings settings = new Settings();
        assertFalse(settings.overlayEnabled);
    }

    @Test
    void defaultOverlayMaxDigitsIsSix() {
        Settings settings = new Settings();
        assertEquals(6, settings.overlayMaxDigits);
    }

    @Test
    void defaultThemeIsDark() {
        Settings settings = new Settings();
        assertEquals("dark", settings.theme);
    }

    @Test
    void defaultSidebarSideIsLeft() {
        Settings settings = new Settings();
        assertEquals("left", settings.sidebarSide);
    }

    @Test
    void newPreferencesDefaultToSafeValues() {
        Settings settings = new Settings();
        assertEquals("auto", settings.language);
        assertEquals(100, settings.uiScalePercent);
        assertTrue(settings.closeToTray);
        assertFalse(settings.launchAtStartup);
    }

    @Test
    void defaultLayerHotkeysEnabledIsTrue() {
        Settings settings = new Settings();
        assertTrue(settings.layerHotkeysEnabled);
    }

    @Test
    void defaultHotkeysContainRescueLayerZero() {
        Settings settings = new Settings();
        assertEquals("CTRL+SHIFT+0", settings.layerHotkeys.get(0));
        for (int i = 1; i <= 9; i++) {
            assertEquals("CTRL+SHIFT+" + i, settings.layerHotkeys.get(i));
        }
    }

    @Test
    void validateFixesInvalidOverlayMaxDigitsZero() {
        Settings settings = new Settings();
        settings.overlayMaxDigits = 0;
        settings.validate();
        assertEquals(6, settings.overlayMaxDigits);
    }

    @Test
    void validateFixesNegativeOverlayMaxDigits() {
        Settings settings = new Settings();
        settings.overlayMaxDigits = -1;
        settings.validate();
        assertEquals(6, settings.overlayMaxDigits);
    }

    @Test
    void validateFixesTooLargeOverlayMaxDigits() {
        Settings settings = new Settings();
        settings.overlayMaxDigits = 11;
        settings.validate();
        assertEquals(6, settings.overlayMaxDigits);
    }

    @Test
    void validateAcceptsValidOverlayMaxDigits() {
        Settings settings = new Settings();
        settings.overlayMaxDigits = 3;
        settings.validate();
        assertEquals(3, settings.overlayMaxDigits);
    }

    @Test
    void validateAcceptsBoundaryOverlayMaxDigits() {
        Settings settings = new Settings();
        settings.overlayMaxDigits = 1;
        settings.validate();
        assertEquals(1, settings.overlayMaxDigits);
        settings.overlayMaxDigits = 10;
        settings.validate();
        assertEquals(10, settings.overlayMaxDigits);
    }

    @Test
    void validateFixesInvalidTheme() {
        Settings settings = new Settings();
        settings.theme = "blue";
        settings.validate();
        assertEquals("dark", settings.theme);
    }

    @Test
    void validateAcceptsLightTheme() {
        Settings settings = new Settings();
        settings.theme = "light";
        settings.validate();
        assertEquals("light", settings.theme);
    }

    @Test
    void validateAcceptsDarkTheme() {
        Settings settings = new Settings();
        settings.theme = "dark";
        settings.validate();
        assertEquals("dark", settings.theme);
    }

    @Test
    void validateFixesInvalidSidebarSide() {
        Settings settings = new Settings();
        settings.sidebarSide = "top";
        settings.validate();
        assertEquals("left", settings.sidebarSide);
    }

    @Test
    void validateAcceptsRightSidebar() {
        Settings settings = new Settings();
        settings.sidebarSide = "right";
        settings.validate();
        assertEquals("right", settings.sidebarSide);
    }

    @Test
    void validateResetsInvalidLanguageAndUiScale() {
        Settings settings = new Settings();
        settings.language = "xx-XX";
        settings.uiScalePercent = 200;
        settings.validate();
        assertEquals("auto", settings.language);
        assertEquals(100, settings.uiScalePercent);
    }

    @Test
    void serializationRoundTrip() {
        Settings original = new Settings();
        original.overlayEnabled = true;
        original.overlayMaxDigits = 5;
        original.theme = "light";
        original.sidebarSide = "right";

        String json = GSON.toJson(original);
        Settings deserialized = GSON.fromJson(json, Settings.class);

        assertEquals(original.overlayEnabled, deserialized.overlayEnabled);
        assertEquals(original.overlayMaxDigits, deserialized.overlayMaxDigits);
        assertEquals(original.theme, deserialized.theme);
        assertEquals(original.sidebarSide, deserialized.sidebarSide);
        assertEquals(original.layerHotkeys.get(0), deserialized.layerHotkeys.get(0));
    }

    @Test
    void deserializationPreservesRules() {
        String json = "{\"rules\":[{\"process\":\"notepad\",\"title\":\"readme\",\"layer\":3,\"enabled\":true}],\"theme\":\"dark\"}";
        Settings settings = GSON.fromJson(json, Settings.class);
        assertNotNull(settings.rules);
        assertEquals(1, settings.rules.size());
        assertEquals("notepad", settings.rules.get(0).process);
        assertEquals(3, settings.rules.get(0).layer);
    }

    @Test
    void storeSaveLoadRoundTrip(@TempDir Path dir) {
        Path file = dir.resolve("test-settings.json");
        SettingsStore store = new SettingsStore(file);

        Settings original = new Settings();
        original.theme = "light";
        original.overlayMaxDigits = 7;
        store.save(original);

        Settings loaded = store.load();
        assertEquals("light", loaded.theme);
        assertEquals(7, loaded.overlayMaxDigits);
    }

    @Test
    void defaultComboFormat() {
        assertEquals("CTRL+SHIFT+0", Settings.defaultCombo(0));
        assertEquals("CTRL+SHIFT+5", Settings.defaultCombo(5));
    }

    @Test
    void legacyDefaultComboFormat() {
        assertEquals("W+0", Settings.legacyDefaultCombo(0));
        assertEquals("W+3", Settings.legacyDefaultCombo(3));
    }

    @Test
    void hotkeyDefaultsVersionConstant() {
        assertEquals(1, Settings.HOTKEY_DEFAULTS_VERSION);
    }
}
