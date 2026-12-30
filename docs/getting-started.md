# Getting started — a Fluxtion event processor in WebAssembly

Run a Fluxtion SEP (Static Event Processor) in a browser or Node with WebAssembly
GC. This guide explains the developer pipeline and its JavaScript boundary.
Other hosts and Java dependencies need their own compatibility checks.

> **Status: in development.** Start with [hello-current](../examples/hello-current):
> runtime 1.2.0, builder 1.1.0, a committed processor, a browser page and a comparison
> that asserts six results on JVM and Node, including complete audit text. This is
> one graph, not a guarantee for all graphs. This guide describes a developer build,
> not a hosted one-click compilation service.

---

## 1. The two helper libs

You write a Fluxtion graph and a tiny host shell; two libs do the rest:

| Lib | Side | What it gives you |
|---|---|---|
| **`fluxtion-wasm-bootstrap`** (Maven, Apache-2.0) | Java | the generic JSON bridge compiled *into* your SEP wasm — `JsonBridgeHost`, `StringEvent`, `MiniJson`, `SinkListener` |
| **`@telamin/fluxtion-wasm-runtime`** (npm) | JS | loads the wasm and hands you a `JsonBridge` — `onEvent`/`query`/`subscribe`/`signal`/`audit` |

The **reference implementation** of everything here is
[`fluxtion-wasm-capabilities`](../examples/capabilities) — a self-proving capability
grid + a Live Order Desk app. Read its source alongside this guide.

---

## 2. Prerequisites

