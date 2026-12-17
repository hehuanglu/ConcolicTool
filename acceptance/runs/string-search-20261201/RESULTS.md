# Kết quả triển khai nhóm sáu phương thức tìm kiếm String

Registry phân giải đúng owner, invocation kind và descriptor cho sáu chữ ký
trong [hợp đồng](CONTRACT.md). Lowering của `contains` nhận biểu thức String hoặc
literal null. Domain biểu diễn nội dung và reference riêng trong giới hạn 16
UTF-16 code units. Adapter gọi `mkContains`, `mkPrefixOf`,
`mkSuffixOf` và `mkIndexOf` trên `Seq<BV16>`.

## Red và kiểm tra tập trung

- [Red](red-semantic/process/stdout.txt) tái hiện `UNSUPPORTED_LIBRARY_SIGNATURE`
  khi frontend lower `String.contains(CharSequence)`. Ca `red` ban đầu là lỗi
  compile của test harness vì JUnit 4.12 thiếu `assertThrows`.
- [Focused](focused/process/stdout.txt) đạt 9/9 test. Test mới kiểm tra sáu chữ ký,
  null, offset cực trị, needle rỗng, NUL, surrogate đơn/cặp và các lời gọi ngoài
  phạm vi. Java 11 chạy source gốc với 15 đầu vào cụ thể và 9 đầu vào giải mã từ
  mô hình. Với 9 ca solver, kết quả đúng là SAT và phản chứng là UNSAT.
- [Kiểm tra ranh giới](provenance/boundary.json) không phát hiện tham chiếu trực
  tiếp đến JDT hoặc Z3 trong domain.

## CLI

[Fixture](cli-fixture/src/main/java/SearchCli.java) được chạy qua
`PrimitiveCheck` ở chế độ BRANCH theo [lệnh đã lưu](cli/phase.json). Sáu lượt
hoàn tất, gồm 26 truy vấn SAT, 7 UNSAT và 21 replay. Process, solver,
materialization, driver và coverage của fixture đều PASS. Báo cáo CLI vẫn ghi
oracle PARTIAL và trace PARTIAL_CONTROL_DECISIONS theo contract của CLI.
[Kiểm tra integrity](provenance/cli-integrity.json) xác nhận sáu producer bundles.

## Hồi quy toàn suite

[JUnit trên JDK 11 và Z3 4.16.0](full-configured/process/stdout.txt) đạt
302/302 test, gồm sáu model mới. Lượt chạy ban đầu thiếu tham số
`jcat.checkpoint.evidence` cho các test M3. Lượt chạy đầy đủ truyền một thư mục
mới cho tham số này. Bytecode dùng cho CLI khớp bản build đã chạy JUnit.
[Cấu hình và lệnh](full-configured/phase.json) ·
[Hash mã nguồn build](provenance/build-source.json).

Đối chiếu trước/sau xác nhận nguyên trạng
[corpus](provenance/corpus-verified.json), [spike](provenance/spike-verified.json)
và [manifest](provenance/manifest-verified.json).
