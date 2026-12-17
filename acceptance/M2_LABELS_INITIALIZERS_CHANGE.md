# M2 — chained labels và basic-for declaration initializers

Ngày 27/09/2026. Tiếp tục mục tiêu CFG khớp source Java 11. User đã ủy quyền
quyết định kỹ thuật/giới hạn phù hợp M2; quotation, timestamp và log location
đã được đối chiếu tại [FINAL_APPROVAL.md](../FINAL_APPROVAL.md).
Quyết định cụ thể và review theo ủy quyền:
[M2_CFG_DECISIONS_20260927.md](M2_CFG_DECISIONS_20260927.md).
Skills: `jcat-semantic-change`, `jcat-evidence-validation`.

## Vấn đề và behavior sau sửa

Source hợp lệ `outer: inner: for(...){continue inner;}` bị lowering ghi đè label
`inner` bằng `outer`, rồi CFG báo `CFG_CONTINUE_WITHOUT_TARGET`. Tương tự,
`break inner` trong chained block có thể báo `CFG_BREAK_WITHOUT_TARGET`.
Basic-for declaration initializer `for(int i=0;...)` còn bị
`UNSUPPORTED_M2: VariableDeclarationExpression`.

Frontend nay giữ một IR wrapper `label` cho từng labeled statement, với source
identity/span riêng. CFG có JUMP/NORMAL entry từ wrapper tới body; labeled
break đi tới continuation sau đúng construct. Continue được đăng ký chỉ khi
label trực tiếp bao while/do/basic-for; target là condition evaluation hoặc
for-update. `outer: inner: loop` không biến outer thành loop alias; compiler
control bác `continue outer`. Back/continue không quay qua wrapper/initializer.

Basic-for declarations dùng cùng lowering helper với local declarations:
typed assignment theo binding identity cho từng fragment, thứ tự trái sang
phải, source riêng. Initializers chạy một lần trước condition; updater list
giữ thứ tự sau body/continue. Declaration chưa initializer hoặc reference ngoài
primitive contract vẫn explicit unsupported; đó là giới hạn implementation,
không phải chứng nhận mọi basic-for Java 11 đã hỗ trợ.

Product delta đúng ba files: `PrimitiveLowerer.java`, `ControlFlowGraph.java`
và `CfgTest.java`. [Source patch](runs/m2-a03-cfg-decisions-20260927/source-change-patch/stdout.txt)
được so với dirty source trước lượt này, không gộp các sửa đổi cũ của user.
Không thay runtime/solver/instrumentation, POM, bounds hoặc approval-v1 oracle.

## Oracle và red/green

Java 11 JLS 14.7/14.15/14.16 và 14.14.1/14.4 là căn cứ; xem
[snapshot Chapter 14](../references/cache/2026-09-03-v3/jls-14.html).
[Fixture](fixtures/ChainedLabels.java) và expectations được viết từ source/JLS
trước red. [Original JVM](runs/m2-a03-cfg-decisions-20260927/original-oracle-expanded/)
compile `--release 11 -proc:none`, đạt **21 assertions** trên x=-1/0/1 cho
bảy methods; invalid outer-continue compile thất bại đúng `not a loop label`.
Initial oracle run 15 assertions cũng giữ nguyên; không chạy source cache.

[Session](runs/m2-a03-cfg-decisions-20260927/) lưu input drafts, commands,
stdout/stderr, exits và timing của từng phase:

- `red/`: 5 tests, 4 product errors: mất jump targets và unsupported for-init.
  Invalid-continue control đạt. Không có compiler/setup failure của test build.
- `red-expanded/`: 6 tests, 5 product errors; thêm dependent initializers và
  ordered updater list. Giữ source/expectations trước fix.
- `green/`: 5/6 đạt; một assertion mới đòi số dòng provenance bằng số emitted
  refs bị sai vì registry còn đưa original origins vào map. Review registry và
  sửa test thành yêu cầu mọi emitted identity được join, vẫn kiểm spans/roles
  của cả hai label constructs. Không sửa Java output/jump target expectations.
- `green-final/`: **6/6**; gồm original và instrumented Java replay trên
  BRANCH/MCDC. For-update control kiểm cả `continue` target source `i++`;
  source-mapping control giữ hai real source label identities riêng.

## Regression và evidence cuối

[Tested build](runs/m2-labels-final-20260927/summary.json): **115 JUnit tests**,
0 failures/errors/skipped; domain standalone compile và lexical boundary scan
đạt. Runtime dependencies giữ các version/hash đã pin, không tải/nâng phiên bản.
Các profiles dưới đây tái dùng đúng tested build, không chạy JUnit lần hai.

