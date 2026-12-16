/*
 * Copyright (c) 2025-2026. caoccao.com Sam Cao
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.caoccao.qjs4j.utils;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks the public atomic operations and their shared package-private lock-based implementation.
 */
public class ByteArrayAtomicsTest {
    @Test
    public void testAdditionWrapsAtEachWidth() {
        byte[] array = block();
        ByteArrayAtomics.setVolatileByte(array, 0, Byte.MAX_VALUE);
        assertThat(ByteArrayAtomics.getAndAddByte(array, 0, (byte) 1)).isEqualTo(Byte.MAX_VALUE);
        assertThat(ByteArrayAtomics.getVolatileByte(array, 0)).isEqualTo(Byte.MIN_VALUE);
        ByteArrayAtomics.setVolatileInt(array, 4, Integer.MAX_VALUE);
        assertThat(ByteArrayAtomics.getAndAddInt(array, 4, 1)).isEqualTo(Integer.MAX_VALUE);
        assertThat(ByteArrayAtomics.getVolatileInt(array, 4)).isEqualTo(Integer.MIN_VALUE);
        ByteArrayAtomics.setVolatileLong(array, 8, Long.MAX_VALUE);
        assertThat(ByteArrayAtomics.getAndAddLong(array, 8, 1)).isEqualTo(Long.MAX_VALUE);
        assertThat(ByteArrayAtomics.getVolatileLong(array, 8)).isEqualTo(Long.MIN_VALUE);
    }

    @Test
    public void testByteOperations() {
        byte[] array = block();
        assertThat(ByteArrayAtomics.getAndAddByte(array, 0, (byte) 5)).isZero();
        assertThat(ByteArrayAtomics.getVolatileByte(array, 0)).isEqualTo((byte) 5);
        assertThat(ByteArrayAtomics.getAndSetByte(array, 0, (byte) 9)).isEqualTo((byte) 5);
        assertThat(ByteArrayAtomics.compareAndExchangeByte(array, 0, (byte) 9, (byte) 1)).isEqualTo((byte) 9);
        assertThat(ByteArrayAtomics.compareAndExchangeByte(array, 0, (byte) 9, (byte) 7)).isEqualTo((byte) 1);
        assertThat(ByteArrayAtomics.getVolatileByte(array, 0)).isEqualTo((byte) 1);
        assertThat(ByteArrayAtomics.getAndBitwiseOrByte(array, 0, (byte) 6)).isEqualTo((byte) 1);
        assertThat(ByteArrayAtomics.getAndBitwiseAndByte(array, 0, (byte) 3)).isEqualTo((byte) 7);
        assertThat(ByteArrayAtomics.getAndBitwiseXorByte(array, 0, (byte) 1)).isEqualTo((byte) 3);
        ByteArrayAtomics.setVolatileByte(array, 0, (byte) 42);
        assertThat(ByteArrayAtomics.getVolatileByte(array, 0)).isEqualTo((byte) 42);
    }

    @Test
    public void testFallbackByteOperations() {
        byte[] array = block();
        assertThat(ByteArrayAtomics.Fallback.BYTE.update(array, 0, ByteArrayAtomics.Update.ADD, (byte) 5)).isZero();
        assertThat(ByteArrayAtomics.Fallback.BYTE.get(array, 0)).isEqualTo((byte) 5);
        assertThat(ByteArrayAtomics.Fallback.BYTE.update(array, 0, ByteArrayAtomics.Update.SET, (byte) 9))
                .isEqualTo((byte) 5);
        assertThat(ByteArrayAtomics.Fallback.BYTE.compareAndExchange(array, 0, (byte) 9, (byte) 1)).isEqualTo((byte) 9);
        assertThat(ByteArrayAtomics.Fallback.BYTE.compareAndExchange(array, 0, (byte) 9, (byte) 7)).isEqualTo((byte) 1);
        assertThat(ByteArrayAtomics.Fallback.BYTE.update(array, 0, ByteArrayAtomics.Update.OR, (byte) 6))
                .isEqualTo((byte) 1);
        assertThat(ByteArrayAtomics.Fallback.BYTE.update(array, 0, ByteArrayAtomics.Update.AND, (byte) 3))
                .isEqualTo((byte) 7);
        assertThat(ByteArrayAtomics.Fallback.BYTE.update(array, 0, ByteArrayAtomics.Update.XOR, (byte) 1))
                .isEqualTo((byte) 3);
        ByteArrayAtomics.Fallback.BYTE.set(array, 0, (byte) 42);
        assertThat(ByteArrayAtomics.Fallback.BYTE.get(array, 0)).isEqualTo((byte) 42);
    }

