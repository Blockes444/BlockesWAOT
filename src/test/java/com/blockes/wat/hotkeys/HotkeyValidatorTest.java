/*
 * Copyright (C) 2026 MrBlockes444
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.blockes.wat.hotkeys;

import org.junit.jupiter.api.Test;
import javafx.scene.input.KeyCode;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HotkeyValidatorTest {

    @Test
    void acceptsValidUniqueShortcutsAndDisabledEntries() {
        assertTrue(HotkeyValidator.validate(Map.of(
                1, "CTRL+SHIFT+1",
                2, "W+F2",
                3, ""
        )).isEmpty());
    }

    @Test
    void detectsDuplicateShortcutsRegardlessOfModifierAliases() {
        var result = HotkeyValidator.validate(Map.of(1, "CTRL+SHIFT+1", 2, "C+S+1"));
        assertTrue(result.isPresent());
        assertEquals(2, result.get().layer());
        assertEquals(1, result.get().conflictingLayer());
        assertFalse(result.get().malformed());
    }

    @Test
    void rejectsMalformedShortcutsAndRepeatedModifiers() {
        assertTrue(HotkeyValidator.validate(Map.of(1, "CTRL+")).orElseThrow().malformed());
        assertTrue(HotkeyValidator.validate(Map.of(1, "CTRL+CTRL+A")).orElseThrow().malformed());
        assertTrue(HotkeyValidator.validate(Map.of(1, "A")).orElseThrow().malformed());
    }

    @Test
    void acceptsAlternativeModifierOrder() {
        Map<Integer, String> combos = new LinkedHashMap<>();
        combos.put(1, "SHIFT+CTRL+1");
        combos.put(2, "ALT+F2");
        assertTrue(HotkeyValidator.validate(combos).isEmpty());
    }

    @Test
    void detectsOverlayKeyConflictsOnlyWhenOverlayIsEnabled() {
        Map<Integer, String> combos = Map.of(1, "CTRL+SHIFT+SPACE");

        var conflict = HotkeyValidator.validate(combos, "SPACE", true).orElseThrow();

        assertEquals(1, conflict.layer());
        assertTrue(conflict.overlayConflict());
        assertFalse(HotkeyValidator.validate(combos, "SPACE", false).isPresent());
    }

    @Test
    void formatsJavaFxKeysForSupportedShortcutSyntax() {
        assertEquals("PAGE_UP", HotkeyValidator.keyName(KeyCode.PAGE_UP));
        assertEquals("ESC", HotkeyValidator.keyName(KeyCode.ESCAPE));
        assertEquals("A", HotkeyValidator.keyName(KeyCode.A));
        assertEquals("1", HotkeyValidator.keyName(KeyCode.DIGIT1));
    }
}
