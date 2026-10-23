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

package com.blockes.wat.hotkeys;

import org.jnativehook.keyboard.NativeKeyEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HotkeyManagerTest {

    @Test
    void parseSingleLettersAndDigits() {
        assertEquals(NativeKeyEvent.VC_A, HotkeyManager.parseSingleKey("a"));
        assertEquals(NativeKeyEvent.VC_Z, HotkeyManager.parseSingleKey("Z"));
        assertEquals(NativeKeyEvent.VC_0, HotkeyManager.parseSingleKey("0"));
        assertEquals(NativeKeyEvent.VC_9, HotkeyManager.parseSingleKey("9"));
    }

    @Test
    void parseNamedAndFunctionKeys() {
        assertEquals(NativeKeyEvent.VC_SPACE, HotkeyManager.parseSingleKey("space"));
        assertEquals(NativeKeyEvent.VC_ENTER, HotkeyManager.parseSingleKey("ENTER"));
        assertEquals(NativeKeyEvent.VC_ESCAPE, HotkeyManager.parseSingleKey("esc"));
        assertEquals(NativeKeyEvent.VC_TAB, HotkeyManager.parseSingleKey("TAB"));
        assertEquals(NativeKeyEvent.VC_DELETE, HotkeyManager.parseSingleKey("DEL"));
        assertEquals(NativeKeyEvent.VC_F1, HotkeyManager.parseSingleKey("F1"));
        assertEquals(NativeKeyEvent.VC_F12, HotkeyManager.parseSingleKey("F12"));
        assertEquals(NativeKeyEvent.VC_F24, HotkeyManager.parseSingleKey("f24"));
    }

    @Test
    void parseAllLettersDigitsAndFunctionKeys() {
        int[] digits = {
                NativeKeyEvent.VC_0, NativeKeyEvent.VC_1, NativeKeyEvent.VC_2,
                NativeKeyEvent.VC_3, NativeKeyEvent.VC_4, NativeKeyEvent.VC_5,
                NativeKeyEvent.VC_6, NativeKeyEvent.VC_7, NativeKeyEvent.VC_8,
                NativeKeyEvent.VC_9,
        };
        for (int d = 0; d <= 9; d++) {
            assertEquals(digits[d], HotkeyManager.parseSingleKey(String.valueOf(d)), "digit " + d);
        }
        int[] letters = {
                NativeKeyEvent.VC_A, NativeKeyEvent.VC_B, NativeKeyEvent.VC_C,
                NativeKeyEvent.VC_D, NativeKeyEvent.VC_E, NativeKeyEvent.VC_F,
                NativeKeyEvent.VC_G, NativeKeyEvent.VC_H, NativeKeyEvent.VC_I,
                NativeKeyEvent.VC_J, NativeKeyEvent.VC_K, NativeKeyEvent.VC_L,
                NativeKeyEvent.VC_M, NativeKeyEvent.VC_N, NativeKeyEvent.VC_O,
                NativeKeyEvent.VC_P, NativeKeyEvent.VC_Q, NativeKeyEvent.VC_R,
                NativeKeyEvent.VC_S, NativeKeyEvent.VC_T, NativeKeyEvent.VC_U,
                NativeKeyEvent.VC_V, NativeKeyEvent.VC_W, NativeKeyEvent.VC_X,
                NativeKeyEvent.VC_Y, NativeKeyEvent.VC_Z,
        };
        for (int i = 0; i < 26; i++) {
            char c = (char) ('A' + i);
            assertEquals(letters[i], HotkeyManager.parseSingleKey(String.valueOf(c)), "letter " + c);
        }
        int[] fkeys = {
                NativeKeyEvent.VC_F1, NativeKeyEvent.VC_F2, NativeKeyEvent.VC_F3,
                NativeKeyEvent.VC_F4, NativeKeyEvent.VC_F5, NativeKeyEvent.VC_F6,
                NativeKeyEvent.VC_F7, NativeKeyEvent.VC_F8, NativeKeyEvent.VC_F9,
                NativeKeyEvent.VC_F10, NativeKeyEvent.VC_F11, NativeKeyEvent.VC_F12,
        };
        for (int n = 1; n <= 12; n++) {
            assertEquals(fkeys[n - 1], HotkeyManager.parseSingleKey("F" + n), "F" + n);
        }
    }

    @Test
    void parseUnknownReturnsMinusOne() {
        assertEquals(-1, HotkeyManager.parseSingleKey("BOGUS"));
        assertEquals(-1, HotkeyManager.parseSingleKey(null));
        assertEquals(-1, HotkeyManager.parseSingleKey(""));
    }

    @Test
    void modifiersMatchLeftAndRightVariants() {
        int wantCtrlShift = NativeKeyEvent.CTRL_MASK | NativeKeyEvent.SHIFT_MASK;
        // Реальные события несут обычно один бит (левые Ctrl+Shift = 0b11 = 3).
        assertTrue(HotkeyManager.modifiersMatch(3, wantCtrlShift));
        // Полные двухбитные маски — тоже ок.
        assertTrue(HotkeyManager.modifiersMatch(wantCtrlShift, wantCtrlShift));
        // Лишний модификатор или нехватка — мимо.
        assertFalse(HotkeyManager.modifiersMatch(3,
                wantCtrlShift | NativeKeyEvent.ALT_MASK));
        assertFalse(HotkeyManager.modifiersMatch(NativeKeyEvent.CTRL_MASK, wantCtrlShift));
        // Голый хоткей без модификаторов.
        assertTrue(HotkeyManager.modifiersMatch(0, 0));
        assertFalse(HotkeyManager.modifiersMatch(NativeKeyEvent.SHIFT_MASK, 0));
    }
}
