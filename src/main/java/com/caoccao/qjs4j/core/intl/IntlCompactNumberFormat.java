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

import java.lang.reflect.InvocationTargetException;
import java.text.FieldPosition;
import java.text.Format;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Locale;

/**
 * Compact formatting without linking desktop-only Java or Android ICU types.
 */
public final class IntlCompactNumberFormat {
    private IntlCompactNumberFormat() {
    }

    public static NumberFormat create(Locale locale, boolean longDisplay) {
        String styleName = longDisplay ? "LONG" : "SHORT";
        try {
            Class<?> styleClass = Class.forName("java.text.NumberFormat$Style");
            Object style = styleClass.getField(styleName).get(null);
            return (NumberFormat) NumberFormat.class.getMethod("getCompactNumberInstance", Locale.class, styleClass)
                    .invoke(null, locale, style);
        } catch (ClassNotFoundException | NoSuchMethodException ignored) {
            // Android 10 exposes compact formatting through ICU instead of java.text.
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create Java compact number formatter", e);
        }
        try {
            Class<?> formatClass = Class.forName("android.icu.text.CompactDecimalFormat");
            Class<?> styleClass = Class.forName("android.icu.text.CompactDecimalFormat$CompactStyle");
            Object style = styleClass.getField(styleName).get(null);
            Format delegate = (Format) formatClass.getMethod("getInstance", Locale.class, styleClass).invoke(null,
                    locale, style);
            return new Adapter(delegate);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create Android ICU compact number formatter", e);
        }
    }

    static final class Adapter extends NumberFormat {
        private final Format delegate;

        Adapter(Format delegate) {
            this.delegate = delegate;
        }

        private void configure(String method, Class<?> parameterType, Object value) {
            try {
                delegate.getClass().getMethod(method, parameterType).invoke(delegate, value);
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof RuntimeException cause) {
                    throw cause;
                }
                throw new IllegalStateException("Cannot configure compact number formatter", e.getCause());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Cannot configure compact number formatter", e);
            }
        }

        @Override
        public StringBuffer format(double number, StringBuffer result, FieldPosition fieldPosition) {
            return delegate.format(number, result, fieldPosition);
        }

        @Override
        public StringBuffer format(long number, StringBuffer result, FieldPosition fieldPosition) {
            return delegate.format(number, result, fieldPosition);
        }

        @Override
        public StringBuffer format(Object number, StringBuffer result, FieldPosition fieldPosition) {
            return delegate.format(number, result, fieldPosition);
        }

        @Override
        public Number parse(String text, ParsePosition position) {
            return (Number) delegate.parseObject(text, position);
        }

        @Override
        public void setGroupingUsed(boolean value) {
            configure("setGroupingUsed", boolean.class, value);
            super.setGroupingUsed(value);
        }

        @Override
        public void setMaximumFractionDigits(int value) {
            configure("setMaximumFractionDigits", int.class, value);
            super.setMaximumFractionDigits(value);
        }

        @Override
        public void setMinimumFractionDigits(int value) {
            configure("setMinimumFractionDigits", int.class, value);
            super.setMinimumFractionDigits(value);
        }

        @Override
        public void setMinimumIntegerDigits(int value) {
            configure("setMinimumIntegerDigits", int.class, value);
            super.setMinimumIntegerDigits(value);
        }
    }
}
