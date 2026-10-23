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

/** Константы слоёв. Слой 0 — обычное окно, 1+ — поверх. */
public final class Layers {

    /** Обычный слой (окно не закреплено). */
    public static final int NORMAL = 0;

    /** Первый слой «поверх всех». */
    public static final int TOP = 1;

    /** Максимум цифр в оверлее (6 цифр ~ 999 999), в приложении лимита нет. */
    public static final int OVERLAY_MAX_DIGITS = 6;

    /** Максимальное значение, вводимое в оверлее (999 999). */
    public static final int OVERLAY_MAX_VALUE = 999999;

    private Layers() {
    }

    public static boolean isValid(int layer) {
        return layer >= NORMAL;
    }
}