Tiếp tục JCAT tại `/Users/hahoangloc/Working/ConcolicTool`.

Thực hiện kế hoạch `acceptance/EXPERIENCE_DATA_RUN_PLAN_20261003.md` đến khi có
báo cáo cuối, không dừng ở kế hoạch. Tôi gọi `original-tool/experienceData` là
“data”; engine cần đánh giá là `finaltool/`, không phải legacy runner.

Tôi cho phép khảo sát và chạy các bản sao local benchmark files trong data,
sửa engine/harness nhỏ trước lượt đánh giá để phù hợp phạm vi đã chọn. Quyền
này gồm sửa lỗi trong capability hiện có, cấu hình source roots/selectors/
driver/report, hạ primitive compile-time constants qua resolved bindings, và
mở bounded String.isEmpty() / String.substring(int) nếu khảo sát chứng minh
chúng mở khóa methods và có oracle/gate Java11 đầy đủ. Không bắt buộc mở hai
API đó nếu blocker khác vẫn làm method không chạy được. Không sửa thuật toán
trong data hoặc expected behavior để làm test xanh.

Với fields, helper calls và Mockito: khảo sát đến mức phân biệt từng dạng
static/instance/global state, exact signature/receiver/call-site/order và typed
return/null/exception/alias. Kiểm tra implementation thực tế, dependencies và
evidence; không coi Mockito legacy hoặc POM là đã hoạt động trong finaltool.
Được làm probe synthetic biệt lập cho một mock boundary có explicit rule và
contract sẵn trong phạm vi; nếu cần dựng pipeline heap/inline/mock mới hoặc
mở rộng kiến trúc lớn thì bỏ qua case đó và ghi rõ. Không tự port toàn bộ
Mockito, không mock algorithm helper hoặc library API thiếu để che gap.

Đọc FINAL_APPROVAL.md trước hành động, rồi AGENTS.md, VALIDATION_INDEX.md,
JAVA_SEMANTICS_PROFILE.md, TOOLCHAIN.md, references/README.md,
ACCEPTANCE_CRITERIA.md, architecture liên quan, M2/M3 workflows, reference/
String/array/wrapper plans, closure reference–String–array, List blocker và
`acceptance/INTEGER_BOOLEAN_CHARACTER_MATH_CLOSURE_20261003.md`.
Dùng jcat-semantic-change và jcat-evidence-validation cùng references bắt buộc;
đọc mỗi revision một lần rồi kiểm tra hashes/deltas. Đối chiếu source hiện tại,
dirty/untracked changes, saved evidence và reference hashes trước khi tin report.
Giữ mọi user work, original data, corpus, spike-results, CORPUS_MANIFEST,
reference cache và saved evidence. Không chạy legacy runner để đọc evidence;
không fabricate approval quotes/timestamps/identities.

Chạy theo thứ tự:

1. Một lượt khảo sát đầy đủ tất cả Java files/declarations trên copies; lập
   versioned declaration/conversion/exact API/mock capability matrix bằng
   AST/bindings. Không dùng regex tên method để kết luận support. Phân biệt
   overloads, wrong receiver/owner, unresolved bindings và dependency closure.
   Mọi file/method phải có disposition, kể cả helpers/constructors/main/skips.
2. Chọn và thực hiện các sửa nhỏ có ích trước evaluation. Phần quá khó được
   SKIP_HARD với lý do + affected selectors. Với semantic change: một protected
   before/after change session, capture draft code/tests/checkers/profile trước
   first red, independent Java11 oracle, focused runtime red/green, negative
   controls và relevant neighbors. Domain không phụ thuộc JDT/Z3; bảo toàn
   evaluation order, side effects, exceptions, typed reference/heap/codecs.
3. Hoàn thành gate phù hợp: nếu đổi product semantics, real full unfiltered
   JUnit + domain compile/boundary, full M2 primitive/supplements và complete
   reference/String/array + wrapper/Math checkpoint profiles cùng API mới;
   CFG/stage/producer/repeat validators và corruption controls trên exact
   eligible tested build. Không thay full gate bằng selected tests, không
   suppress tests, không rewrite raw PARTIAL. Docs/harness-only dùng checks
   và identity reuse phù hợp theo workflow. Pin Java11/JDT/Z3/JNI/dependencies,
   copied builds, offline Maven, -proc:none; không nâng/tải tools mới.
4. Freeze source/build/config/oracle/mock/selector/denominator manifest rồi
   chạy đúng một lượt evaluation: mỗi RUN method một BRANCH attempt và một
   MCDC attempt, output/workspace/JVM mới. Đi hết manifest; skip/error/not-run
   không bị giấu. Sau freeze, lỗi data chỉ ghi lại, KHÔNG sửa, retry hoặc chạy
   lượt evaluation khác. Gate development repeats trước đó không là data runs.
5. Original/instrumented independent replay dùng immutable pre-input riêng
   expected post-state; invoke Java một lần mỗi replay và thu actual typed
   outcome/caller post-state/alias classes. Không dùng expected state làm input,
   không so unrelated numeric object IDs, không default null/zero khi lỗi.
   Tách SAT/UNSAT/UNKNOWN/ERROR và process/solver/materialization/driver/oracle.
6. Với mode không lỗi, báo chỉ % BRANCH và % MCDC theo goals/witness policy
   của kế hoạch; zero denominator N/A, missing/corrupt evidence ERROR. Bounds
   không xóa goals hoặc tạo infeasibility proof. Không thêm performance/query/
   path/test metrics vào bảng thành công. Target exception đúng khác tool error.
7. Tổng hợp một Markdown tiếng Việt duy nhất theo kế hoạch, có audit/maturity,
   changes/skips, errors + raw evidence links, coverage table và preservation.
   Raw JSON/logs/source/graphs/models/checker receipts giữ riêng. Update index/
   handoff bằng link, không tạo các closure Markdown phụ.

Giữ bounds String<=16 UTF-16, arrays/containers<=8, loop=3, depth=3, paths=100,
query=5000ms, job=60000ms, seed=0. Không mở FP/Unicode classification/case,
parseInt/valueOf(String)/formatting, general collections/Object/fields,
multidimensional/reference arrays, reflection/constructor mocking hoặc arbitrary
external calls để cố chạy hết data. Thiếu môi trường/oracle/identity proof thì
defer phần bị ảnh hưởng, tiếp tục phần độc lập và ghi evidence thiếu.

Quyền này không gồm chạy upstream/real projects theo M7, milestone acceptance,
M4 handoff, M6–M7, merge, deploy hoặc cutover. Không hỏi lại routine actions đã
được cấp quyền; chỉ dừng phần cần quyền mới hoặc quyết định semantic chưa có.
Giải thích tiến độ và kết quả bằng tiếng Việt với mức trưởng thành cụ thể của
từng capability. Chỉ kết thúc khi manifest đã được xử lý và có báo cáo đầy đủ
cả lỗi, bỏ qua và giới hạn; không sửa lỗi phát hiện trong lượt evaluation cuối.
