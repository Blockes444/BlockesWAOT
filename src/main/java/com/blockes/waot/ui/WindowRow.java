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

package com.blockes.waot.ui;

import com.blockes.waot.core.WindowInfo;
import com.blockes.waot.i18n.I18nManager;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

/** Строка таблицы: окно + изменяемые свойства (слой, статус). */
public final class WindowRow {

    private final WindowInfo info;
    private final StringProperty title = new SimpleStringProperty();
    private final StringProperty process = new SimpleStringProperty();
    private final IntegerProperty layer = new SimpleIntegerProperty();
    private final StringProperty status = new SimpleStringProperty(I18nManager.getString("status.normal"));

    public WindowRow(WindowInfo info, int layer) {
        this.info = info;
        this.title.set(info.getTitle());
        this.process.set(info.getProcessName());
        this.layer.set(layer);
    }

    /** Обновляет отображаемые данные из свежего снимка (заголовок/процесс могли смениться). */
    public void sync(WindowInfo fresh) {
        this.title.set(fresh.getTitle());
        this.process.set(fresh.getProcessName());
    }

    public WindowInfo info() {
        return info;
    }

    public long handle() {
        return info.getHandle();
    }

    public StringProperty titleProperty() {
        return title;
    }

    public StringProperty processProperty() {
        return process;
    }

    public IntegerProperty layerProperty() {
        return layer;
    }

    public int getLayer() {
        return layer.get();
    }

    public void setLayer(int layer) {
        this.layer.set(layer);
    }

    public StringProperty statusProperty() {
        return status;
    }

    public String getStatus() {
        return status.get();
    }

    public void setStatus(String status) {
        this.status.set(status);
    }
}