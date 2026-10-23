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

package com.blockes.wat.core.windows;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.win32.W32APIOptions;

/** Функции dwmapi.dll для определения «призрачных» (скрытых системой) окон. */
interface DwmapiEx extends Library {

    DwmapiEx INSTANCE = Native.load("dwmapi", DwmapiEx.class, W32APIOptions.DEFAULT_OPTIONS);

    /** DWMWA_CLOAKED: 0 — окно видимо, иначе — скрыто системой (другой рабочий стол, свернутое UWP и т.п.). */
    int DWMWA_CLOAKED = 14;

    int DwmGetWindowAttribute(HWND hwnd, int dwAttribute, Pointer pvAttribute, int cbAttribute);
}