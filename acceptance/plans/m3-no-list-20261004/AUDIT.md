# Audit: nền kỹ thuật, dữ liệu, evidence và quy trình

04/10/2026 · proposal-v1 · source/evidence review, không phải kiểm định lại toàn engine.

## Phạm vi đọc và độ chắc chắn

Đã đọc ledger approval, acceptance criteria, semantic profile, toolchain/reference README, validation index, implementation plan; các phần kiến trúc liên quan; M2/M3 workflows, review workflow M2, hai skills và evidence contract; DGN-1 plan/change; experienceData report và raw manifest/review/summary; phần liên quan của RSA audit/closure, wrapper closure; lịch sử root-cause/spike. Source review tập trung frontend conversion, interpreter/reference inputs, explorer, replay, diagnostic/reporting và harness/checker.

Inventory: 42 main Java files (5.043 dòng), 41 test Java files (3.661 dòng), 101 harness Java/Python files (6.180 dòng). Hash toàn bộ 83 source/test files và các docs/harness được khai báo; không tuyên bố đã review từng dòng của tất cả files. Đọc raw prefix/query/model/trace của hai String cases; receipt compile/replay toàn evaluation; manifest và verdict từng attempt. Các nhánh legacy/services/M4–M7 được đánh giá theo tài liệu, không audit toàn bộ code service hoặc chạy project thật. Không đọc hết gần một triệu artifacts lịch sử, không chứng nhận mọi oracle/CFG/model đã lưu.

Chỉ tạo gói kế hoạch mới. Không sửa engine, harness sản phẩm, oracle, data gốc hay evidence cũ; không chạy Java/Maven/Z3/legacy runner. Snapshots corpus/spike/manifest/data được lấy sau pha đọc ban đầu và trước khi tạo deliverables; hashes selected sources/evidence trước/sau kiểm tra interval lập tài liệu. Không dùng chúng để khẳng định preservation của mọi historical run hoặc cả million-file tree.

## A1 — Nền code đủ để sửa theo vertical slice, chưa đủ để coi M3 đã ổn

**Đã quan sát:** frontend/solver/domain tách packages; typed reference pool, heap/value graph, StringTerm Seq<BV16>, ArrayTerm, typed codecs, original/instrumented replay, coverage và failure ledger đã tồn tại. Current 83 source/test files khớp source manifest build full-green gần nhất; kiểm tra này không chứng minh class files mọi run hay môi trường hiện tại đã được tái kiểm định.

Giá trị sử dụng: giữ base code, các profile/checkers/oracles làm regression assets. Không rewrite engine hoặc chia ngay thành nhiều Maven modules. Những phần nhạy cảm đang tập trung ở `PrimitiveExecution`, `PrimitiveLowerer`, `PrimitiveCheck`, `JavaReplay`; chọn fix theo invariant liên tầng, thêm interface nhỏ khi fix đòi hỏi, tránh refactor toàn bộ cùng lúc với semantic repair.

**Khoảng trống:** profile green chưa bao phủ mọi composition của data. Không dùng số tests 236 hoặc PASS của profile để tính % M3 completion. RSA từng phát hiện pre-state bị thay bằng post-state và thiếu alias observations; các lỗi đó đã được sửa ở checkpoint sau, không mở lại như backlog hiện tại. List ternary/null-varargs từng chặn full suite, đã được sửa tối thiểu trong wrapper checkpoint. Đọc “List red” ở tài liệu 30/09 không có nghĩa build 03/10 còn đỏ.

Nguồn: `VALIDATION_INDEX.md`; `acceptance/REFERENCE_STRING_ARRAY_CLOSURE_20261003.md`; `acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md`; `audit/summary.json`.

## A2 — Bộ data hiện có là nguồn phát hiện lỗi tốt, chưa là chuẩn M3

