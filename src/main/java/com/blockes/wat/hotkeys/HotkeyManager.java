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

import com.blockes.wat.settings.Settings;
import org.jnativehook.GlobalScreen;
import org.jnativehook.NativeHookException;
import org.jnativehook.keyboard.NativeKeyEvent;
import org.jnativehook.keyboard.NativeKeyListener;

import java.util.Locale;
import java.util.Map;

/** Глобальные горячие клавиши через JNativeHook. */
public final class HotkeyManager implements NativeKeyListener {

<<<<<<< Updated upstream
=======
    private static final java.util.logging.Logger LOG =
            java.util.logging.Logger.getLogger(HotkeyManager.class.getName());

    @FunctionalInterface
>>>>>>> Stashed changes
    public interface Callbacks {
        void onLayerHotkey(int layer);
    }

    private static final int MOD_MASK = NativeKeyEvent.META_MASK | NativeKeyEvent.CTRL_MASK
            | NativeKeyEvent.ALT_MASK | NativeKeyEvent.SHIFT_MASK;

    private final Settings settings;
    private final Callbacks callbacks;
    private boolean running;

    public HotkeyManager(Settings settings, Callbacks callbacks) {
        this.settings = settings;
        this.callbacks = callbacks;
    }

    public boolean isRunning() {
        return running;
    }

    public void start() {
        if (running) {
            return;
        }
        java.util.logging.Logger logger =
                java.util.logging.Logger.getLogger(GlobalScreen.class.getPackage().getName());
        logger.setLevel(java.util.logging.Level.WARNING);
        logger.setUseParentHandlers(false);
        try {
            GlobalScreen.registerNativeHook();
            GlobalScreen.addNativeKeyListener(this);
            running = true;
        } catch (Exception e) {
            running = false;
<<<<<<< Updated upstream
            System.err.println("Глобальные хуки клавиш недоступны: " + e.getMessage());
=======
            LOG.log(java.util.logging.Level.WARNING, "Глобальные хуки клавиш недоступны: {0}", e.getMessage());
>>>>>>> Stashed changes
        }
    }

    public void stop() {
        if (!running) {
            return;
        }
        GlobalScreen.removeNativeKeyListener(this);
        try {
            GlobalScreen.unregisterNativeHook();
        } catch (NativeHookException e) {
            // ignore
        }
        running = false;
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        int mods = e.getModifiers() & MOD_MASK;
        int code = e.getKeyCode();

        if (settings.layerHotkeysEnabled) {
            for (Map.Entry<Integer, String> entry : settings.layerHotkeys.entrySet()) {
                if (matches(code, mods, entry.getValue())) {
                    callbacks.onLayerHotkey(entry.getKey());
                }
            }
        }
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent e) {
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent e) {
    }

    private boolean matches(int code, int mods, String combo) {
        if (combo == null || combo.isBlank()) {
            return false;
        }
        String[] parts = combo.trim().toUpperCase(Locale.ROOT).split("\\+");
        int wantMods = 0;
        for (int i = 0; i < parts.length - 1; i++) {
            switch (parts[i]) {
                case "W", "WIN", "META" -> wantMods |= NativeKeyEvent.META_MASK;
                case "C", "CTRL", "CONTROL" -> wantMods |= NativeKeyEvent.CTRL_MASK;
                case "A", "ALT" -> wantMods |= NativeKeyEvent.ALT_MASK;
                case "S", "SHIFT" -> wantMods |= NativeKeyEvent.SHIFT_MASK;
                default -> {
                    return false;
                }
            }
        }
        int key = parseKey(parts[parts.length - 1]);
        return key == code && modifiersMatch(mods, wantMods);
    }

    /**
     * Маски JNativeHook двухбитные (левая/правая разновидность клавиши:
     * SHIFT=17, CTRL=34, META=68), а реальное событие несёт обычно один бит.
     * Поэтому сравниваем по наличию: каждый модификатор либо зажат
     * (в любом варианте), либо отпущен с обеих сторон — иначе хоткеи
     * с модификаторами не срабатывали бы вообще никогда.
     */
    static boolean modifiersMatch(int mods, int wantMods) {
        return present(mods, NativeKeyEvent.SHIFT_MASK) == present(wantMods, NativeKeyEvent.SHIFT_MASK)
                && present(mods, NativeKeyEvent.CTRL_MASK) == present(wantMods, NativeKeyEvent.CTRL_MASK)
                && present(mods, NativeKeyEvent.META_MASK) == present(wantMods, NativeKeyEvent.META_MASK)
                && present(mods, NativeKeyEvent.ALT_MASK) == present(wantMods, NativeKeyEvent.ALT_MASK);
    }

