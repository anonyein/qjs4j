/*
 * Copyright (c) 2025-2026. caoccao.com Sam Cao
 * Licensed under the Apache License, Version 2.0.
 */
package com.caoccao.qjs4j.androidsmoke;

import com.caoccao.qjs4j.core.IJSModuleLoader;
import com.caoccao.qjs4j.core.JSContext;
import com.caoccao.qjs4j.core.JSRuntime;
import com.caoccao.qjs4j.core.JSRuntimeOptions;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class SmokeChecks {
    private SmokeChecks() {
    }

    public static void run() {
        boolean[] hooks = new boolean[2];
        IJSModuleLoader loader = new IJSModuleLoader() {
            @Override
            public byte[] load(String key) throws IOException {
                if (!"/smoke/dep.mjs".equals(key)) {
                    throw new IOException("Unexpected module: " + key);
                }
                hooks[1] = true;
                return "export const answer = 42;".getBytes(StandardCharsets.UTF_8);
            }

            @Override
            public String resolve(String specifier, String referrer) {
                hooks[0] = true;
                return "./dep.mjs".equals(specifier) ? "/smoke/dep.mjs" : null;
            }
        };
        JSRuntimeOptions options = new JSRuntimeOptions().setTemporalEnabled(true).setModuleLoader(loader);
        try (JSRuntime runtime = new JSRuntime(options); JSContext context = runtime.createContext()) {
            String result = context
                    .eval("""
                                (() => {
                                    function check(value, label) {
                                        if (!value) throw new Error(label);
                                    }
                                    class Counter {
                                        #value = 41;
                                        next() { return ++this.#value; }
                                    }
                                    check(new Counter().next() === 42, 'private fields');
                                    check(/^\\p{Letter}+$/u.test('A\\u03a9\\u4e2d'), 'Unicode regexp');
                                    check('e\\u0301'.normalize('NFC') === '\\u00e9', 'Unicode normalization');
                                    check(JSON.parse(JSON.stringify({answer: 42})).answer === 42, 'JSON');
                                    check((2n ** 64n + 1n).toString() === '18446744073709551617', 'BigInt');
                                    const buffer = new ArrayBuffer(16);
                                    const view = new DataView(buffer);
                                    view.setUint32(0, 0x12345678, true);
                                    check(view.getUint32(0, true) === 0x12345678, 'DataView');
                                    check(new Uint8Array(buffer)[0] === 0x78, 'TypedArray');
                                    view.setFloat64(8, Math.PI, true);
                                    check(view.getFloat64(8, true) === Math.PI, 'DataView float');
                                    const shared = new Int32Array(new SharedArrayBuffer(8));
                                    check(Atomics.store(shared, 0, 3) === 3, 'Atomics.store');
                                    check(Atomics.add(shared, 0, 4) === 3, 'Atomics.add');
                                    check(Atomics.compareExchange(shared, 0, 7, 9) === 7, 'Atomics.compareExchange');
                                    check(Atomics.exchange(shared, 0, 5) === 9, 'Atomics.exchange');
                                    check(Atomics.load(shared, 0) === 5, 'Atomics.load');
                                    check(Atomics.pause() === undefined, 'Atomics.pause');
                                    const key = {};
                                    const weak = new WeakMap([[key, 42]]);
                                    check(weak.get(key) === 42 && weak.has(key), 'WeakMap');
                                    check(new WeakRef(key).deref() === key, 'WeakRef');
                            check(new Intl.NumberFormat('en-US', {useGrouping: false}).format(1234) === '1234', 'Intl');
                            for (const style of ['percent', 'currency']) {
                                const compact = new Intl.NumberFormat('en-US', {
                                    notation: 'compact', style, currency: 'USD'
                                });
                                check(compact.format(1234).includes('K'), 'Intl compact ' + style);
                                for (const value of [NaN, Infinity, -Infinity]) {
                                    check(compact.format(value).length > 0, 'Intl compact special');
                                }
                            }
                                    check(Temporal.PlainDate.from('2024-02-28').add({days: 1}).toString() === '2024-02-29', 'Temporal');
                                    check(Temporal.Instant.from('2024-01-01T00:00:00Z').epochNanoseconds === 1704067200000000000n,
                                        'Temporal.Instant');
                                    return 'PASS';
                                })()
                                """)
                    .toString();
            if (!"PASS".equals(result)) {
                throw new AssertionError("Built-in smoke returned: " + result);
            }
            context.eval("""
                    import { answer } from './dep.mjs';
                    if (answer !== 42) throw new Error('module hook');
                    globalThis.smokeModulePassed = true;
                    """, "/smoke/main.mjs", true);
            context.processMicrotasks();
            if (!hooks[0] || !hooks[1] || !"true".equals(context.eval("globalThis.smokeModulePassed").toString())) {
                throw new AssertionError("Module loader smoke failed");
            }
            context.eval("""
                    globalThis.smokePromiseResult = 'pending';
                    Promise.resolve(41).then(value => value + 1).then(
                        value => { globalThis.smokePromiseResult = String(value); },
                        error => { globalThis.smokePromiseResult = 'rejected: ' + String(error); });
                    """);
            context.processMicrotasks();
            result = context.eval("globalThis.smokePromiseResult").toString();
            if (!"42".equals(result)) {
                throw new AssertionError("Promise smoke returned: " + result);
            }
        }
    }
}