Survey AST/binding đủ 272 declarations, owner/descriptor/receiver/conversion/source hash đã có; nên tái dùng. 50 RUN là eligibility của build cũ trong một chiến dịch, không phải định nghĩa “tất cả methods thuộc M3”. 222 SKIP_HARD trộn constructors/main/private entries, unsupported API/types/state, thiếu closure và giới hạn implementation.

Ví dụ `LongestRepeatedSubstring#buildLcpArray(String,int[])` bị skip do copy own file không đủ `SuffixArray` để compile. Đây là prerequisite/setup gap, không chứng minh thuật toán hay body ngoài scope. Khắc phục source closure không cấp quyền inline/chạy helper algorithm: compile dependency và execution support phải phân biệt.

Chuẩn hoá nên dùng manifest + bản sao byte-identical, không sửa source trong `original-tool/experienceData`. Không đổi CRLF sang LF để né checker; không thêm preconditions sorted/nonempty/ASCII/positive từ tên bài; target exceptions đúng Java là outcome hợp lệ. Nếu cần derived fixtures đã rút gọn, giữ riêng với provenance và oracle, không thay bản gốc. Quyền phân phối lại dữ liệu upstream/license phải được xem trước khi publish; audit này chỉ dùng nội bộ, không đề xuất publish.

## A3 — Cần sửa phép đo trước khi kết luận mức đúng/sai

33 lỗi sau review được phân nhóm rời nhau theo attempt IDs trong `audit/summary.json`:

- **8 CRLF checker**: source mapping so JDT UTF-16 offsets với `read_text()` đã universal-newline normalize. Raw InsertionSort 555 UTF-16 units, normalized 534, 21 CRLF; spans nằm trong raw source. Source tại `acceptance/harness/validate_cfg_run.py:111` vẫn dùng cách đọc này. Sửa checker, không sửa data. Revalidation phải ghi phiên bản checker mới và giữ verdict lịch sử.
- **2 thiếu actual typed observation**: `nthManShanksPrime` cả hai modes. `JavaReplay.verify` chỉ emit actual-pre/post-state trong nhánh `references`; primitive branch dùng assertions/marker. Assertions vẫn có ích, nhưng thiếu artifact được yêu cầu cho campaign. Không diễn giải thành sai thuật toán target.
- **4 prefix mismatch**: strStr/findLUSlength, hai modes. Có cùng-query SAT, roots alias `REFERENCE:1`, expected equals false nhưng interpreter thấy true. Đây là violation cần sửa; chưa chứng minh Z3 có bug.
- **17 compile chưa hoàn tất**: receipts `exit=137, finished=false`; job deadline hết phần còn lại phù hợp với code `JavaReplay.command`. Có receipt chỉ còn khoảng 0,225 giây. Không đủ căn cứ nói OOM, Java syntax error hoặc limitation của thuật toán.
- **2 UNKNOWN**: InterpolationSearch BRANCH và compareVersion BRANCH, reason timeout. Tách solver resource limitation khỏi compile overhead; không đổi UNKNOWN thành UNSAT/infeasible hoặc “đã chứng minh do thuật toán”.

67 mode còn lại chỉ là observed bounded coverage. Có 17 MCDC 0%, vì vậy “xóa 33 ERROR” chưa đồng nghĩa mục tiêu độ phủ cao hoàn thành. Đánh giá goal-level còn bắt buộc.

Nguồn chính: `acceptance/runs/experience-data-20261003-01/final-report-verdict-review.json`, `data-checker-crlf-diagnosis.json`, `evaluation/*/output`, `EXPERIENCE_DATA_RUN_REPORT_20261003_01.md:175`.

## A4 — Một giả thuyết symbolic cụ thể đáng ưu tiên

**Raw facts:** `d133-BRANCH/output/input-1/pre-input-graph.json` có a là String rỗng, b=null. Model trace cho equals false chứa `(BOOL const:0)`. `query-7/constraints-requested.txt` tiếp tục prefix bằng phủ định các hằng false; model chọn a=b=1, cả content rỗng. `prefix-replay.json` xác nhận divergence tại equals.

