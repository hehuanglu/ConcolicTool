# ConcolicTool / JCAT

Workspace phát triển công cụ concolic cho Java 11. Bản engine đang phát triển nằm ở `finaltool/`; `original-tool/` giữ implementation legacy. **Hiện có CLI nội bộ để phân tích và sinh input cho static methods primitive. Chưa có giao diện upload → chọn method → nhận kết quả của engine mới, chưa có HTTP API M6.** `frontend` trong mã nguồn là bộ phân tích Java bằng JDT, không phải giao diện người dùng.

## Trạng thái thực tế

- Có thể chạy `jcat.cli.PrimitiveCheck` để dựng CFG, giải constraints, sinh input và compile/replay Java. CLI chạy toàn bộ pipeline; không có chế độ frontend-only.
- Source/test và POM hiện hành đã được đối chiếu byte với snapshot build cuối M2 ngày 27/09/2026. Báo cáo JUnit đã lưu có 143 tests, 0 failures/errors/skipped. Đây là bằng chứng của revision được lưu, không phải mỗi lần mở IDE đều đã build/test lại.
- Báo cáo [đóng gate kỹ thuật](acceptance/M2_CLOSURE_RESULTS_20260927.md) kết luận A03/A04/primitive A05 đạt trong profile được review. Raw CLI reports vẫn ghi `oracle=PARTIAL`, `fullM2=INCOMPLETE`; không được hiểu là M2 đã nghiệm thu đầy đủ hoặc CFG đúng cho mọi chương trình Java 11.
- Điểm bàn giao kỹ thuật hiện tại là **M2_TECHNICAL_GATES_READY** theo closure report. Có căn cứ để đề xuất tiếp tục M3 trong phạm vi Mức A đã được duyệt; M3 chưa triển khai. `fullM2=INCOMPLETE` được CLI ghi cố định, không phải phép tổng hợp gate và không tự là blocker chuyển milestone. Phải xét closure review cùng scope/dispositions; không suy milestone accepted hoặc Java 11 correctness toàn diện từ đó.
- Các lần demo cũ nằm trong `acceptance/runs/m2-user-frontend-demo/`. Chúng là artifacts của lượt chạy, không phải bản phân phối hoặc source engine để phát triển.

## Kiến trúc và phạm vi

```text
Java source → JDT frontend + binding/source snapshot
            → typed primitive IR → CFG BRANCH / masking MC/DC
            → bounded exploration + Z3 constraints
            → typed input → Java gốc + instrumented replay
            → artifacts và trạng thái từng stage
```

Trong `finaltool/src/main/java/jcat/`:

| Package | Vai trò |
|---|---|
| `frontend` | Parse Java 11, resolve binding, lower IR, source registry và instrumentation |
| `domain` | Primitive semantics, IR, CFG, exploration và masking MC/DC |
| `solver` | Z3 adapter |
| `driver` | Sinh Java replay, compile và chạy source snapshot |
| `codec` / `reporting` / `cli` | Giá trị typed, artifacts, stage reports và entry point |

Domain không import JDT/Z3. CLI nhận **một source root**, classpath của project đầu vào rỗng; chưa tự đọc dependency Maven/Gradle của input. Bắt đầu với static method thuần, tham số/kết quả `boolean`, `byte`, `short`, `char`, `int`, `long`. Profile có arithmetic/casts, assignment, logical short-circuit, ternary, if, switch integral, while/do/basic-for và labeled break/continue/return trong các fixtures đã kiểm định.

Loop bound 3, max paths 100, query budget 5 giây, job budget 60 giây, seed 0. Chạm giới hạn phải đọc partial/bounded artifacts; không suy ra nhánh thiếu witness là infeasible. Calls, object/null/heap, arrays, collections, enhanced-for, float/double solving và đầy đủ try/catch/finally chưa được hỗ trợ trong CLI primitive này. `void` không thuộc mẫu chạy primitive bên dưới. Xem [profile](JAVA_SEMANTICS_PROFILE.md) và [criteria](ACCEPTANCE_CRITERIA.md) để phân biệt scope dự án với capability đã có.

## Chạy thử trên máy hiện tại

Mở **thư mục `finaltool/`** trong VS Code nếu dùng Java extension, tránh import hàng loạt bản source snapshot trong `acceptance/runs/`. Run/Debug trên hàm main cần đủ arguments; bấm Run không arguments không phải cách chạy hoàn chỉnh. Các lệnh sau dùng Terminal từ **root repository**.

### 1. Kiểm tra môi trường và build engine hiện hành

Cần JDK **11** cho cả Maven và lệnh Java; frontend từ chối runtime khác 11. Kiểm tra:

```sh
java -version
mvn -version
```

Máy này đã có cache dependency riêng chứa JDT 3.33.0 và Z3 Java 4.16.0. Lệnh dưới dùng cache đó, không tải network. Native bundle hiện có dành cho macOS ARM64; đây không phải hướng dẫn cài đặt portable trên máy mới.

```sh
CACHE="$PWD/acceptance/runs/m2-closure-20260927/dependency-cache"
NATIVE="$PWD/original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin"

mvn -o -Dmaven.repo.local="$CACHE" -f finaltool/pom.xml \
  compile dependency:build-classpath \
  -Dmdep.includeScope=runtime \
  -Dmdep.outputFile="$PWD/finaltool/target/runtime-classpath.txt"
```

