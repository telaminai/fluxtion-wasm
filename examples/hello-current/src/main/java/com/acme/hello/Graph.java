/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
import com.telamin.fluxtion.builder.compile.config.FluxtionCompilerConfig;
import com.telamin.fluxtion.builder.compile.config.FluxtionGraphBuilder;
import com.telamin.fluxtion.builder.generation.config.EventProcessorConfig;
import com.telamin.fluxtion.runtime.audit.EventLogControlEvent.LogLevel;
import com.telamin.fluxtion.runtime.output.SinkPublisher;
public class Graph implements FluxtionGraphBuilder {
    @Override public void buildGraph(EventProcessorConfig cfg) {
        var state=cfg.addNode(new TradeState(),"trade");
        cfg.addNode(new TradeDecoder(),"decoder");
        var sink=cfg.addNode(new SinkPublisher<String>("trades"));
        cfg.addNode(new TradeSummary(state,sink),"summary");
        cfg.addEventAudit(LogLevel.TRACE);
    }
    @Override public void configureGeneration(FluxtionCompilerConfig cfg) {
        cfg.packageName("com.acme.hello.generated").className("HelloProcessor")
            .compileSource(false).generateWasmHost(false);
    }
}
