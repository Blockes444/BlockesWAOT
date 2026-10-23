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

import com.blockes.wat.core.linux.LinuxService;
import com.blockes.wat.core.macos.MacOsService;
import com.blockes.wat.core.windows.WindowsService;

import java.util.Locale;

/** Фабрика: выбирает реализацию по текущей ОС. */
public final class ServiceFactory {

    private ServiceFactory() {
    }

    public static WindowService create() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return new WindowsService();
        }
        if (os.contains("linux")) {
            return new LinuxService();
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return new MacOsService();
        }
        return new UnsupportedService(os);
    }

    private static final class UnsupportedService implements WindowService {

        private final String os;

        private UnsupportedService(String os) {
            this.os = os;
        }

        @Override
        public boolean isSupported() {
            return false;
        }

        @Override
        public String platformName() {
            return os.isEmpty() ? "Неизвестная ОС" : os;
        }

        @Override
        public java.util.List<WindowInfo> listWindows() {
            return java.util.List.of();
        }

        @Override
        public WindowInfo getWindowAt(int x, int y) {
            return null;
        }

        @Override
        public WindowInfo getActiveWindow() {
            return null;
        }

        @Override
        public void setLayer(WindowInfo window, int layer) {
            throw new WindowGoneException("Платформа не поддерживается");
        }

        @Override
        public int getLayer(WindowInfo window) {
            return Layers.NORMAL;
        }
    }
}