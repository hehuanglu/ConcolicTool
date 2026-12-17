# JCAT — hồ sơ phê duyệt cuối

Revision: **final-review-v1 / 2026-09-03**. Trạng thái: **MỨC A ĐÃ PHÊ DUYỆT (D01–D17, M0–M5); MỨC B CHƯA XIN DUYỆT**.

## Quy tắc bắt buộc về bằng chứng phê duyệt

**Chỉ được điền “Người phê duyệt”/“Thời điểm phê duyệt” khi có trích dẫn nguyên văn lời phê duyệt của người dùng, kèm timestamp và vị trí cụ thể trong lịch sử hội thoại gốc, xác định rõ revision, quyết định và mức triển khai được duyệt.** Không suy luận từ ngữ cảnh, đồng ý chung chung, im lặng, tiếp tục thảo luận hoặc câu hỏi gợi ý; không dùng lời assistant, bản tóm tắt hay câu mẫu được trích để hướng dẫn làm bằng chứng chấp thuận.

Không suy đoán tên người phê duyệt từ tài khoản, đường dẫn hoặc thông tin môi trường. Khi bằng chứng thiếu/mơ hồ, giữ trống thông tin người/thời điểm, giữ CHỜ PHÊ DUYỆT và nêu giới hạn kiểm chứng. Nếu sau này có câu tương đương mẫu, phải trích nguyên văn và chỉ rõ phạm vi tương đương; không tự mở rộng phạm vi.

**Đã tìm thấy lời phê duyệt Mức A nguyên văn tại log dòng 1047; xem sổ ghi nhận mục 6.** Kết quả chưa phê duyệt đến dòng 978 được giữ như lịch sử, không phải trạng thái hiện tại.

**Gate quản trị:** xác nhận cách sửa tại dòng 1024; phê duyệt triển khai Mức A riêng tại dòng 1047. M6–M7 vẫn khóa. Lượt chuẩn bị cache không thực hiện hoặc nghiệm thu M0.

## 1. Phạm vi của lần phê duyệt này

Đã có căn cứ ghi nhận D01–D17 và quyền triển khai M0–M5 từ lời người dùng nguyên văn tại mục 6. Đây không phải suy luận từ ô trống hay lời đồng ý chung chung.

Phạm vi xin duyệt được tách thành hai mức độc lập:

- **Mức A:** phê duyệt final-review-v1, D01–D17 và triển khai **M0–M5**; không bao gồm M6–M7.
- **Mức B:** xin sau, độc lập, để triển khai tiếp **M6–M7**; hoàn tất M5 hoặc đã duyệt Mức A không tự cấp quyền này. Mức B không thay cho các điều kiện/gate của Mức A.

Mỗi mức phải có bằng chứng riêng theo quy tắc đầu tài liệu. Không gộp hai mức thành một câu phê duyệt. Deploy, merge spike vào nhánh chính và loại bỏ engine cũ vẫn cần phê duyệt riêng. Không có cam kết ngày hoàn thành khi chưa có capacity và baseline thời gian chạy. Trong lượt sửa hồ sơ này không code, không M0, không test/build kỹ thuật.

## 2. Bằng chứng và các điều đã sửa trong hồ sơ

- Đọc lại 17 `spike-results/**/status.json`: 13 outer-pipeline success, 4 crash. Không chạy lại engine/build trong lần kiểm tra tài liệu ngày 03/09.
- Hai String cases không có exception mục tiêu trong log; List hết dispatch throw nhưng vẫn `NumberFormatException` và substituted null. Enhanced-for hết NPE mục tiêu nhưng còn diagnostic/reporting debt.
- Sửa dòng determinism trong `SPIKE_REPORT.md` từng ghi nhầm result trùng nhau; hai saved logs cho thấy boolean khác nhau, drivers giống nhau.
- Hạ mức kết luận “typed dispatch đã xác nhận”: code `MethodInvocationNode.java:97` vẫn chấp nhận tên `get/size` mà không guard owner/signature. Hai receiver cùng type và custom `size/get` là gap phải test.
- Sửa mâu thuẫn kiến trúc: `SourceRef` trong domain chỉ giữ ID/span; AST/JDT binding handle thuộc frontend registry.
- Gắn nhãn historical baseline cho số dòng trong audit/deep dive; sửa ánh xạ bốn crash còn lại gồm RC-6, RC-7, RC-8, không phải RC-5.
- Runner hiện lấy driver/trace từ shared paths nếu tồn tại; freshness chưa được bảo đảm khi case thất bại sớm. Đây là rủi ro provenance từ code review, không kết luận mọi artifact đã sai.

