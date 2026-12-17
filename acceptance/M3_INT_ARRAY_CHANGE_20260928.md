# M3 checkpoint — lát cắt `int[]` (PARTIAL)

Ngày 28/09/2026. Đây là báo cáo kỹ thuật cho `int[]` trong checkpoint
[reference–String–array](M3_REFERENCE_STRING_ARRAY_CHECKPOINT_20260928.md),
không phải M3 closure, A05/A06 acceptance, quyền chuyển M4 hay String `length`
product pass. `List<Integer>` và boxed `Integer` không được triển khai/sửa oracle
trong lượt này.

## Authority và đầu vào

- Mức A M0–M5: lời user nguyên văn trong `FINAL_APPROVAL.md`, log gốc dòng 1047,
  2026-09-03T08:15:18.974Z. Workflow M3: lời `approve` ở log gốc dòng 76,
  2026-09-27T18:39:13.839Z. Yêu cầu hiện tại chỉ cho chuyển sang String
  `length` sau khi array có evidence đủ. JLS Java 11 §15.7, §15.10.2,
  §15.10.4 và §15.26.1 trong reference cache v3 là nguồn semantics; legacy
  không là oracle.
- Checkout `main`, HEAD `a2f60aeb7a076585248bc4ed4331cd469724590f`;
  dirty tracked patch/status ban đầu ở
  [`m3-array-20260928-01/`](runs/m3-array-20260928-01/). Các dirty changes
  trước lượt được giữ. Oracle Java 11 độc lập:
  [`M3IntArray.java`](fixtures/M3IntArray.java) SHA-256
  `a035b16a1a97469d7a49db9b330f02a0944ca4875bdd7fc6bcab4d5eccc36558`
  và [`M3IntArrayOracle.java`](fixtures/M3IntArrayOracle.java) SHA-256
  `4ee1d7e6f0cc310c21de6f007477cc89ae6197530182e5e3efd395adc3e792b0`.
  Draft oracle sai `allocationOrder(2)==3` được giữ ở `oracle-run/`; bản sửa
  đúng `==5` compile/run xanh ở `oracle-compile-v4/`, `oracle-run-v4/`.
  Fixture cuối thêm `make` trả `int[]` có write sau allocation; oracle cuối
  compile/run xanh ở `oracle-final-compile/`, `oracle-final-run/`.
- Java 11.0.27, Maven 3.9.11, POM SHA-256
  `370292c72d3f10f0a59492439cbdfc760944646eecda66451c80b2c6f5d72ccc`;
  pinned Z3 JAR/JNI/native hashes lần lượt
  `7cae02802e29e4a523433f629f27a19dd4fb1c9b2ec1255fc46100f623e3841d`,
  `fecc8c48ee6e6ae1fde11b21fad7b50cacebd10ddb1e397d2d57d7dc9643e014`,
  `752e7241ea570da619daf1fd4e5974c2638f5e83a2c19977ac2aa622bcc139c2`.
  Maven offline dùng cache đã pin tại `acceptance/runs/m3-20260928/dependency-cache`.
- Tám protected snapshots `before-0.json` đến `before-7.json` trong run mới:
  corpus, spike, manifest, legacy source, ba saved M2 run roots và reference
  cache. Verify cuối sau full gate đều `UNCHANGED`; cache verify 15/15 byte integrity.

## Thay đổi và red/green

- Frontend hạ `new int[n]`, `new int[]{...}` và `a[i]=v` thành IR typed;
  execution giữ heap theo object ID, mặc định zero, cùng ID khi local/parameter
  alias, cập nhật content/version khi ghi. Array expression, index và RHS được
  đánh giá một lần theo Java order; NPE, AIOOBE và NegativeArraySizeException
  là target outcomes riêng. Kích thước trên 8 là `CONTAINER_BOUND/PARTIAL`
  với guard symbolic, không được suy infeasible hoặc ghi nhầm `LOOP_BOUND`.
- Solver-neutral `INT32_ARRAY` có `array-zero`, `array-select`, `array-store`,
  `array-ite`; Z3 adapter hạ thành BV32 array `Select`/`Store`. Write term
  dùng equality của reference IDs, nên solver phân biệt hai tham số alias và
  distinct ngay cả khi seed chọn alias. Index signed và guard Java bounds
  đi trước `Select` normal path. Domain boundary scan không thấy direct JDT/Z3.
- Red ban đầu `red-focused-v2/`: 3 errors vì ArrayCreation/ArrayAccess LHS
  explicit unsupported. `alias-red-v2/` chứng minh bug symbolic alias:
  model distinct đáng ra SAT lại UNSAT. Các run green và repair intermediates
  giữ riêng; `codec-postwrite-focused/` đạt 6/6 test của lát cắt, gồm
  negative control outcome sai bị Java replay bác. Typed graph sau write giữ
  alias/content; JSON và runtime round-trip cùng source emitter được `javac
  --release 11 -proc:none` compile rồi Java chạy trên phần tử đã cập nhật.
