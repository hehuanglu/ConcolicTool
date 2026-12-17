# Các gói uỷ quyền cho Sol

Revision proposal-v1. Trạng thái ban đầu của **mọi gói: NOT_STARTED**. Đây là kế hoạch thực hiện tương lai; audit hiện tại không chạy các commands kỹ thuật dưới đây.

## Hợp đồng giao việc chung

Có thể giao bằng câu: **“Thực hiện Pn trong acceptance/plans/m3-no-list-20261004/WORK_PACKAGES.md; đọc README và contracts liên quan; hoàn thành tới exit gate của gói, báo riêng phần blocked.”** Không cần copy cả lịch sử chat.

Trước mỗi gói: đọc FINAL_APPROVAL và required docs theo revision; bảo toàn dirty changes; chọn invariant/reproducer/neighbors/final gate; shared protected snapshot + draft capture trước first red; output mới mỗi run. Dùng jcat-semantic-change khi sửa semantics, jcat-evidence-validation khi kiểm định. Không chạy legacy, không sửa evidence cũ, không tự mở List/fields/helpers/FP/M6–M7 hoặc tăng bounds. Một gói có nhiều phase nhưng chỉ một authoritative change report.

Đầu ra chung: exact inputs/source/config/toolchain/checker hashes; changed files; command/exit/stdout/stderr; raw red/green; reviewed oracle authority; tests đã/chưa chạy; root-cause confidence; actual time/run cost; unresolved defects; bàn giao dependency kế tiếp. Không tạo approval quote; assistant review theo delegation được ghi đúng loại authority.

Mỗi gói phân biệt **implementation-ready** (focused/neighbors xanh, cho phép tích hợp) với **closure-ready** (đã qua relevant full gate trên exact integrated build). Có thể tích hợp P3–P6 rồi chạy full gate một lần ở P7 nếu chưa claim các gói trước là final validated. Không đổi source sau gate mà giữ label eligible.

## P0 — Chốt current state, scope và control plane

**Phụ thuộc:** không. **Effort tương đối:** nhỏ. **Đầu vào:** README/AUDIT/CONTRACTS; FINAL_APPROVAL; M3 workflow; RSA/wbm/experience profiles và latest exact-build evidence.

**Việc làm:**

1. Xác minh hashes so với audit, review chỉ docs/source đổi; nếu drift, ghi delta và điều chỉnh kế hoạch theo evidence.
2. Tạo `acceptance/status/m3-nl-current.json` hoặc artifact tương đương: authority references, scope revision, latest eligible build, stage của từng capability, open defects/tasks và một authoritative report link. Chỉnh index/handoff dẫn về current state, không xoá lịch sử.
3. Chốt matrix M3-NL operation/context; tách no-List checkpoint khỏi full M3. Reconcile six String APIs, wrapper/Math checkpoint, primitive constants với M3 docs cũ. Các gaps mà profile chưa quyết định phải có candidate rõ, không tự out-of-scope do lowerer reject.
4. Record review authority riêng `USER_APPROVAL` và `DELEGATED_TECHNICAL_REVIEW`; pin delegation source và oracle hashes. Generic skill evidence contract v1 không được nhận fabricated user quote. Chọn adapter sidecar/versioned schema cho campaign, giữ consumer cũ tương thích.

**Vùng sửa:** tài liệu/current-state/schema; chưa sửa semantics. **Kiểm tra:** schema/link/hash checks, conflict review; không Java rerun cho docs-only.

**Exit:** một nguồn current state; operation scope và authority rõ; no-List milestone label không mâu thuẫn A06; backlog có IDs/dependencies. **Không làm:** biến báo cáo audit thành acceptance.

**Prompt giao việc:** “Thực hiện P0: chuẩn hoá current state và scope M3-NL từ evidence hiện có. Giữ nguyên lịch sử/approval, chốt operation matrix và authority contract; chưa sửa engine hoặc chạy data. Bàn giao quyết định còn cần scope review riêng nếu có.”

## P1 — Chuẩn hoá inventory và xác định đúng methods trong scope

