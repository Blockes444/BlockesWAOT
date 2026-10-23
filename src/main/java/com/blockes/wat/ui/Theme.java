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

import javafx.scene.paint.Color;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Идентификатор визуальной темы и палитра для оверлея. */
public enum Theme {

    LIGHT("light", "Светлая", "/css/theme-light.css",
            Color.rgb(248, 249, 253, 0.94),
            Color.rgb(124, 58, 237, 0.25),
            Color.rgb(124, 58, 237),
            Color.rgb(30, 27, 46),
            Color.rgb(55, 65, 81),
            Color.rgb(109, 102, 144)),

    DARK("dark", "Тёмная", "/css/theme-dark.css",
            Color.rgb(24, 18, 38, 0.94),
            Color.rgb(167, 139, 250, 0.35),
            Color.rgb(167, 139, 250),
            Color.WHITE,
            Color.rgb(200, 192, 225),
            Color.rgb(150, 140, 180));

    private final String id;
    private final String displayName;
    private final String stylesheet;
    private final Color overlayBg;
    private final Color overlayStroke;
    private final Color overlayAccent;
    private final Color overlayDigits;
    private final Color overlayTitle;
    private final Color overlayHint;

    Theme(String id, String displayName, String stylesheet,
          Color overlayBg, Color overlayStroke, Color overlayAccent,
          Color overlayDigits, Color overlayTitle, Color overlayHint) {
        this.id = id;
        this.displayName = displayName;
        this.stylesheet = stylesheet;
        this.overlayBg = overlayBg;
        this.overlayStroke = overlayStroke;
        this.overlayAccent = overlayAccent;
        this.overlayDigits = overlayDigits;
        this.overlayTitle = overlayTitle;
        this.overlayHint = overlayHint;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String stylesheet() {
        return stylesheet;
    }

    public Color overlayBg() {
        return overlayBg;
    }

    public Color overlayStroke() {
        return overlayStroke;
    }

    public Color overlayAccent() {
        return overlayAccent;
    }

    public Color overlayDigits() {
        return overlayDigits;
    }

    public Color overlayTitle() {
        return overlayTitle;
    }

    public Color overlayHint() {
        return overlayHint;
    }

    public static List<Theme> all() {
        return Arrays.asList(values());
    }

    public static Optional<Theme> fromId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String normalized = id.trim().toLowerCase();
        return Arrays.stream(values())
                .filter(t -> t.id.equals(normalized))
                .findFirst();
    }

    public static Theme orDefault(String id) {
        return fromId(id).orElse(DARK);
    }
}
