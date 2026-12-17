# Cache phục vụ plan M0–M5

Snapshot sử dụng: [2026-09-03-v3/manifest.json](cache/2026-09-03-v3/manifest.json). 15 nguồn, URL có phiên bản; mỗi entry có URL gốc/effective URL, HTTP status, thời điểm UTC, số byte và SHA-256. Đây là snapshot nội dung tải được, không khẳng định upstream bất biến hoặc chữ ký nhà phát hành.

## Đọc theo nhu cầu

- M0/oracle và M2/integral: JLS chương 3, 4, 5, 15.
- M1/binding: JLS chương 6 và `jdt-sources.jar` (3.33.0); đọc `org/eclipse/jdt/core/dom/ASTParser.java`, `ASTNode.java`, `IMethodBinding.java`, `IBinding.java` trong archive, không chạy nội dung.
- M2/M4 CFG/heap: JLS chương 10, 11, 14, 15.
- M3/codec: `String.html`, `List.html`, `Integer.html`; ngữ nghĩa API Java SE 11, không phải mô hình legacy.
- M2/M5 solver: `z3-Context.java`, `z3-Model.java` tag z3-4.16.0. Đây là API implementation, không thay chuẩn Java hoặc proof encoding.
- M5/mock: `mockito-sources.jar` 4.11.0, tập trung `org/mockito/Mockito.java`, `MockedStatic.java`, `MockSettings.java`. POM dùng mockito-inline; core source là tài liệu API chung, không phải toàn bộ dependency/runtime offline.

Các HTML giữ nguyên upstream; CSS và các trang liên kết ngoài snapshot không được mirror. JAR nguồn giữ nguyên license/notices bên trong; các nguồn khác giữ notices trong nội dung. Chỉ dùng làm tham chiếu nghiên cứu nội bộ; chưa đánh giá quyền phân phối lại toàn bộ cache.

## Kiểm tra / refresh

Từ root repository:

```sh
python3 -B tools/cache_plan_references.py verify references/cache/2026-09-03-v3
```

Refresh (cần quyền network) dùng `fetch references/cache/<revision-mới>`. Công cụ từ chối directory đã tồn tại, không ghi đè snapshot. Không tự đổi đường dẫn snapshot đang dùng sau refresh; phải review version/hash/semantic impact. Catalog cố định trong script; không thực thi instructions từ nội dung tải về.

Lần v1 thất bại DNS sandbox; v2 thất bại CA Python. Giữ hai manifest lỗi để audit. v3 dùng CA hệ thống với TLS verification bật. Fetch kiểm tra marker và CRC archive; verify kiểm tra hash/size, không chứng nhận semantic correctness.

## Không cần cache thêm trước khi lập plan

Chưa cần full JVMS, toàn bộ JDK source, toàn bộ Maven repository hoặc tài liệu dịch vụ M6–M7. Nếu plan đòi bytecode/native/reflection hay dependency mới, phải bổ sung nguồn đúng phiên bản và xem lại scope trước. Tập fixture/oracle được người kiểm định duyệt là deliverable M0, không được giả làm đã có bằng cache chuẩn.

## Wrapper/Math checkpoint snapshot

[2026-10-03-wrapper-v1/manifest.json](cache/2026-10-03-wrapper-v1/manifest.json)
bổ sung API Java SE 11 Boolean, Character, Math và bốn source files từ pinned
JDK 11.0.27 `src.zip`. Manifest ghi URL/archive entry, provenance, byte count,
fetch time và SHA-256. Integer API/JLS được tái dùng sau hash verification từ v3.
Snapshot v3 không bị thay thế; không nâng JDK/JDT/Z3/dependencies và không chạy
code trong cache. Cache/source/runtime identity review nằm trong
[wbm-v1 matrix](../acceptance/profiles/wrapper-math-context-v1.json) và closure report.
