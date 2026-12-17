# Kế hoạch thêm exploration theo tư tưởng tool cũ

Revision: `legacy-directed-plan-v1`, 08/10/2026. Trạng thái: **PLAN_ONLY**. Yêu cầu hiện tại là lập kế hoạch; chưa triển khai engine, chạy benchmark hoặc đổi thuật toán mặc định. Đây không phải ghi nhận approval triển khai/milestone mới.

## Mục tiêu và quyết định thiết kế

Thêm `LegacyCoverageDirectedExplorer` implements `ExplorationAlgorithm`, ID **`legacy-coverage-directed`**, vào danh sách thuật toán để chọn bên cạnh `prefix-negation`.

Tái hiện cơ chế của original automation `ConcolicTestingWithStub4Libs`: **chọn goal chưa phủ → tìm hướng đi bằng DFS có ngẫu nhiên và penalty → giải constraints để tiến tới goal → chạy concrete để xác nhận coverage → cập nhật mục tiêu/penalty**.

Giữ interpreter typed, CFG/source identities, SolverContract, Java gốc + instrumented replay, bounds và verdict của final. Default constructor và yêu cầu không chỉ định algorithm tiếp tục chọn `prefix-negation`. Không sao chép fake-mark thành infeasible, gộp UNKNOWN vào UNSAT, shared static state hay raw legacy output làm oracle.

Phạm vi v1: BRANCH và MCDC trên capability hiện có của final. Original STATEMENT mode chưa có trong `ControlFlowGraph.Coverage`; không mở STATEMENT/Java features/List development trong lần thêm strategy này. Chỉ bổ sung lựa chọn ở frontend localhost hiện hành; không triển khai dịch vụ M6/M7.

Nguồn thiết kế: [báo cáo khảo sát](/Users/hahoangloc/Working/ConcolicTool/acceptance/analysis/algorithm-comparison-20261008/REPORT.md), [SPI](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/exploration/ExplorationAlgorithm.java), [registry](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/exploration/ExplorationAlgorithms.java), [extension contract](/Users/hahoangloc/Working/ConcolicTool/finaltool/docs/exploration.md), [budget hiện hành](/Users/hahoangloc/Working/ConcolicTool/finaltool/docs/execution-budget.md).

## Điểm phải giải quyết trước khi code

SPI nhận method/CFG/solver nhưng **chưa có symbolic executor cho một static path tùy chọn**. `PrimitiveExecution.run` sinh terms trên đường concrete thực sự đã đi; `Decision.nodeId` là source control-site ID, không luôn bằng CFG node ID. Switch còn tạo nhiều solver alternatives trong một dispatch dù chỉ đi một CFG edge. Không thể đưa danh sách node từ DFS thẳng vào solver hoặc ép branch bit rồi gọi đó là Java execution đúng.

**Quyết định v1:** DFS tạo route tới target để định hướng; constraints lấy từ executable prefixes đã quan sát và replay xác nhận. Thuật toán sẽ chọn frontier gần route của goal, giải phủ định decision gây lệch route, replay input mới, rồi tiếp tục tới goal. Đây là **tái hiện tư tưởng coverage-directed**, không phải bản sao byte/hành vi của static-path symbolic execution legacy, cũng không chỉ đổi tên FIFO explorer.

Điểm phân biệt bắt buộc: có goal selector, route planner, goal-scoped retry/penalty, chọn frontier theo goal; không enqueue tất cả prefix alternatives theo FIFO như mặc định. Nếu mục tiêu sau này là “giải trực tiếp CFG path bất kỳ”, đó là phase riêng cần path-constraint evaluator dùng chung Java semantics; không lén thêm forced-control execution vào v1.

## Hợp đồng thuật toán v1

### A. Trạng thái và seed

