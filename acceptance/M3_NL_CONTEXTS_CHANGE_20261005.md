# M3-NL contexts — integrated revision m3-nl-contexts-v3

Đã triển khai lowering/execution cho chín integral-array update và hai bounded String concat/+= contexts đã review IN_SCOPE. Full unfiltered JUnit từ exact current build: **254/0/0/0**, **2558.801s**. Tất cả required profiles, validators và hai repeats đã được thử từ build này. **Technical gate BLOCKED; freeze BLOCKED, campaign NOT_STARTED.** Method completion còn giới hạn bởi bounds/resource/UNKNOWN; P4/DGN-1 chưa đủ prerequisites. List development paused, existing List tests nguyên vẹn.

Điểm tiếp tục là [báo cáo P6–P7 trước](/Users/hahoangloc/Working/ConcolicTool/acceptance/M3_NL_P6_P7_CHANGE_20261004.md), [current status](/Users/hahoangloc/Working/ConcolicTool/acceptance/status/m3-nl-current.json) và session `m3-nl-p6-p7-20261004-01`. Session mới `m3-nl-contexts-20261004-01`; exact final outputs ở `revision-v3-repeat`, build `final-full-v3-repeat`. Những output red/fail/V2/V3 trước giữ nguyên, không thay thế bằng retry.

Authority và bảo toàn

Dùng technical delegation M3 đã xác minh: user nguyên văn `approve`, timestamp `2026-09-27T18:39:13.839Z`, log `/Users/hahoangloc/.codex/sessions/2026/09/28/rollout-2026-09-28T01-36-48-01a0e427-cca8-7761-9a2e-afa45ae59476.jsonl:76`, message `msg_01a0e42a-03ae-7230-96c8-ca8f80d1881a`. Assistant technical source/oracle reviews không được ghi là user đã review từng oracle. Không sửa FINAL_APPROVAL, không approval mới, merge/deploy/cutover, project thật hoặc chuyển milestone.

AGENTS, FINAL_APPROVAL và tài liệu bắt buộc đã đọc theo revision; `docs-start`, `docs-integration`, `docs-resumed`, `docs-v3` lưu hashes/deltas. Các continuation deltas trước final documentation không đổi 13 tài liệu bắt buộc. Áp dụng `jcat-semantic-change` và `jcat-evidence-validation`; `required-revision-inputs` lưu applicable plans/contracts/status/handoff. Local cached JLS11 15.26.2,15.14,15.15,15.18,5.1 xác định semantics; không chạy cache code.

Protected before snapshot: **1,596,856 files**, 399.770s. After verification **UNCHANGED**, **513.214s**, added/removed/changed đều rỗng. Corpus/spike-results/manifest/original-tool/reference cache và prior acceptance evidence được bảo vệ; current session excluded một cách có khai báo. `source-before/src`, source inventory, dirty-before.patch/status-before giữ starting dirty state; không reset hoặc commit. [Preservation receipt](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/preservation.json).

Implementation và independent Java 11 oracle

Sáu main files thay đổi: frontend PrimitiveLowerer, domain PrimitiveExecution/ControlFlowGraph, solver Z3Solver, reporting RunReport, CLI PrimitiveCheck. Hai tests mới NlContextOperationsTest/StringBoundReportingTest; CheckpointVerificationTest chuyển ba unsupported boundary assertions sang Java replay cho operators nay được triển khai. Các unsupported assertions khác, corpus closures/profile exclusions và List source/tests giữ nguyên. [Delta từ dirty start](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/integration-source-delta-v3.json) và `change-from-dirty-start-v3.patch`; source review là delegated review, không gate certificate.

Integral-array updates giữ typed base/index/RHS, capture base/index/old element đúng một lần trước controlled RHS. Null/bounds checks precede RHS cho compound; promotion rồi implicit component narrowing, postfix trả saved old. Store vào latest heap giữ alias/RHS mutation/rebinding. Simple assignment vẫn có thứ tự Java riêng. Domain IR không giữ AST/Z3 handles; domain compilation và boundary checks vẫn required.

