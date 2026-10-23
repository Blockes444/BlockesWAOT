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

package com.blockes.wat.ui;

import javafx.scene.Scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Применяет CSS-темы к сценам и уведомляет слушателей. */
public final class ThemeManager {

    private static final String BASE = "/css/base.css";

    private static Theme current = Theme.DARK;
    private static final List<Consumer<Theme>> listeners = new ArrayList<>();

    private ThemeManager() {
    }

    public static Theme current() {
        return current;
    }

    public static void addListener(Consumer<Theme> listener) {
        listeners.add(Objects.requireNonNull(listener));
    }

    public static void removeListener(Consumer<Theme> listener) {
        listeners.remove(listener);
    }

    public static void apply(Scene scene, String themeId) {
        apply(scene, Theme.orDefault(themeId));
    }

    public static void apply(Scene scene, Theme theme) {
        Objects.requireNonNull(theme);
        current = theme;
        if (scene != null) {
            scene.getStylesheets().clear();
            String base = resource(BASE);
            String themed = resource(theme.stylesheet());
            if (base != null) {
                scene.getStylesheets().add(base);
            }
            if (themed != null) {
                scene.getStylesheets().add(themed);
            }
        }
        for (Consumer<Theme> listener : List.copyOf(listeners)) {
            listener.accept(theme);
        }
    }

    private static String resource(String path) {
        var url = ThemeManager.class.getResource(path);
        return url == null ? null : url.toExternalForm();
    }
}