Nguồn: [SPIKE_REPORT.md](SPIKE_REPORT.md), [ROOT_CAUSE_REPORT.md](ROOT_CAUSE_REPORT.md), [corpus/tools/run-spike.sh](corpus/tools/run-spike.sh), [hai run logs](spike-results/determinism/repeated-primitive-basic/run-1.log). Baseline manifest và evidence giữ nguyên.

## 3. D01–D17 — đã được người dùng phê duyệt theo bộ

Bảng giữ nguyên nội dung các quyết định. Căn cứ chung cho cả D01–D17 là câu phê duyệt Mức A tại mục 6 (log dòng 1047), không phải chấp nhận mặc định. D14/D17 vẫn yêu cầu Mức B và quyền riêng trước khi thực thi M6–M7.

| Mã D | Tóm tắt một câu | Người dùng quyết định |
|---|---|---|
| D01 | Mô hình integral theo Java với overflow, promotion và narrowing rõ ràng; float/double solving ngoài v1. | Đã duyệt — mục 6, dòng 1047. |
| D02 | Đánh giá riêng từng stage và chỉ công nhận semantic pass khi đạt oracle cùng các mục tiêu coverage đã duyệt. | Đã duyệt — mục 6, dòng 1047. |
| D03 | Dùng value graph typed với ba encoder runtime/source/JSON, phân biệt empty, null, unresolved và unsupported. | Đã duyệt — mục 6, dòng 1047. |
| D04 | Dùng Java replay trên source gốc và assertions do người kiểm định duyệt làm oracle, không sao chép lỗi legacy. | Đã duyệt — mục 6, dòng 1047. |
| D05 | Cutover theo capability đã nghiệm thu, fallback có chỉ định và rollback, không xóa legacy sớm. | Đã duyệt — mục 6, dòng 1047. |
| D06 | Giữ spike riêng làm bằng chứng, không tự merge hoặc mở rộng patch thành kiến trúc sản phẩm. | Đã duyệt — mục 6, dòng 1047. |
| D07 | Xử lý call theo typed model, bounded inline hoặc explicit mock rule, còn lại báo unsupported. | Đã duyệt — mục 6, dòng 1047. |
| D08 | Trình duyệt giới hạn 3 loop iterations, call depth 3, 100 paths, 5 giây/query và 60 giây/job; vượt giới hạn báo partial. | Đã duyệt — mục 6, dòng 1047. |
| D09 | Kiểm tra canonical artifacts qua 5 fresh-process runs trong môi trường được pin và tách telemetry. | Đã duyệt — mục 6, dòng 1047. |
| D10 | Giới hạn v1 ở simple-object fields/alias, 1D integral arrays và List Integer size/get với reference identity thật. | Đã duyệt — mục 6, dòng 1047. |
| D11 | Giới hạn project v1 ở Maven single-module với default/cross-package và configured nested source roots. | Đã duyệt — mục 6, dòng 1047. |
| D12 | Giữ Java 11 compatibility target và pin toolchain hiện có, không tự chạy annotation processors tùy ý. | Đã duyệt — mục 6, dòng 1047. |
| D13 | Cô lập worker/workspace/solver context theo job và kiểm tra hai workers không trộn state. | Đã duyệt — mục 6, dòng 1047. |
| D14 | Yêu cầu HTTP upload-to-result E2E ở M6 sau khi được phê duyệt Mức B, không thay bằng engine-only pass. | Đã duyệt — mục 6, dòng 1047. |
| D15 | Trình duyệt domain String tối đa 16 UTF-16 code units, container length 0–8 và seed 0, ghi rõ vào config. | Đã duyệt — mục 6, dòng 1047. |
| D16 | Phân biệt failed, partial, unsupported và target exception outcome, không thay conversion error bằng null. | Đã duyệt — mục 6, dòng 1047. |
| D17 | Yêu cầu project/revision/methods và quyền chạy rõ ràng trước kiểm định project thật ở M7. | Đã duyệt — mục 6, dòng 1047. |