String concat left-associative char/int/String/null giữ symbolic dependency, UTF-16 unit và signed decimal MIN/MAX. Local += capture old operand trước RHS mutation. Runtime concat có fresh identity; compile-time constant String intern. Z3 encode char low16 và signed mathematical magnitude (MIN không overflow). Runtime conversions ngoài reviewed scope vẫn explicit unsupported. Container8/String16/Loop3/query5s/job60s unchanged; quá String16 là PARTIAL, không truncate.

Independent fixture `acceptance/fixtures/NlContexts.java` SHA256 **0630f547dbbbcfbd08c3cb5dacb1788c577c2bf961c841eb69bccbed2cb1f606** unchanged từ red đến final. javac `--release 11 -proc:none` rồi invoke original bytecode; compare return, exact exception và caller post-state/alias. Controls bao gồm once/order, null/bounds trước division, narrowing/shifts, stale update rejection, changed-seed SAT decoded replay, 12 signed decimal wrong-result UNSAT, null/surrogates và String identity. Không dùng legacy/JDT/Z3 làm Java oracle hoặc đổi expected bytes để xanh.

`contexts-red`:4 tests/4 errors do old unsupported; independent bytecode compiled nhưng chưa invoke vì lowerer dừng trước. Supplemental `independent-red-reproducer` thu **sau** integration: original bytecode invoked trước saved pre-change lowerer, compound(3,0,7) return/post10 và plusAssign(null,Q,-12) `nullQ-12`; old implementation unsupported. Không retrofit chronology. Green-v1/v2 failures được giữ (surrogate comparison/model decoding harness và product constant identity guard). `contexts-green-v3`:5/0/0/0,37.768s; neighbors91/0/0/0,350.011s trước integration.

V2 context exploration phát hiện defect thật: legitimate STRING_BOUND bị reporting từ chối INVALID_BOUND_REASON và fallback receipt dùng container8. V3 bổ sung exact STRING_BOUND/stringBound16 reporting và hai validators; unknown reasons vẫn reject. Independent javac11 original16+runtime char cho17 units trước CLI red. `string-bound-red`:3 tests/2 failures; green gồm new3+StageReporting12+context5 =20/0/0/0. Nine checker controls từ actual BRANCH/MCDC partial receipts reject widening17, wrong/missing bound, fabricated outcome/replay, false downstreamPASS và unknown reason; CFG neighbors cũng pass. Không mở bounds, thêm P1code hoặc biến partial thành target outcome.

Exact final build và lịch sử failures

Build identity: [identity/classes/dependencies/full receipts](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/integrated-build-identity.json); **88 source/test files**, copied source = tested source = current source. Source inventory SHA256 **881ad7ffbcff2fae0e43df5e37f2d4cc7f9800d4569a1446f410e5906c3b06c8**; class inventory **aa05c4cd58e5148975c3b6a1f19c3ddeeee9ba960d4aaec8f7d450f20c2e218f**; POM **370292c72d3f10f0a59492439cbdfc760944646eecda66451c80b2c6f5d72ccc**; full receipt **0474ca3e8a09d7fdfe60aa0c59de9abe11f245c343909b95dc64cfba9b6d6298**; classpath **66dc4365ec3234e75f61c15bc6bdda313da04e8d12300376ede7b3fccc29b419**. Jar hashes và Java/native provenance trong identity/toolchain captures. Không có product change sau build này.