    private static boolean present(int mods, int mask) {
        return (mods & mask) != 0;
    }

    /**
     * Коды JNativeHook — это сканкоды, а НЕ подряд идущие числа
     * (VC_A=30, VC_B=48, VC_1=2, VC_0=11, VC_F11=87...), поэтому никакой
     * арифметики вида VC_A + (c - 'A') здесь быть не должно — только таблицы.
     */
    private static final int[] DIGITS = {
            NativeKeyEvent.VC_0, NativeKeyEvent.VC_1, NativeKeyEvent.VC_2,
            NativeKeyEvent.VC_3, NativeKeyEvent.VC_4, NativeKeyEvent.VC_5,
            NativeKeyEvent.VC_6, NativeKeyEvent.VC_7, NativeKeyEvent.VC_8,
            NativeKeyEvent.VC_9,
    };

    private static final int[] LETTERS = {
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

    /** F11+ идут не подряд (87, 88, 91-93, 99-107), поэтому таблицей. */
    private static final int[] FKEYS = {
            NativeKeyEvent.VC_F1, NativeKeyEvent.VC_F2, NativeKeyEvent.VC_F3,
            NativeKeyEvent.VC_F4, NativeKeyEvent.VC_F5, NativeKeyEvent.VC_F6,
            NativeKeyEvent.VC_F7, NativeKeyEvent.VC_F8, NativeKeyEvent.VC_F9,
            NativeKeyEvent.VC_F10, NativeKeyEvent.VC_F11, NativeKeyEvent.VC_F12,
            NativeKeyEvent.VC_F13, NativeKeyEvent.VC_F14, NativeKeyEvent.VC_F15,
            NativeKeyEvent.VC_F16, NativeKeyEvent.VC_F17, NativeKeyEvent.VC_F18,
            NativeKeyEvent.VC_F19, NativeKeyEvent.VC_F20, NativeKeyEvent.VC_F21,
            NativeKeyEvent.VC_F22, NativeKeyEvent.VC_F23, NativeKeyEvent.VC_F24,
    };

    private static int parseKey(String name) {
        switch (name) {
            case "SPACE" -> {
                return NativeKeyEvent.VC_SPACE;
            }
            case "ENTER" -> {
                return NativeKeyEvent.VC_ENTER;
            }
            case "ESC", "ESCAPE" -> {
                return NativeKeyEvent.VC_ESCAPE;
            }
            case "TAB" -> {
                return NativeKeyEvent.VC_TAB;
            }
            case "BACKSPACE" -> {
                return NativeKeyEvent.VC_BACKSPACE;
            }
            case "DELETE", "DEL" -> {
                return NativeKeyEvent.VC_DELETE;
            }
            case "INSERT", "INS" -> {
                return NativeKeyEvent.VC_INSERT;
            }
            case "HOME" -> {
                return NativeKeyEvent.VC_HOME;
            }
            case "END" -> {
                return NativeKeyEvent.VC_END;
            }
            case "PAGE_UP", "PGUP" -> {
                return NativeKeyEvent.VC_PAGE_UP;
            }
            case "PAGE_DOWN", "PGDN" -> {
                return NativeKeyEvent.VC_PAGE_DOWN;
            }
            case "UP" -> {
                return NativeKeyEvent.VC_UP;
            }
            case "DOWN" -> {
                return NativeKeyEvent.VC_DOWN;
            }
            case "LEFT" -> {
                return NativeKeyEvent.VC_LEFT;
            }
            case "RIGHT" -> {
                return NativeKeyEvent.VC_RIGHT;
            }
            default -> {
            }
        }
        if (name.length() == 1) {
            char c = name.charAt(0);
            if (c >= '0' && c <= '9') {
                return DIGITS[c - '0'];
            }
            if (c >= 'A' && c <= 'Z') {
                return LETTERS[c - 'A'];
            }
        }
        if (name.matches("F([1-9]|1[0-9]|2[0-4])")) {
            return FKEYS[Integer.parseInt(name.substring(1)) - 1];
        }
        return -1;
    }

    /** Разбор одиночной клавиши для оверлея (например "SPACE"). */
    public static int parseSingleKey(String name) {
        return parseKey(name == null ? "" : name.trim().toUpperCase(Locale.ROOT));
    }
}