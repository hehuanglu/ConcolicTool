# Triển khai legacy-coverage-directed — 08/10/2026

Trạng thái đang kiểm định: P0–P4 đã tích hợp, P5 full gates đang chạy; P6 chưa có kết luận benchmark. Không nghiệm thu milestone, đổi default, merge/deploy/cutover hoặc chạy project thật.

Báo cáo này là đầu mối của thay đổi; kế hoạch PLAN_ONLY và báo cáo khảo sát lịch sử được giữ nguyên. Session mới: `acceptance/runs/legacy-directed-20261008-01`.

## Contract và triển khai

`LegacyCoverageDirectedExplorer` implements SPI hiện tại. Mỗi invocation chọn goal chưa phủ (CFG edge + analyzer MC/DC pair), chạy reverse reachability và weighted DFS Random(0), chọn observed prefix từ complete Java replay đã xác minh, giải input domain + toàn bộ prefix + phủ định decision, typed decode và SAT-prefix check, rồi replay Java gốc/instrumented trước admission. DFS route chỉ định hướng frontier, không cung cấp terms cho phần chưa execute.

Policy revision `legacy-directed-v1`: canonical successor IDs, 20% uniform / 80% inverse penalty, planner cap10000,5 distinct queries/goal/round. UNSAT chỉ áp dụng cho query; UNKNOWN giữ partial; ERROR/codec/prefix/replay/callback failures truyền ra. Retry exhaustion không chứng minh infeasible. Bounded observations ghi ngay, không coverage credit và không expand. Giữ path100/query5000ms/exploration120s/replay60s/process15s và actual source-pinned bounds.

Default `prefix-negation` được giữ. Registry, CLI discovery, Python runner và frontend localhost cho phép explicit selection. Producer bundle schema2 pin algorithm/revision/policy hash và directed semantic event/goal sidecars. Validator nhận schema1 thiếu metadata là historical implicit prefix; không sửa bundle cũ. Timing riêng trong `exploration-telemetry.jsonl`, không loại bỏ inputs/models khỏi repeat comparison.

Contract P0, mapping và policy: [CONTRACT.md](runs/legacy-directed-20261008-01/CONTRACT.md). Cách dùng và giới hạn v1: [exploration.md](../finaltool/docs/exploration.md).

## Quyền và baseline

Lời user nguyên văn, timestamp và vị trí log được ghi trong [FINAL_APPROVAL.md](../FINAL_APPROVAL.md) và [authority.json](runs/legacy-directed-20261008-01/authority.json). Không suy ra danh tính người duyệt hoặc quyền ngoài lời user.

Snapshot trước bao gồm dirty source hiện tại, corpus/spike/original/reference cache và toàn bộ prior evidence. Mọi lượt dùng output mới. Protected-after verification sẽ được ghi riêng; chưa kết luận preservation trước khi chạy xong.

## Kiểm tra đã có

- Characterization default trước/sau:8 tests, ordered transcript giống nhau, SHA256 `31f4248ce5298ab57c2ebc9934a8ab4913a2a3014bf3edfde9da69afe1214eaa`.
- Focused-final-v9:25 domain tests đạt. Có test cùng target nhận UNSAT từ prefix mâu thuẫn, sau đó SAT/verified từ prefix khác; target/route quyết định query và transcript khác FIFO. MC/DC branch coverage đủ vẫn giữ missing pair goals.
- Wrong-strategy intentional control thay directed bằng FIFO bị bác. Không tính là product regression.
- Real Z3 + original/instrumented Java replay feedback, CLI parser/discovery, Python selection/HTTP validation đã chạy. Chúng là feedback, không thay required full gates.
- Historical compatibility read-only đạt trên một schema1 saved bundle. Corruption control metadata rời rạc trong schema cũ đã đỏ trước khi sửa validator;13 controls đạt sau sửa, historical bundle hợp lệ vẫn đạt.

## Failures và invalidation giữ lại

Build `final-full` đạt296 tests trên snapshot cũ; producer stop label và budget/frontier fixes sau đó khiến nó không đủ điều kiện cho required final profiles. `final-full-v2` là snapshot ứng viên cuối, full JUnit không lọc; profiles sẽ kiểm tra source equality trước/sau.

Focused-v5/v6 đỏ do test ép UNSAT cho query có nghiệm nhưng kỳ vọng đủ coverage; diagnostic được giữ. V7 compile failure do tên field trong fixture mới; giữ raw log. V8/v9 dùng reconvergent fixture và finite solver thật trên domain {-1,0,1}; không thay Java oracle. Controls-v1 và các invocation validator/HTTP sai đường input cũng được giữ cùng các lượt sửa, không coi là bằng chứng xanh. Inventory-v1 lọc pycache không đối xứng nên báo removed giả; v2 sửa phép lọc và không có removed source. Một generated Python cache do kiểm tra syntax tạo lại đã được khôi phục byte baseline; source mới giữ nguyên. Metadata corruption red/green được giữ riêng.

## P5/P6 còn đang chạy

Default required gates: unfiltered JUnit, recursive domain compile/boundary scan,176+84+154+138+32 profile attempts (mỗi profile đủ hai repeats) và44 retained context attempts. Explicit directed có output và verdict riêng trên cùng build/matrices; không thay expected partial/bounds/oracle để đạt.

Benchmark harness dự kiến56 fresh process attempts trên7 synthetic/local fixture methods ×2 coverage modes ×2 algorithms ×2 repeats, tuần tự và đảo thứ tự algorithms ở repeat2. Điều kiện source/config/toolchain/bounds/denominator sẽ được kiểm tra; chưa có claim tốc độ/phủ tốt hơn.

Raw commands/receipts và mọi failure/partial/blocker được giữ trong session. Báo cáo sẽ được cập nhật bằng actual gates, benchmark, changed files và preservation khi hoàn tất.