`final-full`:251/1/0/0,2420.429s, stale unsupported assertion; boundary-feedback-v2:6/0/0/0,62.456s. `final-full-v2`:251/0/0/0,1587.390s; source superseded sau STRING_BOUND repair, toàn584/44 attempts V2 giữ làm lịch sử. First `final-full-v3`:254/1/4/0,2027.358s: StageReporting timeout trước injected failure, javac timeouts ở context, WrapperMath (gồm unchanged List test) và DiagnosticFoundation. [Failure assessment](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/full-v3-failure-assessment.json). Host load quan sát sau failures có lúc163/380 trên8cores; đây không causal/OOM certification. [Current wrapper host observation](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/host-load-wrapper-observation/receipt.json) ghi lúc12:44 load43.59/49.64/45.49, cũng không chứng minh nguyên nhân timeout. Không đổi app/settings, budget, oracle hoặc filter tests. Một fresh whole-suite retry sau observed environment change cho result final ở trên; retry không xóa failure hoặc chứng minh P6 cost improvement.

Configured full profiles và required checks

584 attempts đúng matrix176 + supplement84 + RSA154 + wrapper138 + additive32; không loại method khó. Raw **1757 inputs**; queries **ERROR=0; SAT=1769; UNKNOWN=0; UNSAT=3602**. Stage verdicts giữ riêng: **driver:FAIL=17; driver:PASS=567; materialization:PASS=584; oracle:FAIL=18; oracle:NOT_RUN=1; oracle:PARTIAL=565; process:FAIL=32; process:PASS=552; solver:NOT_RUN=63; solver:PASS=521**. OracleFAIL phải đọc cause raw; compile/replay timeout không suy thành wrong Java semantics. ProcessPASS/hashPASS không semantic pass.

- m2: 176/176 attempts; process FAIL=1; PASS=175.
- supplement: 84/84 attempts; process FAIL=4; PASS=80.
- rsa: 154/154 attempts; process PASS=154.
- wrapper: 138/138 attempts; process FAIL=27; PASS=111.
- additive: 32/32 attempts; process PASS=32.

[Configured gate summary](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/p7-gates/summary.json) có 37 child checks, captured inputs/commands/exit/stdout/stderr riêng. Exit0 của inventory không thay stage gate. Actual verdict từng check:

- `isolated-d110`: exit 0 (expected 0), PASS.
- `domain-compile`: exit 0 (expected 0), PASS.
- `domain-scan`: exit 0 (expected 0), PASS.
- `m2`: exit 1 (expected 0), BLOCKED/FAIL.
- `rsa`: exit 0 (expected 0), PASS.
- `wrapper`: exit 1 (expected 0), BLOCKED/FAIL.
- `additive`: exit 0 (expected 0), PASS.
- `matrix-validation`: exit 1 (expected 0), BLOCKED/FAIL.
- `supplement-validation`: exit 1 (expected 0), BLOCKED/FAIL.
- `rsa-validation`: exit 0 (expected 0), PASS.
- `wrapper-validation`: exit 1 (expected 0), BLOCKED/FAIL.
- `additive-raw-validation`: exit 1 (expected 1), EXPECTED_NONZERO_MATCH_ONLY.
- `oracle-compile`: exit 0 (expected 0), PASS.
- `additive-dispositions`: exit 0 (expected 0), PASS.
- `primitive-producer-controls`: exit 0 (expected 0), PASS.
- `reference-exception-controls`: exit 0 (expected 0), PASS.
- `rsa-controls`: exit 0 (expected 0), PASS.
- `wrapper-controls`: exit 0 (expected 0), PASS.
- `cfg-controls`: exit 0 (expected 0), PASS.
- `mcdc-controls`: exit 0 (expected 0), PASS.
- `extractor-controls`: exit 0 (expected 0), PASS.
- `bounded-extractor`: exit 0 (expected 0), PASS.
- `wrapper-typed-controls`: exit 0 (expected 0), PASS.
- `bounded-source`: exit 0 (expected 0), PASS.
- `reference-array-codecs`: exit 0 (expected 0), PASS.
- `wrapper-codecs`: exit 0 (expected 0), PASS.
- `reference-source-witness`: exit 0 (expected 0), PASS.
- `m2-source-witness`: exit 0 (expected 0), PASS.
- `packet-controls`: exit 0 (expected 0), PASS.
- `witness-controls`: exit 0 (expected 0), PASS.
- `diagnostic-controls`: exit 0 (expected 0), PASS.
- `replay-controls`: exit 0 (expected 0), PASS.
- `counted-witness`: exit 0 (expected 0), PASS.
- `counted-producer-validation`: exit 0 (expected 0), PASS.
- `isolated-d110-repeat`: exit 0 (expected 0), PASS.
- `string-bound-controls`: exit 0 (expected 0), PASS.
- `scalar-parser-controls`: exit 0 (expected 0), PASS.

