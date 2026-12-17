# Default exploration budget and concrete result display

The CLI starts the default exploration budget of **120,000 ms** after parsing, lowering and CFG preparation. The facade continues to honor each caller's explicit deadline. Query limit remains 5,000 ms, path limit100 and all source-pinned loop/heap/input policies remain unchanged.

When exploration reaches its deadline, the existing prefix-negation implementation returns its completed tests, queries and bounded evidence with `partial=true`. The CLI seals the report and CFG as usual, records `explorationStopReason=TIME_LIMIT`, and retains process PASS for a successfully finalized partial run. Partial does not mean full coverage or independent oracle approval.

An admitted test receives a separate 60,000 ms allowance to materialize, compile and verify original/instrumented replay. Each compiler/JVM process retains its existing 15,000 ms cap. This prevents exploration exhaustion from being reported as a compiler timeout. A genuine compiler error, process timeout, replay mismatch or cancellation still fails. An active verification can finish after the exploration deadline; 120 seconds is not an exact end-to-end response SLA. Frontend CLI watchdog is240 seconds, whole build/report workflow watchdog480 seconds.

`producer-config.json` and `run-status.json` declare `budgetPolicy=EXPLORATION_120S_REPLAY_60S_V1`. The producer checker separately accepts historical60s bundles without that policy; a120s bundle must include the precise policy and60s replay allowance, and its report budget must agree. Saved evidence is never rewritten.

The producer emits `input-parameters.json` in declaration order with binding IDs, names and types. The frontend maps those IDs to the immutable `pre-input-graph.json`; it renders actual String UTF-16 content, primitive/char/boolean/long values, null, arrays and supported wrappers. Predicted results use `expected-post-graph.json`. Identity stays in parameter metadata. Missing reference contents are shown as unavailable, never as a numeric reference ID. Rendering existing List graph data does not add List development or change its tests. These displays are descriptive notation, not exported runnable Java expressions.

CFG supports cursor-anchored trackpad pinch via Chromium ctrl-wheel and Safari gesture events, bounded10%–400% zoom, ordinary scroll/pan, +/- buttons and Fit. Native trackpad behavior depends on the browser delivering those events; event controls and browser button behavior are validated separately.
