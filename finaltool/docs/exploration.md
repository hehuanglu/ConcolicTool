# Exploration implementations

`ConcolicExplorer` is the compatible Java facade. Its no-argument constructor and omitted CLI/UI selection still choose **`prefix-negation`**. Both built-ins use the same typed interpreter, immutable CFG, input domains, solver adapter, original/instrumented replay and actual execution bounds.

```mermaid
flowchart TD
    UI[Localhost selector] --> Python[Python report runner]
    Python --> CLI[PrimitiveCheck --exploration ID]
    CLI --> Registry[ExplorationAlgorithms registry]
    Registry --> Facade[ConcolicExplorer]
    Facade --> Prefix[PrefixNegationExplorer default]
    Facade --> Directed[LegacyCoverageDirectedExplorer]
    Directed --> Goal[Missing edge or MC/DC pair goal]
    Goal --> DFS[Seeded weighted bounded DFS route]
    DFS --> Frontier[Verified observed prefix divergence]
    Frontier --> Solver[Typed prefix constraints / solver]
    Solver --> Replay[Original + instrumented Java replay]
    Replay --> Goal
```

## Select a built-in

Java:

```java
ConcolicExplorer defaults = new ConcolicExplorer();
ConcolicExplorer directed = new ConcolicExplorer(
    ExplorationAlgorithms.defaults(), ExplorationAlgorithms.LEGACY_COVERAGE_DIRECTED);
```

CLI keeps its original five/six positional arguments and accepts an optional pair `--exploration <id>` before or after them:

```sh
java -cp "$CP" jcat.cli.PrimitiveCheck --list-exploration
java -cp "$CP" jcat.cli.PrimitiveCheck PROJECT SOURCE 'Owner#method(I)I' NEW_OUTPUT NATIVE BRANCH --exploration legacy-coverage-directed
```

`python3 -B finaltool/tools/run_report.py --exploration legacy-coverage-directed` selects the same implementation; use `--exploration prefix-negation` for an explicit default. Project/method/coverage/output/cache/native options retain their existing roles. `--classpath` can pin an already installed/tested build; the normal runner builds current source. The server passes its prepared classpath to the runner, so discovery and execution use the same installed registry.

The localhost page has an **exploration** dropdown. Its catalog comes from `/api/exploration`, which discovers JSON through the CLI registry; Python/HTML do not maintain another production list. Invalid/blank IDs are rejected before job launch and never fall back silently. Explicit HTTP `null` is invalid; an omitted field selects the catalog default. This is local fixture integration, not M6 service acceptance.

## Directed v1 contract

`legacy-directed-v1` chooses missing CFG goal edges and missing masking MC/DC pair keys. It builds an entry-to-target route using reverse structural reachability and iterative weighted DFS. Seed0, 20% uniform successor permutation, otherwise weight `1/(1+penalty)`, and canonical edge ordering are pinned. Loop TRUE counters use `Method.bounds`, including source/hash-reviewed overrides and the do-loop initial body. Reachability and DFS share a 10000-step cap; interruption/deadline/cap have explicit dispositions.

DFS is structural guidance. It cannot supply constraints for unexecuted nodes. The frontier holds alternatives only from completed executions verified by the caller's replay callback. The selected query includes input-domain constraints, every ordered observed decision before the divergence (including boolean/runtime guards and switch alternatives), and negation of that observed decision. No static suffix is appended and no concrete branch is forced. Ordered source sites/occurrences and the flipped direction are checked on every SAT model before full Java replay. Only after replay may the input receive coverage credit and create a new frontier.

Frontier ranking prefers the actual edge prefix matching the selected route, its divergence segment and alternatives leading toward the target. Unmapped observed checks retain their real site/occurrence and can unlock progression; the nearest following mapped control is scheduling guidance only. Score ties use actual-prefix edge penalties, decision index and verified input index. DFS randomness is seeded per invocation. Runtime reference identity, input decode/dedup and query indexes remain typed and local to the invocation.

A failed route adds1 per route edge and2 to its edge target; target miss after valid replay can credit other actual goals. Five distinct queries per goal/round defer that goal, and novel verified alternatives allow later rounds within global budgets. UNSAT applies only to its query; UNKNOWN remains partial. ERROR, codec/callback errors and prefix/replay mismatch propagate. Retry, structural exhaustion and missing pairs never prove infeasibility or fake coverage. All current `coverageGoal()` edges remain in the denominator; MC/DC is credited only by the existing analyzer's witness pairs.

A bounded attempt is emitted synchronously at producer time, receives no completed credit, and is never expanded in v1. Seed remains `ReferenceInputs.seed()` (primitive0/false, reference null), differing from original-tool's int8/long16. All goals witnessed may stop exploration early. Remaining goals are recorded in the ledger with dispositions, including `FRONTIER_EXHAUSTED`, `NO_ROUTE_WITHIN_EXECUTION_BOUNDS` and `PLANNER_BUDGET`. Early stop does not certify all paths or Java semantics. Existing path100, query5000ms, exploration120s, replay60s/process15s and scoped actual bounds are unchanged.

## Producer evidence

New bundles use producer bundle schema2 and exploration metadata schema1. `producer-exploration.json` pins ID/revision/policy; `producer-config.json` pins its hash; both normal/canonical reports carry the selected ID/revision. For directed runs, `directed-events.jsonl` emits target, route, source input/query, decision site/index/occurrence, expected prefix, query status, verified actual edges and penalty feedback. `directed-goals.json` seals final status/attempts/rounds/cache. These semantic artifacts participate in repeat comparisons. Events emitted before a failure survive finalization; a failed run need not have a FINISH ledger.

`exploration-telemetry.jsonl` records elapsed progress for both algorithms and is excluded from semantic comparison. Process/replay receipts and `phase-times.json` retain timing separately. Validators check ownership/schema/hash, route continuity and loop bounds, source-prefix query provenance, actual status and goal claims. Integrity consistency is separate from Java correctness. Historical schema1 bundles without metadata remain implicit prefix-negation and are never rewritten.

## Extend the SPI

`ExplorationAlgorithm.Results` remains the facade-owned construction bridge for `TestInput`, `Exploration` and `PrefixMismatch`; their constructors remain package-private. Custom implementations may be registered using the immutable caller-owned registry:

```java
ExplorationAlgorithms registry = ExplorationAlgorithms.defaults().register("custom", new CustomExplorer());
ConcolicExplorer explorer = new ConcolicExplorer(registry, "custom");
```

Registration rejects duplicate/unknown/blank IDs and null implementations. There is no process-global registry or reflection-based class loading. Custom Java registrations do not automatically appear in the installed built-in CLI catalog. The caller owns the solver lifetime, absolute deadline and callbacks. Custom implementations must enforce replay, typed provenance, bounded emission, failure propagation, cancellation and budgets themselves.

Implementation contract and fresh validation: [P0 contract](../../acceptance/runs/legacy-directed-20261008-01/CONTRACT.md). Default extraction history remains at [refactor report](../../acceptance/EXPLORATION_REFACTOR_20261007.md).
