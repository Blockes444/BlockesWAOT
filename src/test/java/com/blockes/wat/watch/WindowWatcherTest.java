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

package com.blockes.wat.watch;

import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.settings.Settings;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class WindowWatcherTest {

    private WindowService noopService() {
        return new WindowService() {
            @Override public boolean isSupported() { return false; }
            @Override public String platformName() { return "test"; }
            @Override public List<WindowInfo> listWindows() { return List.of(); }
            @Override public WindowInfo getWindowAt(int x, int y) { return null; }
            @Override public WindowInfo getActiveWindow() { return null; }
            @Override public void setLayer(WindowInfo window, int layer) {}
            @Override public int getLayer(WindowInfo window) { return 0; }
        };
    }

    @Test
    void constructionDoesNotThrow() {
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> {});
        assertNotNull(watcher);
    }

    @Test
    void startDoesNotThrow() {
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> {});
        assertDoesNotThrow(watcher::start);
        watcher.stop();
    }

    @Test
    void stopDoesNotThrow() {
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> {});
        watcher.start();
        assertDoesNotThrow(watcher::stop);
    }

    @Test
    void stopWithoutStartDoesNotThrow() {
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> {});
        assertDoesNotThrow(watcher::stop);
    }

    @Test
    void onTickCallbackInvokedAfterStart() throws InterruptedException {
        AtomicBoolean ticked = new AtomicBoolean(false);
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> ticked.set(true));
        watcher.start();
        Thread.sleep(3000);
        watcher.stop();
        assertTrue(ticked.get());
    }

    @Test
    void rulesSupplierCalledDuringTick() throws InterruptedException {
        AtomicInteger supplyCount = new AtomicInteger(0);
        WindowWatcher watcher = new WindowWatcher(
                noopService(),
                () -> { supplyCount.incrementAndGet(); return List.of(); },
                () -> {}
        );
        watcher.start();
        Thread.sleep(3000);
        watcher.stop();
        assertTrue(supplyCount.get() > 0);
    }

    @Test
    void doubleStopDoesNotThrow() {
        WindowWatcher watcher = new WindowWatcher(noopService(), ArrayList::new, () -> {});
        watcher.start();
        watcher.stop();
        assertDoesNotThrow(watcher::stop);
    }
}
