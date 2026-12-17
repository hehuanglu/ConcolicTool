# M2 — kết quả gói đóng gate kỹ thuật, 27/09/2026

**Kết luận: A03, A04 và primitive A05 đủ điều kiện đóng kỹ thuật trong profile
primitive M2 đã kiểm định.** Đây là quyết định/review kỹ thuật theo ủy quyền
[đã ghi nhận](../FINAL_APPROVAL.md), không phải tự ghi nhận người dùng nghiệm thu
milestone. Các receipts và stage reports gốc vẫn giữ `fullM2=INCOMPLETE`, oracle
`PARTIAL` và coverage thực; không sửa lịch sử thành semantic PASS.

Phạm vi: boolean/byte/short/char/int/long, CFG BRANCH/MCDC, static primitive
fixtures; loop bound 3, query 5.000 ms, job 60.000 ms, max paths 100, seed 0.
Các input x=0/1 bổ sung được xác định từ source và chạy riêng; không đổi seed,
bounds hoặc quy tắc pairing của explorer. Full graph equivalence cho mọi source
Java 11, reference/null, enhanced-for/heap và M6–M7 không được chứng nhận.

| Gate kỹ thuật | Tiêu chí hoàn thành gói | Kết quả/bằng chứng |
|---|---|---|
| A03 | Giữ binding/type/source của declaration; đúng Java definite-assignment; đối chiếu control/Boolean/divisor và thứ tự đánh giá; golden và phân loại mọi goal thiếu | Đạt trong profile: 57 nhóm golden/88 configs; 260 CLI; 638 original + 638 instrumented replays kể cả source witnesses; mọi goal thiếu có disposition riêng |
| A04 | Java oracle cho số nguyên/tổ hợp; phân biệt bốn solver statuses; first symbolic bounds; hủy JNI đang chạy và đóng context | Đạt trong slice: 216 bộ tổ hợp × 2 CFG modes, negative controls; 5 lifecycle/bounds tests, gồm native check thực và raw context handle về 0 |
| Primitive A05 | Runtime/source/JSON round-trip; lỗi typed explicit; producer inventories/seals và stage verdict thực; oracle review có provenance | Đạt qua chuỗi CLI producer + validation producer: 6 primitive tags/27 boundary values; 260 seals hợp lệ, specification được gắn trước launch; negative controls từ chối sai hash/owner/schema/value/review |

## Sửa đổi và bằng chứng red/green

Gói A03 bổ sung `DECLARE` cho local chưa initializer. Declaration không tạo
zero và không giữ giá trị của lần loop activation trước. Compiler vẫn từ chối
read vi phạm definite-assignment; malformed IR cũng báo lỗi explicit. Original
Java oracle riêng có 42 assertions và một invalid-read control.

