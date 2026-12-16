/*
 * Copyright (c) 2025-2026. caoccao.com Sam Cao
 * Licensed under the Apache License, Version 2.0.
 */
package com.caoccao.qjs4j.androidsmoke;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;

public final class SmokeActivity extends Activity {
    private Throwable failure;
    private boolean passed;

    public Throwable getFailure() {
        return failure;
    }

    public boolean isPassed() {
        return passed;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView status = new TextView(this);
        setContentView(status);
        try {
            SmokeChecks.run();
            passed = true;
            status.setText("PASS: qjs4j Android smoke");
            Log.i("Qjs4jSmoke", "PASS");
        } catch (Throwable error) {
            // Retain linkage errors as well as script failures for instrumentation assertions.
            failure = error;
            status.setText("FAIL: " + Log.getStackTraceString(error));
            Log.e("Qjs4jSmoke", "FAIL", error);
        }
    }
}