- Mọi state là per invocation: covered edges, MC/DC witnesses, goal attempts, route penalties, prefix frontier, seen typed inputs, seen structural queries và PRNG. Không mutate immutable CFG hay giữ counters static.
- Seed dùng `ReferenceInputs.seed()` hiện tại để cùng input-domain/bounds và benchmark công bằng. Khác seed int8/long16 của original được ghi rõ trong metadata.
- Random seed mặc định0. DFS giữ tinh thần original:20% chọn hướng ngẫu nhiên; phần còn lại chọn theo trọng số `1/(1+penalty)`. Với nhiều successors, chọn weighted permutation rồi backtrack, tie ordering canonical trước PRNG. Policy/version, seed và thứ tự successor đều phải được pin.
- Query index là thứ tự gọi solver toàn run, liên tục kể cả UNSAT/UNKNOWN. `producerQuery=-1` chỉ dành cho seed. Dùng construction bridge `Results`, không mở public constructors của facade DTOs.

### B. Goal selector và route planner

- BRANCH goals chính xác là edges mà `Edge.coverageGoal()` trả true, cùng denominator hiện hành. Không thêm/bỏ goals để tăng tỷ lệ.
- Tạm ưu tiên goal khác với goal vừa thất bại khi có lựa chọn, sau đó quay lại. Chọn goal theo source/site/edge ordering ổn định, giữ ý tưởng tránh lặp mục tiêu của original.
- MCDC có cả branch-edge goals và missing witness goals từ `McDcReport`. Chỉ phủ hết branches không được coi là đạt MC/DC. Ưu tiên đầu vào bổ sung condition/decision observations cần cho pair; pair được xác nhận bằng analyzer hiện có.
- `TargetRoutePlanner` dùng reverse reachability để loại hướng không dẫn tới target, rồi DFS có penalty để tạo route entry → target edge. Reachability chỉ nói cấu trúc, không chứng minh feasibility của dữ liệu.
- Return/throw/exceptional exit là terminal đúng CFG. Switch case/default/no-match, fall-through, break/continue và labels dùng edge IDs hiện có, không dựa text.
- Loop route phải định danh occurrence/iteration và tuân actual `ExecutionBounds`, gồm overrides theo binding/source hash. P0 phải chốt mapping cho while/do/for và nested loops; planner không được tăng loop bound hay coi một visited-node set toàn graph là proof không có đường.
- DFS kiểm tra deadline/interruption cả trong backtracking. Planner có cap work riêng, versioned (`maxPlannerSteps=10000` đề xuất); chạm cap giữ goal thiếu và báo planner-budget disposition, không trả “unreachable/infeasible”.

### C. Chọn frontier và solve

Sau replay seed, lưu prefixes của outcome đã verified. Mỗi frontier giữ input/query provenance, ordered decision occurrences, actual CFG edge prefix và điểm có thể đảo.

1. Chọn missing goal và một route còn có thể thử.
2. Chọn frontier có actual CFG prefix khớp route xa nhất; tie-break bằng route penalty, source ordering và seeded PRNG. Khi chưa có prefix phù hợp, chọn earliest observed divergence trên hướng structurally reachable tới goal; không bịa terms cho node chưa execute.
3. Dựng query `D_input ∧ observed_prefix ∧ ¬observed_decision`. Giữ mọi observed decisions trước điểm đảo, kể cả runtime checks/short-circuit, không chỉ CFG branch nodes. Không đưa structural route suffix vào SMT khi chưa có valid terms.
4. SAT: typed decode; interpreter kiểm tra đúng ordered control-site occurrences và hướng đảo. Prefix mismatch là lỗi explicit qua `Results.prefixMismatch`, không penalty rồi bỏ qua.
5. Với complete candidate, replay Java gốc + instrumented trước khi admission/credit/expansion; từ actual verified trace cập nhật branch goals và masking pairs. SAT-prefix mới chỉ là interpreter check, chưa là Java replay.
6. Nếu input đã seen hoặc query đã solved, dùng cache disposition của **chính query** và thử frontier khác; không tăng coverage/replay count.
7. Candidate có thể đạt goal khác với target; credit tất cả actual verified gains, ghi target miss và tiếp tục. Target miss sau replay hợp lệ là heuristic feedback, không tự là semantic error. Expected-prefix mismatch vẫn fail.