[Primary repeats](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/profile-repeat-inventory.json) giữ missing `repeat.json` khi checker abort, không fabricate. [Read-only all292 pair inventory](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/all-repeat-pairs-readonly.json): **CONSISTENT_SCOPED_BYTES=269; DIFFERENT=1; INCONCLUSIVE=22**. Eligibility chỉ processPASS/noUNKNOWN_ERROR, không independent semantic oracle; không normalize semantic differences, không thay failed primary checks. Hai repeats không phải M6 five-run campaign. Controls/dispositions dùng baseline đã capture; actual exit ở danh sách trên, không chọn control dễ hơn để xanh. Current RSA validation và additive dispositions pass; matrix/supplement/wrapper repeat checker aborts giữ rõ.

Pair DIFFERENT `M3WrapperMath-boolCondition-BRANCH` được [đọc raw differences](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/repeat-difference-assessment.json): repeat1 có4 inputs/12 queries; repeat2 có3 inputs/7 queries, SYS-003/PARTIAL job deadline dù processPASS. `input-3/values.txt` ở repeat2 missing. Không normalize/drop differences hoặc đổi original inventory verdict sang consistent; không evidence wrong-value Java mismatch. Có33 configured attempts mang SYS-003:32 processFAIL và1 processPASS/partial này.

Parent capture V2 đã bị ngắt: outer receipt/phase/final queue summary missing, 36 child receipts có thật. `queue-interruption-assessment.json` giữ provenance gap; không dựng lại parent. Current fresh V3-repeat queue có own actual parent/child captures, không dùng copied V2 receipts làm lần chạy mới.

Eleven retained contexts

Exact build fresh oracle/witness và BRANCH/MCDC×2:44 attempts, 11 IN_SCOPE unchanged closures. [Context assessment](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/context-stage-assessment.json): witness **PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON=6; SCOPED_CONCRETE_ORACLE_REPLAYS_PASS=5**; raw stages **driver:FAIL=2; driver:NOT_RUN=20; driver:PASS=22; materialization:NOT_RUN=20; materialization:PASS=24; oracle:FAIL=5; oracle:NOT_RUN=20; oracle:PARTIAL=19; process:FAIL=6; process:PASS=38; solver:NOT_RUN=20; solver:PASS=24**; queries **SAT=259; UNSAT=1545**; failure codes **COV-001=32; COV-002=32; DIA-002=64; EXP-002=9; EXP-005=8; SYS-003=8**; repeats **CONSISTENT_SCOPED_BYTES=18; DIFFERENT=1; INCONCLUSIVE=3**.

