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

package com.blockes.waot.ui;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ThemeTest {

    @Test
    void darkThemeExists() {
        assertNotNull(Theme.DARK);
        assertEquals("dark", Theme.DARK.id());
    }

    @Test
    void lightThemeExists() {
        assertNotNull(Theme.LIGHT);
        assertEquals("light", Theme.LIGHT.id());
    }

    @Test
    void allSevenThemesExist() {
        assertEquals(7, Theme.values().length);
        assertEquals(Optional.of(Theme.INDIGO), Theme.fromId("indigo"));
        assertEquals(Optional.of(Theme.VELVET), Theme.fromId("velvet"));
        assertEquals(Optional.of(Theme.GREEN), Theme.fromId("green"));
        assertEquals(Optional.of(Theme.GOLD), Theme.fromId("gold"));
        assertEquals(Optional.of(Theme.NAVY), Theme.fromId("navy"));
    }

    @Test
    void darkStylesheetPath() {
        assertEquals("/css/theme-dark.css", Theme.DARK.stylesheet());
    }

    @Test
    void lightStylesheetPath() {
        assertEquals("/css/theme-light.css", Theme.LIGHT.stylesheet());
    }

    @Test
    void stylesheetsStartWithSlash() {
        for (Theme t : Theme.values()) {
            assertTrue(t.stylesheet().startsWith("/"));
        }
    }

    @Test
    void stylesheetsEndWithDotCss() {
        for (Theme t : Theme.values()) {
            assertTrue(t.stylesheet().endsWith(".css"));
            assertNotNull(Theme.class.getResource(t.stylesheet()), t.id());
        }
    }

    @Test
    void pixelStylesheetExists() {
        assertNotNull(ThemeTest.class.getResource("/css/theme-pixel.css"));
    }

    @Test
    void displayNamesAreNotBlank() {
        for (Theme t : Theme.values()) {
            assertNotNull(t.displayName());
            assertFalse(t.displayName().isBlank());
        }
    }

    @Test
    void fromIdDark() {
        assertEquals(Optional.of(Theme.DARK), Theme.fromId("dark"));
    }

    @Test
    void fromIdLight() {
        assertEquals(Optional.of(Theme.LIGHT), Theme.fromId("light"));
    }

    @Test
    void fromIdCaseInsensitive() {
        assertEquals(Optional.of(Theme.DARK), Theme.fromId("DARK"));
        assertEquals(Optional.of(Theme.DARK), Theme.fromId("Dark"));
        assertEquals(Optional.of(Theme.LIGHT), Theme.fromId("LIGHT"));
    }

    @Test
    void fromIdNullReturnsEmpty() {
        assertEquals(Optional.empty(), Theme.fromId(null));
    }

    @Test
    void fromIdBlankReturnsEmpty() {
        assertEquals(Optional.empty(), Theme.fromId(""));
        assertEquals(Optional.empty(), Theme.fromId("   "));
    }

    @Test
    void fromIdUnknownReturnsEmpty() {
        assertEquals(Optional.empty(), Theme.fromId("blue"));
    }

    @Test
    void orDefaultReturnsMatchedTheme() {
        assertEquals(Theme.LIGHT, Theme.orDefault("light"));
        assertEquals(Theme.DARK, Theme.orDefault("dark"));
    }

    @Test
    void orDefaultReturnsDarkForNull() {
        assertEquals(Theme.DARK, Theme.orDefault(null));
    }

    @Test
    void orDefaultReturnsDarkForUnknown() {
        assertEquals(Theme.DARK, Theme.orDefault("invalid"));
    }

    @Test
    void allReturnsEveryTheme() {
        assertEquals(7, Theme.all().size());
        assertTrue(Theme.all().contains(Theme.DARK));
        assertTrue(Theme.all().contains(Theme.LIGHT));
    }

    @Test
    void overlayColorsAreNotNull() {
        for (Theme t : Theme.values()) {
            assertNotNull(t.overlayBg());
            assertNotNull(t.overlayStroke());
            assertNotNull(t.overlayAccent());
            assertNotNull(t.overlayDigits());
            assertNotNull(t.overlayTitle());
            assertNotNull(t.overlayHint());
        }
    }

    @Test
    void valueOfWorks() {
        assertEquals(Theme.DARK, Theme.valueOf("DARK"));
        assertEquals(Theme.LIGHT, Theme.valueOf("LIGHT"));
    }

    @Test
    void valueOfInvalidThrows() {
        assertThrows(IllegalArgumentException.class, () -> Theme.valueOf("INVALID"));
    }
}