## 4. Phạm vi v1 và phần không cam kết

Phạm vi dưới đây thuộc quyết định đã duyệt tại mục 3; không tự mở rộng ngoài Mức A.

Included: integral/boolean/char, bốn String methods trên, 1D integral arrays, List Integer size/get, simple object fields/alias, if/ternary/logical short-circuit, assignments, for/while/do/enhanced-for, break/continue/return, declared target exception outcomes, static/instance calls theo D07, package/source roots theo D11. Tập fixture mở rộng phải có cast/promotion, evaluation order và side effects của operators hỗ trợ.

Excluded: full JVM semantics, arbitrary JDK library, float/double solving, full exception handling (`try/catch/finally`/resources), constructor mocking, recursion vượt budget, concurrency trong target, dynamic/reflection/native calls, full generics/custom collections, advanced Java syntax. Unsupported không được âm thầm lower gần đúng. Những exclusions không được dùng để né 17 case hiện có; M0 phải chứng minh mapping profile bao phủ các case đó hoặc quay lại xin đổi scope.

## 5. Bộ tài liệu phê duyệt

- [PROPOSED_ARCHITECTURE.md](PROPOSED_ARCHITECTURE.md): ownership, IR, module boundaries và service contracts.
- [IMPLEMENTATION_PLAN.md](IMPLEMENTATION_PLAN.md): M0–M7, deliverables, dependencies, stop gates và rollback.
- [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md): A01–A12, oracle và evidence requirements.
- [REVIEW_QUESTIONS.md](REVIEW_QUESTIONS.md): câu hỏi gốc; không tự điền ý kiến hoặc quyết định của người dùng.

Các tài liệu liên quan chưa được sửa trong lượt xử lý sự cố này. Nếu chúng còn lời mời duyệt gộp M0–M7 hoặc từ ngữ “default”, không được dùng các đoạn đó để cấp quyền triển khai: quy tắc bằng chứng, hai mức duyệt và khóa quản trị trong tài liệu này được áp dụng trước.

## 6. Cách phê duyệt và kết quả kiểm tra lịch sử

### Hai mức duyệt riêng biệt

**Mức A — xin duyệt M0–M5:**

> Phê duyệt final-review-v1, D01–D17; triển khai M0–M5.

**Mức B — xin sau, độc lập:**

> Phê duyệt triển khai tiếp M6–M7.

Hai câu trên là mẫu hướng dẫn, **không phải bằng chứng người dùng đã phê duyệt**. Người dùng có thể yêu cầu sửa từng D; câu hỏi hoặc phản hồi về cách sửa không tự chấp thuận D khác. Chỉ cập nhật ô quyết định từ nội dung chấp thuận rõ ràng có trích dẫn nguồn; không điền hộ.

### Kiểm tra lịch sử hội thoại gốc — kết quả lịch sử đến dòng 978

Nguồn: task `01a06262-21b7-7653-83f0-d48249ae0098`, file [log JSONL gốc](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl).

Đã đọc từ dòng 1 đến dòng 978, tức toàn bộ log của task đến và gồm yêu cầu xử lý sự cố hiện tại; kiểm tra tất cả 12 message role `user` (bao gồm message môi trường). Không dùng record `compacted`, trí nhớ/tóm tắt, tool output trích lại văn bản hoặc lời assistant làm bằng chứng phê duyệt. Phạm vi kết luận là task này đến yêu cầu hiện tại, không suy rộng sang hội thoại/file khác.

Các phát ngôn liên quan, giữ nguyên chính tả:

