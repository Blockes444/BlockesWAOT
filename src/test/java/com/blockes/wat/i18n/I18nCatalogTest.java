/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.blockes.wat.i18n;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class I18nCatalogTest {

    @Test
    void exposesAllRequestedLanguageAndRegionalOptions() {
        assertEquals(17, LanguageOption.all().size());
        assertEquals(17, LanguageOption.all().stream().map(LanguageOption::id).distinct().count());
        assertEquals("en-US", LanguageOption.forSystemLocale(Locale.US).id());
        assertEquals("en", LanguageOption.forSystemLocale(Locale.UK).id());
        assertEquals("fr-CA", LanguageOption.forSystemLocale(Locale.CANADA_FRENCH).id());
        assertEquals("de-CH", LanguageOption.forSystemLocale(Locale.forLanguageTag("de-CH")).id());
    }

    @Test
    void everyPrimaryTranslationHasTheSameKeysAsEnglishBase() throws IOException {
        Set<String> englishKeys = loadKeys("/messages.properties");
        for (String locale : new String[]{"ru", "be", "fr", "it", "de", "kk", "nl", "sv", "nb", "da", "fi", "pl"}) {
            assertEquals(englishKeys, loadKeys("/messages_" + locale + ".properties"), locale);
        }
    }

    @Test
    void allRegionalBundlesLoadAndRetainTheirLocale() throws IOException {
        Set<String> englishKeys = loadKeys("/messages.properties");
        for (LanguageOption option : LanguageOption.all()) {
            ResourceBundle bundle = ResourceBundle.getBundle("messages", option.locale());
            assertFalse(bundle.keySet().isEmpty(), option.id());
            assertEquals(option.locale().getLanguage(), bundle.getLocale().getLanguage(), option.id());
            I18nManager.initialize(option.locale());
            assertEquals(option.locale(), I18nManager.getCurrentLocale(), option.id());
            for (String key : englishKeys) {
                assertTrue(bundle.containsKey(key), option.id() + " is missing " + key);
            }
        }
    }

    @Test
    void formatsLocalizedPlaceholders() {
        I18nManager.initialize(Locale.forLanguageTag("ru-RU"));
        assertEquals("Слой 2 применён к окну «Блокнот»",
                I18nManager.format("status.layerApplied", 2, "Блокнот"));
        I18nManager.initialize(Locale.ROOT);
    }

    private static Set<String> loadKeys(String resourceName) throws IOException {
        Properties properties = new Properties();
        try (var stream = I18nCatalogTest.class.getResourceAsStream(resourceName)) {
            assertNotNull(stream, resourceName);
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return new HashSet<>(properties.stringPropertyNames());
    }

}
