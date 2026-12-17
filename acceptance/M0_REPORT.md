# M0 — triển khai harness và oracle candidates

Trạng thái lịch sử khi phát hành: **M0 INCOMPLETE — chờ duyệt oracle và quyết định scope gap**. Cập nhật hiện tại: ba mục đã được duyệt ở log dòng 1689; xem [M0_CLOSURE.md](M0_CLOSURE.md) và [M1_REPORT.md](M1_REPORT.md). Nội dung phía dưới giữ kết quả tại thời điểm báo cáo, không phải yêu cầu duyệt lại. M6–M7 chưa được cấp quyền.

## Phản hồi người dùng sau báo cáo

Người dùng đã duyệt báo cáo và yêu cầu tiếp tục, nguyên văn:

> approve your report.
> tiếp tục

Nguồn: message role `user`, **2026-09-03T11:02:30.792Z**, [log gốc dòng 1647](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:1647). Ghi nhận duyệt báo cáo; chưa tự chuyển thành lựa chọn giữa các phương án loop hoặc phê duyệt riêng oracle mới. Không suy đoán tên người duyệt. Cần xác nhận phạm vi oracle/loop/mock một lần trước khi qua gate M0, không yêu cầu duyệt lại báo cáo hay D01–D17.

Đích bản tool hoàn thiện: `finaltool/` tại root repository, tách legacy/evidence. Nguồn yêu cầu: **2026-09-03T11:02:03.598Z**, [log gốc dòng 1638](/Users/hahoangloc/.codex/sessions/2026/09/02/rollout-2026-09-02T20-49-53-01a06262-21b7-7653-83f0-d48249ae0098.jsonl:1638): “tool sẽ được cài tại folder riêng `finaltool`”. Chưa di chuyển hoặc xóa dữ liệu hiện có.

## Đã thực hiện

- [Harness](harness/run_m0.py) giữ entrypoint concolic gốc, coverage BRANCH và clone/instrument/driver workflow; fresh process/cwd mỗi case, classpath tạo riêng, snapshot protected roots trước/sau. [Chi tiết tương thích](WORKFLOW.md).
- [17 oracle candidates](oracles/candidates.json), source hashes, case/branch inventory, expected values/exceptions và status review rõ ràng. [Nội dung cần review](oracles/REVIEW.md).
- Fixture candidates mở rộng cho custom methods, two Lists/alias, numeric/side effects/UTF-16; không tự coi là bộ coverage đầy đủ.
- Run m0-001 lỗi source-root do harness layout sâu; đã giữ evidence, dừng, xác nhận không còn CorpusRunner và sửa layout harness. Không sửa product để che lỗi setup.
- Run m0-002 build bản sao 214 source files thành công bằng Maven offline; gọi nguyên CorpusRunner trên 17 cases + một repeat. Z3 JNI được load thành công dù CLI binary riêng thiếu executable bit.

## Kết quả và phạm vi chứng minh

- **17/17 candidate source replays đạt assertions.** Chỉ xác nhận các ví dụ kỳ vọng phù hợp Java gốc; không đo branch coverage, không replay test inputs do engine sinh và chưa có user-reviewed oracle.
- **6/6 harness tests đạt.** Có run thành công rồi compile failure ở workspace khác không nhận driver/trace cũ; từ chối ghi đè; timeout; fixture replay; negative oracle overflow sai bị bắt; đủ 17 case IDs. Đã kiểm tra timeout, chưa có test đầy đủ mọi tình huống user-cancel/process descendants.
- **18 legacy invocations, tất cả exit 0; 5 có diagnostic lỗi:** List materialization, logical-assignment, mock-static, mock-object-return, nested-source-root. Những run còn lại không có marker đã kiểm tra không đồng nghĩa semantic đúng.
- Thời gian quan sát mỗi invocation khoảng **2.88–12.23 giây**, chưa chạm outer 60 giây trong lượt này. Đây là một sample trên máy hiện tại, không đủ xác nhận solver 5 giây, seed, loop/domain bounds, latency percentile hoặc SLA.
- **4/4 protected roots byte-identical**: corpus, spike-results, CORPUS_MANIFEST.md, core-engine/cfg/src. Hai historical determinism `.log` được copy riêng và hash, không nhầm với hai fresh captures.
- Stage solver/materialization/driver còn `UNVERIFIED` trong report và `PARTIAL` trong contract bundle; oracle engine `NOT_RUN`. Constraints/model/value per-path chưa emit giữ missing. Không có evidence đủ để semantic certify.
- **18/18 bundles v2 được checker trả INCOMPLETE (exit 2) như dự kiến**, không phải semantic PASS. Lần đóng gói đầu có 4 INVALID vì khai báo trace rỗng là artifact hợp lệ; đã sửa packager giữ raw file + hash/status `EMPTY_NOT_USABLE` trong capture inventory, không dùng nó làm stage artifact. Giữ cả bundle v1 lỗi và v2 đã sửa; không sửa log hoặc làm xanh engine.

## Bằng chứng tái lập

- [Raw run m0-002](runs/m0-002/run.json), [build receipt](runs/m0-002/build-receipt/receipt.json), [preservation](runs/m0-002/preservation.json).
- [Kết quả từng case, timings và lỗi có file/line](reports/m0-002/summary.json).
- [Inventory 1.052 files gồm logs](reports/m0-002/run-inventory.json), [dependency/JNI hashes](reports/m0-002/toolchain-hashes.json).
- [Harness tests](runs/harness-tests-001/tests.txt), [test/tool hashes](runs/harness-tests-001/summary.json).
- [Bundle validation v2](bundles/m0-002-v2/validation-summary.json). Từng bundle có exact validator command/stdout/stderr/exit code; raw empty traces được giữ. Kết quả lần đóng gói đầu còn ở [validation summary](bundles/m0-002/validation-summary.json).
- [Lượt layout lỗi được giữ](runs/m0-001/run.json); không xóa logs hoặc ghi đè bằng lượt đã sửa.

## Gate trước M1

1. Duyệt/sửa `m0-oracle-candidates-v1` cùng fixtures/exception/mock policy trong [REVIEW.md](oracles/REVIEW.md). Mức A đã duyệt không thay cho review oracle mới theo A01/D04.
2. Quyết định gap loop: giữ bound 3 và báo PARTIAL nhánh while ngoài bound, hoặc duyệt profile kiểm định khác. Hiện giữ nguyên bound 3; không tự nâng budget hay loại case khỏi scope.
3. Review giới hạn capture/A01 trước nghiệm thu: manifest consistency đã kiểm tra nhưng per-path artifacts legacy không emit vẫn missing; không thể nâng lên semantic certification chỉ bằng thay trạng thái JSON.

Theo stop gate của plan và skill jcat-evidence-validation, chưa chuyển sang M1 khi oracle/scope còn chờ người dùng. Không có yêu cầu duyệt lại D01–D17 hoặc cấp quyền M6–M7 trong báo cáo này.