1. **2026-09-03T07:09:31.492Z**, [dòng 893](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:893), người dùng:

   > aprroved. kiểm tra lại các tài liệu và lập plan, kiến trúc, ... để tôi phê duyệt lần cuối

   Câu này yêu cầu lập hồ sơ để phê duyệt lần cuối; không chấp thuận rõ final-review-v1, D01–D17 hoặc triển khai M0–M7. Không được chuyển chữ “aprroved” thành bằng chứng đã duyệt phạm vi đó.

2. **2026-09-03T07:29:31.655Z**, [dòng 969](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:969), người dùng:

   > tôi đã trả lời rồi mà ?

   Đây là câu hỏi kiểm tra việc ghi nhận, không phải câu phê duyệt.

3. **2026-09-03T07:53:37.287Z**, [dòng 978](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:978), người dùng yêu cầu kiểm tra mẫu cũ và quy định mẫu A/B mới; các câu mẫu xuất hiện trong nội dung hướng dẫn được trích dẫn, **không phải lời chấp thuận triển khai**.

**Kết quả tại thời điểm kiểm tra đến dòng 978: Chưa có phê duyệt — chưa tìm thấy câu trả lời khớp mẫu yêu cầu**, hoặc câu tương đương rõ ràng cấp quyền final-review-v1/D01–D17/M0–M7. Khi đó trạng thái là **CHỜ PHÊ DUYỆT**. Kết quả này đã được cập nhật bởi bằng chứng Mức A dòng 1047 bên dưới; không lấy ngày kiểm tra log làm thời điểm phê duyệt.

### Sổ ghi nhận — cập nhật theo lời người dùng sau xử lý sự cố

**Xác nhận cách sửa sự cố:** đã nhận phản hồi nguyên văn dưới đây đối với yêu cầu xác nhận cách sửa ở cuối lượt trước; chỉ ghi nhận cho việc sửa hồ sơ quản trị, không cho triển khai.

> approve

Nguồn: message role `user`, **2026-09-03T08:13:06.964Z**, [log gốc dòng 1024](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:1024). Không suy đoán danh tính người gửi. Đây không phải câu khớp Mức A hoặc Mức B, không xác nhận D01–D17. Tại thời điểm dòng 1024, công việc kỹ thuật chưa được phép bắt đầu; sau đó có phê duyệt Mức A riêng tại dòng 1047.

**Mức A:** ĐÃ PHÊ DUYỆT — final-review-v1, D01–D17; triển khai M0–M5.

Người phê duyệt: người gửi message role `user` tại vị trí dưới đây; không suy đoán tên.

Thời điểm phê duyệt: **2026-09-03T08:15:18.974Z**.

Trích dẫn nguyên văn:

> Phê duyệt final-review-v1, D01–D17; triển khai M0–M5.

Vị trí trong lịch sử hội thoại: [log gốc dòng 1047](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:1047), ordinal 1046, message `msg_01a06656-2dbe-7b53-8b02-3f148aa7879e`. Đã đối chiếu lại record gốc khi chuẩn bị cache ngày 03/09.

**Mức B:** CHƯA XIN DUYỆT; không được suy ra từ Mức A.

Người phê duyệt:

Thời điểm phê duyệt:

Trích dẫn nguyên văn:

Vị trí trong lịch sử hội thoại:

## Phê duyệt bổ sung cho M0

User đã trả lời nguyên văn **“approve all”** tại **2026-09-03T11:06:25.781Z**, [log gốc dòng 1689](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:1689), message `msg_01a066f2-d675-7172-b4db-df8a9f3d434b`. Người phê duyệt là người gửi message user đó, không suy đoán tên.

Đối tượng duyệt: ba mục đã giải thích trực tiếp trước câu trả lời — bộ đáp án/oracle M0; giữ tối đa 3 vòng và báo chưa kiểm tra hết khi vượt giới hạn; Mockito giả lập calls/giá trị theo hợp đồng đã xác định. [Approval sidecar](acceptance/oracles/approval-v1.json) gắn hash nội dung được duyệt. Không suy rộng sang M6–M7, triển khai dịch vụ, hoặc chứng nhận engine đã đúng.

## Ghi nhận sự cố

### Ủy quyền quyết định kỹ thuật M2 — 27/09/2026

