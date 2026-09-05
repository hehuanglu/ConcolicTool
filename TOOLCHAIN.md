# Toolchain và runbook chuẩn bị

Quan sát ngày 2026-09-03 tại workspace hiện tại; không phải build/test pass hoặc lockfile tái lập toàn môi trường.

- Git HEAD: `581202a78a24ceb5d6b8f1985a0b0df0fa3b13a9`; branch đang làm spike có dirty changes. HEAD không đại diện toàn bộ source làm việc.
- `java -version`: Oracle Java 11.0.27, runtime `11.0.27+8-LTS-232`.
- `mvn -version`: Maven 3.9.11; dùng Oracle Java 11.0.27; macOS 26.2 aarch64; locale en_VN, UTF-8.
- `python3 --version`: 3.13.2; cache/checker dùng standard library.
- `original-tool/core-engine/cfg/pom.xml`: source/target 11, JDT 3.33.0, Z3 4.16.0, mockito-inline 4.11.0, JUnit 4.12, Lombok 1.18.32, compiler plugin 3.11.0, surefire 2.22.2. Đây là khai báo POM, chưa phải effective dependency tree đã resolve trong lượt này.

## Khác biệt môi trường cần xử lý khi thực hiện plan

- POM đặt `z3.native.dir=${project.basedir}/../../z3-4.16.0-arm64-osx-15.7.3/bin`, tức bundle ở root `original-tool` khi basedir là cfg; runner dùng bundle tại `original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin`. Phải resolve đường dẫn tuyệt đối và kiểm tra JAR/JNI/architecture cùng version trước run. Chưa sửa POM.
- Thử `.../bin/z3 -version` trả permission denied: binary có mode `-rw-r--r--`. Không chmod, không tuyên bố đã xác nhận runtime version từ CLI; lỗi này không tự chứng minh JNI cũng không chạy được.
- Không có root aggregate POM; không giả định `mvn test` ở root là workflow đúng.
- Runner legacy dùng `/tmp/jcat-corpus-classpath.txt`, `/tmp/jcat-corpus-runner` và generated driver/trace dùng chung dưới `original-tool/core-engine/cfg/src/main/java/data`. Chưa bảo đảm per-run freshness/isolation.

## Runbook

1. Đọc ledger/acceptance/profile, verify reference snapshot; ghi revision + dirty patch + config/oracle/tool hashes cho run thực tế.
2. Snapshot `corpus/`, `spike-results/`, `CORPUS_MANIFEST.md` trước run bằng evidence skill; output snapshot ở ngoài các target, path mới.
3. Thiết kế harness M0 với workspace/output/compiler classpath riêng; whitelist processor policy. Không gọi runner legacy để “validate cache”.
4. Trước build/run thật, resolve JDK/JNI và dependencies, giữ exact command/env/stdout/stderr/exit code. Compile source target 11 chưa tự chứng minh chỉ dùng API11 nếu compiler runtime khác; pin JDK11 hoặc cấu hình release phù hợp trong thay đổi được review.
5. Chạy focused fixtures, independent Java replay, stage verdicts; verify baseline sau run. Không dùng skipTests build thay regression evidence.

Lượt cache chỉ tải/kiểm tra tài liệu và đọc môi trường, không build Maven, không chạy corpus, không sửa engine. Full offline Maven dependency cache, oracle fixture matrix và native smoke test còn thuộc công việc triển khai có evidence riêng.

Cập nhật M0 sau lượt cache: đã build bản sao cfg bằng Maven offline và load JNI trong run m0-002; xem [M0_REPORT.md](acceptance/M0_REPORT.md). Không sửa POM/CLI permissions. Dependency/JNI hashes và exact commands được giữ trong báo cáo run, không suy ra full offline dependency closure cho cả hai services.
