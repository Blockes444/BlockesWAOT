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

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
<<<<<<< Updated upstream
=======
import java.util.logging.Level;
import java.util.logging.Logger;
>>>>>>> Stashed changes

/** Раз в 2 секунды ищет окна, подходящие под правила, и применяет их слои. */
public final class WindowWatcher {

<<<<<<< Updated upstream
=======
    private static final Logger LOG = Logger.getLogger(WindowWatcher.class.getName());

>>>>>>> Stashed changes
    private final WindowService service;
    private final Supplier<List<Settings.WindowRule>> rulesSupplier;
    private final Runnable onTick;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "blockeswat-watcher");
        t.setDaemon(true);
        return t;
    });

    public WindowWatcher(WindowService service, Supplier<List<Settings.WindowRule>> rulesSupplier,
                         Runnable onTick) {
        this.service = service;
        this.rulesSupplier = rulesSupplier;
        this.onTick = onTick;
    }

    /** Быстрый контроль слоёв: игры перезаписывают topmost за ~150 мс. */
    private static final long ENFORCE_INTERVAL_MS = 250;

    public void start() {
        executor.scheduleWithFixedDelay(this::tick, 2, 2, TimeUnit.SECONDS);
        executor.scheduleWithFixedDelay(service::enforceLayers,
                ENFORCE_INTERVAL_MS, ENFORCE_INTERVAL_MS, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        executor.shutdownNow();
    }

    private void tick() {
        try {
            List<WindowInfo> windows = service.listWindows();
            for (Settings.WindowRule rule : rulesSupplier.get()) {
                if (!rule.enabled) {
                    continue;
                }
                for (WindowInfo window : windows) {
                    if (!rule.matches(window.getProcessName(), window.getTitle())) {
                        continue;
                    }
                    if (service.getLayer(window) == rule.layer) {
                        continue;
                    }
                    try {
                        service.setLayer(window, rule.layer);
                    } catch (Exception ignored) {
                        // окно закрылось между снимками
                    }
                }
            }
        } catch (Exception e) {
<<<<<<< Updated upstream
            System.err.println("Watcher: " + e.getMessage());
=======
            LOG.log(Level.WARNING, "Watcher: {0}", e.getMessage());
>>>>>>> Stashed changes
        } finally {
            try {
                service.enforceLayers();
            } catch (Exception ignored) {
            }
            try {
                onTick.run();
            } catch (Exception ignored) {
            }
        }
    }
}