# M2 — int/boolean vertical slice

Authority: Mức A M0–M5 + user continue; oracle/loop/mock decisions theo approval-v1.json. Không M6/UI/API deployment.

Invariant: Java11 int32 wrapping, left-to-right effects, short-circuit/ternary chỉ chạy nhánh được chọn, scoped binding IDs, immutable locals, explicit divide-zero target exception. D01/D02/D03/D04/D08/D16; RC-4/5/6/10/11; A03/A04/A05.

Lát cắt này chỉ static methods có int/boolean parameters/returns và locals; không cast/narrowing/long/heap/calls/loops. Những phần chưa làm của M2 giữ NOT_IMPLEMENTED, không coi milestone đã hoàn tất.

Workflow: frontend snapshot → immutable IR → seed concrete+symbolic path → negate branch prefix → Z332-bit solve → concrete inputs → Java driver gọi source gốc → compare output/target exception. Không exhaustive enumerate model rồi gọi là concolic. Oracle kỳ vọng cho corpus lấy bộ đã duyệt, regression số học bổ sung so với Java source thực.

Preservation: snapshots trước sửa ở runs/m2-start. Các M0/M1 runs và source legacy không sửa. Report phải tách test/compiler failure khỏi semantic failure; không thay expected để sửa lỗi.
