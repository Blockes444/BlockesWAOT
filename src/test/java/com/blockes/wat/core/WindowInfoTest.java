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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WindowInfoTest {

    private WindowInfo create(long handle, String title, String process) {
        return new WindowInfo(handle, title, process, 1234, 10, 20, 800, 600);
    }

    @Test
    void constructionAndGetters() {
        WindowInfo info = new WindowInfo(12345L, "My Window", "notepad.exe", 100, 10, 20, 800, 600);
        assertEquals(12345L, info.getHandle());
        assertEquals("My Window", info.getTitle());
        assertEquals("notepad.exe", info.getProcessName());
        assertEquals(100, info.getPid());
        assertEquals(10, info.getX());
        assertEquals(20, info.getY());
        assertEquals(800, info.getWidth());
        assertEquals(600, info.getHeight());
    }

    @Test
    void nullTitleBecomesEmpty() {
        WindowInfo info = create(1L, null, "proc.exe");
        assertEquals("", info.getTitle());
    }

    @Test
    void nullProcessNameBecomesEmpty() {
        WindowInfo info = create(2L, "Title", null);
        assertEquals("", info.getProcessName());
    }

    @Test
    void emptyTitle() {
        WindowInfo info = create(4L, "", "proc.exe");
        assertEquals("", info.getTitle());
    }

    @Test
    void emptyProcessName() {
        WindowInfo info = create(5L, "Title", "");
        assertEquals("", info.getProcessName());
    }

    @Test
    void equalsByHandleOnly() {
        WindowInfo a = new WindowInfo(100L, "A", "B", 1, 0, 0, 10, 10);
        WindowInfo b = new WindowInfo(100L, "C", "D", 2, 5, 5, 20, 20);
        assertEquals(a, b);
    }

    @Test
    void notEqualsDifferentHandle() {
        WindowInfo a = create(100L, "Same", "same");
        WindowInfo b = create(200L, "Same", "same");
        assertNotEquals(a, b);
    }

    @Test
    void equalsReflexive() {
        WindowInfo info = create(1L, "T", "P");
        assertEquals(info, info);
    }

    @Test
    void equalsNull() {
        WindowInfo info = create(1L, "T", "P");
        assertNotEquals(null, info);
    }

    @Test
    void equalsDifferentType() {
        WindowInfo info = create(1L, "T", "P");
        assertNotEquals("string", info);
    }

    @Test
    void hashCodeConsistentWithEquals() {
        WindowInfo a = new WindowInfo(100L, "A", "B", 1, 0, 0, 10, 10);
        WindowInfo b = new WindowInfo(100L, "C", "D", 2, 5, 5, 20, 20);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void hashCodeDiffersForDifferentHandle() {
        WindowInfo a = create(1L, "T", "P");
        WindowInfo b = create(2L, "T", "P");
        assertNotEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toStringContainsTitleAndProcess() {
        WindowInfo info = create(42L, "MyTitle", "myproc");
        String s = info.toString();
        assertTrue(s.contains("MyTitle"));
        assertTrue(s.contains("myproc"));
        assertTrue(s.contains("0x2a"));
    }

    @Test
    void containsPointInside() {
        WindowInfo info = new WindowInfo(1L, "T", "P", 0, 100, 200, 300, 400);
        assertTrue(info.containsPoint(150, 300));
    }

    @Test
    void containsPointOnBoundary() {
        WindowInfo info = new WindowInfo(1L, "T", "P", 0, 100, 200, 300, 400);
        assertTrue(info.containsPoint(100, 200));
        assertTrue(info.containsPoint(400, 600));
    }

    @Test
    void containsPointOutside() {
        WindowInfo info = new WindowInfo(1L, "T", "P", 0, 100, 200, 300, 400);
        assertFalse(info.containsPoint(99, 200));
        assertFalse(info.containsPoint(100, 601));
        assertFalse(info.containsPoint(401, 300));
    }

    @Test
    void zeroHandle() {
        WindowInfo info = create(0L, "T", "P");
        assertEquals(0L, info.getHandle());
    }

    @Test
    void negativeHandle() {
        WindowInfo info = create(-1L, "T", "P");
        assertEquals(-1L, info.getHandle());
    }
}
