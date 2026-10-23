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

import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.Union;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Структура XClientMessageEvent для отправки сообщений _NET_WM_STATE. */
class XClientMessageEvent extends Structure {

    public int type;
    public long serial;
    public int sendEvent;
    public Pointer display;
    public long window;
    public long messageType;
    public int format;
    public Data data;

    public XClientMessageEvent() {
    }

    @Override
    protected java.util.List<String> getFieldOrder() {
        return Arrays.asList("type", "serial", "sendEvent", "display", "window", "messageType", "format", "data");
    }

    public static class Data extends Union {
        public long[] l = new long[5];
        public short[] s = new short[10];
        public byte[] b = new byte[20];

        @Override
        protected java.util.List<String> getFieldOrder() {
            return Arrays.asList("l", "s", "b");
        }
    }
}