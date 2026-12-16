/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://gnu.org>.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.blockes.waot.watch;

import com.blockes.waot.core.WindowInfo;
import com.blockes.waot.core.WindowService;
import com.blockes.waot.settings.Settings;

import java.util.List;
import java.util.Comparator;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Раз в 2 секунды ищет окна, подходящие под правила, и применяет их слои. */
public final class WindowWatcher {

    private static final Logger LOG = Logger.getLogger(WindowWatcher.class.getName());

    private final WindowService service;
    private final Supplier<List<Settings.WindowRule>> rulesSupplier;
    private final Runnable onTick;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "blockeswaot-watcher");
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
            List<Settings.WindowRule> rules = rulesSupplier.get();
            for (WindowInfo window : windows) {
                selectRule(rules, window.getProcessName(), window.getTitle()).ifPresent(rule -> {
                    int targetLayer = rule.exclude ? 0 : rule.layer;
                    if (service.getLayer(window) != targetLayer) {
                        try {
                            service.setLayer(window, targetLayer);
                        } catch (Exception ignored) {
                            // окно закрылось между снимками
                        }
                    }
                });
            }
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Watcher: {0}", e.getMessage());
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

    static Optional<Settings.WindowRule> selectRule(List<Settings.WindowRule> rules,
                                                     String process, String title) {
        if (rules == null) {
            return Optional.empty();
        }
        return rules.stream()
                .filter(rule -> rule != null && rule.matches(process, title))
                .sorted(Comparator.comparingInt((Settings.WindowRule rule) -> rule.priority).reversed()
                        .thenComparing(rule -> rule.exclude ? 0 : 1))
                .findFirst();
    }
}