- Neighbor `long[]`/`char[]` read từng bị regression do guard array hẹp;
  `green-neighbor-v5/` và focused sau đó đạt. Hai lỗi List/String solver ở
  `ReferenceSliceTest` đã tái hiện trên **red build trước sửa array** tại
  `list-baseline-focused/` và `string-list-solver-baseline/`. Giữ failure,
  không sửa List, boxed `Integer` hay oracle List.
- `derived-red/` giữ lỗi Java replay so sánh array theo identity;
  `derived-green/` giữ lỗi tiếp theo khi driver lấy graph lúc cấp phát thay vì
  heap sau write. Bản sửa cuối so sánh nội dung bằng `Arrays.equals` và dùng
  `Outcome.heapNodes` khi materialize driver; `derived-green-v2/` đạt 7/7.
  Negative control trả `[6,0]` khi target trả `[7,0]` bị original replay bác.

## Evidence CLI và verdict từng tầng

Hai fresh-process profiles cuối riêng:
[`m3-array-cli-profile-20260928-05/`](runs/m3-array-cli-profile-20260928-05/)
và [`m3-array-cli-profile-20260928-06/`](runs/m3-array-cli-profile-20260928-06/).
Mỗi profile chạy 12 methods, 50 original Java replays và 50 instrumented
replays, 84 queries (54 SAT, 30 UNSAT), có `constraints.smt2`, typed model,
typed graph/JSON, source driver, result và trace per input. `defaults`,
`allocationOrder` và `make` mỗi method có một `CONTAINER_BOUND/PARTIAL` path. Trong cả
12 stage reports, process/solver/materialization/driver là `PASS`, oracle là
`PARTIAL`; 3 explorations `PARTIAL` do bound. Đây là scoped stage evidence,
không phải semantic certification hay milestone pass.

`validate_stage_reports.py` cho mỗi profile trả `CONSISTENT_NOT_CERTIFIED`
trên 12 reports/50 inputs; `validate_cfg_run.py` trả 12 runs/0 errors.
[`repeat-compare-final.json`](runs/m3-array-20260928-01/repeat-compare-final.json) đối
chiếu canonical CFG, ordered paths, constraints/model, drivers, typed values,
trace và result của 12 methods: `IDENTICAL`. Control sửa `result.txt` ở bản sao
trả `DIFFERENT` tại `repeat-negative-final.json`; control đổi reason container
thành loop bị CFG/stage checker bác sau checker repair. Checker controls M2
hiện hành cũng đạt. Các checker chỉ
kiểm integrity/consistency, không chứng nhận oracle Java.

## Full gate và giới hạn

`run_m2.py --build-only` trên source trước sửa replay mảng trả về ở
[`m3-array-full-build-20260928-04/`](runs/m3-array-full-build-20260928-04/)
hoàn tất 164 JUnit: 162 pass, **1 failure và 1 error**. `IntArraySliceTest`
6/6; domain compile/scan và bốn protected checks của runner đạt. Failure
`ReferenceSliceTest.listEmptyNullUnboxingDualAndAliasReplay`: expected 7,
actual 1; error `solverFindsStringAndListWitnessesAndNativeBounds`:
`JAVA_REPLAY_FAILED`. Cả hai đã lặp trên red build trước thay đổi array.
Không thay oracle hoặc gọi toàn bộ JUnit là green. Focused source cuối
`derived-green-v2/` đạt 7/7; full gate source cuối được ghi riêng tại
[`m3-array-full-build-20260928-07/`](runs/m3-array-full-build-20260928-07/):
165 JUnit, 163 pass, **1 failure và 1 error**. `IntArraySliceTest` 7/7;
domain compile/scan và bốn protected checks đạt. Hai lỗi vẫn đúng hai test
`ReferenceSliceTest` ở trên, đã có trước thay đổi array. Runner ghi full M2
`INCOMPLETE`, không chạy full CLI matrix sau JUnit failure.

Full M2 primitive CLI regression và full M3 checkpoint String/array profile
chưa chạy từ một full-tested build, vì full JUnit gate vẫn fail. Hai profile
array là selected scoped evidence từ focused-tested build; không thay full gate.
`int[]` là lát cắt kỹ thuật có evidence tốt nhưng checkpoint vẫn `PARTIAL`.
Chưa chọn backend String product từ probe, chưa triển khai String `length`
trong lượt này vì điều kiện array evidence đủ theo workflow chưa đạt. Chưa
đánh giá các integral array types còn lại, multidimensional array, List hoặc
boxed `Integer`; không ghi M3 closure/M4.
