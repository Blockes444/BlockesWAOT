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

package com.blockes.waot.core;

import com.blockes.waot.settings.Settings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WindowRuleTest {

    @Test
    void matchesByProcessAndTitle() {
        Settings.WindowRule rule = new Settings.WindowRule();
        rule.process = "notepad";
        rule.title = "readme";
        rule.enabled = true;

        assertTrue(rule.matches("notepad.exe", "readme.txt — Блокнот"));
        assertFalse(rule.matches("calc.exe", "readme.txt"));
        assertFalse(rule.matches("notepad.exe", "other"));
    }

    @Test
    void disabledRuleNeverMatches() {
        Settings.WindowRule rule = new Settings.WindowRule();
        rule.process = "notepad";
        rule.enabled = false;
        assertFalse(rule.matches("notepad.exe", "anything"));
    }

    @Test
    void emptyRuleNeverMatches() {
        Settings.WindowRule rule = new Settings.WindowRule();
        assertFalse(rule.matches("notepad.exe", "readme"));
    }

    @Test
    void oldRulesDefaultToEnabledLayerRuleAtPriorityZero() {
        Settings.WindowRule rule = new Settings.WindowRule("editor", "", 2, true);

        assertEquals(0, rule.priority);
        assertFalse(rule.exclude);
    }

    @Test
    void settingsValidationBoundsRulePriorityAndRepairsInvalidLayers() {
        Settings settings = new Settings();
        Settings.WindowRule rule = new Settings.WindowRule("editor", "", -1, true, 500, false);
        settings.rules.add(rule);

        settings.validate();

        assertEquals(100, rule.priority);
        assertEquals(1, rule.layer);
    }
}
