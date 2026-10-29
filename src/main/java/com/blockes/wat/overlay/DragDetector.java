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

package com.blockes.wat.overlay;

import com.blockes.wat.core.WindowInfo;
import com.blockes.wat.core.WindowService;
import com.blockes.wat.hotkeys.HotkeyManager;
import com.blockes.wat.settings.Settings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javafx.application.Platform;
import org.jnativehook.keyboard.NativeKeyEvent;
import org.jnativehook.keyboard.NativeKeyListener;
import org.jnativehook.mouse.NativeMouseEvent;
import org.jnativehook.mouse.NativeMouseListener;

/** Детектор «ЛКМ зажата + клавиша оверлея»: открывает оверлей и кормит его клавишами. */
public final class DragDetector implements NativeMouseListener, NativeKeyListener {

    private final WindowService service;
    private final LayerOverlay overlay;
    private final Settings settings;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "blockeswat-overlay");
        thread.setDaemon(true);
        return thread;
    });

    private volatile boolean lmbDown;
    private volatile int pressX;
    private volatile int pressY;

    public DragDetector(WindowService service, LayerOverlay overlay, Settings settings) {
        this.service = service;
        this.overlay = overlay;
        this.settings = settings;
    }

    @Override
    public void nativeMousePressed(NativeMouseEvent e) {
        if (e.getButton() == NativeMouseEvent.BUTTON1) {
            lmbDown = true;
            pressX = e.getX();
            pressY = e.getY();
        }
    }

    @Override
    public void nativeMouseReleased(NativeMouseEvent e) {
        if (e.getButton() == NativeMouseEvent.BUTTON1) {
            lmbDown = false;
            if (overlay.isOpen()) {
                Platform.runLater(overlay::hide);
            }
        }
    }

    @Override
    public void nativeMouseClicked(NativeMouseEvent e) {
    }

    @Override
    public void nativeKeyPressed(NativeKeyEvent e) {
        if (overlay.isOpen()) {
            Platform.runLater(() -> overlay.onKey(e.getKeyCode()));
            return;
        }
        if (settings.overlayEnabled && lmbDown
                && e.getKeyCode() == HotkeyManager.parseSingleKey(settings.overlayHotkey)) {
            executor.execute(() -> {
                WindowInfo window = service.getWindowAt(pressX, pressY);
                if (window != null) {
                    Platform.runLater(() -> overlay.show(window));
                }
            });
        }
    }

    @Override
    public void nativeKeyReleased(NativeKeyEvent e) {
    }

    @Override
    public void nativeKeyTyped(NativeKeyEvent e) {
    }

    public void stop() {
        executor.shutdownNow();
    }
}