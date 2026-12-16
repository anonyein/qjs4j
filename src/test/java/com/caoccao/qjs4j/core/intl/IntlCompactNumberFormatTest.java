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

package com.caoccao.qjs4j.core.intl;

import com.caoccao.qjs4j.core.JSContext;
import com.caoccao.qjs4j.core.JSRuntime;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

public class IntlCompactNumberFormatTest {
    @Test
    public void testAdapterDelegatesCompactFormattingAndParsing() {
        NumberFormat delegate = NumberFormat.getCompactNumberInstance(Locale.US, NumberFormat.Style.SHORT);
        NumberFormat adapter = new IntlCompactNumberFormat.Adapter(delegate);
        adapter.setGroupingUsed(false);
        adapter.setMinimumIntegerDigits(2);
        adapter.setMinimumFractionDigits(1);
        adapter.setMaximumFractionDigits(2);
        assertThat(delegate.isGroupingUsed()).isFalse();
        assertThat(delegate.getMinimumIntegerDigits()).isEqualTo(2);
        assertThat(delegate.getMinimumFractionDigits()).isEqualTo(1);
        assertThat(delegate.getMaximumFractionDigits()).isEqualTo(2);
        assertThat(adapter.format(1234.0)).isEqualTo("01.23K");
        assertThat(adapter.format(12000L)).isEqualTo("12.0K");
        assertThat(adapter.format(new BigDecimal("1234"))).isEqualTo(delegate.format(new BigDecimal("1234")));
        assertThat(adapter.format(Double.NaN)).isEqualTo(delegate.format(Double.NaN));
        assertThat(adapter.format(Double.POSITIVE_INFINITY)).isEqualTo(delegate.format(Double.POSITIVE_INFINITY));
        assertThat(adapter.format(Double.NEGATIVE_INFINITY)).isEqualTo(delegate.format(Double.NEGATIVE_INFINITY));
        ParsePosition position = new ParsePosition(0);
        assertThat(adapter.parse("12K rest", position).longValue()).isEqualTo(12000L);
        assertThat(position.getIndex()).isEqualTo(3);
        position = new ParsePosition(0);
        assertThat(adapter.parse("invalid", position)).isNull();
        assertThat(position.getErrorIndex()).isZero();
        adapter.setGroupingUsed(true);
        adapter.setMinimumIntegerDigits(1);
        adapter.setMinimumFractionDigits(0);
        adapter.setMaximumFractionDigits(0);
        assertThat(delegate.isGroupingUsed()).isTrue();
        assertThat(adapter.format(1234.0)).isEqualTo("1K");
    }

    @Test
    public void testDesktopFactoryPreservesNativeFormatter() {
        for (Locale locale : new Locale[]{Locale.US, Locale.GERMANY, Locale.JAPAN}) {
            for (boolean longDisplay : new boolean[]{false, true}) {
                NumberFormat expected = NumberFormat.getCompactNumberInstance(locale,
                        longDisplay ? NumberFormat.Style.LONG : NumberFormat.Style.SHORT);
                NumberFormat actual = IntlCompactNumberFormat.create(locale, longDisplay);
                assertThat(actual.getClass()).isEqualTo(expected.getClass());
                for (double value : new double[]{1234.5, -12000, Double.NaN, Double.POSITIVE_INFINITY,
                        Double.NEGATIVE_INFINITY}) {
                    assertThat(actual.format(value)).isEqualTo(expected.format(value));
                }
            }
        }
    }

    @Test
    public void testIntlCompactNonDecimalPaths() {
        try (JSRuntime runtime = new JSRuntime(); JSContext context = runtime.createContext()) {
            assertThat(context.eval("""
                    ['percent', 'currency'].map(style => {
                      const nf = new Intl.NumberFormat('en-US', {
                        notation: 'compact', style, currency: 'USD',
                        minimumFractionDigits: 1, maximumFractionDigits: 2
                      });
                      return [nf.format(1234), nf.format(NaN), nf.format(Infinity), nf.format(-Infinity)].join('|');
                    }).join(';')
                    """).toString()).isEqualTo("1.2K|NaN|\u221E|-\u221E;1.2K|NaN|\u221E|-\u221E");
            assertThat(context.eval("""
                    const nf = new Intl.NumberFormat('en-US', { notation: 'compact' });
                    [nf.format(1234), nf.format(NaN), nf.format(Infinity)].join('|')
                    """).toString()).isEqualTo("1.2K|NaN|\u221E");
        }
    }
}