Mapping control-site ↔ CFG edge cần helper rõ ràng: DECISION dùng `decisionSource`; CASE/DEFAULT/NO_MATCH dùng `conditionSource`; decision ordinal phân biệt cùng site trong loop. Internal null/divisor/heap checks có thể không phải coverage goal nhưng phải được giữ trong constraints. Không giả định “một CFG edge = một Decision”. Nếu mapping chưa có bằng chứng, ghi frontier unmapped và dùng các observed alternatives còn lại để tìm tiến triển; không tự sửa semantics.

### D. Penalty, retry và dừng

- Solve UNSAT: tăng penalty route/decision tương ứng; chỉ query đó UNSAT, goal vẫn missing.
- UNKNOWN: ghi riêng, partial; tăng retry cost để thử route khác; không lưu UNSAT certificate.
- ERROR, codec failure, replay mismatch, callback exception: fail/propagate theo final; không chuyển thành retry heuristic hoặc null.
- Complete target miss/duplicate model: chi phí heuristic tăng, không có credit giả. Penalty cập nhật canonical; target edge có thể tăng2 như original, các route edges tăng1, cần characterization test.
- Retry mặc định5 **distinct query attempts/goal/round**, kế thừa tinh thần fake counter5 nhưng dùng `DEFERRED`, không “covered”/“infeasible”. Không solve lại query đã UNSAT chỉ để đủ5. Khi còn novel frontier, mở vòng tiếp theo trong global budget; khi không còn frontier hợp lệ, dừng với missing-goal disposition rõ ràng.
- Max paths vẫn100 completed tests + bounded attempts; query≤5s; CLI exploration120s, admitted replay60s và process15s giữ nguyên. Không dùng100 target retries của legacy thay cho final path budget.
- Complete target exception thuộc profile có thể là valid test sau replay. Bounded path gọi sink tại producer time, không completed test/coverage. V1 không expand bounded prefixes vì hợp đồng hiện yêu cầu verified execution trước expansion.
- Khi tất cả goals thuộc coverage mode đã witnessed có thể early-stop, stop reason `GOALS_WITNESSED`; vẫn giữ partial nếu đã có UNKNOWN/bounded attempt theo policy hiện hành. Early-stop không chứng nhận mọi path/Java semantics. Queue/frontier cạn với missing goals là `FRONTIER_EXHAUSTED`, không tự chứng minh infeasible; retry/planner cap có disposition riêng.
- Các tên stop/disposition mới là proposed schema, chưa tồn tại trong production. Cần kiểm tra chúng không bị CLI hiện tại diễn giải sai thành TIME_LIMIT hoặc process failure.

## Cấu trúc và các file dự kiến

Trong `jcat.domain.exploration`:

- `algorithms/LegacyCoverageDirectedExplorer.java`: vòng exploration theo SPI hiện tại.
- `directed/GoalSelector.java`, `TargetRoutePlanner.java`, `VerifiedPrefixFrontier.java`, `DirectedPolicy.java`: helpers khi đủ độ phức tạp; dùng IDs/typed terms, không JDT/Z3 imports.
- `directed/DirectedObserver.java`: observer solver-neutral để caller ghi decision/goal/provenance events; mặc định no-op khi Java API caller không cần artifacts. File I/O thuộc CLI/reporting, không nằm domain.
- `ExplorationAlgorithms.java`: thêm constant/registration; `ids()` liệt kê cả hai thuật toán. `.defaults()` dự kiến thêm built-in mới, nhưng default facade vẫn chọn constant `PREFIX_NEGATION` tường minh.

Registry list thay đổi là public behavior được chủ ý mở rộng. Assertion exact singleton trong `ExplorationDelegationTest` cần cập nhật theo contract mới và vẫn kiểm tra isolation/unknown/duplicate IDs; không xóa test hoặc đổi oracle Java để xanh. `PrefixNegationExplorer` và transcript characterization mặc định phải giữ nguyên hành vi.

Không thay `PrimitiveExecution`/`PrimitiveLowerer`/`Z3Solver` trong v1 chỉ để phục vụ scheduler. Nếu phát hiện thiếu API bắt buộc, quay lại ghi design delta trước implementation; thay symbolic state/CFG cần workflow `jcat-semantic-change`, độc lập Java11 oracle và regression tương ứng.

## Các bước triển khai và gate

### P0 — Chốt contract và baseline