- `ApplyOperationstoanArray#applyOperations([I)[I`: SCOPED_CONCRETE_ORACLE_REPLAYS_PASS; process PASS=4.
- `CatalanNumber#findNthCatalan(I)J`: SCOPED_CONCRETE_ORACLE_REPLAYS_PASS; process PASS=4.
- `AlternativelyMergeTwoStrings#merge(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;`: SCOPED_CONCRETE_ORACLE_REPLAYS_PASS; process FAIL=4.
- `prob_0003#lengthOfLongestSubstring(Ljava/lang/String;)I`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `prob_0242#isAnagram(Ljava/lang/String;Ljava/lang/String;)Z`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `prob_0383#canConstruct(Ljava/lang/String;Ljava/lang/String;)Z`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `prob_0387#firstUniqChar(Ljava/lang/String;)I`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `prob_0389#findTheDifference(Ljava/lang/String;Ljava/lang/String;)C`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `prob_0424#characterReplacement(Ljava/lang/String;I)I`: PARTIAL_BOUND_NO_COMPLETED_OUTCOME_COMPARISON; process PASS=4.
- `com.thealgorithms.strings.StringCompression#appendCount(Ljava/lang/String;IC)Ljava/lang/String;`: SCOPED_CONCRETE_ORACLE_REPLAYS_PASS; process PASS=4.
- `com.thealgorithms.strings.ZAlgorithm#zFunction(Ljava/lang/String;)[I`: SCOPED_CONCRETE_ORACLE_REPLAYS_PASS; process FAIL=2; PASS=2.

Lowering support/operator correctness không full-method completion. Container allocations128/26 trong six contexts vẫn partial under8, retained scope/goals, không exclusions/bounds widening. Concrete witness certify executions đã compare; raw CLI oracle vẫn có partial stages.

[Context repeat-difference assessment](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/context-repeat-difference-assessment.json) giữ ZAlgorithm BRANCH pair DIFFERENT: cả hai processPASS nhưng SYS-003/PARTIAL job deadline, lần1 có11 inputs/253 queries, lần2 có12 inputs/317 queries. Hai MCDC attempts processFAIL/timeouts; các differences giữ nguyên. Contexts có8 SYS-003 attempts tổng cộng:6 processFAIL và2 processPASS/partial; không suy clean exploration từ processPASS.

P4 và P6 prerequisites

`nl_model_link.py` independent stdlib parser joins exact-query raw SMT Bool/BV32/BV64→typed→concrete→prefix graph, signed widths/quoted names/root key equality.11 controls pass; parser4/diagnostic19/packet2 required checks giữ actual receipts. Deliberate SOL005 injected rawx1/typedx0 bị reject; đây không chứng minh Z3 defect. Join này chưa chứng minh assignment thỏa query constraints hoặc source/Java semantics. Sequence/reference heap joins explicitunsupported; source/Java three-way join missing. Detector static sites không reachability proof, DIA001 chưa có emitter.

[P4 exact-build audit](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/p4-detector-audit-final.json): **15 positive candidates, 29 missing positives**. Eight detector-specific actual fault/adjacent/missing controls SYS003/SYS004/TRC002/TRC004/EXP001/COV001/DRV002/EVD002 có fresh healthy Java neighbors; DRV002 chỉ đổi private/public access, còn lại same source bytes. Fault origins recorded/injected controls kept explicit. Không claim tất cả44 triples hoặc nâng DGN-1/closure labels: **PARTIAL**.

P6 split compilation vẫn REJECTED (combined17.639s vs split20.233s; warm15.622s vs16.359s). Serialized d110 probes và current gates giữ SYS003/resource debt; scheduling không closure. [Resource subprocess receipts](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/resource-cost-final.json) tách elapsedNanos khỏi parent wall, không suy OOM từ137/finished=false. [Next prepared-driver design](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/p6-next-design.md) chỉ design: compile input-independent driver cho exactsource/helper/config/JDK/classpath, typed per-invocation transport/fresh JVM, không cache model/outcome/trace. Chưa prototype/integrate hoặc speedup claim. Cần independent exact exception/VOID/alias/post-state/UTF16/trace/stale-cache controls và paired cold/warm total cost reduction trong budget cũ trước integration.

Commands và measured costs

Commands đã chạy (output exclusive; không rerun vào existing dirs):

```sh
python3 -B acceptance/runs/m3-nl-contexts-20261004-01/session.py init
python3 -B acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/gate-queue.py
python3 -B acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/collect-final.py
python3 -B acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/build-p4-final-audit.py
python3 -B acceptance/runs/m3-nl-contexts-20261004-01/session.py verify
```

