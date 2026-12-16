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

package com.blockes.waot.i18n;

import java.util.Locale;

/**
 * Utility class for internationalization support.
 */
public final class I18nUtils {

    private I18nUtils() {
    }

    public static void setLocale(Locale locale) {
        I18nManager.initialize(locale);
    }

    public static String get(String key) {
        return I18nManager.getString(key);
    }

    public static String get(String key, Object... params) {
        return I18nManager.format(key, params);
    }

    public static Locale getCurrentLocale() {
        return I18nManager.getCurrentLocale();
    }
}