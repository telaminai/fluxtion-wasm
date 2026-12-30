/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
import com.acme.hello.generated.HelloProcessor;
import com.telamin.fluxtion.runtime.service.Service;
import com.telamin.fluxtion.wasm.bootstrap.JsonBridgeHost;
import org.teavm.jso.JSExport;

public class CompareHost {
    private final JsonBridgeHost bridge;
    @JSExport public CompareHost() {
        var processor = new HelloProcessor();
        processor.init();
        // Fix application time so the comparison can include complete audit text.
        processor.setClockStrategy(() -> 0L);
        bridge = new JsonBridgeHost(processor);
        LabelService labels = (symbol, qty) -> {
            Calls.add("service");
            return "{\"symbol\":" + quote(symbol) + ",\"qty\":" + qty + "}";
        };
        processor.registerService(new Service<>(labels, LabelService.class));
        bridge.addSink("trades");
        bridge.setLogLevel("TRACE");
        bridge.drainAudit();
    }
    @JSExport public String step(String json) {
        Calls.clear();
        String failure = null;
        try { bridge.onEventJson(json); }
        catch (RuntimeException e) { failure=e.getClass().getSimpleName()+": "+e.getMessage(); }
        String sink=bridge.lastSink("trades");
        return "{\"sink\":"+(sink==null?"null":sink)+",\"calls\":"+quote(Calls.read())
            +",\"audit\":"+quote(bridge.drainAudit())+",\"error\":"+(failure==null?"null":quote(failure))+"}";
    }
    private static String quote(String s) {
        return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";
    }
}
