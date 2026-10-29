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

import java.util.List;
import java.util.Locale;

public record LanguageOption(String id, String displayName, Locale locale) {

    private static final List<LanguageOption> ALL = List.of(
            new LanguageOption("en", "English (Global)", Locale.ROOT),
            option("en-US", "English (United States)"),
            option("ru-RU", "Русский"),
            option("be-BY", "Беларуская"),
            option("fr-FR", "Français (France)"),
            option("fr-CA", "Français (Canada)"),
            option("it-IT", "Italiano (Italia)"),
            option("de-DE", "Deutsch (Deutschland)"),
            option("de-AT", "Deutsch (Österreich)"),
            option("de-CH", "Deutsch (Schweiz)"),
            option("kk-KZ", "Қазақша"),
            option("nl-NL", "Nederlands"),
            option("sv-SE", "Svenska"),
            option("nb-NO", "Norsk bokmål"),
            option("da-DK", "Dansk"),
            option("fi-FI", "Suomi"),
            option("pl-PL", "Polski")
    );

    public static List<LanguageOption> all() {
        return ALL;
    }

    public static LanguageOption byId(String id) {
        return ALL.stream()
                .filter(option -> option.id().equals(id))
                .findFirst()
                .orElse(ALL.get(0));
    }

    public static LanguageOption forSystemLocale(Locale systemLocale) {
        if ("en".equalsIgnoreCase(systemLocale.getLanguage())) {
            return byId("US".equalsIgnoreCase(systemLocale.getCountry()) ? "en-US" : "en");
        }
        return ALL.stream()
                .filter(option -> option.locale().equals(systemLocale))
                .findFirst()
                .or(() -> ALL.stream().filter(option ->
                        !option.locale().equals(Locale.ROOT)
                                && option.locale().getLanguage().equals(systemLocale.getLanguage()))
                        .findFirst())
                .orElseGet(() -> byId("en"));
    }

    @Override
    public String toString() {
        return displayName;
    }

    private static LanguageOption option(String tag, String displayName) {
        return new LanguageOption(tag, displayName, Locale.forLanguageTag(tag));
    }
}
