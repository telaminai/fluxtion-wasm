/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
import com.telamin.fluxtion.runtime.annotations.OnEventHandler;
import com.telamin.fluxtion.runtime.annotations.NoTriggerReference;
import com.telamin.fluxtion.runtime.annotations.builder.Inject;
import com.telamin.fluxtion.runtime.callback.EventDispatcher;
import com.telamin.fluxtion.wasm.bootstrap.MiniJson;
import com.telamin.fluxtion.wasm.bootstrap.StringEvent;
public class TradeDecoder {
    @Inject @NoTriggerReference public EventDispatcher dispatcher;
    @OnEventHandler(filterString="trade")
    public boolean onTrade(StringEvent event) {
        Calls.add("decode");
        dispatcher.processReentrantEvent(new Trade(MiniJson.string(event.payload(), "symbol"), MiniJson.intField(event.payload(), "qty", 0)));
        return false;
    }
}
