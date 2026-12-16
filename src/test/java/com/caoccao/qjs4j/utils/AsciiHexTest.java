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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class AsciiHexTest {
    @Test
    public void testParseHexDecodesEveryByteInBothCases() {
        String digits = "0123456789abcdef";
        StringBuilder lowerCase = new StringBuilder(512);
        StringBuilder upperCase = new StringBuilder(512);
        byte[] expected = new byte[256];
        for (int i = 0; i < expected.length; i++) {
            char high = digits.charAt(i >>> 4);
            char low = digits.charAt(i & 15);
            lowerCase.append(high).append(low);
            upperCase.append(Character.toUpperCase(high)).append(Character.toUpperCase(low));
            expected[i] = (byte) i;
        }
        assertThat(AsciiHex.parseHex(lowerCase.toString())).isEqualTo(expected);
        assertThat(AsciiHex.parseHex(upperCase.toString())).isEqualTo(expected);
        assertThat(AsciiHex.parseHex("aB09fF")).containsExactly((byte) 0xAB, (byte) 9, (byte) 0xFF);
        assertThat(AsciiHex.parseHex("")).isEmpty();
    }

    @Test
    public void testParseHexRejectsMalformedInput() {
        for (String text : new String[]{"0", "abc", "0g", "g0", " 0", "0\n", "\uFF100", "0\uFF21"}) {
            assertThatThrownBy(() -> AsciiHex.parseHex(text)).as(text).isInstanceOf(IllegalArgumentException.class);
        }
        assertThatThrownBy(() -> AsciiHex.parseHex(null)).isInstanceOf(NullPointerException.class);
    }
}
