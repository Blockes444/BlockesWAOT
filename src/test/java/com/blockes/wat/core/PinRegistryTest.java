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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PinRegistryTest {

    private PinRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new PinRegistry();
    }

    @Test
    void setAndIsPinned() {
        registry.set(100L, 1);
        assertTrue(registry.isPinned(100L));
        assertFalse(registry.isPinned(200L));
    }

    @Test
    void getReturnsCorrectLayer() {
        registry.set(100L, 5);
        assertEquals(5, registry.get(100L));
    }

    @Test
    void getReturnsNormalForMissing() {
        assertEquals(Layers.NORMAL, registry.get(999L));
    }

    @Test
    void setClampsToNormalWhenLayerIsZeroOrNegative() {
        registry.set(100L, 0);
        assertEquals(Layers.NORMAL, registry.get(100L));
        registry.set(200L, -5);
        assertEquals(Layers.NORMAL, registry.get(200L));
    }

    @Test
    void removeExistingPin() {
        registry.set(100L, 1);
        registry.remove(100L);
        assertFalse(registry.isPinned(100L));
    }

    @Test
    void removeNonExistentDoesNotThrow() {
        assertDoesNotThrow(() -> registry.remove(999L));
    }

    @Test
    void setOverwritesExistingLayer() {
        registry.set(100L, 1);
        registry.set(100L, 5);
        assertEquals(5, registry.get(100L));
    }

    @Test
    void snapshotReturnsUnmodifiableView() {
        registry.set(1L, 1);
        registry.set(2L, 2);
        Map<Long, Integer> snap = registry.snapshot();
        assertEquals(2, snap.size());
        assertEquals(1, snap.get(1L));
        assertEquals(2, snap.get(2L));
        assertThrows(UnsupportedOperationException.class, () -> snap.put(3L, 1));
    }

    @Test
    void clearRemovesAllPins() {
        registry.set(1L, 1);
        registry.set(2L, 2);
        registry.set(3L, 3);
        registry.clear();
        assertFalse(registry.isPinned(1L));
        assertFalse(registry.isPinned(2L));
        assertTrue(registry.snapshot().isEmpty());
    }

    @Test
    void forEachVisitsAllEntries() {
        registry.set(1L, 3);
        registry.set(2L, 5);
        AtomicInteger count = new AtomicInteger(0);
        registry.forEach((handle, layer) -> count.incrementAndGet());
        assertEquals(2, count.get());
    }

    @Test
    void concurrentAccessSafety() throws InterruptedException {
        int threadCount = 8;
        int opsPerThread = 1000;
        CountDownLatch latch = new CountDownLatch(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int t = 0; t < threadCount; t++) {
            final int threadId = t;
            executor.submit(() -> {
                try {
                    for (int i = 0; i < opsPerThread; i++) {
                        long handle = threadId * 10000L + i;
                        registry.set(handle, i % 10);
                        registry.isPinned(handle);
                        registry.get(handle);
                        registry.snapshot();
                        if (i % 3 == 0) {
                            registry.remove(handle);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(30, TimeUnit.SECONDS));
        executor.shutdown();
        assertNotNull(registry.snapshot());
    }

    @Test
    void zeroHandle() {
        registry.set(0L, 1);
        assertTrue(registry.isPinned(0L));
        assertEquals(1, registry.get(0L));
    }

    @Test
    void negativeHandle() {
        registry.set(-1L, 3);
        assertTrue(registry.isPinned(-1L));
        assertEquals(3, registry.get(-1L));
    }

    @Test
    void maxLongHandle() {
        registry.set(Long.MAX_VALUE, 9);
        assertTrue(registry.isPinned(Long.MAX_VALUE));
        assertEquals(9, registry.get(Long.MAX_VALUE));
    }
}
