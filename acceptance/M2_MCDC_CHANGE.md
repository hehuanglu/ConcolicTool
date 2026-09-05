# M2 — chứng cứ masking MC/DC quan sát được

## Phạm vi và invariant

Tiếp tục M2 theo message user “tiếp tục” ngày 04/09/2026, trong ngữ cảnh báo
cáo trước đã nêu hai phần còn lại: CFG luồng biểu thức và chứng minh cặp MC/DC.
Đây không phải phê duyệt M6–M7 hoặc nghiệm thu M2.

Lát cắt này thêm nhóm quyết định ổn định cho từng `if`, liên kết các điều kiện
nguyên tử của CFG MCDC và tìm cặp lần chạy chứng minh một điều kiện đổi giá trị
làm kết quả quyết định đổi. Với Java short-circuit, điều kiện không được đánh
giá do đã bị điều kiện trước che khuất được ghi `NOT_EVALUATED`, không giả thành
false. Hai giá trị đã thực sự đánh giá của các điều kiện khác không được phép
mâu thuẫn trong một cặp witness.

Đây là policy **masking MC/DC cho short-circuit** được công bố trong artifact,
không tự gọi là unique-cause MC/DC. Nếu chưa có witness thì ghi `NOT_WITNESSED`,
không suy ra infeasible. Switch vẫn dùng case-edge coverage, không biến từng
phép so case thành điều kiện MC/DC. BRANCH không sinh chứng cứ MC/DC.

Nguồn chuẩn: Java 11 cache `jls-15.html` §15.23–15.24 cho evaluation order và
short-circuit; tiêu chí dự án A03/A04. Oracle là Java replay trên source snapshot
gốc. Fixture mới là ứng viên kiểm định dẫn xuất, không sửa oracle M0 đã pin.

Before snapshots: `acceptance/runs/m2-mcdc-before-{source,corpus,spike,manifest,legacy}.json`.

## Kết quả cuối của lát cắt

- Run chính `m2-mcdc-regression-3`: **78 tests**, không failure/error/skip;
  **84 CLI runs** đều exit 0.
- Có **238 replay Java gốc** và **238 replay trên bản có probe** cùng đạt.
  Probe là phép ghi nhận đường đi trong bản sao source, không thay Java gốc.
- **42 cấu hình** được chạy hai lần; **2.242 cặp file canonical** giống hệt.
- Validator độc lập đọc lại đủ 84 run, kiểm tra đường cạnh liên tục, case được
  chọn, metadata coverage, nhóm quyết định và cặp witness MC/DC.
- Negative controls giữ ở `m2-mcdc-controls`: dữ liệu không đổi được chấp nhận;
  bịa witness, ghép sai cặp hoặc xóa điều kiện đều bị từ chối.
- Corpus, spike-results, manifest và source legacy đều khớp snapshot bảo vệ.
- Source hiện tại và POM khớp đúng bản build đã kiểm tra; run và lịch sử
  red/green/control đã được snapshot rồi verify lại bằng hash.

Tóm tắt có máy đọc:
[validation summary](runs/m2-mcdc-validation-3/summary.json),
[CFG/MC/DC validation](runs/m2-mcdc-validation-3/cfg.json),
[negative controls](runs/m2-mcdc-controls/summary.json), và
[witness mẫu](runs/m2-mcdc-regression-3/cfg-MCDC-mcdcPair-1/mcdc-witnesses.txt).

## Sửa lỗi phát hiện trước khi đóng dấu

Phiên bản đầu suy kết quả toàn quyết định bằng nút mà cạnh điều kiện đi tới.
Điều này sai khi `if (x > 0) {}` có nhánh đúng và sai cùng nhập lại ở câu lệnh
tiếp theo: hai input `-1` và `1` đáng ra là một cặp witness nhưng bị báo thiếu.

`m2-mcdc-merged-red` giữ kiểm thử lỗi (mong 1 witness nhưng nhận 0).
CFG đã được sửa bằng hai nút trung gian riêng cho kết quả đúng và sai, rồi mới
cho chúng nhập vào cùng một câu lệnh. `m2-mcdc-merged-green` giữ focused pass;
run `regression-3` là lần chạy đầy đủ sau sửa. Vì vậy `regression-2` không được
dùng làm bằng chứng cuối dù từng chạy xong.

## Lịch sử triển khai đang giữ

- `m2-mcdc-red`: test fail vì chưa có `McDcReport`.
- `m2-mcdc-green-1`: ba focused tests đạt: đủ witness, thiếu witness không thành
  infeasible, và BRANCH graph bị từ chối.
- `m2-mcdc-green-2`: 77 tests đạt trên bản build sau chức năng.
- `m2-mcdc-regression-1`: 77 tests và 84 CLI runs đạt, nhưng source được snapshot
  trước khi sửa metadata `coverage-config.txt`; file vẫn ghi dòng cũ
  `mcdcPairs=NOT_IMPLEMENTED` dù đã có witness report. Giữ run để audit, không
  dùng làm final evidence. Validator được siết để lỗi metadata này không pass.
- `m2-mcdc-metadata-red`: validator mới bác metadata cũ nói chưa triển khai.
- `m2-mcdc-regression-2`: chạy đầy đủ sau sửa metadata, nhưng trước khi sửa lỗi
  hai nhánh nhập lại; giữ làm lịch sử, không phải final evidence.
- `m2-mcdc-green-3`: lần Maven chẩn đoán thiếu thuộc tính đường dẫn corpus/Z3 và
  bị ngắt trước kết thúc; có `STATUS.txt`, không được tính làm evidence.
- `m2-mcdc-regression-3` + `m2-mcdc-validation-3`: bằng chứng cuối của lát cắt.

## Giới hạn còn mở

1. Đây là **masking MC/DC theo các cặp đã quan sát**, không phải unique-cause.
2. `NOT_WITNESSED` chỉ nói bộ input hiện có chưa chứng minh; không nói đường đó
   bất khả thi. Chưa có chứng minh infeasible.
3. Chỉ điều kiện `if` dùng `&&`, `||`, `!` được tách trong lát cắt này. Ternary,
   biểu thức logic trong assignment/return và toán tử boolean không short-circuit
   vẫn là cây biểu thức, chưa thành CFG biểu thức đầy đủ.
4. Switch tiếp tục dùng coverage theo từng case/default, không biến case thành
   điều kiện MC/DC. Nhánh `NO_MATCH` khi không có default chỉ phục vụ thực thi.
5. Object/reference/null vẫn bị từ chối rõ bằng `UNSUPPORTED_OBJECT_NULL` trước
   execution theo quyết định tạm hoãn của user.
6. Fixture mới là kiểm định dẫn xuất; oracle tổng thể vẫn PARTIAL. Lát cắt này
   không đóng M2, không chuyển M3 và không cấp quyền M6–M7.