Probe giữ facts khi Boolean expression true/false theo
[Java 11 JLS 16](https://docs.oracle.com/javase/specs/jls/se11/html/jls-16.html).
Probe assignment ở expression statement/basic-for initializer/updater giữ
statement-expression grammar. `for(;;)` được ghi là implicit constant true.
Lỗi compile được giữ ở các captures red/green-failed; bản sửa cuối đạt 23 tests
tập trung rồi full regression, gồm thêm test initializer/updater.

Arithmetic events giữ operation identity cho extended division, compound
assignment và 32/64-bit operands. Boolean atoms/reads/assignment values có
kênh độc lập; các kênh hợp nhất theo thứ tự thực và giữ từng evaluation ordinal.
Negative controls phát hiện model bỏ event dù return output không đổi.
Logical/unary/conditional composites dùng control events và original replay;
synthetic temps/constants không được trình bày thành event source độc lập.

Gói A04 serialize solve, interrupt context còn sống, drain operation rồi dispose
trên cancel/close. ERROR/normal paths đóng tài nguyên qua caller ownership
`finally`/try-with-resources. Tests quan sát actual JNI `INTERNALsolverCheck`
trước cancel; không thay bằng cancel giữa candidates. Platform được kiểm định
là pinned macOS arm64/Z3 của TOOLCHAIN.

Gói primitive A05 phát canonical JSON có decimal bits dưới dạng string, tránh
mất 64-bit precision. Runtime encoder yêu cầu đúng boxed primitive type;
missing/invalid/range/type/version errors không tạo null/zero thay thế.
CLI producer seal giữ actual files, run ownership và actual stage report,
kể cả frontend failure. CLI độc lập vẫn ghi `independentGoldenReview=NOT_ATTACHED`;
validation producer gắn source specification trước launch và liên kết mỗi seal
qua hash. Không biến model assertions hoặc integrity checks thành oracle PASS.

## Revision cuối và kiểm định đầy đủ

[Build cuối](runs/m2-closure-final-v2-20260927/summary.json) đạt **143/143 JUnit**,
domain compile/scan và baseline checks. [Test receipt](runs/m2-closure-final-v2-20260927/tests/receipt.json)
ghi 06:48 phút Maven; không skip tests. Build 139 tests trước đó là revision
trung gian, được giữ nguyên và không dùng thay bản cuối.

| Kiểm tra | Full matrix | Supplement |
|---|---:|---:|
| CLI fresh processes, hai repeats | 176 | 84 |
| Completed inputs, original + instrumented replay từng input | 446 + 446 | 164 + 164 |
| Solver queries | 2.058 | 794 |
| Divisor events | 122 | 8 |
| Boolean events | 622 | 324 |
| Merged evaluation events | 1.746 | 674 |
| Repeat configurations, không khác biệt canonical/không UNKNOWN | 88 | 42 |

[Full validators](runs/m2-closure-20260927/matrix-validation-final/summary.json)
và [supplement validators](runs/m2-closure-20260927/supplement-validation-final/summary.json)
đều exit 0: CFG/source map, stages, independent event/model joins + ordinals,
producer integrity và repeat. Full matrix còn kiểm tra golden v4: **88/88
configurations, không config thiếu golden**. Đây là structural/source contracts,
không là full graph equivalence. Hai repeats không thay five-run M6.

[Source witnesses](runs/m2-closure-source-witness-20260927/producer.json) có 28
source assertions, 28 original và 28 instrumented replays. Oracle được viết
trước model execution; các witnesses giữ input/evaluation identity.

[Reviewed matrix producer](runs/m2-closure-20260927/matrix-reviewed-producer/reviewed-bundle.json)
và [reviewed supplement producer](runs/m2-closure-20260927/supplement-reviewed-producer/reviewed-bundle.json)
liên kết source/config/toolchain/oracle revision/reviewer với từng immutable CLI
bundle. Legacy v3/candidate approval metadata không bị sửa hoặc giả thành user
approval. Technical review v4 dựa vào source/JLS và ủy quyền, không phải user
review nguyên văn từng candidate.

Checker controls đạt: 22 profile controls, 8 trace-order, 9 projected-pattern,
11 CFG, 7 producer, 5 merged-event và 6 proof-matching controls. Repeat inventory
cũng có 5 controls cho artifacts mới. Các controls này là synthetic corruptions,
được lưu riêng; không tính thành lỗi sản phẩm hoặc semantic acceptance cases.

## Goals còn thiếu và giới hạn được giữ

Coverage gốc vẫn có 46 full-matrix runs PARTIAL (23 configs) và 20 supplement
runs PARTIAL (10 configs). Không bỏ goals hoặc cấp coverage từ bounded prefixes.

| Disposition trên mỗi configuration, repeat 1 | Full | Supplement |
|---|---:|---:|
| Source argument reviewed under delegation | 35 | 6 |
| Separate source-input MC/DC witness | 12 | 9 |
| Bounded completion không được claim | 16 | 0 |
| Chưa có disposition | 0 | 0 |

[Full dispositions](runs/m2-closure-20260927/gap-disposition-final.json) và
[supplement dispositions](runs/m2-closure-20260927/supplement-gap-disposition-final.json)
pin source hashes, exact edge direction và enclosing decision khi cần.
Các lập luận source gồm constants, byte range, short-circuit effects, nested
switch, break/continue invariants và final Boolean value sau false assignment.
Đây là reviewed source arguments, không là machine proof cho mọi CFG.

16 mục bound gồm 12 edge goals + 4 MC/DC conditions trên bốn BoundedQueue
configs. Nhánh x<0 cần bốn body iterations, vượt bound 3. [Java gốc](runs/m2-closure-20260927/bounded-source-oracle/oracle-spec.json)
đạt 10 assertions và từ chối deliberately wrong oracle; không dùng lần chạy
Java bốn vòng để cấp completed witness cho model ba vòng.

Errata tài liệu: prototype proof script được frozen trước launch từng trỏ
constant-expression tới §15.29; đúng Java 11 là §15.28. Bản final sửa citation
và siết direction/decision matching; không đổi expected values, source, bounds,
CLI artifacts hoặc verdicts. Giữ cả capture/prototype để kiểm tra provenance.

## Bảo toàn và điểm bàn giao

[Final audit](runs/m2-closure-20260927/final-audit/summary.json) xác nhận 7 protected
targets byte-identical, gồm corpus/spike/manifest/legacy CFG và các historical
runs/profile. 22 runtime/native files còn đúng hash; dependency cache nguyên
bytes. [Source identity](runs/m2-closure-20260927/final-audit/source-identity.json)
xác nhận current source/POM đúng build đã test; 19 product/test files thay đổi
so baseline đầu session. Dirty changes có snapshots/patch trước và sau; không
commit, merge, deploy hoặc chạy project thật.

Điểm bàn giao: **M2_TECHNICAL_GATES_READY**, không tự ghi `M2_ACCEPTED`.
Không còn implementation/checker defect hoặc unclassified goal quan sát được
trong profile này. Phần ngoài chứng nhận: standalone CLI independent golden
attachment, full graph equivalence, reference/null/collection codecs (M3),
enhanced-for/heap (M4), five-run/isolation/service (M6), project thật (M7).
Standalone attachment hiện do validation producer chain cung cấp; không quảng
bá CLI trực tiếp đã tự có independent golden signoff.

Quy trình tiếp theo không cần lặp full JVM suite nếu chỉ review/docs. Nếu code,
oracle expectation, scope hoặc bounds đổi, chọn lại checks theo M2_WORKFLOW và
chạy full gate từ đúng revision mới trước claim tiếp theo.
