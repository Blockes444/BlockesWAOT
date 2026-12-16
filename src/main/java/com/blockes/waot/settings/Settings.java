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

package com.blockes.waot.settings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Настройки приложения (сериализуются в JSON). */
public final class Settings {

    public boolean overlayEnabled = false;
    public String overlayHotkey = "SPACE";
    public int overlayMaxDigits = 6;

    public boolean layerHotkeysEnabled = true;

    public Map<Integer, String> layerHotkeys = new LinkedHashMap<>();

    /** Версия дефолтов хоткеев (для одноразовых миграций). */
    public static final int HOTKEY_DEFAULTS_VERSION = 1;
    // Без инициализатора НАМЕРЕННО: Gson вызывает конструктор и перезаписывает
    // только поля из JSON — маркер отсутствующего поля должен остаться 0,
    // иначе миграция старых конфигов никогда не сработает.
    public int hotkeyDefaultsVersion;

    public String theme = "dark";
    public boolean pixelStyle;
    public String language = "auto";
    public boolean closeToTray = true;
    public boolean launchAtStartup;
    public int uiScalePercent = 100;
    public transient volatile boolean quietMode;

    /** Сторона боковой навигации: "left" или "right". */
    public String sidebarSide = "left";

    public boolean resetLayersOnExit = false;
    public long autoRefreshIntervalMs = 5000;
    public long enforceIntervalMs = 250;

    public List<WindowRule> rules = new ArrayList<>();

    public Settings() {
        // Слой 0 первым: это «спасательный» хоткей — снять закрепление,
        // даже если окно перекрыло всё и до интерфейса не добраться.
        // Win НЕ используем: Win+цифры зарезервированы таскбаром Windows.
        layerHotkeys.put(0, defaultCombo(0));
        for (int i = 1; i <= 9; i++) {
            layerHotkeys.put(i, defaultCombo(i));
        }
    }

    public void copyFrom(Settings source) {
        Objects.requireNonNull(source);
        overlayEnabled = source.overlayEnabled;
        overlayHotkey = source.overlayHotkey;
        overlayMaxDigits = source.overlayMaxDigits;
        layerHotkeysEnabled = source.layerHotkeysEnabled;
        layerHotkeys = new LinkedHashMap<>(source.layerHotkeys);
        hotkeyDefaultsVersion = source.hotkeyDefaultsVersion;
        theme = source.theme;
        pixelStyle = source.pixelStyle;
        language = source.language;
        closeToTray = source.closeToTray;
        launchAtStartup = source.launchAtStartup;
        uiScalePercent = source.uiScalePercent;
        sidebarSide = source.sidebarSide;
        resetLayersOnExit = source.resetLayersOnExit;
        autoRefreshIntervalMs = source.autoRefreshIntervalMs;
        enforceIntervalMs = source.enforceIntervalMs;
        rules = source.rules.stream()
            .map(rule -> new WindowRule(rule.process, rule.title, rule.layer, rule.enabled,
                rule.priority, rule.exclude))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    /** Текущие дефолты: Ctrl+Shift+слой (не конфликтуют с системой). */
    public static String defaultCombo(int layer) {
        return "CTRL+SHIFT+" + layer;
    }

    /** Старые дефолты эпохи Win (для одноразовой миграции). */
    public static String legacyDefaultCombo(int layer) {
        return "W+" + layer;
    }

    public void validate() {
        if (overlayMaxDigits <= 0 || overlayMaxDigits > 10) {
            overlayMaxDigits = 6;
        }
        if (autoRefreshIntervalMs < 1000) {
            autoRefreshIntervalMs = 5000;
        }
        if (enforceIntervalMs < 50) {
            enforceIntervalMs = 250;
        }
        if (com.blockes.waot.ui.Theme.fromId(theme).isEmpty()) {
            theme = "dark";
        }
        if (!"left".equalsIgnoreCase(sidebarSide) && !"right".equalsIgnoreCase(sidebarSide)) {
            sidebarSide = "left";
        }
        if (language == null || (!"auto".equals(language)
                && com.blockes.waot.i18n.LanguageOption.all().stream()
                .noneMatch(option -> option.id().equals(language)))) {
            language = "auto";
        }
        if (uiScalePercent < 80 || uiScalePercent > 160) {
            uiScalePercent = 100;
        }
        if (rules == null) {
            rules = new ArrayList<>();
        }
        rules.removeIf(Objects::isNull);
        for (WindowRule rule : rules) {
            rule.process = Objects.toString(rule.process, "");
            rule.title = Objects.toString(rule.title, "");
            if (rule.layer < 0 || rule.layer >= Integer.MAX_VALUE) {
                rule.layer = 1;
            }
            rule.priority = Math.max(0, Math.min(100, rule.priority));
        }
    }

    /** Правило авто-закрепления окна по процессу/заголовку. */
    public static final class WindowRule {
        public String process;
        public String title;
        public int layer;
        public boolean enabled;
        public int priority;
        public boolean exclude;

        public WindowRule() {
            this("", "", 1, true);
        }

        public WindowRule(String process, String title, int layer, boolean enabled) {
            this(process, title, layer, enabled, 0, false);
        }

        public WindowRule(String process, String title, int layer, boolean enabled, int priority, boolean exclude) {
            this.process = process == null ? "" : process;
            this.title = title == null ? "" : title;
            this.layer = layer;
            this.enabled = enabled;
            this.priority = priority;
            this.exclude = exclude;
        }

        public boolean matches(String processName, String windowTitle) {
            if (!enabled) {
                return false;
            }
            if (!process.isBlank()
                    && (processName == null || !processName.toLowerCase().contains(process.toLowerCase()))) {
                return false;
            }
            if (!title.isBlank()
                    && (windowTitle == null || !windowTitle.toLowerCase().contains(title.toLowerCase()))) {
                return false;
            }
            return !process.isBlank() || !title.isBlank();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof WindowRule that)) return false;
                return layer == that.layer && enabled == that.enabled && priority == that.priority
                    && exclude == that.exclude
                    && Objects.equals(process, that.process) && Objects.equals(title, that.title);
        }

        @Override
        public int hashCode() {
            return Objects.hash(process, title, layer, enabled, priority, exclude);
        }

        @Override
        public String toString() {
            return "WindowRule{process='" + process + "', title='" + title
                    + "', layer=" + layer + ", enabled=" + enabled
                    + ", priority=" + priority + ", exclude=" + exclude + '}';
        }
    }
}