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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
<<<<<<< Updated upstream

public final class WindowTitleWatcher {

    private final WindowService service;
    private final Consumer<WindowTitleChange> onChange;
    private final Map<Integer, String> previousTitles = new HashMap<>();
    private boolean running;
=======
import java.util.logging.Level;
import java.util.logging.Logger;

public final class WindowTitleWatcher {

    private static final Logger LOG = Logger.getLogger(WindowTitleWatcher.class.getName());

    private final WindowService service;
    private final Consumer<WindowTitleChange> onChange;
    private final Map<Long, String> previousTitles = new HashMap<>();
    private volatile boolean running;
>>>>>>> Stashed changes

    public WindowTitleWatcher(WindowService service, Consumer<WindowTitleChange> onChange) {
        this.service = service;
        this.onChange = onChange;
    }

    public void start() {
        if (running) return;
        running = true;
        
        new Thread(() -> {
            while (running) {
                try {
                    checkWindowTitles();
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
<<<<<<< Updated upstream
                    System.err.println("WindowTitleWatcher: " + e.getMessage());
=======
                    LOG.log(Level.WARNING, "WindowTitleWatcher: {0}", e.getMessage());
>>>>>>> Stashed changes
                }
            }
        }, "blockeswat-title-watcher").start();
    }

    public void stop() {
        running = false;
    }

    private void checkWindowTitles() {
        for (WindowInfo window : service.listWindows()) {
            String currentTitle = window.getTitle();
<<<<<<< Updated upstream
            Integer pid = window.getPid();
            
            if (pid != null) {
                String previousTitle = previousTitles.get(pid);
                if (previousTitle != null && !previousTitle.equals(currentTitle)) {
                    onChange.accept(new WindowTitleChange(window, previousTitle, currentTitle));
                }
                previousTitles.put(pid, currentTitle);
            }
=======
            long handle = window.getHandle();
            String previousTitle = previousTitles.get(handle);
            if (previousTitle != null && !previousTitle.equals(currentTitle)) {
                onChange.accept(new WindowTitleChange(window, previousTitle, currentTitle));
            }
            previousTitles.put(handle, currentTitle);
>>>>>>> Stashed changes
        }
    }

    public static class WindowTitleChange {
        private final WindowInfo window;
        private final String oldTitle;
        private final String newTitle;

        public WindowTitleChange(WindowInfo window, String oldTitle, String newTitle) {
            this.window = window;
            this.oldTitle = oldTitle;
            this.newTitle = newTitle;
        }

        public WindowInfo getWindow() {
            return window;
        }

        public String getOldTitle() {
            return oldTitle;
        }

        public String getNewTitle() {
            return newTitle;
        }
    }
}
