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

package com.blockes.waot;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Точка входа: не наследует Application, чтобы работал запуск из fat-jar. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        setupFileLogging();
        App.launch(App.class, args);
    }

    /** Дублирует логи в ~/.blockeswaot/blockeswaot.log (ротация 3×512 КБ). */
    private static void setupFileLogging() {
        try {
            Path dir = Path.of(System.getProperty("user.home", "."), ".blockeswaot");
            Files.createDirectories(dir);
            FileHandler handler = new FileHandler(
                    dir.resolve("blockeswaot.log").toString(), 512 * 1024, 3, true);
            handler.setFormatter(new SimpleFormatter());
            Logger.getLogger("").addHandler(handler);
        } catch (Exception ignored) {
            // лог в файл необязателен — продолжаем с консолью
        }
    }
}