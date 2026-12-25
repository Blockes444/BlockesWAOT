/*
 * Copyright (C) 2026 MrBlockes444
 *
 * SPDX-License-Identifier: GPL-3.0-only
 */

package com.blockes.waot.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WindowListFilterTest {

    @Test
    void acceptsTitledWindowWithPositiveSize() {
        WindowInfo window = new WindowInfo(1, "Editor", "editor", 5678, 0, 0, 800, 600);

        assertTrue(WindowListFilter.isEligible(window));
    }

    @Test
    void acceptsTheApplicationOwnWindow() {
        WindowInfo window = new WindowInfo(1, "BlockesWAOT", "BlockesWAOT", 1234, 0, 0, 800, 600);

        assertTrue(WindowListFilter.isEligible(window));
    }

    @Test
    void acceptsSystemWindowWithoutTitleOrProcessId() {
        WindowInfo window = new WindowInfo(2, "", "", 0, 0, 0, 800, 600);

        assertTrue(WindowListFilter.isEligible(window));
    }

    @Test
    void rejectsZeroSizeAndNullWindows() {
        assertFalse(WindowListFilter.isEligible(
                new WindowInfo(3, "Editor", "editor", 5678, 0, 0, 0, 600)));
        assertFalse(WindowListFilter.isEligible(null));
    }
}