**Phụ thuộc:** P0. **Effort:** vừa. **Đầu vào:** đủ 272 rows trong `audit/declaration-review-ledger.json`, matrix-v2/raw JDT survey và data gốc.

**Việc làm:**

1. Review từng declaration theo scope contract, không dựa vào RUN/SKIP_HARD một chiều. Giữ tất cả 50 RUN cũ trong review kể cả ERROR. Xem riêng 222 skips: List, API ngoài allowlist, FP/multidimensional/fields/helpers, non-entry, setup gaps, implementation gaps.
2. Thêm stable IDs/provenance, source roots, exact signatures/bindings, all reasons (có thể chồng lấn), scopeDecision và implementationStatus độc lập. Dedupe origin/copy nhưng không bỏ raw inventory.
3. Tạo dependency closure compile theo binding/build facts; kiểm tra đặc biệt buildLcpArray/SuffixArray. Chỉ xử lý compile closure; không thêm inline/mock để method bỗng runnable.
4. Chốt instances/constructors/initialization prerequisites; không đổi modifiers hoặc loại code từ source file để compile dễ hơn.
5. Chọn core representative 8–12 methods theo feature/defect diversity (con số đề nghị, không acceptance scope), full scoped set và challenge set mới. Core cần primitive, CRLF, String null/alias, array mutation, wrappers nếu data có; thiếu feature phải bổ sung fixture riêng ngoài benchmark denominator.

**Đầu ra:** normalized scope ledger versioned; closure manifest; proposed benchmark profile và exclusion report; số methods cuối có căn cứ. Original source bytes giữ nguyên.

**Kiểm tra:** completeness 141/272/22; one-to-one mapping; hashes; no unresolved IDs; predicates scope được review; frontend/compile preparation trên copies nếu cần theo authorization hiện hành; chưa concolic campaign. Row không runnable vẫn lưu trong scope.

**Exit:** mọi row có decision hoặc candidate quyết định cụ thể; NEEDS_REVIEW phải đóng trước P7. In-scope defects không bị lọc bỏ. **Gate pause cục bộ:** nếu thật sự cần mở helper/List/fields, giữ DEFERRED_SCOPE và tiếp tục phần độc lập.

**Prompt:** “Thực hiện P1, lọc scope theo contract M3-NL, không theo độ chạy được của engine. Bàn giao ledger đủ 272 declarations và source closure đúng; giữ methods lỗi thuộc phạm vi làm backlog, không sửa data gốc.”

## P2 — Sửa checker source spans và contract preflight

**Phụ thuộc:** P0; có thể thực hiện trước khi P1 hoàn tất. **Effort:** nhỏ. **Đầu vào:** tám CRLF attempts, validator line 111, frozen source maps.

**Việc làm:** đọc source preserving raw newlines/encoding; dùng UTF-16 offsets đúng JDT. Rà chỗ tương tự trong checker liên quan. Thay AssertionError mơ hồ ở contract boundary bằng diagnostic có node/path/offset/expected length. Không nới invariant hoặc bỏ span check.

**Controls:** LF/CRLF/mixed line endings, BMP/non-BMP surrogate pair, empty/malformed source, out-of-range span thật, path traversal/hash mismatch; nguồn CRLF hợp lệ pass, corrupt span vẫn fail. Dùng source fixtures nhỏ trong checker suite, không sửa protected data.

**Revalidation:** chạy checker mới lên tám bundles cũ vào validation directory mới; giữ ERROR lịch sử và ghi verdict mới theo exact checker hash. Nếu bundle còn lỗi khác, report lỗi đó; không tự cấp coverage. Không cần rerun Java chỉ vì checker sửa.

**Exit:** full affected checker suite+controls; reviewed source spans; không mất coverage goals; no false-pass. **Final gate:** checker regression; chỉ khi campaign kết hợp cần full P7, không full Java ở gói này.

**Prompt:** “Thực hiện P2: tái hiện và sửa CRLF/UTF-16 source mapping của checker, revalidate tám attempts bằng output mới. Giữ raw verdict/source, không chạy lại engine nếu artifacts đủ.”

## P3 — Hợp nhất typed observations cho mọi replay

