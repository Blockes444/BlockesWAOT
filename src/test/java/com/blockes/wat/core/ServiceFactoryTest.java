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

class ServiceFactoryTest {

    @Test
    void createReturnsNonNull() {
        WindowService service = ServiceFactory.create();
        assertNotNull(service);
    }

    @Test
    void createReturnsWindowServiceImplementation() {
        WindowService service = ServiceFactory.create();
        assertInstanceOf(WindowService.class, service);
    }

    @Test
    void multipleCallsReturnInstances() {
        WindowService first = ServiceFactory.create();
        WindowService second = ServiceFactory.create();
        assertNotNull(first);
        assertNotNull(second);
    }

    @Test
    void returnedServiceHasPlatformName() {
        WindowService service = ServiceFactory.create();
        assertNotNull(service.platformName());
        assertFalse(service.platformName().isEmpty());
    }
}
