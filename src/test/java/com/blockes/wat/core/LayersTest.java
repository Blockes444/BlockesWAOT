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

package com.blockes.wat.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LayersTest {

    @Test
    void normalIsZero() {
        assertEquals(0, Layers.NORMAL);
    }

    @Test
    void topIsOne() {
        assertEquals(1, Layers.TOP);
    }

    @Test
    void overlayMaxDigitsIsSix() {
        assertEquals(6, Layers.OVERLAY_MAX_DIGITS);
    }

    @Test
    void overlayMaxValueIs999999() {
        assertEquals(999999, Layers.OVERLAY_MAX_VALUE);
    }

    @Test
    void isValidForNormal() {
        assertTrue(Layers.isValid(Layers.NORMAL));
    }

    @Test
    void isValidForTop() {
        assertTrue(Layers.isValid(Layers.TOP));
    }

    @Test
    void isValidForPositiveValues() {
        assertTrue(Layers.isValid(5));
        assertTrue(Layers.isValid(100));
        assertTrue(Layers.isValid(Integer.MAX_VALUE));
    }

    @Test
    void isValidReturnsFalseForNegative() {
        assertFalse(Layers.isValid(-1));
        assertFalse(Layers.isValid(-100));
        assertFalse(Layers.isValid(Integer.MIN_VALUE));
    }

    @Test
    void isValidForZero() {
        assertTrue(Layers.isValid(0));
    }

    @Test
    void isValidForMaxValueMinusOne() {
        assertTrue(Layers.isValid(Integer.MAX_VALUE - 1));
    }

    @Test
    void cannotInstantiate() {
        var constructors = Layers.class.getDeclaredConstructors();
        assertEquals(1, constructors.length);
        assertTrue(java.lang.reflect.Modifier.isPrivate(constructors[0].getModifiers()));
    }
}
