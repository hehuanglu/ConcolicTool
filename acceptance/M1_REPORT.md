# M1 — semantic frontend và contract skeleton

Đã triển khai phần nền M1 trong `finaltool/` và kiểm tra A02 trên phạm vi dưới đây. Chưa triển khai M2–M5, chưa thay engine legacy hoặc chạy API M6. Không coi M1 là tool hoàn thiện.

## Căn cứ và invariant

- Mức A (D01–D17/M0–M5) theo ledger; yêu cầu giữ workflow gốc và thư mục `finaltool/`.
- Ba quyết định M0 được duyệt nguyên văn “approve all”, 2026-09-03T11:06:25.781Z, log dòng 1689; [sidecar hash-pinned](oracles/approval-v1.json), [kết luận gate M0](M0_CLOSURE.md).
- M1/RC-1/2/3/6/A02: giữ identity/owner/signature/provenance từ AST gốc; compiler handles chỉ nằm ở frontend; unresolved phải diagnostic, không text fallback.
- Chuẩn tham chiếu: JLS11 chương 6/15; JDT3.33.0 ASTParser trong cache. Mockito4.11.0 cho M5, chưa thêm runtime mocking vào frontend.

## Thay đổi

- `ProjectEnvironment`: source roots/classpath/encoding/Java11 explicit; từ chối roots chồng nhau/ngoài project. Không tự chạy Maven hoặc processors của input project.
- `JdtFrontend`: copy source và dependency JAR vào workspace mới, hash nội dung + cấu hình/JDK, batch parse Java11. Project-relative file/node IDs và mapping method binding → SourceRef; diagnostic cho compile/unresolved errors.
- `Semantics`: immutable SourceRef/MethodRef/ValueRef/TypedInvoke/Index. Owner, JVM-style descriptor, generic resolved return/parameter types, invocation kind, receiver expression/binding được tách biệt. Binding của biến không được quảng bá là runtime heap identity.
- `SourceRegistry`: frontend sở hữu AST; adapter copies dùng refs đã ghi nhận cho cả descendants. Synthetic refs giữ origin/span/role, không dùng span -1 như source thực.
- `SolverContract`: API trung lập với status SAT/UNSAT/UNKNOWN/ERROR và typed values; chỉ skeleton, không có solver implementation hoặc Java arithmetic encoding.
- Một Maven project/package boundaries, không dựng hàng loạt modules; không sửa legacy hoặc API sản phẩm.

## Kiểm định

Run cuối: [m1-004 summary](runs/m1-004/summary.json), [raw Maven output](runs/m1-004/tests/stdout.txt), [JUnit XML](runs/m1-004/surefire-reports/TEST-jcat.frontend.JdtFrontendTest.xml), [source hashes](runs/m1-004/source-hashes.json).

- **15 tests, 0 failures/errors/skips**; bao gồm parse đủ **17/17 corpus cases** bằng frontend mới (không chạy concolic trong test này).
- String exact signatures; List vs custom size/get; hai List receivers độc lập; field/parameter shadowing; overload int/long; inherited owner; generic Integer vs erased Object descriptor.
- Copied invocation JDT binding thực sự null, nhưng metadata/provenance original và copied descendant giữ đúng. Đây là negative control cho việc resolve lại AST copy, không phải tuyên bố đã sửa toàn bộ lowering legacy.
- Identity ổn định khi cùng source/config ở hai vị trí khác nhau; source đổi làm snapshot hash đổi; cross-package và configured nested/multiple roots resolve.
- Missing binding, implicit receiver chưa hỗ trợ, source symlink và workspace tái sử dụng đều bị từ chối/diagnostic rõ.
- Domain compile riêng bằng `javac --release 11` với classpath rỗng ngoài output domain, và lexical boundary scan không có JDT/Z3 refs. Đây mạnh hơn chỉ grep; chưa là bằng chứng mọi transitive boundary tương lai.
- **4/4 protected roots unchanged** so với snapshots trước M1: corpus149, spike76, manifest1, source legacy225 files.

Lượt m1-001 fail compile do tên `MethodRef` trùng giữa JDT và domain; sửa import explicit. Giữ logs lượt lỗi; m1-002 đạt 13 tests, m1-003/004 đạt 15 tests với fresh copied build. Không gọi lỗi compile là semantic counterexample. Không sửa oracle assertions hoặc baseline để làm test xanh.

## Giới hạn và bước tiếp theo

- M1 nhận diện source, **chưa** giải constraints, tìm inputs, đo coverage, sinh/chạy driver hay chứng minh output engine khớp oracle. Phần đó bắt đầu M2.
- Parser hiện yêu cầu JDK11 và UTF-8; explicit classpath JARs, không tự suy luận full Maven effective project hoặc annotation processing. Module-info ngoài profile hiện được từ chối.
- Implicit receiver/super call được báo unsupported; phải hoàn thiện rule tương ứng trước khi công nhận capability calls ở M5. Không text fallback.
- Registry library thực thi thuộc M3; biết signature không đồng nghĩa thư viện được model đầy đủ. Runtime alias/heap state thuộc M4.
- Snapshot workspace được giữ trong production API; test dùng temporary folders và xuất metadata vào JUnit/raw output. Atomic capture khi source bên ngoài đang bị thay đổi đồng thời chưa được chứng minh; caller phải cung cấp project snapshot ổn định.
- Mockito sẽ dùng explicit return/fixture ở M5. Mock pass không chứng minh helper thật. M6–M7 vẫn cần duyệt riêng.

Không còn câu hỏi phê duyệt M0 cần trả lời lại. Bước theo plan là primitive vertical slice M2; báo cáo này không tự cấp phê duyệt nghiệm thu sản phẩm hoặc quyền ngoài Mức A.
