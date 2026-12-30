# Hello: current Fluxtion on JVM and WebAssembly

A small Java graph, with its generated processor included. The ordinary build
needs **no compiler sign-in** and makes no compiler request. Use Java 21, Maven,
Node with WebAssembly GC, Python 3 and a browser with WebAssembly GC.

From a new directory, four commands:

```sh
git clone https://github.com/telaminai/fluxtion-wasm.git
cd fluxtion-wasm
mvn -pl examples/hello-current -am verify
python3 -m http.server 8000 --bind 127.0.0.1 --directory examples/hello-current/web
```

Open **http://127.0.0.1:8000**. Send a trade or choose **Run all six examples**.
Each result shows the sink, the complete call order and an expandable audit.
Repeating a trade skips the trigger and service; changing it runs both.
Quantity **13** deliberately throws: failure cleanup runs, the previous sink
value stays, and the next event succeeds. The decoder queues a typed Trade, so
a normal JSON input completes two events, each with normal cleanup.

`mvn verify` also runs [test/compare.mjs](test/compare.mjs). It asserts six explicit
[expected results](web/cases.json) on JVM and Node, then compares the complete
results and raw audit text. A mismatch fails the build. The application clock
is fixed and setup audit is drained; no audit fields are removed. Raw results
are saved in `target/jvm-results.json` and `target/wasm-results.json`.
Only Node's built-in modules are used; no npm install or browser automation is
needed for this comparison.

**Versions checked:** runtime **1.2.0**, builder/compiler **1.1.0**, TeaVM
**0.14.1**, Java **21**, Node **22.18.0 / 25.9.0**, Chrome **159** (30 December
2026). This is one graph, not compatibility evidence for every graph or host.

**The source:** [Graph.java](src/main/java/com/acme/hello/Graph.java) declares the
graph; [HelloProcessor.java](src/main/java/com/acme/hello/generated/HelloProcessor.java)
is its generated Java. [CompareHost.java](src/main/java/com/acme/hello/CompareHost.java)
initializes it, registers a service and turns on TRACE audit.
[ServiceReflection.java](src/main/java/com/acme/hello/ServiceReflection.java) and
its [SPI entry](src/main/resources/META-INF/services/org.teavm.classlib.ReflectionSupplier)
retain the service methods TeaVM must make reflectable. Adapt these descriptors
when changing service types.

**Changing the graph:** the default build deliberately compiles the committed
processor. After changing graph wiring, regenerate it with the optional
`regenerate` Maven profile and your compiler sign-in, then rebuild normally.
[Current compiler instructions](https://github.com/telaminai/fluxtion#cloud-generation-and-your-compiler-sign-in)
explain sign-in; [the developer guide](../../docs/getting-started.md) explains the
Java/TeaVM boundary. Generation is a separate step from running the module.

**What stays with the host:** threads, file/network I/O, feeds and external
services. Reflection needs explicit metadata; arbitrary JVM libraries may not
compile. Test your own graph and target. No performance claim is made.

Example code: [Apache-2.0](../../LICENSE). Dependencies retain their own licences.