**Source facts:** `PrimitiveLowerer` chuyển argument của `equals(Object)` sang Object. `PrimitiveExecution.convert` khi concrete `bits==0` tạo reference metadata theo type đích, không giữ StringTerm/reference descriptor cũ; nhánh STRING_EQUALS trả literal false nếu metadata type không phải String. Non-null Object conversion lại giữ reference cũ.

**Inference, chưa runtime red/green:** null concrete state có thể làm mất symbolic type/content khi chuyển sang Object, khiến constraint đặc thù seed bị dùng như sự thật cho model non-null tiếp theo. Đây phù hợp với trace trên và giải thích alias mismatch rõ hơn giả thuyết “Z3 sai” hoặc “tất cả String identity sai”. Cần test null→non-null, alias/distinct equal content, khác content, String/wrapper equals và conversion contexts trước khi kết luận root cause. Không vá bằng ép hai String khác identity hoặc thêm constraint từ concrete result.

Ngoài ra, `PrimitiveCheck` ghi `sort + ':' + bits` vào prefix concreteInput; với STRING_SEQ thành `STRING_SEQ:0`, mất UTF-16 payload trong artifact đó. Raw model vẫn còn, nên không nói toàn bộ evidence đã mất; nhưng bundle hiện chưa tự đủ cho người hỗ trợ sửa lỗi.

## A5 — Diagnostic đã có detector, chưa là trợ lý chẩn đoán hoàn chỉnh

Có 14 stage verdicts, append-only events, confidence, query links, corruption controls và causal NOT_RUN. P1 report DGN-1 ghi PARTIAL: thiếu adjacent/missing-evidence controls ở vài detector, witness linkage chưa đủ cho EXP-005 confirmed. Full JUnit nay xanh không tự đóng các mục thiếu này. Cần delta audit và exact-build validation theo gate DGN-1, không rebuild lại toàn hệ thống diagnostic.

`SOL-005` kiểm tra requested prefix với `PrimitiveExecution.run`, trước khi candidate vào queue và Java replay. Nó là phép kiểm tra consistency của model/interpreter, không phải Java trace độc lập của candidate lỗi. `TRC-004` là kênh khác. Diagnostic phải nêu observation và confidence, thêm first-divergence site/occurrence, typed input graph, constraint provenance, raw query/model và Java trace khi thu được. Không gọi defect ở stage SOLVER là root cause của solver library.

Một số classification vẫn dựa vào substring của exception message. Driver compile timeout ném `JAVA_COMPILE_FAILED` dễ bị gán DRV-002 như compile error; cần structured failure kind/receipt trước, message chỉ là nội dung. Đây là sửa precision, không cần taxonomy hàng trăm mã hay AI tự sửa tự chứng nhận.

## A6 — Học từ quy trình cũ

**Giữ:** nguồn Java 11 độc lập; raw red/green; immutable evidence/freeze; exact-build gates; negative/corruption controls; không đổi null/oracle để xanh; selected feedback khác full gate. Việc hạ 69/31 thành 67/33 ở review cho thấy kiểm tra độc lập có giá trị.

**Sửa cách điều phối:**

1. Trước campaign, preflight contract phải chạy trên mẫu primitive-only, null/non-null refs, void/mutation/exception, CRLF/UTF-16, deadline và closure multi-file. DGN-1 từng đặt gate trước data thực nhưng report foundation chưa ready; chiến dịch data đã cho findings hữu ích song không nên được dùng làm chứng nhận diagnostic ready.
2. Freeze chỉ dùng cho evaluation cuối. Trong development, cho phép fresh red/fix/replay theo version; không áp policy “một attempt, không sửa sau freeze” lên toàn vòng phát triển, cũng không sửa benchmark đang frozen.
3. Gom lỗi theo invariant, không chữa từng method độc lập. Prefix mismatch trên hai methods có thể cùng defect family; CRLF tám attempts là một checker defect.
4. Không lặp full gates sau mỗi thay đổi nhỏ; tận dụng build eligibility và checker-only reuse có hash/contracts. Tuy nhiên source đổi thì kết quả cũ không chứng nhận source mới.
5. Một status registry hiện hành trỏ về historical reports. Index/plan hiện có nhiều mục “hiện tại” thuộc các thời điểm khác nhau; generic evidence contract v1 còn yêu cầu user quote trong review, trong khi M3 có delegated oracle review. Không giả user quote: ghi đúng review authority bằng sidecar/schema versioned, giữ historical validator contracts nguyên nghĩa.
6. Dùng receipt và payload có cấu trúc; failure audit thủ công không nên là bước bắt buộc mới biết thực chất run đã thiếu observation.

