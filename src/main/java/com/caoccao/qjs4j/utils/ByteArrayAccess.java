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
 * Unaligned 16- and 32-bit values in a byte array, little-endian: the operands of VM and RegExp bytecode, and the
 * elements {@code Atomics} reads and writes in an array buffer. One order for every internal format, the one QuickJS's
 * bytecode has on the hosts it runs on, so an operand reads the same whichever format it is in.
 */
public final class ByteArrayAccess {
    private ByteArrayAccess() {
    }

    private static void checkBounds(byte[] bytes, int offset, int width) {
        int length = bytes.length;
        if (offset < 0 || offset > length - width) {
            throw new IndexOutOfBoundsException();
        }
    }

    /**
     * Read an unsigned 16-bit value.
     *
     * @param bytes
     *            the bytes
     * @param offset
     *            the offset of its first byte
     * @return the value, from 0 to 65535
     */
    public static int read16(byte[] bytes, int offset) {
        checkBounds(bytes, offset, 2);
        return (bytes[offset] & 0xFF) | ((bytes[offset + 1] & 0xFF) << 8);
    }

    /**
     * Read a 32-bit value.
     *
     * @param bytes
     *            the bytes
     * @param offset
     *            the offset of its first byte
     * @return the value
     */
    public static int read32(byte[] bytes, int offset) {
        checkBounds(bytes, offset, 4);
        return (bytes[offset] & 0xFF) | ((bytes[offset + 1] & 0xFF) << 8) | ((bytes[offset + 2] & 0xFF) << 16)
                | (bytes[offset + 3] << 24);
    }

    /**
     * Write the low 16 bits of a value.
     *
     * @param bytes
     *            the bytes
     * @param offset
     *            the offset of its first byte
     * @param value
     *            the value
     */
    public static void write16(byte[] bytes, int offset, int value) {
        checkBounds(bytes, offset, 2);
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >>> 8);
    }

    /**
     * Write a 32-bit value.
     *
     * @param bytes
     *            the bytes
     * @param offset
     *            the offset of its first byte
     * @param value
     *            the value
     */
    public static void write32(byte[] bytes, int offset, int value) {
        checkBounds(bytes, offset, 4);
        bytes[offset] = (byte) value;
        bytes[offset + 1] = (byte) (value >>> 8);
        bytes[offset + 2] = (byte) (value >>> 16);
        bytes[offset + 3] = (byte) (value >>> 24);
    }
}