**Phụ thuộc:** P0. **Effort:** vừa. **Đầu vào:** `JavaReplay`, `JavaBranchReplay`, `ReplayObservation`, `ReplayContract`, primitive d064 raw evidence.

**Invariant:** mọi completed replay thu actual outcome đúng type và exception từ một invocation; primitive-only/void cũng có artifact, pre-state khác expected post-state. Existing reference aliases/mutation phải giữ nguyên.

**Việc làm:** thiết kế schema dùng chung, primitive outcome encoding có width/sign/boolean/char chính xác, void explicit, exception exact class, roots empty hợp lệ. Original/instrumented đồng nhất contract; validator/extractor đòi actual artifact đúng kind thay marker-only. Không dựng observation bằng expected value hoặc invoke target lần hai chỉ để đo.

**Red/controls:** primitive return khác expected, primitive exception sai subtype, void effect observation theo scope, long min/max/char high unit; missing/corrupt actual; mutating array/alias neighbors; target invocation counter một lần. Same output nhưng trace sai vẫn phải fail trace.

**Exit:** d064 reproducer không còn evidence hole; negative controls từ chối missing actual; reference/array/String/wrapper neighbors không regression. Focused + full affected checker suite; final exact-build full JUnit/profile tích hợp ở P7 nếu chưa chạy trong gói.

**Prompt:** “Thực hiện P3 để primitive-only/void/exception replay có actual typed observations theo cùng contract với reference. Tái hiện d064, giữ single invocation và oracle độc lập, không sửa expectations.”

## P4 — Đóng DGN-1 còn thiếu và tạo diagnostic packet hữu dụng

**Phụ thuộc:** P0, P2; phối hợp P3 cho actual outcome. **Effort:** vừa–lớn, chia P4a/P4b.

**P4a, tối thiểu trước tiếp tục campaign:** audit từng P1 detector so plan §7.6; positive/adjacent/missing-evidence control; structured process receipt phân biệt compile error/deadline/cancel; exact-build controls và Counted witness linkage đủ nếu muốn CONFIRMED. Đừng làm lại detectors đã có evidence phù hợp.

**P4b, hỗ trợ sửa lỗi:** triển khai packet contract §5: same query/build links, typed UTF-16 input graph (sửa STRING_SEQ:0), first divergence node+occurrence, terms provenance, nguyên nhân confirmed/suspected, next probe. Packet builder đọc artifacts; không tự execute commands lấy từ manifest. Sinh human-readable incident summary từ structured packet. File missing giữ NOT_PRODUCED/DIA-002.

**Boundary rules:** SOL-005 giữ nghĩa consistency detector; xác định replayKind=INTERPRETER/JAVA_ORIGINAL/JAVA_INSTRUMENTED. Stage detection không là root cause. Nếu cần Java replay candidate rejected, output riêng, diagnostic budget riêng, không thay run cũ/coverage.

**Controls:** unrelated SAT/model/query; same node khác iteration; String surrogate/NUL payload; null vs empty vs alias; corrupt graph; missing Java trace; compile timeout vs genuine compiler diagnostics; negative EXP-005 khi không có goal witness; positive confirmed witness link theo contract. Không triển khai toàn P2/P3 taxonomy ít dùng.

**Exit:** DGN-1 gate từng mục có evidence hoặc explicit BLOCKED; packet giúp người đọc tái dựng case mà không cần đoán từ prose; structured snapshot đủ. Foundation-ready chỉ khi full required regression đã chạy; selected xanh chưa đủ.

**Prompt:** “Thực hiện P4a rồi P4b, tái dùng DGN-1 hiện có. Bổ sung controls còn thiếu và packet first-divergence, tách interpreter mismatch khỏi Java trace. Không tự kết luận solver/root cause từ tên stage.”

## P5 — Sửa defect family String/null/Object conversion

**Phụ thuộc:** P4 packet tối thiểu; P3 cho evidence final. **Effort:** vừa, rủi ro semantic cao.

**Đầu vào:** AUDIT A4; d110/d133 raw input-1, query-5/query-7, prefix artifacts; `PrimitiveLowerer`, `PrimitiveExecution.convert/STRING_EQUALS`, reference types/terms.

