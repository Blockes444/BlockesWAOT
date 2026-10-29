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

package com.blockes.wat.i18n;

import java.util.Locale;

/**
 * Initializer for internationalization system.
 */
public final class I18nInitializer {

    private I18nInitializer() {
    }

    public static void initialize(Locale locale) {
        if (locale == null) {
            throw new IllegalArgumentException("Locale cannot be null");
        }
        I18nConfig.setLocale(locale);
        I18nManager.initialize(locale);
    }

    public static void initializeEnglish() {
        initialize(Locale.ENGLISH);
    }

    public static void initializeRussian() {
        initialize(new Locale("ru", "RU"));
    }

    public static void initializeBelarusian() {
        initialize(new Locale("be", "BY"));
    }

    public static void initializeChineseSimplified() {
        initialize(Locale.forLanguageTag("zh-Hans"));
    }

    public static void initializeGerman() {
        initialize(Locale.GERMAN);
    }

    public static void initializePortugueseBrazilian() {
        initialize(Locale.forLanguageTag("pt-BR"));
    }

    public static void initializePolish() {
        initialize(new Locale("pl", "PL"));
    }

    public static void initializeItalian() {
        initialize(new Locale("it", "IT"));
    }

    public static void initializeFrench() {
        initialize(Locale.FRENCH);
    }
}