Nguồn: message role `user`, **2026-09-26T20:12:32.463Z** (03:12:32 ngày
27/09/2026, Asia/Ho_Chi_Minh),
[log gốc dòng 757](/Users/hahoangloc/.codex/sessions/2026/09/27/rollout-2026-09-27T02-45-59-01a0df40-c574-7fb1-a04f-da0bc42631a1.jsonl:757),
ordinal 756, message `msg_01a0df59-154e-7e72-b2e3-7bd1505e05f2`.
Đã đối chiếu record gốc; không suy đoán danh tính người gửi.

> bạn được quyền quyết định các decisions và giới hạn để phù hợp với tiêu chí M2. mục tiêu là xây dựng CFG đúng với source code (java 11). tiếp tục quy trình M2

Ghi nhận **ủy quyền cho assistant quyết định kỹ thuật, expectation và giới hạn
trong M2 phù hợp tiêu chí hiện hành và Java 11**, rồi tiếp tục triển khai/kiểm
định. Quyết định cụ thể phải có nguồn JLS/source và evidence; không cần xin lại
approval cho từng routine technical decision trong phạm vi đã ủy quyền.
Đây không phải user review nguyên văn từng candidate trước đó, chứng nhận
engine đúng, nghiệm thu M2 hoặc quyền M6–M7/merge/deploy/project thật.
Các quyết định thực dùng được ghi tại
[M2_CFG_DECISIONS_20260927.md](acceptance/M2_CFG_DECISIONS_20260927.md).

Ngày kiểm tra/sửa hồ sơ: **2026-09-03**; đây không phải ngày phê duyệt.

Bản hồ sơ trước dùng việc 17 ô trả lời còn trống để mô tả tình trạng chưa ghi nhận quyết định, nhưng chưa kèm đối chiếu lịch sử gốc. Sau câu hỏi của người dùng ở dòng 969, assistant đã trả lời tại **2026-09-03T07:29:37.463Z**, [dòng 972](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:972):

> Đúng, bạn đã trả lời **“approved”**. Mình đã hiểu quá hẹp và không nên tiếp tục yêu cầu bạn trả lời lại 17 câu hỏi.

Và trong cùng message:

> Mình ghi nhận bạn đã duyệt bộ tài liệu trước.

Đó là báo cáo trạng thái phê duyệt không có căn cứ đủ rõ: assistant đã thuận theo hàm ý câu hỏi mà chưa kiểm tra log, thay chữ nguyên văn “aprroved” bằng “approved” và suy ra đã duyệt một bộ tài liệu. Không có trích dẫn nào trong task xác nhận phê duyệt cuối hoặc quyền triển khai tương ứng. Hai phát biểu trên được **rút lại về giá trị ghi nhận phê duyệt**, không bị xóa khỏi lịch sử.

Cách sửa: đối chiếu tất cả message người dùng trong log gốc đến yêu cầu hiện tại; lưu trích dẫn, timestamp và dòng liên quan; giữ CHỜ PHÊ DUYỆT; để trống người/thời điểm phê duyệt; bắt buộc bằng chứng nguyên văn cho mọi lần ghi nhận sau; tách Mức A/B; để trống toàn bộ cột quyết định D01–D17. Chỉ chỉnh hồ sơ này, không thực hiện M0/code/build/test. Chờ người dùng xác nhận đã đọc và đồng ý cách sửa trước bất kỳ việc kỹ thuật nào; xác nhận đó không tự cấp quyền triển khai.

Cập nhật lịch sử sau sửa, đến dòng 1024: nhận phản hồi `approve` tại 2026-09-03T08:13:06.964Z, ghi tại sổ xác nhận cách sửa ở trên. Khi đó Mức A/B cùng các ô quyết định D01–D17 chưa được điền; không chạy M0 hoặc công việc kỹ thuật.

