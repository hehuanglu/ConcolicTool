# P6 retrospective — 2026-10-06

Có tiến bộ thực, nhưng chưa có bằng chứng P6 giảm chi phí toàn job hoặc đóng resource debt. Evidence đang nói về P6 trong M3-NL; milestone M6 chưa được nghiệm thu.

Read-only audit không chạy lại engine, giữ denominator 272 declarations / 63 IN_SCOPE / 126 method-modes. `audit.json` ghi 4.825 file hashes, số liệu dẫn xuất và hạn chế. Nguồn comparison trước là contexts `revision-v3-repeat/p7-gates`, sau là bounds `p7-stable`.

- Cùng 584 lượt cấu hình: process PASS 552 → 584 (+32, +5,48 điểm phần trăm); driver PASS 567 → 584 (+17). Configured gates PASS 32/37 → 37/37. Saved repeat assessment 265/292 consistent +27 inconclusive → 292/292 consistent scoped bytes. Đây là tiến bộ qua revision; build/source và điều kiện chạy khác nhau nên không chứng minh P6 là nguyên nhân duy nhất. Oracle hiện hành vẫn PARTIAL cả 584 lượt.
- Split compilation: lần đầu combined 16,582083166s vs split 18,605878582s (+12,20%); capture metadata failure được giữ. Lần v2 combined 17,639259750s vs split 20,232598457s (+14,70%); warm seven 15,621542583s vs 16,358639041s (+4,72%). Audit tính lại từ `replays/times.tsv`; subprocess receipts có overhead boundary khác, không dùng tổng receipt thay wall. Candidate bị loại, không tích hợp.
- Prepared-driver: 210/220 cặp complete, 10 missing giữ nguyên; 190 hit và 20 miss. Median tỷ lệ theo cặp của bốn nhóm hit giảm thời gian 84,79–86,03%. BRANCH original miss median chậm hơn 19,66%; các miss khác có kết quả mixed. Read-only audit kiểm 210 pre/post-state và 4 traces, tất cả trùng bytes; 210 fresh PID. Baseline compile/replay chưa gồm emission/codec, prepared có key/codec; concurrent profiles; empty byte cache không là OS-cold. Chưa tích hợp; chưa có matched whole-engine cold/warm speedup. Không cache outcomes/models/traces.
- Encoding: focused source/query witnesses 21/29 complete, 8 cutoff → 29/29 semantic/linkage complete, nhưng 4 wall exceedances >60s vẫn PARTIAL operational. AST sharing tích hợp qua full 267 JUnit. Focused 29 executions thuộc candidate build riêng, không relabel thành final build. Không suy ra tốc độ toàn job.
- Serialized D110 là stress context riêng, không nằm trong denominator 584 profiles: đợt P6 gốc process PASS 2/4; contexts final 0/4; bounds final 2/4. Bounds final driver PASS 3/4, oracle 3 PARTIAL + 1 FAIL. Chạy nối tiếp chưa tạo completion ổn định. Không chọn riêng hai lần PASS để gọi thành công.
- Debt chưa đóng: 17 historical unfinished compile modes, 2 historical UNKNOWN; current contexts 4 consistent / 3 DIFFERENT / 15 INCONCLUSIVE pairs. Current 25 missing SAT post-state observations thuộc tập mới, không phải giảm từ 37 historical missing. Scheduling chưa đóng SYS-003.

Kết luận đánh giá: thử nghiệm có giá trị ở việc loại split chậm hơn, xác định cache hit có lợi và sửa bottleneck encoding; revision regression ổn định hơn. Tuy nhiên lặp full gates mà không đóng từng nguyên nhân mất output và không có matched cost experiment toàn job chưa chứng minh hoàn thành P6. Không có scope freeze/campaign/milestone approval mới từ phân tích này.

Canvas đi kèm có bộ lọc hit/miss và bảng số đo đầy đủ. Không thay đổi source, current status hoặc evidence lịch sử.
