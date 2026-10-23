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

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;

/** Публичные и приватные функции CoreGraphics для работы с окнами. */
interface CoreGraphics extends Library {

    CoreGraphics INSTANCE = Native.load("CoreGraphics", CoreGraphics.class);

    int kCGWindowListOptionAll = 0;
    int kCGWindowListOptionOnScreenOnly = 1 << 1;
    int kCGWindowListExcludeDesktopElements = 1 << 4;

    int kCGNullWindowID = 0;

    int kCGNormalWindowLevel = 0;
    int kCGFloatingWindowLevel = 3;
    int kCGMainMenuWindowLevel = 24;
    int kCGStatusWindowLevel = 25;
    int kCGScreenSaverWindowLevel = 1000;

    Pointer CGWindowListCopyWindowInfo(int option, int relativeToWindow);

    int CGWindowLevelForKey(int key);

    int CGSMainConnectionID();

    int CGSSetWindowLevel(int connectionId, int windowId, int level);
}