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

import javafx.scene.input.KeyCode;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public final class HotkeyValidator {

    public record Problem(int layer, Integer conflictingLayer, boolean malformed, boolean overlayConflict) {
        public Problem(int layer, Integer conflictingLayer, boolean malformed) {
            this(layer, conflictingLayer, malformed, false);
        }
    }

    private record Binding(int modifiers, int key) {
    }

    private HotkeyValidator() {
    }

    public static Optional<Problem> validate(Map<Integer, String> combos) {
        return validate(combos, null, false);
    }

    public static Optional<Problem> validate(Map<Integer, String> combos, String overlayHotkey,
                                             boolean overlayEnabled) {
        Map<Binding, Integer> assigned = new HashMap<>();
        int overlayKey = overlayEnabled ? HotkeyManager.parseSingleKey(overlayHotkey) : -1;
        for (Map.Entry<Integer, String> entry : new TreeMap<>(combos).entrySet()) {
            String combo = entry.getValue();
            if (combo == null || combo.isBlank()) {
                continue;
            }
            Binding binding = parse(combo);
            if (binding == null) {
                return Optional.of(new Problem(entry.getKey(), null, true));
            }
            if (overlayKey >= 0 && binding.key() == overlayKey) {
                return Optional.of(new Problem(entry.getKey(), null, false, true));
            }
            Integer conflict = assigned.putIfAbsent(binding, entry.getKey());
            if (conflict != null) {
                return Optional.of(new Problem(entry.getKey(), conflict, false));
            }
        }
        return Optional.empty();
    }

    public static String keyName(KeyCode code) {
        return switch (code) {
            case SPACE -> "SPACE";
            case ENTER -> "ENTER";
            case ESCAPE -> "ESC";
            case TAB -> "TAB";
            case BACK_SPACE -> "BACKSPACE";
            case DELETE -> "DELETE";
            case INSERT -> "INSERT";
            case HOME -> "HOME";
            case END -> "END";
            case PAGE_UP -> "PAGE_UP";
            case PAGE_DOWN -> "PAGE_DOWN";
            case UP -> "UP";
            case DOWN -> "DOWN";
            case LEFT -> "LEFT";
            case RIGHT -> "RIGHT";
            default -> code.getName().toUpperCase(java.util.Locale.ROOT)
                    .replace("PAGE UP", "PAGE_UP")
                    .replace("PAGE DOWN", "PAGE_DOWN");
        };
    }

    private static Binding parse(String combo) {
        String[] parts = combo.trim().toUpperCase(java.util.Locale.ROOT).split("\\+", -1);
        if (parts.length < 2) {
            return null;
        }
        int modifiers = 0;
        for (int i = 0; i < parts.length - 1; i++) {
            int modifier = switch (parts[i]) {
                case "W", "WIN", "META" -> NativeKeyEvent.META_MASK;
                case "C", "CTRL", "CONTROL" -> NativeKeyEvent.CTRL_MASK;
                case "A", "ALT" -> NativeKeyEvent.ALT_MASK;
                case "S", "SHIFT" -> NativeKeyEvent.SHIFT_MASK;
                default -> 0;
            };
            if (modifier == 0 || (modifiers & modifier) != 0) {
                return null;
            }
            modifiers |= modifier;
        }
        int key = HotkeyManager.parseSingleKey(parts[parts.length - 1]);
        return key < 0 ? null : new Binding(modifiers, key);
    }
}