Đầu ra: policy JSON/schema, graph/control-site mapping contract, fixture/golden candidates và inventory thay đổi. Ghi expected behavior mới của registry, selector và goal dispositions; tách scheduler expectation khỏi Java oracle. Đọc skill semantic/evidence khi implementation cần, áp dụng M2/M3 workflow tương ứng; một before/after protected session dùng chung. Preserve dirty files, corpus/spike/manifest/reference cache/prior evidence; outputs mới.

Gate: plan quyết định mapping loop/switch/internal checks có thể thực hiện bằng API hiện có; không cần forced branches hoặc nới bounds. Algorithm ID/policy metadata có đường đi tới producer. Chưa đạt gate thì giải quyết thiết kế, không đổi semantics âm thầm.

### P1 — Goal selection + weighted DFS

Đầu ra: goal catalog từ CFG, planner và PRNG/penalty policy. Fixtures cấu trúc có reconvergence, terminal return/throw, switch fall-through, loops/labels; MCDC goal pair còn thiếu sau khi branches đủ. Kiểm tra random seed replay, penalty chuyển ưu tiên, retry fairness, planner cap/cancellation.

Gate: goal denominator không đổi; planner không cấp feasibility/coverage credit; state hai runs/two callers không trộn.

### P2 — Directed frontier và query generation

Đầu ra: thuật toán v1 với scripted solver characterization. Fixtures bắt buộc gồm nested conditions, nhiều đường tới cùng goal, UNSAT một prefix nhưng SAT route khác, runtime guard trước branch, repeated decisions trong loop và switch alternatives. Target/route phải thực sự quyết định query tiếp theo; có test so transcript với FIFO để bác implementation chỉ đổi tên.

Gate: query có input domain + exact observed prefix; stable query indexes; typed dedup; SAT-prefix kiểm tra; UNKNOWN/ERROR/callback failure/cancel đúng; deadline và path budget không bị bypass.

### P3 — Real Java/Z3 integration và đăng ký

Đầu ra: đăng ký ID mới; Java API explicit selection; focused solver + original/instrumented replay. Negative controls đổi prefix direction/occurrence, giả coverage event, UNKNOWN→UNSAT, wrong typed model và credit bounded path phải bị bác.

Gate: cả hai thuật toán dùng cùng frontend/CFG/semantics/replay; complete input/output/trace khớp Java11 trong fixtures; catalog mới được kiểm tra và prefix default transcript giữ nguyên. Không đòi thứ tự/model input của hai thuật toán giống nhau.

### P4 — Chọn thuật toán qua CLI/report/frontend

Đầu ra: optional CLI `--exploration <id>` với parser giữ các5/6 positional invocations cũ; `run_report.py --exploration`; localhost frontend dropdown chọn algorithm và request/job/report giữ ID.

Danh sách UI lấy từ registry qua CLI discovery JSON cố định (`--list-exploration` đề xuất), không hardcode danh sách thứ hai ở Python/HTML. Validate unknown/blank ID trước launch; không silently fallback. Java registry có caller-owned custom implementations; UI chỉ công bố built-ins của installed registry, không nhận class names/reflection từ request.

Producer metadata: `explorationAlgorithm`, algorithm revision, directed policy/seed/hash, goal ledger, trace target → planned route → source prefix → query → actual result/penalty. Sidecars được inventory/seal; semantic scheduling/config artifacts tham gia repeat comparison, timestamps chỉ telemetry. Các events ghi tại producer time để còn thông tin khi failure.

Historical bundles thiếu algorithm metadata giữ nguyên: validator nhận là historical implicit prefix-negation, không sửa files cũ. Bundle mới phải pin algorithm/schema và policy; corruption controls bác ID/report/config mismatch, thiếu policy hoặc provenance. Version/schema/report stop reasons phải thống nhất.

Gate: selection thực sự dispatch implementation được chọn từ browser → Python → CLI → facade; omitted selection giữ prefix; CLI/HTTP invalid ID bị reject; failure partial, time budget, report rendering và output freshness được kiểm tra. Đây là localhost integration, không M6 service acceptance.

### P5 — Full regression và profiles trên exact build

