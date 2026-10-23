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
import java.util.ResourceBundle;

/**
 * Factory for creating ResourceBundle instances for different locales.
 */
public final class I18nFactory {

    private static final String BUNDLE_BASE_NAME = "messages";

    private I18nFactory() {
    }

    public static ResourceBundle createBundle(Locale locale) {
        return ResourceBundle.getBundle(BUNDLE_BASE_NAME, locale);
    }

    public static String getString(String key, ResourceBundle bundle) {
        if (bundle == null) {
            return "[" + key + "]";
        }
        try {
            return bundle.getString(key);
        } catch (Exception e) {
            return "[" + key + "]";
        }
    }

    public static String getString(String key, ResourceBundle bundle, Object... params) {
        try {
            String pattern = bundle.getString(key);
            return String.format(pattern, params);
        } catch (Exception e) {
            return "[" + key + "]";
        }
    }
}