# M3 — checkpoint phương pháp reference, String và array trước List

Cập nhật hiện hành 03/10/2026: [authoritative English change/closure report](/Users/hahoangloc/Working/ConcolicTool/acceptance/REFERENCE_STRING_ARRAY_CLOSURE_20261003.md). Replay immutable pre-input, typed post-state/alias oracle và root-dependent symbolic array length đã sửa/kiểm định. Complete reviewed profile 77 configs/68 methods × 2 repeats (154 lượt, 684 inputs) cùng full M2/supplements đều có evidence mới và validators PASS. Full JUnit 210 tests còn 1 failure + 1 error List; build/profile **ineligible diagnostic**, checkpoint/M3 vẫn PARTIAL, không có user acceptance hay M4 handoff. List/boxed paused; compound/increment element, extra String APIs và các scope ngoài checkpoint vẫn unsupported. Nội dung bên dưới giữ làm lịch sử, dùng báo cáo mới cho source/hash/verdict hiện hành.

**Cập nhật evidence 29/09/2026:** [String selected continuation](M3_STRING_SELECTED_CONTINUATION_20260929.md) xác nhận six-method String vector-model runs/replay và negative control, nhưng full JUnit vẫn fail 1 List test và 1 mixed String/List replay test. Product `StringTerm`/`Seq<BV16>`, các integral array types còn lại và full M2 + checkpoint profile từ build xanh chưa hoàn tất. Trạng thái checkpoint: **PARTIAL**; nội dung điều kiện bên dưới giữ nguyên.

**Trạng thái:** chỉ thị thứ tự công việc cho lượt tiếp theo theo yêu cầu người dùng ngày 28/09/2026; không đổi D01–D17, phạm vi hoặc điều kiện đóng M3. [Workflow M3](M3_WORKFLOW.md) và [A05/A06](../ACCEPTANCE_CRITERIA.md) vẫn là gate cuối. Checkpoint này chưa phải implementation, semantic pass hay nghiệm thu. `List<Integer>`/boxing vẫn thuộc M3 nhưng **không triển khai, không sửa oracle/expected behavior và không tính là đạt trong lượt này**.

## Câu hỏi cần chứng minh

Một reference contract có thể phục vụ cả String và array 1D mà không đồng nhất identity với content. Sau đó mới đánh giá khả năng tái dùng contract cho List. Chỉ chia sẻ `RefValue`, `ObjectId`, type/provenance, alias/null và graph/encoder contract; String là content UTF-16 bất biến, array là content có length và `Store` theo từng path. Chưa suy ra List có cùng operators, mutation semantics hoặc boxed-element policy từ hai mô hình này.

## Phạm vi thực hiện của checkpoint

1. **Đóng băng đầu vào:** kiểm tra authority và revision, giữ dirty changes; ghi source/config/oracle/toolchain hashes và protected snapshots trước run mới. Inventory run M3 đã lưu, gồm oracle Java 11 chạy được, baseline String `UNSUPPORTED` và các focused draft; không nâng chúng thành pass.
2. **Reference và graph chung:** tách identity pool khỏi typed record content. Binding trỏ tới `Null` hoặc typed `ObjectId`; input alias/distinct/null, allocation/derived ID và path fork có provenance ổn định. Graph bắt đầu từ roots **và outcome**, kiểm reachable, dangling ID, declared/runtime type và alias. Ba encoder runtime/source/JSON dùng cùng graph, giữ null khác empty và lỗi khác value. Kiểm bằng fixture độc lập trước khi dựa vào graph để claim String/array semantics.
3. **Array integral 1D:** làm `int[]` trước rồi mở các integral types trong D10 khi có oracle/type/solver/codec tương ứng. Chứng minh allocation/defaults, `.length`, read/write, alias qua write, null, negative/out-of-range index, negative size, Java evaluation order, symbolic index và `Select/Store` có bounds guards. Chứng minh model decode, round-trip graph, Java original/instrumented replay và branch goals. Mảng nhiều chiều vẫn là candidate ngoài checkpoint và ngoài scope D10/v1.
4. **String:** probe Java 11/Z3 pin cho `Seq<BV16>` cùng signed-index bridge, UTF-16 units (NUL, surrogate đơn/cặp), typed model decode và query budget **trước khi chọn backend**. Giữ bốn signatures M3; triển khai từng vertical slice `length`, `charAt`, `substring(int,int)`, `equals(Object)` với resolved binding, null/bounds/exception order, solver constraints, graph/codec, Java original/instrumented replay và goals. Nếu probe không đạt, giữ `StringTerm` solver-neutral và lập quyết định backend/giới hạn có evidence; không đổi oracle hoặc D15 để làm xanh.
5. **Đối chiếu phương pháp:** lập một báo cáo chung có hai cột capability String/array và một cột invariant reference dùng chung. Với mỗi claim, dẫn fixture/oracle, source/config/tool hashes, query/model, graph/runtime/source/JSON, original/instrumented output/trace, stage verdicts và coverage witness/disposition. Ghi chỗ contract có thể tái dùng cho List và chỗ cần semantics riêng: size/get dispatch, boxed `Integer`, null/unboxing, index exception và identity policy. Đó là **đề xuất lát cắt List kế tiếp**, chưa phải List pass.

Đi qua các bước theo từng lát cắt có evidence riêng. Nếu một probe hoặc invariant chưa đạt, giữ kết quả `PARTIAL`/`UNSUPPORTED` cùng reproducer, sửa hoặc chọn backend có căn cứ rồi kiểm định lại phần ảnh hưởng; không ép hoàn tất cả String và array trong một run hoặc một lượt hội thoại. Chỉ viết kết luận tái dùng cho List sau khi evidence của cả hai đủ để so sánh.

## Điều kiện hoàn tất checkpoint

- Các invariant reference và từng capability được claim có focused red/green, negative controls và neighboring regression; source gốc Java 11 là oracle, legacy là dữ liệu tham khảo.
- Một build đã test cung cấp full M2 primitive regression và profile String/array 1D theo scope checkpoint, với fresh output, repeat/checker controls và protected baseline verification. Báo cáo giữ raw `PARTIAL`, `UNSUPPORTED`, `UNKNOWN` và stage failures; selected feedback không thay final checkpoint run.
- Báo cáo kỹ thuật nêu chính xác phần pass/partial/unsupported và gaps còn lại, đặc biệt String backend, alias/write, derived objects và codec. Không ghi A05/A06 hoặc M3 đã đóng vì List chưa chạy. Không chuyển M4 từ checkpoint này.

## Nguồn chi tiết

- [Reference plan](M3_REFERENCE_PLAN_20260928.md): identity, pool, graph và encoder.
- [Array plan](M3_ARRAY_PLAN_20260928.md): Java order, 1D `Select/Store` và extension nhiều chiều.
- [String sequence plan](M3_STRING_SEQUENCE_PLAN_20260928.md): `StringTerm`, Z3 probe và bốn API.
- [Wrapper/List plan](M3_WRAPPER_PLAN_20260928.md): backlog cần đánh giá lại sau checkpoint; không dùng như checklist triển khai của lượt này.
- [Quyết định M3](M3_DECISIONS_20260928.md): oracle và giới hạn hiện hành; không sửa expected behavior.
