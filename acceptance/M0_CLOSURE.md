# M0 — kết luận gate trước M1

Ngày 2026-09-03. M0 đủ điều kiện tiếp tục M1 trong phạm vi chuẩn bị oracle/harness, **không chứng nhận engine legacy đúng**.

- A01: catalog 17 case IDs với expected outcomes/goals; source/config/toolchain hashes và receipts trong m0-002; 18 bundles có verdict INCOMPLETE đúng với artifacts legacy thiếu. Missing vẫn được giữ, không đổi thành PASS.
- Freshness: harness tests gồm compile failure sau run thành công ở workspace khác; corpus/spike/manifest/source legacy giữ nguyên. Hai fresh determinism logs và historical logs được đóng gói riêng.
- Oracle review: user “approve all” tại log dòng 1689, 2026-09-03T11:06:25.781Z; [approval-v1.json](oracles/approval-v1.json) pin catalog cdc8145b… và fixture 5a1a72e6…. Không sửa byte của catalog/fixtures hoặc evidence cũ.
- Scope gap đã chốt: loop bound 3 giữ nguyên; while goal vượt bound báo PARTIAL, không tính vào fully covered. Mockito sử dụng explicit values theo hợp đồng đã duyệt, không chứng minh helper thật bằng kết quả mock.
- Benchmark một sample 2.88–12.23 giây/invocation; không thay D08/D15 hoặc cam kết SLA.

M1 được triển khai tiếp theo quyền Mức A và yêu cầu tiếp tục đã có. Các giới hạn cancellation/descendant lifecycle đầy đủ, canonical determinism và HTTP E2E còn là gate tương ứng, không được công nhận từ M0. Không xin lại phê duyệt ba mục đã trả lời.
