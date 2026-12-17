# M3 — quyết định và oracle review

Review kỹ thuật theo ủy quyền m3-workflow-v1; không giả user review từng assertion.
Nguồn pin: references/cache/2026-09-03-v3, 15 sources byte verified trước run.
M0 candidates/approval-v1 giữ nguyên.

- D03/A05: graph roots có explicit primitive/null/reference; nodes có type và
  content. Alias theo ID; unresolved/unsupported/error không là value null.
  Primitive bits decimal string; String payload mỗi UTF-16 unit, kể cả unpaired
  surrogate/NUL; array/List bounds 8 và String 16. Runtime/source/JSON riêng.
- D07/A02/A06: allowlist exact String declarations và List<Integer> interface
  declarations. Không model tùy ý override của custom subtype dù có List trong
  hierarchy. Generic receiver và resolved erased descriptor phải khớp. Static,
  custom size/get, unsupported overload explicit. Sources Java 11 String/List API.
- D10/A06: input references chọn null hoặc typed object slots; mỗi parameter
  reference góp một slot, aliases chọn cùng ID. Length/content keyed object ID.
  Read-only size/get; mutable List và arbitrary object heap không mở scope M3.
- Java order: JLS 15.7/15.10.4/15.12.4.2; evaluate array then index before null /
  bounds; receiver then arguments before invocation. Guard/short-circuit giữ
  source control events. Target NPE/index exceptions khác internal error.
- String Java 11 API: indices UTF-16; length, charAt bounds, substring begin<=end
  và end<=length; equals null/non-String false, contents case-sensitive.
  Derived substring reference identity không được API bảo đảm như content;
  không claim model reference equality cho substring/boxed Integer/literals.
- JLS 5.1.8/List API: null Integer get value ném NPE khi unboxing; out-of-range
  get ném IndexOutOfBoundsException. Box identity/cache ngoài profile M3.

`M3References.java` và `M3ReferenceOracle.java` là independent source fixtures /
assertions viết trước product execution; dùng M0 outcomes cho four corpus cases
và source/API cho supplements. Oracle compile/run rồi mới model/replay; mutation
controls phải bác wrong expected content/alias/null/UTF16, không đổi expected để
làm xanh. Red baseline explicit unsupported capability != semantic counterexample
cho một capability đã được hỗ trợ. Compiler/draft error giữ riêng.