    @Test
    public void testFallbackIntOperationsMatchThePublicOnes() {
        byte[] publicArray = block();
        byte[] locked = block();
        for (int step = 1; step <= 4; step++) {
            assertThat(ByteArrayAtomics.Fallback.INT.update(locked, 4, ByteArrayAtomics.Update.ADD, step * 7))
                    .isEqualTo(ByteArrayAtomics.getAndAddInt(publicArray, 4, step * 7));
            assertThat(ByteArrayAtomics.Fallback.INT.update(locked, 4, ByteArrayAtomics.Update.OR, step))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseOrInt(publicArray, 4, step));
            assertThat(ByteArrayAtomics.Fallback.INT.update(locked, 4, ByteArrayAtomics.Update.XOR, step * 3))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseXorInt(publicArray, 4, step * 3));
            assertThat(ByteArrayAtomics.Fallback.INT.update(locked, 4, ByteArrayAtomics.Update.AND, ~step))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseAndInt(publicArray, 4, ~step));
        }
        assertThat(ByteArrayAtomics.Fallback.INT.get(locked, 4))
                .isEqualTo(ByteArrayAtomics.getVolatileInt(publicArray, 4));
        assertThat(ByteArrayAtomics.Fallback.INT.update(locked, 4, ByteArrayAtomics.Update.SET, -1))
                .isEqualTo(ByteArrayAtomics.getAndSetInt(publicArray, 4, -1));
        assertThat(ByteArrayAtomics.Fallback.INT.compareAndExchange(locked, 4, -1, 12345))
                .isEqualTo(ByteArrayAtomics.compareAndExchangeInt(publicArray, 4, -1, 12345));
        ByteArrayAtomics.Fallback.INT.set(locked, 4, 0x0BADF00D);
        ByteArrayAtomics.setVolatileInt(publicArray, 4, 0x0BADF00D);
        assertThat(locked).isEqualTo(publicArray);
    }

    @Test
    public void testFallbackLongOperationsMatchThePublicOnes() {
        byte[] publicArray = block();
        byte[] locked = block();
        long[] operands = {1L, -1L, Long.MIN_VALUE, 0x0123456789ABCDEFL};
        for (long operand : operands) {
            assertThat(ByteArrayAtomics.Fallback.LONG.update(locked, 8, ByteArrayAtomics.Update.ADD, operand))
                    .isEqualTo(ByteArrayAtomics.getAndAddLong(publicArray, 8, operand));
            assertThat(ByteArrayAtomics.Fallback.LONG.update(locked, 8, ByteArrayAtomics.Update.OR, operand))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseOrLong(publicArray, 8, operand));
            assertThat(ByteArrayAtomics.Fallback.LONG.update(locked, 8, ByteArrayAtomics.Update.XOR, operand))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseXorLong(publicArray, 8, operand));
            assertThat(ByteArrayAtomics.Fallback.LONG.update(locked, 8, ByteArrayAtomics.Update.AND, operand))
                    .isEqualTo(ByteArrayAtomics.getAndBitwiseAndLong(publicArray, 8, operand));
        }
        assertThat(ByteArrayAtomics.Fallback.LONG.get(locked, 8))
                .isEqualTo(ByteArrayAtomics.getVolatileLong(publicArray, 8));
        assertThat(ByteArrayAtomics.Fallback.LONG.update(locked, 8, ByteArrayAtomics.Update.SET, 77L))
                .isEqualTo(ByteArrayAtomics.getAndSetLong(publicArray, 8, 77L));
        assertThat(ByteArrayAtomics.Fallback.LONG.compareAndExchange(locked, 8, 77L, -5L))
                .isEqualTo(ByteArrayAtomics.compareAndExchangeLong(publicArray, 8, 77L, -5L));
        ByteArrayAtomics.Fallback.LONG.set(locked, 8, Long.MAX_VALUE);
        ByteArrayAtomics.setVolatileLong(publicArray, 8, Long.MAX_VALUE);
        assertThat(locked).isEqualTo(publicArray);
    }

    @Test
    public void testFallbackShortOperationsMatchThePublicOnes() {
        byte[] publicArray = block();
        byte[] locked = block();
        for (short value : new short[]{0, 1, -1, Short.MIN_VALUE, Short.MAX_VALUE, 0x1234}) {
            ByteArrayAtomics.Fallback.SHORT.set(locked, 2, value);
            ByteArrayAtomics.setVolatileShort(publicArray, 2, value);
            assertThat(ByteArrayAtomics.Fallback.SHORT.get(locked, 2))
                    .isEqualTo(ByteArrayAtomics.getVolatileShort(publicArray, 2)).isEqualTo(value);
            assertThat(locked).isEqualTo(publicArray);
        }
    }

    @Test
    public void testIntOperationsUseLittleEndianLayout() {
        byte[] array = block();
        ByteArrayAtomics.setVolatileInt(array, 0, 0x04030201);
        assertThat(array[0]).isEqualTo((byte) 1);
        assertThat(array[1]).isEqualTo((byte) 2);
        assertThat(array[2]).isEqualTo((byte) 3);
        assertThat(array[3]).isEqualTo((byte) 4);

        byte[] locked = block();
        ByteArrayAtomics.Fallback.LONG.set(locked, 0, 0x0807060504030201L);
        for (int index = 0; index < 8; index++) {
            assertThat(locked[index]).as("byte " + index).isEqualTo((byte) (index + 1));
        }
    }

    @Test
    public void testInvalidRangesDoNotPartiallyWrite() {
        for (ByteArrayAtomics.Fallback width : ByteArrayAtomics.Fallback.values()) {
            int size = switch (width) {
                case BYTE -> 1;
                case SHORT -> 2;
                case INT -> 4;
                case LONG -> 8;
            };
            for (int length = 0; length <= 8; length++) {
                byte[] array = new byte[length];
                Arrays.fill(array, (byte) 0x55);
                byte[] original = array.clone();
                for (int offset : new int[]{Integer.MIN_VALUE, -1, 0, 1, length - size + 1, length,
                        Integer.MAX_VALUE}) {
                    if (offset >= 0 && offset <= length - size) {
                        continue;
                    }
                    assertThatThrownBy(() -> width.get(array, offset)).isInstanceOf(IndexOutOfBoundsException.class);
                    assertThatThrownBy(() -> width.set(array, offset, -1))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    assertThatThrownBy(() -> width.compareAndExchange(array, offset, 0, -1))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    for (ByteArrayAtomics.Update operation : ByteArrayAtomics.Update.values()) {
                        assertThatThrownBy(() -> width.update(array, offset, operation, -1))
                                .isInstanceOf(IndexOutOfBoundsException.class);
                    }
                    assertThat(array).isEqualTo(original);
                }
            }
        }
        byte[] array = {1, 2, 3, 4, 5, 6, 7};
        byte[] original = array.clone();
        assertThatThrownBy(() -> ByteArrayAtomics.setVolatileLong(array, 0, -1))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThat(array).isEqualTo(original);
    }

    @Test
    public void testIsLockFreeIsFalse() {
        assertThat(ByteArrayAtomics.isLockFree()).isFalse();
    }

    @Test
    public void testLockedIncrementsFromManyThreadsDoNotLoseUpdates() throws InterruptedException {
        byte[] array = block();
        int threadCount = 8;
        int incrementsPerThread = 5000;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threadCount);
        try {
            for (int thread = 0; thread < threadCount; thread++) {
                boolean usePublicApi = thread % 2 == 0;
                executor.execute(() -> {
                    try {
                        start.await();
                        for (int i = 0; i < incrementsPerThread; i++) {
                            if (usePublicApi) {
                                ByteArrayAtomics.getAndAddInt(array, 0, 1);
                            } else {
                                ByteArrayAtomics.Fallback.INT.update(array, 0, ByteArrayAtomics.Update.ADD, 1);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }
        assertThat(ByteArrayAtomics.Fallback.INT.get(array, 0)).isEqualTo(threadCount * incrementsPerThread);
    }

    @Test
    public void testOneBlockAlwaysGetsOneLock() {
        // Correctness of the fallback depends on the stripe being a function of the array's
        // identity alone, so every width and every offset within a block agree.
        byte[] array = block();
        ByteArrayAtomics.Fallback.INT.set(array, 0, 1);
        ByteArrayAtomics.Fallback.INT.set(array, 4, 2);
        assertThat(ByteArrayAtomics.Fallback.INT.get(array, 0)).isEqualTo(1);
        assertThat(ByteArrayAtomics.Fallback.INT.get(array, 4)).isEqualTo(2);
        assertThat(ByteArrayAtomics.Fallback.LONG.get(array, 0)).isEqualTo(0x0000000200000001L);
    }

    @Test
    public void testOverlappingWidthsDoNotLoseUpdates() throws InterruptedException {
        byte[] array = block();
        int increments = 10000;
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        try {
            for (int thread = 0; thread < 2; thread++) {
                boolean wide = thread == 0;
                executor.execute(() -> {
                    try {
                        start.await();
                        for (int i = 0; i < increments; i++) {
                            if (wide) {
                                ByteArrayAtomics.getAndAddLong(array, 0, 1L << 32);
                            } else {
                                ByteArrayAtomics.getAndAddInt(array, 0, 1);
                            }
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertThat(done.await(30, TimeUnit.SECONDS)).isTrue();
        } finally {
            executor.shutdownNow();
        }
        assertThat(ByteArrayAtomics.getVolatileLong(array, 0)).isEqualTo(((long) increments << 32) | increments);
    }

    private static byte[] block() {
        return new byte[32];
    }
}