[Supplement](runs/m2-labels-profile-20260927/summary.json): **28/28 CLI**, bảy
methods × hai modes × hai repeats, **40 original + 40 instrumented replays**.
Coverage PASS 20/PARTIAL 8. PARTIAL thuộc MC/DC của for/while/do/for-decl controls
không phụ thuộc tham số: branch edges đã có witness, nhưng masking witness pairs
chưa có. Không xóa goals, suy infeasible từ queue hoặc đổi PARTIAL thành PASS.

[Source-derived profile](runs/m2-a03-cfg-decisions-20260927/label-profile.json)
có 7 nhóm/14 configs: riêng source nodes của outer/inner labels, NORMAL chain,
break/continue targets, initializer/update chain và single-evaluation initializer
predicate/outcome 2/4. Technical review đã thực hiện theo ủy quyền user;
checker vẫn dùng legacy candidate verdict/schema, không là user milestone
sign-off hoặc full graph equivalence.

[Full matrix](runs/m2-labels-full-profile-20260927/summary.json) đạt **176/176 CLI**,
**446 original + 446 instrumented replays**, tám bounded prefixes không nhận
completed witness credit. Coverage PASS 130/PARTIAL 46 giữ nguyên; v3 golden
exercise 49/88 configs, còn 39 chưa golden. Supplement 14 configs riêng không
được cộng thành 63/88 hoặc dùng thay full matrix.

[Counts](runs/m2-a03-cfg-decisions-20260927/counts.json) và
[validation receipts](runs/m2-a03-cfg-decisions-20260927/validation-receipts.json):
CFG/stage/A03 checks consistent trên cả hai profiles. Process/materialization/
driver PASS 204; solver PASS 194, NOT_RUN 10; **oracle PARTIAL 204**. Đây không
phải full semantic certification/A03 closure từ process exit hoặc hash match.

[Full repeats](runs/m2-a03-cfg-decisions-20260927/full-repeat.json):
**88 pairs/6.254 canonical file pairs, zero differences**.
[Supplement repeats](runs/m2-a03-cfg-decisions-20260927/labels-repeat.json):
**14 pairs/806 canonical file pairs, zero differences**.
Tổng 102 pairs/7.060 file pairs; giữ concrete inputs/models/outcomes/sources và
traces, chỉ loại compiled classes/runtime logs/timing/absolute command paths
theo existing contract. Profiles kế thừa XML của đúng build 115 tests, với
`newJunitExecution=false` trong từng provenance sidecar; build có execution mới.

[Cross-revision diff](runs/m2-a03-cfg-decisions-20260927/cross-revision-differences.json)
chỉ có sáu configs (BRANCH/MCDC của labeledLoop, labeledBlock, forCondition)
thay canonical bytes, phù hợp additions về labels/source/CFG edges; **82 configs
cũ giữ canonical bytes**. Đây là đối chiếu revision, khác với repeat comparison
trong cùng revision. Không normalize away label/edge changes để làm giống cũ.

Collector đầu thất bại do tìm nhầm tên file dependency inventory cũ tại
`final-validation/`; actual hashes nằm trong prior `toolchain-hashes.json`.
Sửa đường dẫn và kiểm thêm cache-before hashes; giữ failed capture/log nguyên
bytes. [Repaired final capture](runs/m2-a03-cfg-decisions-20260927/final-validation-repair/phase.json)
đạt, không chạy Java lại. Labels A03 checker được reuse với checker/profile và
toàn bộ artifact hashes không đổi; chỉ excluded các JUnit reports/provenance
kế thừa thêm sau đó, không là checker inputs. Build/matrix/labels captures đều
CAPTURED và declared inputs không đổi trong run.

## Preservation và gate

Một shared before/after interval của lượt sửa bảo vệ corpus, spike-results,
manifest, legacy source, historical `m2-casts-red`, prior full emission profile
và candidate v3: **7/7 targets khớp**. Source/POM khớp tested build; 20 JARs và
hai JNI binaries giữ pinned hashes. Build harness có checks nội bộ cho bốn baseline roots; chúng
không thay interval chung. Historical seal/class integrity finding được giữ,
không sửa hoặc giải thích lại thành semantic pass.

M2 vẫn **INCOMPLETE**. Tiếp tục A03
condition/selector và remaining golden/trace contracts, đặc biệt loop evaluation
identity; declarations chưa initializer còn là gap explicit. A04 native in-flight
cancel/numeric compositions và primitive A05 codec/full producer bundle giữ
deliverables/gate riêng. Không mở M3 hoặc M6–M7 từ test count/subset pass.
