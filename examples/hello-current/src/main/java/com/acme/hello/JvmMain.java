/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
public class JvmMain {
    public static void main(String[] events) {
        var host=new CompareHost();
        for(String event:events) System.out.println("RESULT "+host.step(event));
    }
}
