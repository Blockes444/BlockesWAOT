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

package com.blockes.wat.core.linux;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;

/** Нативные функции X11. */
interface X11 extends Library {

    X11 INSTANCE = Native.load("X11", X11.class);

    int ClientMessage = 33;
    int SubstructureNotifyMask = 1 << 19;
    int SubstructureRedirectMask = 1 << 20;
    long PropertyChangeMask = 1L << 6;

    Pointer XOpenDisplay(String display_name);

    long XDefaultRootWindow(Pointer display);

    int XCloseDisplay(Pointer display);

    int XQueryTree(Pointer display, long w, LongByReference rootReturn, LongByReference parentReturn,
                   PointerByReference childrenReturn, IntByReference nchildrenReturn);

    int XFree(Pointer data);

    int XFetchName(Pointer display, long w, PointerByReference nameReturn);

    long XInternAtom(Pointer display, String atomName, int onlyIfExists);

    int XGetWindowProperty(Pointer display, long w, long property, long longOffset, long longLength,
                           int delete, long reqType, LongByReference actualTypeReturn,
                           IntByReference actualFormatReturn, IntByReference nitemsReturn,
                           IntByReference bytesAfterReturn, PointerByReference propReturn);

    int XGetGeometry(Pointer display, long drawable, LongByReference rootReturn,
                     IntByReference xReturn, IntByReference yReturn,
                     IntByReference widthReturn, IntByReference heightReturn,
                     IntByReference borderWidthReturn, IntByReference depthReturn);

    int XRaiseWindow(Pointer display, long w);

    int XLowerWindow(Pointer display, long w);

    int XRestackWindows(Pointer display, Pointer windows, int nwindows);

    int XChangeProperty(Pointer display, long w, long property, long type, int format,
                        int mode, Pointer data, int nelements);

    int XQueryPointer(Pointer display, long w, LongByReference rootReturn, LongByReference childReturn,
                      IntByReference rootXReturn, IntByReference rootYReturn,
                      IntByReference winXReturn, IntByReference winYReturn,
                      IntByReference maskReturn);

    int XSendEvent(Pointer display, long w, int propagate, long eventMask, Pointer eventSend);

    int XFlush(Pointer display);
}