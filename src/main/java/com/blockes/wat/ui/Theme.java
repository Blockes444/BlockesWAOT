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

import com.blockes.wat.i18n.I18nManager;
import javafx.scene.paint.Color;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Идентификатор визуальной темы и палитра для оверлея. */
public enum Theme {

    LIGHT("light", "/css/theme-light.css",
            Color.rgb(248, 249, 253, 0.94),
            Color.rgb(124, 58, 237, 0.25),
            Color.rgb(124, 58, 237),
            Color.rgb(30, 27, 46),
            Color.rgb(55, 65, 81),
            Color.rgb(109, 102, 144),
            Color.web("#f4f1fb"), Color.web("#1e1b2e"), Color.web("#7c3aed")),

    DARK("dark", "/css/theme-dark.css",
            Color.rgb(24, 18, 38, 0.94),
            Color.rgb(167, 139, 250, 0.35),
            Color.rgb(167, 139, 250),
            Color.WHITE,
            Color.rgb(200, 192, 225),
            Color.rgb(150, 140, 180),
            Color.web("#14101f"), Color.web("#f1edfd"), Color.web("#a78bfa")),

    INDIGO("indigo", "/css/theme-indigo.css",
            Color.rgb(18, 20, 45, 0.95),
            Color.rgb(129, 140, 248, 0.4),
            Color.rgb(129, 140, 248),
            Color.WHITE,
            Color.rgb(224, 226, 255),
            Color.rgb(159, 166, 213),
            Color.web("#171a3b"), Color.web("#eff0ff"), Color.web("#818cf8")),

    VELVET("velvet", "/css/theme-velvet.css",
            Color.rgb(43, 16, 29, 0.95),
            Color.rgb(232, 121, 145, 0.4),
            Color.rgb(232, 121, 145),
            Color.WHITE,
            Color.rgb(255, 232, 238),
            Color.rgb(212, 161, 175),
            Color.web("#351321"), Color.web("#fff0f3"), Color.web("#e87991")),

    GREEN("green", "/css/theme-green.css",
            Color.rgb(16, 37, 31, 0.95),
            Color.rgb(74, 196, 143, 0.4),
            Color.rgb(74, 196, 143),
            Color.WHITE,
            Color.rgb(226, 250, 239),
            Color.rgb(157, 202, 177),
            Color.web("#142a22"), Color.web("#ecfff4"), Color.web("#4ac48f")),

    GOLD("gold", "/css/theme-gold.css",
            Color.rgb(35, 29, 19, 0.96),
            Color.rgb(218, 179, 105, 0.4),
            Color.rgb(218, 179, 105),
            Color.WHITE,
            Color.rgb(250, 240, 218),
            Color.rgb(202, 183, 147),
            Color.web("#292216"), Color.web("#fff8e9"), Color.web("#dab369")),

    NAVY("navy", "/css/theme-navy.css",
            Color.rgb(13, 27, 46, 0.96),
            Color.rgb(96, 165, 250, 0.4),
            Color.rgb(96, 165, 250),
            Color.WHITE,
            Color.rgb(225, 239, 255),
            Color.rgb(157, 184, 213),
            Color.web("#12243a"), Color.web("#eef6ff"), Color.web("#60a5fa"));

    private final String id;
    private final String stylesheet;
    private final Color overlayBg;
    private final Color overlayStroke;
    private final Color overlayAccent;
    private final Color overlayDigits;
    private final Color overlayTitle;
    private final Color overlayHint;
    private final Color previewBg;
    private final Color previewFg;
    private final Color previewAccent;

    Theme(String id, String stylesheet,
          Color overlayBg, Color overlayStroke, Color overlayAccent,
          Color overlayDigits, Color overlayTitle, Color overlayHint,
          Color previewBg, Color previewFg, Color previewAccent) {
        this.id = id;
        this.stylesheet = stylesheet;
        this.overlayBg = overlayBg;
        this.overlayStroke = overlayStroke;
        this.overlayAccent = overlayAccent;
        this.overlayDigits = overlayDigits;
        this.overlayTitle = overlayTitle;
        this.overlayHint = overlayHint;
        this.previewBg = previewBg;
        this.previewFg = previewFg;
        this.previewAccent = previewAccent;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return I18nManager.getString("theme." + id);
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

    public Color previewBg() {
        return previewBg;
    }

    public Color previewFg() {
        return previewFg;
    }

    public Color previewAccent() {
        return previewAccent;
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
