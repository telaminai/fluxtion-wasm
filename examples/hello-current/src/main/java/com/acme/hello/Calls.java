/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
public final class Calls {
    private static final StringBuilder calls = new StringBuilder();
    private Calls() {}
    public static void add(String name) { if (!calls.isEmpty()) calls.append('|'); calls.append(name); }
    public static void clear() { calls.setLength(0); }
    public static String read() { return calls.toString(); }
}