Cập nhật khi chuẩn bị cache ngày 2026-09-03: đối chiếu lại message user gốc dòng 1047, timestamp 2026-09-03T08:15:18.974Z, ghi nhận nguyên văn phê duyệt Mức A và cập nhật D01–D17. Hồ sơ đã chậm đồng bộ câu phê duyệt rõ ràng này; đã sửa trạng thái hiện tại, không xóa kết quả kiểm tra cũ hoặc dùng approval mới để biện minh cho phát biểu sai trước đó. Mức B vẫn chưa xin duyệt. Lượt cache không triển khai engine hoặc nghiệm thu M0.


## Phê duyệt quy trình và tự chủ kỹ thuật M3 — 28/09/2026

Người phê duyệt: người gửi message role `user`, không suy đoán tên.
Trích dẫn nguyên văn: **“approve”** (content gốc có newline cuối).
Thời điểm: **2026-09-27T18:39:13.839Z** (01:39:13 ngày 28/09/2026,
Asia/Ho_Chi_Minh).
Nguồn: [log gốc dòng 76](/Users/hahoangloc/.codex/sessions/2026/09/28/rollout-2026-09-28T01-36-48-01a0e427-cca8-7761-9a2e-afa45ae59476.jsonl:76),
message `msg_01a0e42a-03ae-7230-96c8-ca8f80d1881a`.
Đã đối chiếu record gốc và kế hoạch assistant ngay trước câu trả lời.

Phạm vi tương đương: duyệt `m3-workflow-v1` đã trình trong chat này;
triển khai đến closure report M3, sửa code/tests/harness/docs, chạy
build/replay/validation; assistant quyết định kỹ thuật và review oracle bổ sung
trong phạm vi M3 theo Java 11 với nguồn và evidence. Đây là duyệt quy trình và
ủy quyền review, không phải user đã review từng oracle bổ sung chưa được viết.
Giữ D01–D17/bounds; không tự ghi M2/M3 user acceptance hoặc chuyển M4.
Không cấp quyền M6–M7, project thật, merge/deploy/cutover.
Workflow thực hiện: [M3_WORKFLOW.md](acceptance/M3_WORKFLOW.md).


## Ủy quyền contract M3-NL heap/loop — 05/10/2026

Người gửi message role `user`; không suy đoán danh tính.
Timestamp: **2026-10-05T09:39:39.088Z**. Nguồn: [msg_01a10b6e-e3cf-7443-9873-ef28f39d800c](/Users/hahoangloc/.codex/sessions/2026/10/05/rollout-2026-10-05T16-39-29-01a10b6e-bcfc-79c0-842f-4592d1d7b4e2.jsonl:12).

> Tôi ủy quyền review và chốt contract revision trong phạm vi:
> 1. Tách generated-input bound khỏi internal allocation/heap budget để hỗ trợ các mảng nội bộ26/128 của six contexts đã giữ trong scope.
> 2. Điều chỉnh loop policy hữu hạn cho các contexts này khi Java source witnesses chứng minh loop3 chặn outcome bắt buộc, gồm vòng kiểm tra26 ô của isAnagram.
> Phải chọn giới hạn cụ thể dựa trên source, semantics và measurements; không mặc nhiên coi candidate128/256/16 đã đủ hoặc tối ưu. Giữ generated-input container8, String16 UTF-16 và các query/job/path/depth budgets khác, trừ khi có chỉ thị mới.
> Quyền này không mở APIs/helpers/fields/List, không chấp nhận residual resource limits, không nghiệm thu milestone và không cho phép merge/deploy/cutover/project thật.
> Ghi chỉ thị mới bằng lời user nguyên văn, timestamp và vị trí log thực; không suy diễn approval khác.

Review kỹ thuật được giao trong phạm vi trên; không là nghiệm thu, residual-resource acceptance, Mức B hoặc quyền merge/deploy/cutover/project thật. Delta cụ thể và evidence: `acceptance/runs/m3-nl-bounds-20261005-01/CONTRACT.md`.


## Chỉ thị ngân sách exploration và frontend — 08/10/2026

Người gửi message role `user`, không suy đoán danh tính. Timestamp **2026-10-07T21:12:31.293Z**. Nguồn: [msg_01a11835-f33d-79a2-863b-a142701574a5](/Users/hahoangloc/.codex/sessions/2026/10/07/rollout-2026-10-07T11-20-59-01a11497-ddcd-75e3-98f8-c5758f5ecf65.jsonl:707).

