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

import com.blockes.wat.core.Layers;
import com.blockes.wat.core.PinRegistry;
import com.blockes.wat.core.WindowGoneException;
import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Реализация через X11 EWMH: _NET_WM_STATE_ABOVE для слоёв 1+,
 * XRestackWindows для порядка между слоями.
 */
public final class LinuxService implements WindowService {

    private static final long NONE = 0;

    private final X11 x11 = X11.INSTANCE;
    private final PinRegistry registry = new PinRegistry();

    private Pointer display;
    private long root;

    private long atomNetClientList;
    private long atomNetActiveWindow;
    private long atomNetWmName;
    private long atomNetWmPid;
    private long atomNetWmState;
    private long atomNetWmStateAbove;
    private long atomNetWmStateBelow;
    private long atomNetWmStateStaysOnTop;
    private long atomUtf8String;

    public LinuxService() {
        init();
    }

    private synchronized void init() {
        if (display != null) {
            return;
        }
        if (System.getenv("WAYLAND_DISPLAY") != null && System.getenv("DISPLAY") == null) {
            return;
        }
        display = x11.XOpenDisplay(null);
        if (display == null) {
            return;
        }
        root = x11.XDefaultRootWindow(display);
        atomNetClientList = intern("_NET_CLIENT_LIST");
        atomNetActiveWindow = intern("_NET_ACTIVE_WINDOW");
        atomNetWmName = intern("_NET_WM_NAME");
        atomNetWmPid = intern("_NET_WM_PID");
        atomNetWmState = intern("_NET_WM_STATE");
        atomNetWmStateAbove = intern("_NET_WM_STATE_ABOVE");
        atomNetWmStateBelow = intern("_NET_WM_STATE_BELOW");
        atomNetWmStateStaysOnTop = intern("_NET_WM_STATE_STAYS_ON_TOP");
        atomUtf8String = intern("UTF8_STRING");
    }

    private long intern(String name) {
        return x11.XInternAtom(display, name, 0);
    }

    @Override
    public boolean isSupported() {
        return display != null;
    }

    @Override
    public String platformName() {
        if (display == null && System.getenv("WAYLAND_DISPLAY") != null) {
            return "Linux Wayland (не поддерживается, нужен X11/XWayland)";
        }
        return "Linux X11";
    }