- **Java 21** (TeaVM 0.14.1 requires it) — e.g. `sdk install java 21.0.5-tem`.
- The examples include generated Java, so unchanged builds need **no compiler
  sign-in**. For a changed graph, generation uses the hosted Fluxtion compiler under
  your own compiler sign-in. Run
  `mvn com.telamin.fluxtion:fluxtion-maven-plugin:1.3.5:login` and approve in your
  browser. See [current compiler sign-in](https://github.com/telaminai/fluxtion#cloud-generation-and-your-compiler-sign-in).
  The published builder does not include a local generator. Running the generated
  processor needs no compiler sign-in.
- **TeaVM 0.14.1** (`targetType=WEBASSEMBLY_GC`) — a Maven plugin, no install.
- A Node version or browser with **WebAssembly GC**. Checked with Node **22.18.0 /
  25.9.0** and Chrome **159**; Node 20 and other hosts were not checked.

---

## 3. The pipeline

```
  your DSL / nodes
        │  generate (compiler sign-in; unchanged examples already include this output)
        ▼
  YourProcessor.java  (the SEP — plain Java, no runtime reflection)
        │  + a JsonHost @JSExport shell (over fluxtion-wasm-bootstrap)
        ▼
  TeaVM compile  (targetType=WEBASSEMBLY_GC, + copy-webassembly-gc-runtime)
        ▼
  classes.wasm + classes.wasm-runtime.js   → copy into web/
        │  load with @telamin/fluxtion-wasm-runtime
        ▼
  const sep = (await createProcessor('./classes.wasm')).jsonBridge('JsonHost');
  sep.onEvent({ type:'trade', ... });   sep.query('positions');
```

Two one-time costs: **generation** (a generator call) and **TeaVM compile** (seconds of
JVM). Everything after is synchronous, on-device dispatch.

---

## 4. Hello SEP — the minimal end-to-end

**a. A decoder node + a sink (the graph).** The decoder is the only thing that knows
the wire format; it re-injects a typed event so the rest of the graph stays typed.

```java
public record Trade(String symbol, int qty) {}

public class TradeDecoder {                                  // edge: knows JSON
    @Inject @NoTriggerReference public EventDispatcher dispatcher;
    @OnEventHandler(filterString = "trade")
    public boolean onTrade(StringEvent e) {                  // StringEvent from the bootstrap lib
        dispatcher.processReentrantEvent(
            new Trade(MiniJson.string(e.payload(), "symbol"),
                      MiniJson.intField(e.payload(), "qty", 0)));
        return false;
    }
}

// a typed flow → a named sink the JS side reads
DataFlowBuilder.subscribe(Trade.class)
        .map(t -> "{\"symbol\":\"" + t.symbol() + "\",\"qty\":" + t.qty() + "}")
        .sink("trades");
```

**b. The host shell** (the only per-SEP `@JSExport`; copy-paste — see the bootstrap
`package-info` for the full template):

```java
@JSExportClasses({ JsonHost.class })
public class ExportMain { public static void main(String[] a) {} }

public class JsonHost {
    private final JsonBridgeHost bridge;
    @JSExport public JsonHost() { bridge = new JsonBridgeHost(initSep()); }
    private static DataFlow initSep() { var p = new YourProcessor(); p.init(); return p; }
    @JSExport public void onEventJson(String j) { bridge.onEventJson(j); }
    @JSExport public void addSink(String id)    { bridge.addSink(id); }
    @JSExport public String lastSink(String id) { return bridge.lastSink(id); }
    @JSExport public void subscribe(String id, SinkListener cb) { bridge.subscribe(id, cb); }
    // + onEvent / getStreamed / signal / drainAudit / setLogLevel
}
```

**c. Drive it from JS:**

```js
import { createProcessor } from '@telamin/fluxtion-wasm-runtime';

const sep = (await createProcessor('./classes.wasm')).jsonBridge('JsonHost');
sep.track('trades');
sep.onEvent({ type: 'trade', symbol: 'EURUSD', qty: 100 });
console.log(sep.query('trades'));   // → { symbol: 'EURUSD', qty: 100 }
```

That's the whole shape: **JSON object in → typed graph → object out.** No bespoke
`@JSExport` per event; the `type` field routes to the matching decoder.

---

## 5. The bridge API (`proc.jsonBridge('JsonHost')`)

| Method | Purpose |
|---|---|
| `onEvent(obj \| json)` | dispatch an event; its `type` routes it to a graph decoder |
| `send(type, payload)` | explicit `(type, payload)` ingress (no JSON parse) |
| `track(id)` / `query(id)` | **pull** the latest value at a named sink (JSON-parsed when JSON) |
| `subscribe(id, cb)` | **push** every sink value to a callback — drive a DOM element |
| `get(id)` | read a flow node's current value by its `.id(...)` tag |
| `signal(name, value)` | publish a named signal |
| `audit()` / `setLogLevel(level)` | drain the audit trail / retune verbosity at runtime |
| `host` | the raw exported host, for app-specific service wiring |

**Services** (a node calls back into JS, or a host→graph typed call): `@ExportService`
(typed handle), `@ServiceRegistered` + a TeaVM `ReflectionSupplier`, a JS-backed
`@JSFunctor`, or callback-via-event. The capabilities grid demonstrates each.

---

## 6. Build config (the pom)

```xml
<dependencies>
  <dependency> fluxtion-runtime          </dependency>   <!-- the SEP runtime -->
  <dependency> fluxtion-wasm-bootstrap    </dependency>   <!-- the bridge, compiled into the wasm -->
  <dependency> teavm-classlib (provided)  </dependency>
  <dependency> teavm-jso      (provided)  </dependency>   <!-- @JSExport / @JSFunctor -->
</dependencies>
```

TeaVM plugin, two goals: `compile` (`targetType=WEBASSEMBLY_GC`, `mainClass=ExportMain`)
and **`copy-webassembly-gc-runtime`** (emits `classes.wasm-runtime.js` — the `compile`
goal does *not*). Then a resources copy of `classes.wasm*` into `web/`. The capabilities
[`pom.xml`](../examples/capabilities/pom.xml) is the older working reference.
For current versions use [hello-current/pom.xml](../examples/hello-current/pom.xml).
Its normal build compiles the committed processor; its optional `regenerate`
profile invokes the compiler after graph changes and needs compiler sign-in.

Serve `web/` over **http** (not `file://`): `cd web && python3 -m http.server 8000`.

---

## 7. Deploy targets

Node and Chrome are the tested hosts listed above. Web workers and particular
edge services need their own checks for WASM-GC and host integration. See
[`deployment-targets.md`](deployment-targets.md) for the design discussion;
it is not a compatibility matrix. Module loading determines whether the actual
host can run it; the runtime's preliminary feature check only detects WebAssembly.

---

## 8. Honest limits

- **Changed graphs need generation** and your compiler sign-in. Unchanged examples
  build from their committed generated Java without it.
- **`@ServiceRegistered` is reflective** — it needs a TeaVM `ReflectionSupplier` (the
  WASM twin of GraalVM `reflect-config`, which the generator already emits for
  native-image). In the current example, omitting the metadata caused a null-pointer
  trap. Adapt the supplier's class names and method descriptors to your graph.
- **Single-threaded** — no ForkJoin / parallel triggers (WASM has no equivalent).
- **WASM-GC only** — use a compatible host; the checked versions are listed above.
- **Not benchmarked** — we quote no performance numbers. Use the runtime's `bench()` to
  produce honest, on-device throughput for *your* SEP on *your* device.

---

## 9. Next

- Read [`fluxtion-wasm-capabilities`](../examples/capabilities) — the runnable
  capability grid + Live Order Desk, with "How it's built" source tabs.
- The bridge internals + API stability: [`fluxtion-wasm-bootstrap`](../bootstrap).
- The JS host lib: [`@telamin/fluxtion-wasm-runtime`](../runtime).
- Design + boundary contract: [`fluxtion-wasm-runtime-spec.md`](fluxtion-wasm-runtime-spec.md),
  [`fluxtion-wasm-productization-spec.md`](fluxtion-wasm-productization-spec.md).
