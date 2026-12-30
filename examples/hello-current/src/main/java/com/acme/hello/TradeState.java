/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;
import com.telamin.fluxtion.runtime.annotations.OnEventHandler;
public class TradeState {
    public transient String symbol = "";
    public transient int qty;
    @OnEventHandler public boolean onTrade(Trade trade) {
        Calls.add("trade");
        boolean changed = !symbol.equals(trade.symbol()) || qty != trade.qty();
        symbol = trade.symbol(); qty = trade.qty();
        return changed;
    }
}
