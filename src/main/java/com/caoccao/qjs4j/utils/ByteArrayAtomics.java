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

/**
 * Atomic 8-, 16-, 32- and 64-bit access to a {@code byte[]} data block, including on Android 10.
 * <p>
 * Operations run under a lock chosen from the identity of the backing array, so every access to one data block —
 * whatever its width, and from whichever agent — serialises on the same monitor. Unrelated arrays may share a lock,
 * which costs contention and not correctness. Overlapping accesses of different widths use the same lock so that they
 * stay consistent with each other.
 */
public final class ByteArrayAtomics {
    /**
     * Locks for the fallback path. A power of two so the stripe is a mask of the identity hash; enough of them that
     * unrelated buffers rarely collide, few enough to be free when unused.
     */
    private static final int LOCK_COUNT = 64;
    private static final Object[] LOCKS = createLocks();

    private ByteArrayAtomics() {
    }

    public static byte compareAndExchangeByte(byte[] array, int offset, byte expected, byte replacement) {
        return (byte) Fallback.BYTE.compareAndExchange(array, offset, expected, replacement);
    }

    public static int compareAndExchangeInt(byte[] array, int offset, int expected, int replacement) {
        return (int) Fallback.INT.compareAndExchange(array, offset, expected, replacement);
    }

    public static long compareAndExchangeLong(byte[] array, int offset, long expected, long replacement) {
        return Fallback.LONG.compareAndExchange(array, offset, expected, replacement);
    }

    private static Object[] createLocks() {
        Object[] locks = new Object[LOCK_COUNT];
        for (int index = 0; index < LOCK_COUNT; index++) {
            locks[index] = new Object();
        }
        return locks;
    }

    public static byte getAndAddByte(byte[] array, int offset, byte delta) {
        return (byte) Fallback.BYTE.update(array, offset, Update.ADD, delta);
    }

    public static int getAndAddInt(byte[] array, int offset, int delta) {
        return (int) Fallback.INT.update(array, offset, Update.ADD, delta);
    }

    public static long getAndAddLong(byte[] array, int offset, long delta) {
        return Fallback.LONG.update(array, offset, Update.ADD, delta);
    }

    public static byte getAndBitwiseAndByte(byte[] array, int offset, byte operand) {
        return (byte) Fallback.BYTE.update(array, offset, Update.AND, operand);
    }

    public static int getAndBitwiseAndInt(byte[] array, int offset, int operand) {
        return (int) Fallback.INT.update(array, offset, Update.AND, operand);
    }

    public static long getAndBitwiseAndLong(byte[] array, int offset, long operand) {
        return Fallback.LONG.update(array, offset, Update.AND, operand);
    }

    public static byte getAndBitwiseOrByte(byte[] array, int offset, byte operand) {
        return (byte) Fallback.BYTE.update(array, offset, Update.OR, operand);
    }

    public static int getAndBitwiseOrInt(byte[] array, int offset, int operand) {
        return (int) Fallback.INT.update(array, offset, Update.OR, operand);
    }

    public static long getAndBitwiseOrLong(byte[] array, int offset, long operand) {
        return Fallback.LONG.update(array, offset, Update.OR, operand);
    }

    public static byte getAndBitwiseXorByte(byte[] array, int offset, byte operand) {
        return (byte) Fallback.BYTE.update(array, offset, Update.XOR, operand);
    }

    public static int getAndBitwiseXorInt(byte[] array, int offset, int operand) {
        return (int) Fallback.INT.update(array, offset, Update.XOR, operand);
    }

    public static long getAndBitwiseXorLong(byte[] array, int offset, long operand) {
        return Fallback.LONG.update(array, offset, Update.XOR, operand);
    }

    public static byte getAndSetByte(byte[] array, int offset, byte value) {
        return (byte) Fallback.BYTE.update(array, offset, Update.SET, value);
    }

    public static int getAndSetInt(byte[] array, int offset, int value) {
        return (int) Fallback.INT.update(array, offset, Update.SET, value);
    }

    public static long getAndSetLong(byte[] array, int offset, long value) {
        return Fallback.LONG.update(array, offset, Update.SET, value);
    }

    public static byte getVolatileByte(byte[] array, int offset) {
        return (byte) Fallback.BYTE.get(array, offset);
    }

