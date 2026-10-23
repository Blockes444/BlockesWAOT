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

package com.blockes.wat.core;

import java.util.Objects;

/** Неизменяемое описание окна на момент снимка. */
public final class WindowInfo {

    private final long handle;
    private final String title;
    private final String processName;
    private final int pid;
    private final int x;
    private final int y;
    private final int width;
    private final int height;

    public WindowInfo(long handle, String title, String processName, int pid,
                      int x, int y, int width, int height) {
        this.handle = handle;
        this.title = title == null ? "" : title;
        this.processName = processName == null ? "" : processName;
        this.pid = pid;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public long getHandle() {
        return handle;
    }

    public String getTitle() {
        return title;
    }

    public String getProcessName() {
        return processName;
    }

    public int getPid() {
        return pid;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean containsPoint(int px, int py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WindowInfo that)) {
            return false;
        }
        return handle == that.handle;
    }

    @Override
    public int hashCode() {
        return Objects.hash(handle);
    }

    @Override
    public String toString() {
        return title + " [" + processName + ", 0x" + Long.toHexString(handle) + "]";
    }
}