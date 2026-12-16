/*
 * Copyright (c) 2025-2026. caoccao.com Sam Cao
 * Licensed under the Apache License, Version 2.0.
 */
package com.caoccao.qjs4j.androidsmoke;

import android.content.Intent;
import android.test.InstrumentationTestCase;

@SuppressWarnings("deprecation")
public final class SmokeInstrumentationTest extends InstrumentationTestCase {
    public void testStartupRunsAllChecksWithoutLinkageErrors() {
        Intent intent = new Intent(getInstrumentation().getTargetContext(), SmokeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        SmokeActivity activity = (SmokeActivity) getInstrumentation().startActivitySync(intent);
        try {
            getInstrumentation().waitForIdleSync();
            Throwable failure = activity.getFailure();
            if (failure != null) {
                throw new AssertionError("Android smoke failed on API " + android.os.Build.VERSION.SDK_INT, failure);
            }
            assertTrue("All engine smoke checks must complete", activity.isPassed());
        } finally {
            getInstrumentation().runOnMainSync(activity::finish);
        }
    }
}