    public static int getVolatileInt(byte[] array, int offset) {
        return (int) Fallback.INT.get(array, offset);
    }

    public static long getVolatileLong(byte[] array, int offset) {
        return Fallback.LONG.get(array, offset);
    }

    public static short getVolatileShort(byte[] array, int offset) {
        return (short) Fallback.SHORT.get(array, offset);
    }

    /**
     * Whether this implementation is lock-free.
     *
     * @return false because every operation uses a striped lock
     */
    public static boolean isLockFree() {
        return false;
    }

    /**
     * The monitor guarding a data block on the fallback path.
     *
     * @param array
     *            the backing array
     * @return the lock for that array
     */
    private static Object lockFor(byte[] array) {
        return LOCKS[System.identityHashCode(array) & (LOCK_COUNT - 1)];
    }

    private static int readInt(byte[] array, int offset) {
        return ByteArrayAccess.read32(array, offset);
    }

    private static long readLong(byte[] array, int offset) {
        int length = array.length;
        if (offset < 0 || offset > length - 8) {
            throw new IndexOutOfBoundsException();
        }
        return (readInt(array, offset) & 0xFFFFFFFFL) | ((long) readInt(array, offset + 4) << 32);
    }

    private static short readShort(byte[] array, int offset) {
        return (short) ByteArrayAccess.read16(array, offset);
    }

    public static void setVolatileByte(byte[] array, int offset, byte value) {
        Fallback.BYTE.set(array, offset, value);
    }

    public static void setVolatileInt(byte[] array, int offset, int value) {
        Fallback.INT.set(array, offset, value);
    }

    public static void setVolatileLong(byte[] array, int offset, long value) {
        Fallback.LONG.set(array, offset, value);
    }

    public static void setVolatileShort(byte[] array, int offset, short value) {
        Fallback.SHORT.set(array, offset, value);
    }

    private static void writeInt(byte[] array, int offset, int value) {
        ByteArrayAccess.write32(array, offset, value);
    }

    private static void writeLong(byte[] array, int offset, long value) {
        int length = array.length;
        if (offset < 0 || offset > length - 8) {
            throw new IndexOutOfBoundsException();
        }
        writeInt(array, offset, (int) value);
        writeInt(array, offset + 4, (int) (value >>> 32));
    }

    private static void writeShort(byte[] array, int offset, short value) {
        ByteArrayAccess.write16(array, offset, value);
    }

    /**
     * The lock-based implementations, shared by the public methods and package-private tests. Every operation takes the
     * backing array's striped lock itself.
     */
    enum Fallback {
        BYTE,
        INT,
        LONG,
        SHORT;

        long compareAndExchange(byte[] array, int offset, long expected, long replacement) {
            synchronized (lockFor(array)) {
                long current = read(array, offset);
                if (current == expected) {
                    write(array, offset, replacement);
                }
                return current;
            }
        }

        long get(byte[] array, int offset) {
            synchronized (lockFor(array)) {
                return read(array, offset);
            }
        }

        private long read(byte[] array, int offset) {
            return switch (this) {
                case BYTE -> array[offset];
                case SHORT -> readShort(array, offset);
                case INT -> readInt(array, offset);
                case LONG -> readLong(array, offset);
            };
        }

        void set(byte[] array, int offset, long value) {
            synchronized (lockFor(array)) {
                write(array, offset, value);
            }
        }

        long update(byte[] array, int offset, Update operation, long operand) {
            synchronized (lockFor(array)) {
                long current = read(array, offset);
                write(array, offset, operation.apply(current, operand));
                return current;
            }
        }

        private void write(byte[] array, int offset, long value) {
            switch (this) {
                case BYTE -> array[offset] = (byte) value;
                case SHORT -> writeShort(array, offset, (short) value);
                case INT -> writeInt(array, offset, (int) value);
                case LONG -> writeLong(array, offset, value);
            }
        }
    }

    enum Update {
        ADD,
        AND,
        OR,
        SET,
        XOR;

        long apply(long current, long operand) {
            return switch (this) {
                case ADD -> current + operand;
                case AND -> current & operand;
                case OR -> current | operand;
                case XOR -> current ^ operand;
                case SET -> operand;
            };
        }
    }
}