**Làm trước fix:** lập hypothesis record null concrete→Object metadata mất symbolic String content; đọc Java11 invocation conversion/equals contract; minimal method dùng equals(Object) rồi nhánh non-null/length. Tái hiện seed→SAT model→interpreter mismatch cùng query; test không phụ thuộc solver chọn đúng một model cụ thể nếu có thể dùng model được pin làm witness bổ sung.

**Semantic invariant:** sự thay đổi null/non-null/alias giữa candidates phải được symbolic representation mô tả; concrete seed không được xoá type/content dependency cần cho các model khác. Null literal thật, known non-String Object argument và symbolic nullable String là ba trường hợp khác nhau.

**Controls/neighbors:** cả hai null, một null, alias, distinct equal/unequal content, swapped params, local/ternary/return conversion, UTF-16; wrapper equals(Object), null unboxing, array alias và derived identity guards. Java gốc/instrumented + typed graphs + prefix checks đều cần; không mock equals, không ép roots distinct, không chỉ catch mismatch rồi bỏ candidate.

**Exit:** invariant reproduced red, fix có explanation/source oracle; hai data methods cả hai modes chạy hợp lệ theo scope hoặc còn lỗi mới được tách; sai input/trace controls bị bác. Không claim tất cả alias bugs đã hết từ bốn attempts. Full required M2/RSA/wrapper/additive gates ở revision tích hợp P7.

**Prompt:** “Thực hiện P5: kiểm chứng giả thuyết null→Object conversion làm String.equals mất symbolic dependency. Chỉ sửa sau red; giữ alias/null domain; đóng bằng Java oracle và neighbors, không sửa oracle hoặc bỏ candidate lỗi.”

## P6 — Giảm compile/replay cost mà giữ nguyên semantics và budgets

**Phụ thuộc:** P3; P5 xanh focused trước đo so sánh cuối. **Effort:** vừa–lớn, thực hiện có điều kiện.

**Bước 1, đo:** timing breakdown 17 unfinished compile modes; same source/build/config/machine, giữ health/load metadata, đo cold/warm rõ. Query time, frontend, compile source, compile driver, process startup, replay và artifact I/O riêng. Không suy OOM từ 137. Tách correctness failure khỏi performance/resource receipt.

**Bước 2, prototype rẻ:** reuse compile target source/observation support theo content hashes, compile driver riêng; original và instrumented compilation caches riêng. Driver hiện nhúng concrete inputs/assertions, vì vậy cache chỉ theo method/source là sai. Key phải bao gồm source closure/instrumentation bytes, generated driver, toolchain/compiler version, classpath jar hashes, flags/release/processors, runtime support và contract version. Không cache execution outcome/trace/model; fresh JVM/workdir/replay observation vẫn giữ.

Nếu split compilation không đáng lợi hoặc quá phức tạp, thử prepared driver nhận typed serialized inputs với đầy đủ decoding controls trong prototype riêng, rồi mới cân nhắc product. Không làm hai thiết kế lớn đồng thời.

**Controls:** source/helper/driver/input/oracle/classpath/toolchain changes invalidate; cache partial/corrupt/stale/collision fail; no cross-run input/state reuse; retained failure receipts. Exception/init/alias behavior phải giống; warm-cache speedup ghi riêng cold run. Product deadline 60s và query 5s không đổi.

**Exit quyết định:** chọn một thiết kế dựa measured wall/compile reduction và correctness controls; hoặc dừng prototype có bằng chứng lợi ích không đủ, cập nhật residual deadline debt. Không claim DATA_CLEAN nếu 17 cases vẫn technical/evidence failures. Scheduler/worker count dùng kiểm soát tài nguyên; không mở M6 isolation claim.

**Prompt:** “Thực hiện P6 theo measured prototype, ưu tiên compile reuse giữ exact keys và fresh replay. Giảm chi phí trong budgets hiện hành; không tăng deadline, cache kết quả hoặc loại methods chậm.”

## P7 — Freeze bộ data chuẩn và baseline tích hợp mới

**Phụ thuộc:** P1–P5; P6 quyết định xong/được tích hợp nếu chọn. **Effort:** vừa + machine time.

