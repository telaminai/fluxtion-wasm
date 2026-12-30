/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
import com.telamin.fluxtion.runtime.annotations.OnTrigger;
import com.telamin.fluxtion.runtime.annotations.AfterEvent;
import com.telamin.fluxtion.runtime.annotations.AfterFailedEvent;
import com.telamin.fluxtion.runtime.annotations.NoTriggerReference;
import com.telamin.fluxtion.runtime.annotations.builder.AssignToField;
import com.telamin.fluxtion.runtime.annotations.runtime.ServiceRegistered;
import com.telamin.fluxtion.runtime.output.SinkPublisher;
public class TradeSummary {
    public final TradeState state;
    @NoTriggerReference public final SinkPublisher<String> sink;
    public transient LabelService service;
    public TradeSummary(@AssignToField("state") TradeState state, @AssignToField("sink") SinkPublisher<String> sink) { this.state=state; this.sink=sink; }
    @ServiceRegistered public void service(LabelService service) { this.service=service; }
    @OnTrigger public boolean publish() {
        Calls.add("trigger");
        if (state.qty == 13) throw new IllegalStateException("deliberate trade failure");
        sink.publish(service.json(state.symbol,state.qty));
        return true;
    }
    @AfterEvent public void cleanup() { Calls.add("cleanup"); }
    @AfterFailedEvent public void failedCleanup() { Calls.add("failure-cleanup"); }
}
