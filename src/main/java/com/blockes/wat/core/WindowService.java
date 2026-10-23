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

import java.util.List;

/** Абстракция управления окнами конкретной платформы. */
public interface WindowService {

    /** Поддерживает ли платформа управление чужими окнами. */
    boolean isSupported();

    /** Список видимых окон верхнего уровня. */
    List<WindowInfo> listWindows();

    /** Окно под точкой экрана (x, y) или null. */
    WindowInfo getWindowAt(int x, int y);

    /** Активное окно или null. */
    WindowInfo getActiveWindow();

    /**
     * Устанавливает слой окна (0 — обычный, 1+ — поверх всех с учётом порядка).
     *
     * @throws WindowGoneException если окно закрыто или недоступно
     */
    void setLayer(WindowInfo window, int layer);

    /** Текущий слой окна (0 — обычный). */
    int getLayer(WindowInfo window);

    /**
     * Периодически приводит закреплённые окна к их слоям.
     * Нужно для приложений, которые сами сбрасывают/возвращают состояние поверх всех.
     */
    default void enforceLayers() {
    }

    /** Быстрый событийный контроль слоёв (реакция на смену z-порядка). */
    default void startLayerWatch() {
    }

    default void stopLayerWatch() {
    }

    /** Окно упорно само возвращает себе «поверх всех» — приложение не может снять это. */
    default boolean isSelfTopmost(WindowInfo window) {
        return false;
    }

<<<<<<< Updated upstream
=======
    /** Реестр закреплённых окон. */
    default PinRegistry getRegistry() {
        return new PinRegistry();
    }

>>>>>>> Stashed changes
    /** Человекочитаемое имя платформы, например "Windows" или "Linux X11". */
    String platformName();
}