**Preflight bắt buộc:** scope ledger không unresolved; all in-scope prerequisites có disposition; representative modes kiểm tra primitive/refs/void/exception/CRLF/non-BMP/closure/deadline/missing trace; build and observation contract identity nhất quán. Chọn strategy/profile/seed/bounds và goals trước khi nhìn evaluation mới.

**Final exact build:** full unfiltered JUnit + compile/domain boundaries; full M2 176+84, complete RSA 154 và wrapper 138, additive 32 theo profiles hiện hành và supplements của fixes mới; configured fresh repeats + all affected validators/corruption controls. Số jobs thay đổi chỉ theo versioned profile review, không cắt scope để giữ các con số này. DGN requirements riêng phải đạt. List regression có sẵn chạy nguyên; nếu đỏ thì BLOCKED dependency, không vá List ngoài user scope.

**Commands:** dùng `change_session.py docs/run`, `run_m2.py --build-only` và runners/profile validators hiện có theo M2/M3 workflow. `experience_session.py` và campaign helpers hiện hard-code BASE của run cũ: cần tham số hoá `--session/--manifest/--build`, output exclusive-create và dry-run manifest trước tái sử dụng. Không gọi script cũ với assumption nó tự tạo session mới.

**Evaluation:** một manifest mới, tất cả in-scope entries hai modes theo contract, complete ledger kể cả failure; mọi retry thành attempt mới liên kết lý do, không cherry-pick best result. Freeze code/checker/model/bounds; phát hiện bug ghi defect rồi sửa ở development revision kế tiếp. So với baseline cũ trên common source/goals; entrants/exclusions tách riêng, không so hai % với mẫu số khác.

**Exit:** normalized dataset version có provenance và complete outcomes; baseline mới technical status rõ, chưa ép green. Nếu gate/preflight fail, chưa gọi campaign eligible; sửa prerequisite rồi output/gate mới.

**Prompt:** “Thực hiện P7: tạo session mới có tham số, chạy full gates trên exact integrated build rồi freeze/evaluate corpus M3-NL. Không dùng hard-coded session cũ, không chọn lại denominator sau thấy kết quả.”

## P8 — Vòng sửa lỗi và nâng coverage theo nguyên nhân

**Phụ thuộc:** P7. **Effort:** lặp có kiểm soát; chưa thể ước lượng tổng trước baseline.

Mỗi iteration chọn một defect family hoặc nhóm missing goals cùng cơ chế:

1. **Triage:** ưu tiên incorrect semantic result/prefix/trace > evidence/setup failures > replay resource > in-scope unsupported > missing reachable goals. Dùng incident ID, ảnh hưởng và centrality, không chỉ % phủ thấp. Với UNKNOWN giữ nguyên UNKNOWN.
2. **Phân biệt nguyên nhân:** packet→source witness→reproducer. Goal trong current bounds đã có Java witness nhưng chưa được sinh cần audit queue/negation/seenInputs/seenQueries và bound truncation. Kiểm tra equality/state key đúng semantic input; không dedup theo input text mất heap content/alias.
3. **Repair hoặc disposition:** theo semantic skill; nếu chứng minh bound/strategy limitation thì giữ PARTIAL và goal-level evidence. Nếu infeasible cần proof/source argument đúng profile. Không có bằng chứng thì UNRESOLVED.
4. **Test:** focused red/green + negative/neighbor suite, replay original+instrumented, stage/diagnostic/coverage validators. Giữ reproducers đã phát hiện như regression fixture có provenance; đừng tăng benchmark denominator bằng chính các fixtures đó.
5. **Integrate:** nhóm một số fixes không xung đột thành revision; full appropriate gates một lần khi chốt; evaluate toàn scoped set trước closure. Product change invalidate affected validation; checker-only chỉ revalidate bundles phù hợp.
6. **Review cost:** goal mới được witnessed, technical defects đóng/mở lại, duration/query/compile changes, artifact bytes, false diagnosis. Nếu hai iterations không có progress, báo cause và next measurement; không tiếp tục blind retries.

