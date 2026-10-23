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
import com.sun.jna.platform.win32.WinDef.RECT;
import com.sun.jna.platform.win32.WinUser.WNDENUMPROC;
import com.sun.jna.win32.W32APIOptions;
import com.sun.jna.ptr.IntByReference;

/** Нативные функции user32, не гарантированные в jna-platform. */
interface User32Ex extends Library {

    User32Ex INSTANCE = Native.load("user32", User32Ex.class, W32APIOptions.DEFAULT_OPTIONS);

    boolean EnumWindows(WNDENUMPROC lpEnumFunc, Pointer lParam);

    boolean IsWindowVisible(HWND hWnd);

    boolean IsWindow(HWND hWnd);

    int GetWindowTextLengthW(HWND hWnd);

    int GetWindowTextW(HWND hWnd, char[] lpString, int nMaxCount);

    int GetClassNameW(HWND hWnd, char[] lpClassName, int nMaxCount);

    int GetWindowThreadProcessId(HWND hWnd, IntByReference lpdwProcessId);

    HWND GetWindow(HWND hWnd, int uCmd);

    HWND GetAncestor(HWND hWnd, int gaFlags);

    // POINT по значению JNA на x64 передаёт неверно (как указатель), поэтому два int
    HWND WindowFromPoint(int x, int y);

    HWND GetForegroundWindow();

    boolean GetWindowRect(HWND hWnd, RECT lpRect);

    boolean SetWindowPos(HWND hWnd, HWND hWndInsertAfter, int X, int Y, int cx, int cy, int uFlags);

    long GetWindowLongPtrW(HWND hWnd, int nIndex);

    int GetDpiForWindow(HWND hWnd);
}