> back-end:
> 
> - set time limit 120s cho thuật toán default
> - hết thời gian thì hiển thị kết qua, không coi là timeout compile nữa
> 
> front-end:
> 
> - phải nêu rõ kết quả test được sinh ra, ví dụ ("ABC", 0) thay vì (3, 0) như hiện tại. tương tự với các kiểu dữ liệu khác
> - cần thêm khả năng để người dùng phóng to, thu nhỏ CFG để tiện sử dụng (thao tác 2 ngón trên touch pad như phóng to thu nhỏ trên điện thoại)

Phạm vi: thay ngân sách exploration mặc định thành120s, trả kết quả đã xác minh khi hết ngân sách; hiển thị concrete input và pinch zoom CFG. Các giới hạn query/path/depth/heap/input khác giữ nguyên. Test đang được xác minh dùng allowance riêng60000ms, mỗi subprocess vẫn tối đa15000ms; không gán lỗi compiler thật thành thành công. Caller-supplied facade deadlines giữ nguyên. Không là nghiệm thu milestone/Mức B/merge/deploy/cutover/project thật. Chi tiết/evidence: `acceptance/runs/frontend-budget-20261008-01/PLAN.md`.

## Ủy quyền legacy-coverage-directed — 08/10/2026

Người gửi message role `user`; không suy đoán danh tính. Timestamp:
**2026-10-08T02:54:53.858Z** (09:54:53 Asia/Ho_Chi_Minh).
Nguồn: [log gốc dòng12](/Users/hahoangloc/.codex/sessions/2026/10/08/rollout-2026-10-08T09-54-50-01a1196f-59c1-74e2-a940-e04c416a4064.jsonl:12).
Đã đối chiếu record gốc; toàn bộ message được giữ trong
[authority.json](acceptance/runs/legacy-directed-20261008-01/authority.json).

> Tôi cho phép triển khai thuật toán và các tích hợp, tests, kiểm định, benchmark trên fixtures/local copies thuộc phạm vi kế hoạch. Bạn được quyết định các chi tiết kỹ thuật thường quy trong phạm vi đó; không cần xin lại xác nhận cho từng bước. Không đổi thuật toán mặc định, mở rộng Java semantics/scope, sửa oracle để làm tests xanh, merge/deploy/cutover hoặc chạy project thật ngoài quyền đã cấp.

Phạm vi: P0–P6 trong `LEGACY_COVERAGE_DIRECTED_EXPLORATION_PLAN_20261008.md`,
ID mới cạnh prefix-negation, localhost selection và evidence/benchmark trên
fixtures/local copies. Đây không là Mức B, milestone acceptance, scope/oracle
expansion hoặc quyền merge/deploy/cutover/project thật. Contract implementation
và dispositions giữ tại `acceptance/runs/legacy-directed-20261008-01/CONTRACT.md`.

## Chấp thuận quy trình evidence tinh gọn — 30/11/2026

Người gửi message role `user`, không suy đoán danh tính. Timestamp
**2026-11-30T12:03:00.943Z** (19:03:00 Asia/Ho_Chi_Minh). Nguồn:
[log gốc dòng 91](/Users/hahoangloc/.codex/sessions/2026/11/30/rollout-2026-11-30T17-58-02-01a22c1a-c7b8-7e10-a27f-68b953662cc1.jsonl:91),
message `msg_01a22c56-44cf-7250-af3c-426c5f2854b7`.

> chấp thuận đề xuất.
> thực hiện sau đó báo cáo dung lượng sau khi làm sạch

Đối tượng là đề xuất ngay trước lời user: tinh gọn quy trình và khảo sát lưu trữ
trùng lặp, giữ các gate và saved evidence như đã nêu trong đề xuất. Không ghi đây
là milestone acceptance, sửa oracle, giảm gate hoặc quyền Mức B. Quy trình:
[EVIDENCE_LEAN_POLICY_20261130.md](acceptance/EVIDENCE_LEAN_POLICY_20261130.md).

## Chỉ thị giảm evidence lịch sử — 30/11/2026

