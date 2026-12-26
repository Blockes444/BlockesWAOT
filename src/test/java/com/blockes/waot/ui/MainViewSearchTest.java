/*
 * Copyright (C) 2026 MrBlockes444
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.blockes.waot.ui;

import com.blockes.waot.core.WindowInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainViewSearchTest {

    @Test
    void filtersByTitleOrProcessIgnoringCaseAndSurroundingWhitespace() {
        WindowRow row = new WindowRow(
                new WindowInfo(1, "Monthly Report", "Spreadsheet.EXE", 10, 0, 0, 0, 0), 0);

        assertTrue(MainView.searchPredicate("  MONTHLY ").test(row));
        assertTrue(MainView.searchPredicate("spreadsheet.exe").test(row));
        assertFalse(MainView.searchPredicate("browser").test(row));
    }

    @Test
    void emptySearchMatchesEveryWindow() {
        WindowRow row = new WindowRow(
                new WindowInfo(1, "Editor", "editor.exe", 10, 0, 0, 0, 0), 0);

        assertTrue(MainView.searchPredicate(" ").test(row));
        assertTrue(MainView.searchPredicate(null).test(row));
    }
}
