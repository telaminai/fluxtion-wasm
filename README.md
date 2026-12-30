# fluxtion-wasm

Run a **Fluxtion event processor in WebAssembly** — in a browser or Node with
WebAssembly GC. The generated processor runs locally; other hosts need their
own compatibility check.

> **Status: in development.** A generated processor → TeaVM → WASM-GC is a working
> developer route. The current example checks calls, results, failure cleanup and
> complete audit text against the JVM for one graph. This is not a claim that every
> graph or Java library is compatible. No performance numbers are quoted.

## Layout

| Path | Artifact | What it is |
|---|---|---|
| [`bootstrap/`](bootstrap) | Maven `com.telamin.fluxtion:fluxtion-wasm-bootstrap` | the **Java host layer** compiled into your SEP wasm — the generic JSON bridge (`JsonBridgeHost`, `StringEvent`, `MiniJson`, `SinkListener`) |
| [`runtime/`](runtime) | npm `@telamin/fluxtion-wasm-runtime` | the **JS host lib** — loads the wasm, gives you `onEvent` / `query` / `subscribe` / `bench` |
| [`examples/capabilities/`](examples/capabilities) | — | the **reference app**: a self-proving capability grid + a Live Order Desk, all driven through the bridge |
| [`examples/hello-current/`](examples/hello-current) | — | runtime **1.2.0**, builder **1.1.0**: a signed-out build, browser page and asserting JVM/Node comparison |
| [`docs/`](docs) | — | [getting-started](docs/getting-started.md), the design specs |

The two libs provide the host boundary. Start with
[`hello-current`](examples/hello-current) for current versions and a reproducible
comparison. The capabilities app retains its older runtime/builder 1.0.9 graph.
No publicly accessible full compatibility suite is claimed here.

## Quick start

```bash
# Java side — build the bridge lib + the example (TeaVM compiles to WASM-GC; needs Java 21)
mvn install                       # builds bootstrap and both examples; verify uses Node

# serve the example (http, not file://)
cd examples/capabilities/web && python3 -m http.server 8000   # → http://localhost:8000
```

```js
// JS side — drive any SEP with plain objects
import { createProcessor } from '@telamin/fluxtion-wasm-runtime';

const sep = (await createProcessor('./classes.wasm')).jsonBridge('JsonHost');
sep.track('trades');
sep.onEvent({ type: 'trade', symbol: 'EURUSD', qty: 100 });
sep.query('trades');   // → { symbol: 'EURUSD', qty: 100 }
```

Full walkthrough — prerequisites, the pipeline, a hello-SEP, the bridge API, build
config, deploy targets, honest limits — in **[docs/getting-started.md](docs/getting-started.md)**.

## Requirements

- A **WASM-GC** host. Checked with Node **22.18.0 / 25.9.0** and Chrome **159**;
  other hosts and versions need checking.
- **Java 21**, Maven and Node to build and run the comparisons. Both examples ship
  generated Java, so their unchanged builds need no compiler sign-in.
- Generating a changed graph uses the Fluxtion compiler under your own compiler
  sign-in. Run `mvn com.telamin.fluxtion:fluxtion-maven-plugin:1.3.5:login` and approve
  in your browser. See [compiler sign-in](https://github.com/telaminai/fluxtion#cloud-generation-and-your-compiler-sign-in).
  Running an already generated processor needs no compiler sign-in.

## License

Apache-2.0.