Lệnh này compile **source hiện hành** vào `finaltool/target/classes`, không chạy JUnit. Không dùng classes lấy từ thư mục acceptance làm engine cho lần chạy mới. POM khai báo `com.microsoft:z3:4.16.0`; chỉ gọi Maven với cache mặc định `~/.m2` có thể lỗi unresolved dependency. Máy khác cần chuẩn bị JAR/native cùng phiên bản và Maven cache thích hợp; repo chưa cung cấp installer tự động.

### 2. Đặt data input

Mẫu chạy ổn định: `finaltool/examples/primitive/src/main/java/demo/Calculator.java`.

```java
package demo;
public class Calculator {
    public static int classify(int value, boolean enabled) {
        if (!enabled) return 0;
        return value > 10 ? 1 : -1;
    }
}
```

Để thử source của bạn, đặt trong một project folder riêng, ví dụ `my-java-project/src/main/java/...`. Giữ package đúng với đường dẫn. Truyền project root và source root tương ứng; source root phải bên trong project root. Source phải hợp lệ Java 11 và bindings phải phân giải được từ source root + JDK. Không đặt output vào source root. Tool sẽ thực thi các replay của source được chọn.

### 3. Sinh input và chạy replay

```sh
PROJECT="$PWD/finaltool/examples/primitive"
SOURCE="$PROJECT/src/main/java"
OUT="$PWD/acceptance/runs/my-calculator-branch-001"
CP="$PWD/finaltool/target/classes:$(cat finaltool/target/runtime-classpath.txt)"

java -cp "$CP" jcat.cli.PrimitiveCheck \
  "$PROJECT" "$SOURCE" 'demo.Calculator#classify(IZ)I' \
  "$OUT" "$NATIVE" BRANCH
```

Các biến `NATIVE` ở bước 1 phải còn trong cùng shell. **OUT phải chưa tồn tại, parent phải tồn tại**; đổi tên `001` cho mỗi lần chạy. CLI không ghi đè kết quả cũ. Thay `BRANCH` bằng `MCDC` để tìm cặp witness masking MC/DC; đây không phải unique-cause MC/DC.

Chữ ký có dạng `package.Class#method(parameter-descriptors)return-descriptor`. Ví dụ `(IZ)I` là nhận int và boolean, trả int. Các primitive descriptors: `Z` boolean, `B` byte, `S` short, `C` char, `I` int, `J` long. Tên/chữ ký phải khớp source; method overload được chọn bằng descriptor.

## Đầu ra, test và số liệu

Mọi artifact của một CLI run nằm trong **OUT đã truyền**:

| Đường dẫn trong OUT | Nội dung |
|---|---|
| `run-status.json`, `result.txt` | Trạng thái stages, số replays, giới hạn và coverage quan sát được |
| `snapshot/`, `method.txt`, `structured-ir.txt` | Source snapshot, method và IR |
| `cfg-BRANCH.txt` hoặc `cfg-MCDC.txt`, `cfg-source-map.txt` | CFG text và ánh xạ source; chưa phải màn hình đồ thị |
| `cfg-goals.txt`, `mcdc-witnesses.txt`, `coverage-config.txt` | Goals có/thiếu witness, MC/DC policy và bounds |
| `query-N/` | SMT constraints, solver model và SAT/UNSAT/UNKNOWN/ERROR |
| `input-N/values.txt`, `typed-values.jsonl` | Input có kiểu và outcome; boolean bits 0/1 tương ứng false/true |
| `input-N/JcatReplay.java` | Chương trình Java kiểm tra một input; **không phải JUnit test suite xuất sẵn** |
| `input-N/compile-*`, `replay-*` | Lệnh, stdout/stderr và process receipts |
| `input-N/branch-replay/` | Replay instrumented, actual/expected traces và trace verdict |
| `bounded-N/` nếu có | Prefix chạm loop bound, không phải completed replay |
| `producer-*.json` | Inventory/hash/config/toolchain của producer; hash không chứng nhận semantics |

Đọc cả `run-status.json` và `cfg-goals.txt`. `exit=0`/`REPLAYS=...` không đủ để kết luận phủ hết nhánh. `partial=false` là trạng thái exploration của mô hình trong budget; `coverage.status` và oracle là kết luận riêng. Assertion trong replay đối chiếu kết quả Java với prediction của model, không tự thành oracle nghiệp vụ độc lập.

Regression tests của engine nằm ở `finaltool/src/test/java/`. Fixtures acceptance bổ sung nằm ở `acceptance/fixtures/`. `corpus/` và `spike-results/` giữ baseline/legacy evidence, không phải chỗ đặt output mới.

Muốn chạy regression hiện hành (có thể mất vài phút), dùng cache/native của bước 1:

```sh
mvn -o -Dmaven.repo.local="$CACHE" -f finaltool/pom.xml test \
  -Djcat.corpus="$PWD/corpus" -Djcat.native="$NATIVE"
```

JUnit reports của lệnh này nằm ở `finaltool/target/surefire-reports/`. Nó không thay toàn bộ acceptance matrix. Các run kiểm định đã lưu trong `acceptance/runs/` có source snapshots, command receipts và reports riêng; phải xem revision và phạm vi của từng run.

## Audit và tài liệu

- [Audit sửa hướng dẫn/run ngày 27/09/2026](acceptance/reviews/readme-repair-20260927/AUDIT.md)
- [M2 workflow](acceptance/M2_WORKFLOW.md)
- [Báo cáo kỹ thuật M2 và giới hạn](acceptance/M2_CLOSURE_RESULTS_20260927.md)
- [Approval và phạm vi triển khai](FINAL_APPROVAL.md)
- [Toolchain lịch sử](TOOLCHAIN.md)
