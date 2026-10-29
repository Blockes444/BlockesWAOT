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
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Internationalization manager for BlockesWAT.
 * Provides centralized access to translated strings.
 */
public final class I18nManager {

    private static final String BUNDLE_NAME = "messages";
    private static Locale currentLocale = Locale.ROOT;
    private static ResourceBundle bundle = ResourceBundle.getBundle(BUNDLE_NAME, Locale.ROOT);

    private I18nManager() {
    }

    public static void initialize(Locale locale) {
        if (locale == null) {
            throw new IllegalArgumentException("Locale cannot be null");
        }
        currentLocale = locale;
        bundle = ResourceBundle.getBundle(BUNDLE_NAME, locale);
    }

    public static String getString(String key) {
        try {
            return bundle.getString(key);
        } catch (MissingResourceException e) {
            return "[" + key + "]";
        }
    }

    public static Locale getCurrentLocale() {
        return currentLocale;
    }

    public static String format(String key, Object... arguments) {
        return String.format(currentLocale, getString(key), arguments);
    }
}