Exact Maven command không `-Dtest`/skip và CLI commands được lưu nguyên argv/cwd/start/duration/exit tại [full receipt](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/final-full-v3-repeat/tests/receipt.json) và [phase costs](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/revision-v3-repeat/phase-costs.json). Product query/job budgets không đổi; outercapture timeout là limit khác. Parent wall timings (nested/copy receipts không cộng lại):

- `final-full-v3-repeat`: 2558.801s, exit 0.
- `isolated-d110-capture`: 124.118s, exit 0.
- `domain-compile-capture`: 4.446s, exit 0.
- `domain-scan-capture`: 0.147s, exit 0.
- `m2-capture`: 2625.206s, exit 1.
- `rsa-capture`: 1843.202s, exit 0.
- `wrapper-capture`: 2205.424s, exit 1.
- `additive-capture`: 318.597s, exit 0.
- `matrix-validation-capture`: 35.580s, exit 1.
- `supplement-validation-capture`: 7.179s, exit 1.
- `rsa-validation-capture`: 56.487s, exit 0.
- `wrapper-validation-capture`: 10.062s, exit 1.
- `additive-raw-validation-capture`: 13.755s, exit 1.
- `oracle-compile-capture`: 2.976s, exit 0.
- `additive-dispositions-capture`: 7.825s, exit 0.
- `primitive-producer-controls-capture`: 4.927s, exit 0.
- `reference-exception-controls-capture`: 8.156s, exit 0.
- `rsa-controls-capture`: 24.640s, exit 0.
- `wrapper-controls-capture`: 5.989s, exit 0.
- `cfg-controls-capture`: 6.735s, exit 0.
- `mcdc-controls-capture`: 4.002s, exit 0.
- `extractor-controls-capture`: 8.574s, exit 0.
- `bounded-extractor-capture`: 7.907s, exit 0.
- `wrapper-typed-controls-capture`: 0.205s, exit 0.
- `bounded-source-capture`: 4.887s, exit 0.
- `reference-array-codecs-capture`: 4.813s, exit 0.
- `wrapper-codecs-capture`: 5.280s, exit 0.
- `reference-source-witness-capture`: 40.482s, exit 0.
- `m2-source-witness-capture`: 96.021s, exit 0.
- `packet-controls-capture`: 0.296s, exit 0.
- `witness-controls-capture`: 0.358s, exit 0.
- `diagnostic-controls-capture`: 5.361s, exit 0.
- `replay-controls-capture`: 0.293s, exit 0.
- `counted-witness-capture`: 21.540s, exit 0.
- `counted-producer-validation-capture`: 0.440s, exit 0.
- `isolated-d110-repeat-capture`: 125.407s, exit 0.
- `string-bound-controls-capture`: 1.039s, exit 0.
- `scalar-parser-controls-capture`: 0.636s, exit 0.
- `configured-full-gates-capture`: 7646.645s, exit 1.
- `retained-context-full-gates-capture`: 872.956s, exit 0.
- `scalar-model-link-controls-capture`: 2.279s, exit 0.
- `p4-specific-controls-capture`: 48.761s, exit 0.

[Final preflight](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/p7-preflight.json) và [handoff](/Users/hahoangloc/Working/ConcolicTool/acceptance/runs/m3-nl-contexts-20261004-01/handoff-final.json) ghi residual prerequisites: clean full technical/resource/UNKNOWN gates; six context completion trong unchanged bounds; detector triples và sequence/reference/source/Java linkage; dispositions/missing-goal dossiers; correctness/cost proof P6. Any further source change invalidates affected exact-build gates. Freeze/campaign BLOCKED; M3-NL/data/coverage labels giữ PENDING, M3 full pending List. Không milestone acceptance hoặc chuyển milestone.
