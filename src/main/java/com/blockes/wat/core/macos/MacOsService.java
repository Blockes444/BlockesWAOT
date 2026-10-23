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

package com.blockes.wat.core.macos;

import com.blockes.wat.core.Layers;
import com.blockes.wat.core.PinRegistry;
import com.blockes.wat.core.WindowGoneException;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Реализация через CoreGraphics: CGWindowListCopyWindowInfo для списка окон
 * и приватный CGS API (CGSSetWindowLevel) для установки уровня.
 */
<<<<<<< Updated upstream
public final class MacOsService implements WindowService {
=======
public final class MacOsService implements WindowService, AutoCloseable {
>>>>>>> Stashed changes

    private static final long SNAPSHOT_TTL_MS = 1000;
    private volatile Snapshot cache;

    private record Snapshot(long at, List<WindowInfo> windows) {
    }

    private final CoreFoundation cf = CoreFoundation.INSTANCE;
    private final CoreGraphics cg = CoreGraphics.INSTANCE;
    private final PinRegistry registry = new PinRegistry();

    private final Pointer keyNumber = cf.CFStringCreateWithCString(null, "kCGWindowNumber", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyOwnerName = cf.CFStringCreateWithCString(null, "kCGWindowOwnerName", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyName = cf.CFStringCreateWithCString(null, "kCGWindowName", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyOwnerPid = cf.CFStringCreateWithCString(null, "kCGWindowOwnerPID", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyBounds = cf.CFStringCreateWithCString(null, "kCGWindowBounds", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyX = cf.CFStringCreateWithCString(null, "X", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyY = cf.CFStringCreateWithCString(null, "Y", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyWidth = cf.CFStringCreateWithCString(null, "Width", CoreFoundation.kCFStringEncodingUTF8);
    private final Pointer keyHeight = cf.CFStringCreateWithCString(null, "Height", CoreFoundation.kCFStringEncodingUTF8);

<<<<<<< Updated upstream
=======
    private static final ThreadLocal<Memory> NUMBER_BUFFER = ThreadLocal.withInitial(() -> new Memory(4));

>>>>>>> Stashed changes
    @Override
    public boolean isSupported() {
        return ApplicationServices.INSTANCE.AXIsProcessTrusted() != 0;
    }

    @Override
    public String platformName() {
        return "macOS";
    }

    @Override
    public List<WindowInfo> listWindows() {
        List<WindowInfo> result = new ArrayList<>();
        Pointer array = cg.CGWindowListCopyWindowInfo(
                CoreGraphics.kCGWindowListOptionAll | CoreGraphics.kCGWindowListExcludeDesktopElements,
                CoreGraphics.kCGNullWindowID);
        if (array == null) {
            return result;
        }
        try {
            long count = cf.CFArrayGetCount(array);
            for (long i = 0; i < count; i++) {
                Pointer dict = cf.CFArrayGetValueAtIndex(array, i);
                if (dict == null) {
                    continue;
                }
                WindowInfo info = describe(dict);
                if (info != null && !info.getTitle().isEmpty()) {
                    result.add(info);
                }
            }
        } finally {
            cf.CFRelease(array);
        }
        result.sort(Comparator.comparing(WindowInfo::getTitle, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private WindowInfo describe(Pointer dict) {
        int number = numberValue(cf.CFDictionaryGetValue(dict, keyNumber));
        int pid = numberValue(cf.CFDictionaryGetValue(dict, keyOwnerPid));
        String owner = stringValue(cf.CFDictionaryGetValue(dict, keyOwnerName));
        String name = stringValue(cf.CFDictionaryGetValue(dict, keyName));

        Pointer bounds = cf.CFDictionaryGetValue(dict, keyBounds);
        int x = bounds == null ? 0 : numberValue(cf.CFDictionaryGetValue(bounds, keyX));
        int y = bounds == null ? 0 : numberValue(cf.CFDictionaryGetValue(bounds, keyY));
        int width = bounds == null ? 0 : numberValue(cf.CFDictionaryGetValue(bounds, keyWidth));
        int height = bounds == null ? 0 : numberValue(cf.CFDictionaryGetValue(bounds, keyHeight));

        if (owner == null) {
            owner = "";
        }
        if (name == null) {
            name = "";
        }
        return new WindowInfo(number, name, owner, pid, x, y, width, height);
    }

    private String stringValue(Pointer cfString) {
        if (cfString == null) {
            return null;
        }
        return cf.CFStringGetCStringPtr(cfString, CoreFoundation.kCFStringEncodingUTF8);
    }

    private int numberValue(Pointer cfNumber) {
        if (cfNumber == null) {
            return 0;
        }
<<<<<<< Updated upstream
        Memory buffer = new Memory(4);
=======
        Memory buffer = NUMBER_BUFFER.get();
>>>>>>> Stashed changes
        cf.CFNumberGetValue(cfNumber, CoreFoundation.kCFNumberSInt32Type, buffer);
        return buffer.getInt(0);
    }

    private List<WindowInfo> snapshot() {
        long now = System.currentTimeMillis();
        Snapshot s = cache;
        if (s == null || now - s.at > SNAPSHOT_TTL_MS) {
            s = new Snapshot(now, listWindows());
            cache = s;
        }
        return s.windows;
    }

    @Override
    public WindowInfo getWindowAt(int x, int y) {
        return snapshot().stream().filter(w -> w.containsPoint(x, y)).findFirst().orElse(null);
    }

    @Override
    public WindowInfo getActiveWindow() {
        Pointer array = cg.CGWindowListCopyWindowInfo(
                CoreGraphics.kCGWindowListOptionOnScreenOnly | CoreGraphics.kCGWindowListExcludeDesktopElements,
                CoreGraphics.kCGNullWindowID);
        if (array == null) {
            return null;
        }
        try {
            long count = cf.CFArrayGetCount(array);
            if (count == 0) {
                return null;
            }
            Pointer dict = cf.CFArrayGetValueAtIndex(array, 0);
            if (dict == null) {
                return null;
            }
            WindowInfo info = describe(dict);
            if (info == null || info.getTitle().isEmpty()) {
                return null;
            }
            long handle = info.getHandle();
            return snapshot().stream().filter(w -> w.getHandle() == handle).findFirst().orElse(info);
        } finally {
            cf.CFRelease(array);
        }
    }

    @Override
    public void setLayer(WindowInfo window, int layer) {
        int connectionId = cg.CGSMainConnectionID();
        int windowId = (int) window.getHandle();
        int level;
        if (layer <= Layers.NORMAL) {
            level = CoreGraphics.kCGNormalWindowLevel;
        } else if (layer == 1) {
            level = CoreGraphics.kCGFloatingWindowLevel;
        } else if (layer == 2) {
            level = CoreGraphics.kCGStatusWindowLevel;
        } else {
            level = CoreGraphics.kCGStatusWindowLevel + (layer - 2) * 50;
        }
        int error = cg.CGSSetWindowLevel(connectionId, windowId, level);
        if (error != 0 && layer > Layers.NORMAL) {
            throw new WindowGoneException(
                    "Не удалось установить слой (код " + error
                            + "). Проверьте права «Управление компьютером» в Системных настройках.");
        }
        registry.set(window.getHandle(), layer);
    }

    @Override
    public int getLayer(WindowInfo window) {
        return registry.get(window.getHandle());
    }
<<<<<<< Updated upstream
=======

    @Override
    public void close() {
        cf.CFRelease(keyNumber);
        cf.CFRelease(keyOwnerName);
        cf.CFRelease(keyName);
        cf.CFRelease(keyOwnerPid);
        cf.CFRelease(keyBounds);
        cf.CFRelease(keyX);
        cf.CFRelease(keyY);
        cf.CFRelease(keyWidth);
        cf.CFRelease(keyHeight);
    }

    @Override
    public PinRegistry getRegistry() {
        return registry;
    }
>>>>>>> Stashed changes
}