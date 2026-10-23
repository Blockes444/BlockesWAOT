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

<<<<<<< Updated upstream
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
=======
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
>>>>>>> Stashed changes

/** Хранилище закреплённых окон: handle → слой. Потокобезопасно. */
public final class PinRegistry {

    private final Map<Long, Integer> layers = new ConcurrentHashMap<>();
<<<<<<< Updated upstream
=======
    private final Map<Long, Integer> unmodifiableView = Collections.unmodifiableMap(layers);
>>>>>>> Stashed changes

    public void set(long handle, int layer) {
        if (layer <= Layers.NORMAL) {
            layers.put(handle, Layers.NORMAL);
        } else {
            layers.put(handle, layer);
        }
    }

    public int get(long handle) {
        return layers.getOrDefault(handle, Layers.NORMAL);
    }

    public void remove(long handle) {
        layers.remove(handle);
    }

    public boolean isPinned(long handle) {
        return layers.containsKey(handle);
    }

    public Map<Long, Integer> snapshot() {
<<<<<<< Updated upstream
        return Map.copyOf(layers);
=======
        return unmodifiableView;
    }

    public void forEach(BiConsumer<Long, Integer> action) {
        layers.forEach(action);
>>>>>>> Stashed changes
    }

    public void clear() {
        layers.clear();
    }
}