**Coverage improvement candidates, chưa mặc định triển khai:** goal-directed seed corpus từ Java witnesses (tag discovery origin, report guided vs automatic riêng); ưu tiên candidate có uncovered goal; xử lý bounded candidate không chặn queue; solver-equivalent simplification có Java/negative oracle. Explorer algorithm thay đổi trong scope kỹ thuật M3 nhưng policy/bounds/oracle thay đổi phải review riêng. Không nâng loops từ 3 để làm % đẹp.

**Exit mỗi family:** verified fix hoặc residual limitation có hồ sơ kiểm chứng; không “có report” là xong. **Exit toàn P8:** technical errors=0, in-scope unsupported=0, missing required evidence=0, mọi missing goal có disposition theo CONTRACTS §7; residual limits cần trình tác động/cost. Nếu không đạt, bàn giao trạng thái cụ thể, không tự gọi mục tiêu hoàn thành.

**Prompt:** “Thực hiện một iteration P8, chọn family có impact cao nhất từ baseline mới, đi hết reproduce→fix→verify→disposition. Không đổi domain/goals để nâng coverage; báo rõ Sol cần làm gì tiếp nếu còn unknown.”

## P9 — Closure và bàn giao vận hành phát triển

**Phụ thuộc:** P8 và final exact-build gates. **Effort:** nhỏ–vừa + final machine time nếu source đổi.

**Deliverables:**

- capability/operation matrix cuối, mỗi entry trỏ evidence exact revision;
- full corpus manifest+ledger, technical-clean result, per-method BRANCH/MCDC và missing-goal dossiers;
- defect registry: không còn in-scope technical defect hoặc unresolved goals được che;
- diagnostic readiness: detector controls, precision/known limits, packet examples cho semantic defect, harness error, resource limit và confirmed exploration limit;
- baseline preservation và source/runtime/checker identity, regression/repeat results, original failures giữ nguyên;
- workflow một entrypoint, command templates có fresh-output protection, task handoff và measured cost; skill updates chỉ link contract đã ổn định và regression của skill khi đổi checker/script.

**Closure labels:** đánh giá riêng M3-NL_READY, DATA_TECHNICALLY_CLEAN, COVERAGE_TARGET_READY; full M3/List còn deferred. Nếu một label chưa đạt, ghi exact blockers và phần hoàn thành. Không tự ghi user acceptance, M4 handoff/M6/M7/merge/deploy/cutover.

**Prompt:** “Thực hiện P9: đối chiếu tất cả exit contracts với raw evidence cuối, báo ba trạng thái độc lập. Đóng gói quy trình để Sol tiếp tục dùng; không nâng technical-ready thành user milestone approval.”

## Quy tắc tiết kiệm thời gian khi thực hiện

- Một writer cho semantic core tại một thời điểm; không giao hai fixes độc lập cùng sửa PrimitiveExecution nếu chưa có integration owner. Kế hoạch không yêu cầu multi-agent hay tạo chat tự động.
- P2 là quick win chi phí thấp; P3/P4 đóng lỗ hổng phép đo; P5 sửa symptom rõ trước campaign; P6 đầu tư theo compiler receipts.
- Không tạo thêm skill trước khi workflow có 2–3 lượt dùng thật. Tài liệu cần mới: current state, scope/dataset contract, failure packet, defect/goal ledger; mở rộng assets đang có thay tạo nhiều nguồn truth.
- Một evidence session cho change interval; snapshot dùng chung giữa hai skills, verify cuối. Không copy recursive toàn `acceptance/runs` vào chính nó; bảo toàn saved trees, reuse pinned inventories chỉ theo policy integrity được review. Nếu thay cơ chế snapshot cần benchmark/controls riêng, không chỉ tin mtime.
- Full Java/profile gates cho final integrated revision; focused subset được ghi FEEDBACK_ONLY. Docs/checker changes không tự mở cả JVM matrix. Không thay full gate bằng selected retry.
- Không đặt tổng giờ hay giá tiền cho chiến dịch chưa biết remaining goal causes. Dùng observed phase costs trong README để budget mỗi full checkpoint; giữ riêng human/agent work, elapsed time và summed subprocess time.