    @Override
    public List<WindowInfo> listWindows() {
        if (display == null) {
            return List.of();
        }
        List<WindowInfo> result = new ArrayList<>();
        for (long w : getLongsProperty(root, atomNetClientList, 4096)) {
            WindowInfo info = describe(w);
            if (info != null && !info.getTitle().isEmpty()) {
                result.add(info);
            }
        }
        result.sort(Comparator.comparing(WindowInfo::getTitle, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private WindowInfo describe(long w) {
        String title = getNetWmName(w);
        if (title == null) {
            title = getWmName(w);
        }
        if (title == null) {
            title = "";
        }
        IntByReference x = new IntByReference();
        IntByReference y = new IntByReference();
        IntByReference width = new IntByReference();
        IntByReference height = new IntByReference();
        IntByReference border = new IntByReference();
        IntByReference depth = new IntByReference();
        LongByReference rootOut = new LongByReference();
        if (x11.XGetGeometry(display, w, rootOut, x, y, width, height, border, depth) == 0) {
            return null;
        }
        return new WindowInfo(w, title, getProcessName(w), getPid(w),
                x.getValue(), y.getValue(), width.getValue(), height.getValue());
    }

    private String getNetWmName(long w) {
        LongByReference actualType = new LongByReference();
        IntByReference actualFormat = new IntByReference();
        IntByReference nitems = new IntByReference();
        IntByReference bytesAfter = new IntByReference();
        PointerByReference prop = new PointerByReference();
        if (x11.XGetWindowProperty(display, w, atomNetWmName, 0, 1024, 0,
                atomUtf8String, actualType, actualFormat, nitems, bytesAfter, prop) != 0) {
            return null;
        }
        Pointer p = prop.getValue();
        if (p == null || nitems.getValue() <= 0) {
            return null;
        }
        String s = new String(p.getByteArray(0, nitems.getValue()), StandardCharsets.UTF_8);
        x11.XFree(p);
        return s;
    }

    private String getWmName(long w) {
        PointerByReference name = new PointerByReference();
        if (x11.XFetchName(display, w, name) == 0) {
            return null;
        }
        Pointer p = name.getValue();
        if (p == null) {
            return null;
        }
        String s = p.getString(0);
        x11.XFree(p);
        return s;
    }

    private int getPid(long w) {
        long[] ids = getLongsProperty(w, atomNetWmPid, 1);
        return ids.length > 0 ? (int) ids[0] : 0;
    }

    private String getProcessName(long w) {
        int pid = getPid(w);
        if (pid <= 0) {
            return "";
        }
        try {
            String comm = Files.readString(Path.of("/proc/" + pid + "/comm")).trim();
            return comm.isEmpty() ? "" : comm;
        } catch (Exception e) {
            return "";
        }
    }

    private long[] getLongsProperty(long w, long property, int maxItems) {
        LongByReference actualType = new LongByReference();
        IntByReference actualFormat = new IntByReference();
        IntByReference nitems = new IntByReference();
        IntByReference bytesAfter = new IntByReference();
        PointerByReference prop = new PointerByReference();
        if (x11.XGetWindowProperty(display, w, property, 0, maxItems, 0, 0,
                actualType, actualFormat, nitems, bytesAfter, prop) != 0) {
            return new long[0];
        }
        Pointer p = prop.getValue();
        if (p == null || nitems.getValue() <= 0) {
            return new long[0];
        }
        long[] result = p.getLongArray(0, nitems.getValue());
        x11.XFree(p);
        return result;
    }

    private boolean hasState(long w, long stateAtom) {
        for (long a : getLongsProperty(w, atomNetWmState, 64)) {
            if (a == stateAtom) {
                return true;
            }
        }
        return false;
    }

    private void sendNetWmState(long w, long stateAtom, boolean add) {
        XClientMessageEvent event = new XClientMessageEvent();
        event.type = X11.ClientMessage;
        event.display = display;
        event.window = w;
        event.messageType = atomNetWmState;
        event.format = 32;
<<<<<<< Updated upstream
        event.data.l[0] = stateAtom;
        event.data.l[1] = add ? 1 : 0;
=======
        event.data.l[0] = add ? 1 : 0;
        event.data.l[1] = stateAtom;
>>>>>>> Stashed changes
        event.data.l[2] = 0;
        event.data.l[3] = 0;
        event.data.l[4] = 0;
        event.write();
        x11.XSendEvent(display, root, 0,
                X11.SubstructureRedirectMask | X11.SubstructureNotifyMask, event.getPointer());
        x11.XFlush(display);
    }

    @Override
    public WindowInfo getWindowAt(int x, int y) {
        if (display == null) {
            return null;
        }
        LongByReference rootOut = new LongByReference();
        LongByReference childOut = new LongByReference();
        IntByReference rx = new IntByReference();
        IntByReference ry = new IntByReference();
        IntByReference wx = new IntByReference();
        IntByReference wy = new IntByReference();
        IntByReference mask = new IntByReference();
        if (x11.XQueryPointer(display, root, rootOut, childOut, rx, ry, wx, wy, mask) == 0) {
            return null;
        }
        long child = childOut.getValue();
        if (child == NONE) {
            return null;
        }
        long topLevel = findTopLevel(child);
        if (topLevel == NONE) {
            return null;
        }
        long handle = topLevel;
        return listWindows().stream().filter(w -> w.getHandle() == handle).findFirst().orElse(null);
    }

    private long findTopLevel(long child) {
        long current = child;
        while (current != NONE && current != root) {
            LongByReference rootOut = new LongByReference();
            LongByReference parentOut = new LongByReference();
            PointerByReference children = new PointerByReference();
            IntByReference count = new IntByReference();
            if (x11.XQueryTree(display, current, rootOut, parentOut, children, count) == 0) {
                return NONE;
            }
            long parent = parentOut.getValue();
            if (parent == root) {
                return current;
            }
            current = parent;
        }
        return NONE;
    }

    @Override
    public WindowInfo getActiveWindow() {
        if (display == null) {
            return null;
        }
        long[] ids = getLongsProperty(root, atomNetActiveWindow, 1);
        if (ids.length == 0 || ids[0] == NONE) {
            return null;
        }
        long w = ids[0];
        return listWindows().stream().filter(wi -> wi.getHandle() == w).findFirst().orElse(null);
    }

    @Override
    public void setLayer(WindowInfo window, int layer) {
        if (display == null) {
            throw new WindowGoneException("X11-дисплей недоступен");
        }
        long w = window.getHandle();
        if (layer <= Layers.NORMAL) {
            if (hasState(w, atomNetWmStateAbove)) {
                sendNetWmState(w, atomNetWmStateAbove, false);
            }
            if (hasState(w, atomNetWmStateStaysOnTop)) {
                sendNetWmState(w, atomNetWmStateStaysOnTop, false);
            }
            if (hasState(w, atomNetWmStateBelow)) {
                sendNetWmState(w, atomNetWmStateBelow, false);
            }
            x11.XLowerWindow(display, w);
            registry.remove(w);
            return;
        }

        sendNetWmState(w, atomNetWmStateAbove, true);

        long bestBelow = NONE;
        long bestBelowLayer = -1;
        for (Map.Entry<Long, Integer> e : registry.snapshot().entrySet()) {
            long other = e.getKey();
            if (other == w || e.getValue() <= Layers.NORMAL || e.getValue() >= layer || e.getValue() <= bestBelowLayer) {
                continue;
            }
            bestBelow = other;
            bestBelowLayer = e.getValue();
        }
        if (bestBelow != NONE) {
            Memory buf = new Memory(2L * Long.BYTES);
            buf.setLong(0, w);
            buf.setLong(Long.BYTES, bestBelow);
            x11.XRestackWindows(display, buf, 2);
        } else {
            x11.XRaiseWindow(display, w);
        }
        x11.XFlush(display);
        registry.set(w, layer);
    }

    @Override
    public int getLayer(WindowInfo window) {
        int registered = registry.get(window.getHandle());
        if (hasState(window.getHandle(), atomNetWmStateAbove)) {
            return Math.max(registered, Layers.TOP);
        }
        return registered;
    }
<<<<<<< Updated upstream
=======

    @Override
    public PinRegistry getRegistry() {
        return registry;
    }
>>>>>>> Stashed changes
}