Đầu ra: full unfiltered JUnit, recursive domain compile/boundary scan và final tested build identity. Dùng exact build này chạy các required profiles/checkers hiện hành cho default, rồi explicit directed runs trên toàn profiles áp dụng: M2176, supplements84, reference/String/array154, wrapper/Math138, additive32 theo inventory hiện hành; context attempts44 giữ đầy đủ disposition.

Những con số là inventory tham chiếu ở refactor report, phải verify revision/matrix trước chạy, không tự coi output lịch sử là pass hiện tại. Mỗi algorithm profile có output riêng và two-repeat scoped comparison. Goals có thể khác witness sets nhưng denominator/oracle không đổi; không đổi expected partial/bound verdict chỉ để match baseline. Context/resource/repeat blockers hiện hữu được phân loại theo exact source; không hứa đóng bằng strategy mới. Full selected feedback không thay full gates.

Gate: default behavior preservation; directed required correctness/provenance gates có verdict riêng; mọi missing goal có disposition không giả infeasible; evidence/checker corruption controls đạt. Native in-flight cancellation/lifecycle giữ required checks, không chỉ kiểm tra cancel giữa candidates. Nếu đổi product source sau build, invalidation/rerun affected gates.

### P6 — Đánh giá hiệu quả và bàn giao

So sánh **hai algorithms trong final**, cùng source/config/budget/seed/toolchain/coverage goals; dùng synthetic/đã-authorized local fixture copies. Không chạy original shared-output runner hoặc project thật chỉ để benchmark.

Đo: verified unique inputs; goals mới/query; solver SAT/UNSAT/UNKNOWN/ERROR; time-to-first-goal/coverage thresholds; goal ledger; target miss/retry; compile/replay vs solver/exploration time; bounded attempts và final missing goals. Repeat scoped canonical artifacts, giữ performance telemetry riêng. V1 random seed0 pin; sensitivity theo seed khác là research harness riêng, không nới seed contract production.

Gate bàn giao: docs cách chọn hai thuật toán; implementation tradeoffs và actual commands/results; report không gọi heuristic exhaustion là proof infeasible; không claim tốc độ/phủ tốt hơn nếu số liệu chưa đủ. Thêm thuật toán không tự chuyển default, nghiệm thu milestone, merge/deploy/cutover.

## Rủi ro đã xác định và phần mở rộng sau v1

1. **Directed planner không trực tiếp solve static path:** route là guidance và tiến từng observed divergence; có thể chậm ở goal sâu. Ghi target progress trong evidence; đánh giá bằng benchmark, không che bằng tên “legacy”.
2. **Seed chạm bound:** v1 giữ hợp đồng hiện tại nên vẫn có thể không tìm được path thoát sớm. Bounded-prefix exploration là extension riêng, cần prefix verification/provenance contract trước khi dùng; không trao coverage cho incomplete path.
3. **MC/DC:** phủ branches chưa đủ pair; cần pair goals và explicit missing witnesses, không dùng % legacy làm chuẩn.
4. **Loops/switch/runtime checks:** mapping source sites và evaluation ordinal là khó nhất; chốt ở P0/P2 và negative controls, không forced control.
5. **Registry có nhiều entries chưa có product selector:** P4 là deliverable bắt buộc để “danh sách thuật toán” có thể chọn từ tool, không dừng ở một Java class đã register.
6. **Giải static path giống old tool:** nếu cần fidelity cao hơn, lập `TypedPathConstraintEvaluator` phase riêng. Phải giữ promotion/order/short-circuit/heap/null/exception state, loại route UNSAT đúng, replay SAT concrete, có oracle độc lập; không port legacy AST rewriting hoặc thực thi forced branch với state concrete giả. Không là điều kiện cần để hoàn thành tư tưởng coverage-directed v1 đã mô tả.

## Kết quả của lượt lập kế hoạch

Chỉ tạo tài liệu/canvas kế hoạch. Không triển khai hoặc chạy các phases trên. Request lập plan không được ghi thành approval thuật toán mới/oracle/đổi default. Kế hoạch đã xác định strategy, điểm tích hợp, dữ liệu chứng minh và gate hoàn thành có thể review.
