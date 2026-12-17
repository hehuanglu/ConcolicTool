# Review package — M2 A03 candidate v3

Ngày 27/09/2026. **CANDIDATE_NOT_APPROVED**. Artifact cần review:
[m2-a03-candidate-v3.json](m2-a03-candidate-v3.json), SHA-256
`f59426b5280be0e46605ef13598b0caaa0f3366b7029f44059370f045c289ac7`.
Kết quả và capture thuộc [change report](../M2_A03_VALUE_CHANGE.md); tài liệu
này ghi expectation và phạm vi review, không là approval ledger.

17 nhóm/33 configs kế thừa v2 giữ nguyên contract; xem
[expansion report](../M2_A03_EXPANSION_CHANGE.md). Thêm 10 nhóm/16 configs dưới
đây. Trong ký hiệu T/F, thứ tự events là thứ tự evaluation; `[]` là trace
chiếu rỗng lên tập predicates khai báo. Numeric outcomes là encoding hiện tại
của `values.txt`, boolean trả về dùng `0/1`.

| Nhóm mới | Predicates/observed patterns và expected outcome | Modes | Java 11 JLS liên quan |
|---|---|---|---|
| returnedAssignment | `x > 0`: T → 7, F → 9 | BRANCH/MCDC | 15.25, 15.26.1 |
| compoundAssignment | `x > 0`: T → 8, F → 5; LHS y=3 được giữ trước RHS y=5 | BRANCH/MCDC | 15.7.1, 15.26.2 |
| promotion | `x > 0`: T → -1, F → 0; ternary kiểu long, unsigned shift rồi cast int | BRANCH/MCDC | 15.25, 15.19, 5.1.3 |
| narrowing | `x > 0`: T → -127, F → 127; compound byte assignment có narrowing | BRANCH/MCDC | 15.26.2, 5.1.3 |
| returnedCompound | `x > 0`: T → 8, F → 5, assignment expression trả giá trị đã lưu | BRANCH/MCDC | 15.26, 15.26.2 |
| divisionOrder | `x > 0`: T hoặc F; `[]` → ArithmeticException. Không gán fixed normal outcome vì phụ thuộc x | BRANCH/MCDC | 15.7.1, 15.17.2, 15.25 |
| ternary-return | `x > 0`: T hoặc F; không khai báo fixed outcome vì phụ thuộc x | BRANCH | 15.25 |
| logical-assignment | `x != 0`: F → 0; T rồi `(10 / x) > y`: T → 1, F → 0 | BRANCH | 15.23, 15.26.1 |
| short-circuit-effects | `x!=0`: F → 0; T rồi `++a>0`: T rồi `a++>0`: T → 2 | BRANCH | 15.23, 15.14.2, 15.15.1 |
| same-output | `x>0`: T → 1 hoặc F → 1; return giống nhau vẫn cần hai branch witnesses | BRANCH | 14.9, 14.17 |

Nguồn của sáu nhóm đầu: [NestedEvaluationOrder.java](../fixtures/NestedEvaluationOrder.java).
Hai nhóm side-effect/same-output: [BranchControls.java](../fixtures/BranchControls.java).
Corpus: [ternary-return](../../corpus/ternary-logical/ternary-return/input.java)
và [logical-assignment](../../corpus/ternary-logical/logical-assignment/input.java).
Profile pin source hashes; checker kiểm source snapshot khớp, method identity,
unique decision anchors và TRUE/FALSE outgoing edges như khai báo.

JLS căn cứ là snapshot repository hiện hành:
[Chapter 15](../../references/cache/2026-09-03-v3/jls-15.html),
[Chapter 5](../../references/cache/2026-09-03-v3/jls-5.html),
[Chapter 14](../../references/cache/2026-09-03-v3/jls-14.html).
Các section cụ thể trong bảng bổ sung các citations nhóm tổng quát trong JSON.
Java source/JLS là căn cứ expectation; CFG/Z3/legacy output không là oracle.

## Review decisions và giới hạn

- Có chấp nhận constraints về nodes/edges và observed patterns này làm một
  phần A03 oracle trong primitive slice? Chưa đề nghị full graph equivalence
  hoặc chứng nhận mọi lowered step dùng cùng origin/role.
- Có chấp nhận scope `PROJECTED_SINGLE_EVALUATION`? Trace được chiếu lên các
  unique source predicates đã khai báo, không kiểm mọi expression event và
  không pair nhiều loop iterations. T/F, event order và fixed outcomes phải
  đúng cho mọi emitted input trong nhóm; mỗi declared pattern cần witness.
- Division exception pattern kiểm rằng ternary chưa được evaluate khi division
  bên trái throw. Normal division/ternary outcomes phụ thuộc input vẫn do
  original/instrumented replay và stage check kiểm tra; candidate chưa encode
  một hàm outcome tổng quát độc lập.
- Observed patterns không tuyên bố infeasible cho các edges không xuất hiện.
  `branch-effects` vẫn PARTIAL; FALSE edges của hai increment predicates giữ
  nguyên inventory và `NOT_PRODUCED` proof. Không bỏ missing goals.
- Candidate draft promotion từng ghi sai 2147483647; đã giữ failing capture,
  kiểm source/JLS và 18 Java-original assertions, sửa thành -1 trước review.
  Reviewer cần xem correction này, không suy oracle đúng từ engine pass.

Evidence concrete: full saved 176 runs/88 configs, selected fresh 32 CLI,
76+76 replays, 16 repeat pairs/1.003 canonical files; 39 checker controls.
Stages oracle vẫn PARTIAL; profile/full M2 chưa được nghiệm thu. Approval nếu
được cấp phải ghi nguyên văn user, timestamp và vị trí log theo
[FINAL_APPROVAL.md](../../FINAL_APPROVAL.md); file review này không ghi nhận
approval và không mở quyền M6–M7.