Người gửi message role `user`, không suy đoán danh tính. Timestamp
**2026-11-30T12:25:17.987Z** (19:25:17 Asia/Ho_Chi_Minh),
[log gốc dòng 306](/Users/hahoangloc/.codex/sessions/2026/11/30/rollout-2026-11-30T17-58-02-01a22c1a-c7b8-7e10-a27f-68b953662cc1.jsonl:306),
message `msg_01a22c6a-aba3-7202-a34d-f1a697884e2c`:

> tôi nghĩ cần xoá bớt ấy, vì chúng ta đã vận hành khá tốt rồi. việc giữ lại evidence không còn quá nhiều giá trị

Thực hiện bước đầu bằng cách archive lossless bốn solver logs lịch sử và xóa bản
chưa nén. Các bản gzip sau đó được xóa theo chỉ thị bên dưới. Chi tiết tác động
tới snapshot và validator nằm trong [báo cáo dọn evidence](acceptance/EVIDENCE_RETENTION_20261130.md).

### Chỉ thị giữ evidence có giá trị cao — 30/11/2026

Người gửi message role `user`. Timestamp **2026-11-30T12:30:53.365Z**
(19:30:53 Asia/Ho_Chi_Minh), [log gốc dòng 13](/Users/hahoangloc/.codex/sessions/2026/11/30/rollout-2026-11-30T19-30-49-01a22c6f-b925-7590-8674-cdc40d6fb03e.jsonl:13),
message `msg_01a22c6f-c9b5-7c10-a150-4e8fb87e01a4`.

> kiểm tra lại evidence của dự án này, chúng ta đang lưu quá nhiều thứ không cần thiết trong khi app đã cơ bản hoàn thiện và chạy khá tốt.&#x20;
> chỉ giữ lại những evidence có giá trị lớn, tránh việc giữ lại cả rất nhiều loại evidence tương tự nhau
> còn lại xoá hết

Phạm vi là lưu trữ evidence dự án. Oracle, tiêu chí gate, milestone acceptance
và quyền Mức B tiếp tục theo các quyết định hiện hành.

## Chỉ thị triển khai mảng int nhiều chiều — 01/12/2026

Người gửi message role `user`. Timestamp **2026-12-01T09:46:10.194Z** (16:46:10 Asia/Ho_Chi_Minh).
Nguồn [log gốc dòng 52](/Users/hahoangloc/.codex/sessions/2026/12/01/rollout-2026-12-01T16-43-37-01a230fd-01a9-7ad2-9c4d-33c17e27e772.jsonl:52),
message `msg_01a230ff-5792-7fd0-b95f-484bac94d343`.

> implement đi. mục tiêu là tool vận hành được với mảng nhiều chiều (dữ liệu int)
> khi test, chỉ cần sử dụng một bộ test nhỏ, vừa vặn với scope cần kiểm thử. không yêu cầu test toàn bộ

Chỉ thị bổ sung cho D10/v1 về triển khai và kiểm thử tập trung mảng nhiều chiều có
phần tử cơ sở Java `int`. [Hợp đồng](JAVA_SEMANTICS_PROFILE.md#mảng-int-nhiều-chiều--01122026).

## Chỉ thị bổ sung mảng long và boolean — 01/12/2026

Người gửi message role `user`. Timestamp **2026-12-01T10:03:11.797Z** (17:03:11 Asia/Ho_Chi_Minh).
Nguồn [log gốc dòng 334](/Users/hahoangloc/.codex/sessions/2026/12/01/rollout-2026-12-01T16-43-37-01a230fd-01a9-7ad2-9c4d-33c17e27e772.jsonl:334),
message `msg_01a2310e-ee35-7873-a437-b1a47990e0f8`. Nội dung gốc có một dấu cách và một newline ở cuối.

> xử lý thêm với các kiểu dữ liệu cơ bản như long, bool

Chỉ thị mở rộng hỗ trợ mảng sang hai kiểu Java `long` và `boolean`.
[Hợp đồng và kiểm thử](JAVA_SEMANTICS_PROFILE.md#mảng-long-và-boolean--01122026).
