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

import com.caoccao.qjs4j.compilation.compiler.BytecodeEmitter;
import com.caoccao.qjs4j.vm.Opcode;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ByteArrayAccessTest {
    @Test
    public void testInvalidRangesDoNotPartiallyWrite() {
        for (int length = 0; length <= 8; length++) {
            byte[] bytes = new byte[length];
            Arrays.fill(bytes, (byte) 0x55);
            byte[] original = bytes.clone();
            for (int offset : new int[]{Integer.MIN_VALUE, -1, 0, 1, length - 3, length - 1, length,
                    Integer.MAX_VALUE}) {
                if (offset < 0 || offset > length - 2) {
                    assertThatThrownBy(() -> ByteArrayAccess.read16(bytes, offset))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    assertThatThrownBy(() -> ByteArrayAccess.write16(bytes, offset, 0x1234))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    assertThat(bytes).isEqualTo(original);
                }
                if (offset < 0 || offset > length - 4) {
                    assertThatThrownBy(() -> ByteArrayAccess.read32(bytes, offset))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    assertThatThrownBy(() -> ByteArrayAccess.write32(bytes, offset, 0x12345678))
                            .isInstanceOf(IndexOutOfBoundsException.class);
                    assertThat(bytes).isEqualTo(original);
                }
            }
        }
    }

    @Test
    public void testNullArraysAreRejected() {
        assertThatThrownBy(() -> ByteArrayAccess.read16(null, 0)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ByteArrayAccess.read32(null, 0)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ByteArrayAccess.write16(null, 0, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ByteArrayAccess.write32(null, 0, 1)).isInstanceOf(NullPointerException.class);
    }

    @Test
    public void testOperandsAreLittleEndianAtAnyOffset() {
        byte[] bytes = new byte[7];
        ByteArrayAccess.write32(bytes, 1, 0x01020304);
        ByteArrayAccess.write16(bytes, 5, 0xFFFE);
        assertThat(bytes).containsExactly(0, 4, 3, 2, 1, 0xFE - 256, 0xFF - 256);
        assertThat(ByteArrayAccess.read32(bytes, 1)).isEqualTo(0x01020304);
        assertThat(ByteArrayAccess.read16(bytes, 5)).isEqualTo(0xFFFE);
        ByteArrayAccess.write32(bytes, 3, -2);
        assertThat(ByteArrayAccess.read32(bytes, 3)).isEqualTo(-2);
        assertThat(ByteArrayAccess.read16(bytes, 3)).isEqualTo(0xFFFE);
        ByteArrayAccess.write16(bytes, 0, 0x1234ABCD);
        assertThat(ByteArrayAccess.read16(bytes, 0)).isEqualTo(0xABCD);
    }

    @Test
    public void testVmAndRegExpBytecodeShareTheOrder() {
        BytecodeEmitter emitter = new BytecodeEmitter();
        emitter.emitOpcode(Opcode.PUSH_I32);
        emitter.emitU32(0x01020304);
        byte[] code = emitter.build(0).getInstructions();
        assertThat(code[1]).isEqualTo((byte) 4);
        assertThat(code[4]).isEqualTo((byte) 1);
        DynamicBuffer buffer = new DynamicBuffer();
        buffer.appendU32(0x01020304);
        assertThat(buffer.toByteArray()).containsExactly(4, 3, 2, 1);
    }
}
