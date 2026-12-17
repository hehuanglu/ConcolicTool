# JCAT — tiêu chí nghiệm thu

Revision: **final-review-v1 / 2026-09-03 — ĐỀ XUẤT, CHƯA CHẠY**. Các tiêu chí này là yêu cầu cho engine mới, không mô tả spike đã pass. D01–D17 ở [FINAL_APPROVAL.md](FINAL_APPROVAL.md) là policy nguồn.

## A01 — Oracle và evidence integrity (M0)

Mỗi case có source/config/toolchain hashes, expected behavior, branch goals, oracle revision, reviewer status. Mỗi run có thư mục riêng; thiếu artifact là `NOT_PRODUCED`, không copy artifact tồn tại từ case trước. Mỗi log/model/driver/trace chứng minh run ownership. Snapshot hai lần determinism có logs riêng. Baseline byte-identical trước/sau harness run. Không có full artifact do engine legacy chưa emit thì giữ trạng thái missing; không dựng bằng chứng giả.

## A02 — Semantic identity và architecture boundaries (M1)

Domain không import `org.eclipse.jdt`/Z3; SourceRef chỉ có IDs/span; frontend giữ AST/binding. Method dispatch dùng resolved signature/owner hierarchy/invocation kind, stable receiver reference. Tests gồm shadowed names, overloaded methods, copied descendant, synthetic lowered expression, custom class có `size/get`, hai List cùng generic type. Unresolved binding trả diagnostic, không pass nhờ textual heuristic.

## A03 — CFG và evaluation order (M2, M4)

Golden CFG/source mapping cho if/ternary/assignment/logical, short-circuit side effects, for/while/do/enhanced-for, break/continue/return. Replay branch trace join bằng NodeId. Synthetic node không dùng span -1 như source thực; phải trỏ origin construct + lowering role. Array enhanced-for và List enhanced-for là hai fixtures khác nhau. Logical assignment case phải compile được source generated.

## A04 — Integral semantics và constraint lifecycle (M2, M5)

Java oracle cho zero/negative/min/max, overflow, narrowing/promotion, shift signed/unsigned và shift distance, division/remainder edge cases. Empty path constraints = true; symbolic index bounds không NPE khi là constraint đầu tiên. Solver trả SAT/UNSAT/UNKNOWN/ERROR phân biệt, đóng context trên cancel/error. Không so solver string rồi tuyên bố equivalent; replay concrete values và assertions kiểm tra kết quả/exception.

## A05 — Stage contract, null và typed codec (M2, M3)

Result lưu `process`, `solver`, `materialization`, `driver`, `oracle` statuses theo case/path, không chỉ một boolean success. Giá trị null thật khác unresolved/unsupported/conversion error. Test round-trip domain value → runtime và domain value → emitted Java compile/run → decoded canonical result. Empty List trả -1 ở corpus; nonempty List trả phần tử đầu. Array content canonical, không identity string. Internal parse error fail stage và không tạo test null thay thế.

## A06 — String/collection semantics (M3)

Hai String cases replay đúng oracle; thêm empty, substring boundary, charAt out-of-bounds, escaping/UTF-16 fixtures. Với normal path ràng buộc bounds phải đúng; exceptional inputs ghi outcome theo profile. Hai Lists cùng type có size/content khác nhau phải giữ độc lập; alias tới cùng List phải giữ identity. Non-List `size/get` không được đi vào library model List. Empty vs nonempty branch goals được kiểm tra riêng.

## A07 — Heap và bounded exploration (M4)

Hai object corpus cases + fixture alias/shadow/field trên hai instances có Java replay oracle. Fork path không rò writes. Loop bound/call depth/path count/domain length và seed được ghi/hash. Chạm bound không chứng minh infeasible nhánh bên ngoài; `PARTIAL` có danh sách goals chưa đạt. Các mục tiêu trong profile phải có witnesses hoặc proof infeasible; không đơn thuần bỏ qua branch khó.

## A08 — Calls, drivers và relocation (M5)

Hai mock cases và hai package cases compile/replay đúng, bao gồm cross-package import và qualified reference. Mock plan pin owner/signature/call-site/order/return type; object return fixture có field expected. Call ngoài policy báo unsupported, không vô tình gọi network/filesystem trong symbolic analysis. Driver/canonical trace mang NodeId; coverage mapping không regex method text. Constructor mocking không được quảng bá trong v1.

## A09 — Determinism (M6)

Chạy 5 fresh-process runs cho mỗi supported acceptance case với snapshot/config/toolchain/native platform cố định; so byte/hash canonical CFG, ordered paths, constraints, model, driver và result. Giữ raw telemetry riêng; không normalize away concrete inputs, field identities hoặc semantic differences. Chạy lại sau case khác và trong hai isolated workers để phát hiện leaked state. Driver-only match không đủ pass. Timeout/UNKNOWN làm repeatability gate inconclusive/partial, không pass.

## A10 — Isolation/lifecycle (M6)

Hai jobs chạy song song ở hai workers có run/output/state/solver contexts riêng; retry không overwrite. Test success/error/cancel đóng native/process resources và không để output case cũ bị case mới nhận. Không dùng kết quả này để chứng nhận security multi-tenant sandbox hoặc throughput SLA chưa test.

## A11 — Service E2E/schema (M6)

HTTP upload thật → persisted snapshot → chọn method qua stable ID → submit job → retrieve artifacts/result với đúng source hash. Test schema major không hỗ trợ, invalid method ID, failed compile và cancellation. Không hard-code anonymous/cwd path contract. Môi trường không bind socket được là gate blocked chứ không phải E2E pass.

## A12 — Capability release/cutover (M6–M7)

M6: 17/17 cases có expected verdict và branch goals theo oracle profile đã ký, không internal error/substituted value; determinism case phải pass A09. Extended fixtures A02–A11 thuộc profile đều pass; mọi exclusion hiện rõ, không tính unsupported vào pass.

M7: cùng các gate trên tập project thật/revision/methods đã được cho phép; performance so budget chốt trước run. Có review các khác biệt legacy/new bằng Java oracle, tested routing rollback và sign-off riêng. Không loại legacy, merge hoặc deploy chỉ vì tài liệu/spike được duyệt.

## Evidence bundle tối thiểu cho mỗi milestone

- Revision code + dirty patch hash nếu chưa commit; source/config/oracle/tool hashes.
- Exact commands, environment/prerequisites, stdout/stderr, exit codes, diagnostics và timestamps telemetry.
- Artifacts thực được emit: semantic index/CFG/path/constraints/model/value/driver/trace theo capability milestone; phần chưa emit gắn missing.
- Acceptance verdict từng A/case với links và lý do pass/fail/partial/unsupported/not-run.
- Tóm tắt regression, limitations và quyết định cần duyệt; không dùng build `-DskipTests` thay evidence test.