## A7 — Đóng góp và chuẩn hoá từng tài nguyên

- **Base code:** baseline sản phẩm theo source hash, capability matrix theo signature/context và defect registry. Không gắn maturity chỉ theo tên class hoặc plan kiến trúc.
- **Hai skills:** tiếp tục dùng nguyên vai trò; thêm link tới workflow/contract mới khi đã kiểm chứng P4/P8. Không cần skill thứ ba ngay. Chuỗi “triage→reproduce→repair→verify” nên ổn định qua 2–3 defect families trước khi đóng gói thành skill nếu còn thao tác lặp; skill không thay checker/oracle.
- **Data:** inventory gốc + eligibility độc lập implementation + versioned execution manifest + source closure; map declaration→feature→goals→runs→defects. Có core nhanh, full benchmark và held-out challenge (đã đọc evidence cũ thì chỉ gọi held-out từ revision mới, không giả mù hồi tố).
- **Experience report:** baseline chiến dịch đầu, giữ nguyên và liên kết campaign sau để đo tiến bộ. Không sửa những ERROR cũ thành PASS khi fix checker/code.
- **Profiles/oracles/checkers:** tài sản có giá trị cao hơn tổng test count. Đưa preconditions, authority, oracle revision, missing-evidence controls thành hợp đồng máy kiểm tra được.
- **DGN:** detector và raw correlation sẵn có làm nền; bổ sung evidence packet/diff/first divergence thành công cụ hỗ trợ phát triển. Đề xuất nguyên nhân phải kèm evidence, mức chắc chắn và test phân biệt giả thuyết.
- **Reference cache:** giữ pin Java 11, đọc phần liên quan từng invariant; không tải thêm full JDK/JVMS/dependencies cho kế hoạch này.

## Hạn chế còn mở của audit

Không đưa con số methods M3-NL cuối cùng: cần review lại 222 skips bằng scope contract và AST facts, không thể suy từ một regex hay allowlist runtime. Không có fresh proof nguyên nhân String, hiệu quả compile cache hoặc exhaustive infeasibility của missing goals. Không thể kết luận mọi uncovered goal đều là thuật toán. Các unknown này được chuyển thành work packages có điểm kết thúc, không che bằng phần trăm maturity.

## Kiểm tra bàn giao của lượt audit này

[Verification receipt](audit/verification.json): 4.467 pre-existing input files được hash/pin không đổi trong interval; corpus (148 files), spike-results (72), CORPUS_MANIFEST (1), experienceData (163) verify UNCHANGED; không local Markdown link hỏng trong gói. Đây là inventory/read-only verification, không phải toàn bộ triệu-file saved evidence certification.

Chạy read-only `legacy-audit spike-results` bằng evidence skill: exit 2, LEGACY_INCOMPLETE như contract; không nâng historical process success thành semantics. Chạy lexical domain boundary scanner: exit 0, NO_DIRECT_REFERENCES_FOUND; không thay compilation/dependency architecture proof. Raw JSON giữ tại `audit/legacy-audit.json` và `audit/domain-boundary.json`. Không chạy Java hoặc test sản phẩm. Canvas được review theo SDK declarations, chưa xác minh render/runtime typecheck.
