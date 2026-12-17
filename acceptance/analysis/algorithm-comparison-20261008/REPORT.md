# So sánh thuật toán original tool và final tool

Ngày khảo sát: 08/10/2026. Phương pháp: đọc source hiện tại trong working tree, gồm dirty/untracked changes. HEAD `a2f60aeb7a076585248bc4ed4331cd469724590f` chỉ là mốc Git, không đại diện toàn bộ mã đang khảo sát. Không build, chạy legacy, chạy project thật hay benchmark. Các kết luận hành vi dưới đây là kết quả phân tích tĩnh; không phải semantic acceptance hoặc kết quả đo hiệu năng. Hash 267 Java/source-control files được ghi trước/sau trong thư mục báo cáo.

## Kết luận chính

**Hai tool đều kết hợp thực thi concrete với symbolic solving bằng Z3, nhưng dùng hai chiến lược exploration khác nhau.**

- Original automation: **coverage-directed target selection + randomized, penalty-weighted DFS path construction + symbolic solving**. Chọn node/nhánh chưa phủ trước, sau đó tìm đường tới mục tiêu.
- Final mặc định: **seed-first FIFO prefix negation**. Từ từng đường chạy đã kiểm tra, giữ các quyết định trước đó và đảo quyết định kế tiếp để sinh input mới. Không dùng danh sách coverage còn thiếu để xếp hạng ứng viên.

Final có hợp đồng replay, trạng thái solver và partial rõ hơn. Điều đó chưa chứng minh final phủ nhánh nhanh hơn hoặc sinh ít test hơn original. Cần tách chất lượng semantics/replay khỏi chất lượng chiến lược tìm kiếm.

## 1. Entry point thực tế

Original có nhiều biến thể; không nên gộp tất cả vào một mô tả:

- Automation service gọi `ConcolicTestingWithStub4Libs.runFullConcolic`: [UTestServiceImpl.java](/Users/hahoangloc/Working/ConcolicTool/original-tool/processing-service/unitTesting/src/main/java/com/example/unittesting/Sevice/UTestServiceImpl.java:61). CorpusRunner cũng gọi biến thể này: [CorpusRunner.java](/Users/hahoangloc/Working/ConcolicTool/corpus/tools/CorpusRunner.java:15).
- Regression service gọi `ConcolicTesting`: [service](/Users/hahoangloc/Working/ConcolicTool/original-tool/processing-service/unitTesting/src/main/java/com/example/unittesting/Sevice/UTestServiceImpl.java:107). Biến thể này dùng `SymbolicExecution`, xây đường begin → target → end và dừng khi model null: [ConcolicTesting.java](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/testGeneration/ConcolicTestGeneration/ConcolicTesting.java:69).
- Một số service paths dùng `AS4UT`, cũng chọn uncovered target nhưng fake-mark sau RuntimeException: [AS4UT.java](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/testGeneration/ConcolicTestGeneration/ConcolicTestingWithStub/AS4UT.java:69).

Phần original chi tiết dưới đây lấy **automation/CorpusRunner → WithStub4Libs** làm đối tượng chính. LICO và data-flow/DUA trong `startGenerating` đang comment, không phải thuật toán đang chạy.

Final frontend gọi `run_report.py`, runner gọi `jcat.cli.PrimitiveCheck`, CLI dựng `ConcolicExplorer` mặc định. Registry chỉ cài một thuật toán `prefix-negation`: [ExplorationAlgorithms.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/exploration/ExplorationAlgorithms.java:20). Refactor tách implementation ngày 07/10 không tự bổ sung chiến lược coverage: [exploration.md](/Users/hahoangloc/Working/ConcolicTool/finaltool/docs/exploration.md).

## 2. Original: chọn coverage goal rồi giải đường tới goal

Luồng hoạt động:

1. Parse source, dựng CFG theo STATEMENT/BRANCH/MCDC và chuẩn bị parameters.
2. Sinh seed, compile/chạy driver, dùng trace để mark CFG.
3. `findUncoverNode` chọn statement/branch chưa phủ. BRANCH và MCDC dùng chung bộ chọn uncovered branch.
4. `FindPath(begin, target)` tìm một prefix trên CFG. Với branch goal, caller nối thêm successor true/false cần phủ.
5. `SymbolicExecutionRewrite` đi qua path đó, dựng constraints và gọi Z3.
6. Decode model, bỏ input trùng, chạy driver và cập nhật coverage.
7. Nếu không thành công, tăng penalty, tăng fake-mark counters, đổi goal hoặc thử lại.

Nguồn vòng lặp: [WithStub4Libs.java:225](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/testGeneration/ConcolicTestGeneration/ConcolicTestingWithStub/ConcolicTestingWithStub4Libs.java:225); solving/driver: [cùng file:907](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/testGeneration/ConcolicTestGeneration/ConcolicTestingWithStub/ConcolicTestingWithStub4Libs.java:907).

### Chiến lược tìm đường chính xác

`FindPath` là DFS đệ quy có backtracking; visited ngăn quay lại node đang có trên đường tìm kiếm. Nó không phải BFS, shortest-path, Dijkstra hay A*. Thứ tự thử hai nhánh được ngẫu nhiên hóa:

```text
20%: chọn nhánh đầu bằng random boolean
80%: P(chọn nhánh i trước) tỷ lệ với 1 / (1 + penalty_i)
```

Random không được pin seed ở `FindPath`. Khi tìm đường hoặc solve/test thất bại, counters của hướng đã đi tăng; target cuối có thể được phạt thêm. `SKIP_FOUND_PATH_PROB=0.3` tồn tại nhưng `maybeSkipFoundPath()` return ngay, nên cơ chế bỏ ngẫu nhiên path tìm được đang tắt.

Nguồn: [FindPath.java:27](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/path/FindPath.java:27), [DFS:69](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/path/FindPath.java:69), [penalty:163](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/path/FindPath.java:163).

Bộ chọn goal có heuristic riêng: tạm loại node vừa xử lý, nếu không còn goal khác thì thử lại không loại; tại Boolean node thử true chưa phủ trước false chưa phủ; tìm sâu false subtree trước true subtree. Nhánh có fake counter ≥5 bị loại khỏi lựa chọn. Fake counter là cơ chế ngừng retry, **không là chứng minh infeasible**. Nguồn: [MarkedPath.java:384](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/path/MarkedPath.java:384).

### Seed và giới hạn

Tên `createRandomTestData` gây hiểu nhầm nếu coi mọi seed đều ngẫu nhiên. Mã hiện tại cố định `int=8`, `long=16`, `char='X'`, float/double=8; boolean và byte/short có randomness. Mảng seed có mỗi chiều dài10; List seed có10 phần tử. Nguồn: [SymbolicExecutionRewrite.java:1895](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java:1895), [primitive seed:1934](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java:1934).

Vòng exploration tối đa100 lượt, kiểm tra elapsed ≥10s ở đầu lượt; timer này bắt đầu sau seed run và không ngắt tức thời công việc đang chạy. Solver timeout5s/query. Mọi status khác SAT, gồm UNKNOWN, bị ném `UnsatPathException`: [solver:923](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/symbolicExecution/SymbolicExecutionRewrite.java:923).

## 3. Final: phủ định tiền tố từ trace đã kiểm tra

Implementation: [PrefixNegationExplorer.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/exploration/algorithms/PrefixNegationExplorer.java:18).

1. `ReferenceInputs.seed()` tạo input mặc định: primitive0/false, reference null. Seed này cố định; không có random sampling trong explorer.
2. Đưa seed vào `ArrayDeque`, lấy FIFO.
3. Domain interpreter thực thi IR/CFG và thu symbolic decisions cùng concrete outcome.
4. Nếu path hoàn tất, gọi replay callback. Trong CLI, callback kiểm tra source Java gốc, rồi bản instrumented và control trace. Chỉ sau khi callback thành công mới dùng đường này để sinh ứng viên tiếp.
5. Với mỗi decision theo thứ tự từ đầu đường, tạo query đảo decision đó, giữ prefix trước nó và input-domain constraints.
6. SAT: decode typed input; interpreter kiểm tra node IDs/hướng đi của prefix và hướng đảo. Sai prefix là lỗi explicit. Input mới được thêm cuối FIFO.
7. UNSAT: không enqueue. UNKNOWN: giữ partial. ERROR: ném lỗi. Query/input được dedup.

Với `c_i` là constraint theo hướng **đã đi**, query thứ i là:

```text
D_input ∧ c_1 ∧ ... ∧ c_(i-1) ∧ ¬c_i
```

Không giữ suffix sau decision bị đảo: chương trình sẽ tự quyết định suffix khi chạy input mới. Đây là exploration dạng generational concolic với FIFO; không phải DFS toàn bộ CFG hay directed shortest-path search. Cụm “generational” mô tả cơ chế, không khẳng định implementation là bản sao đầy đủ của SAGE/DART.

Nguồn seed: [ReferenceInputs.java:21](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/ReferenceInputs.java:21), [decode defaults:58](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/ReferenceInputs.java:58); replay: [PrimitiveCheck.java:215](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/cli/PrimitiveCheck.java:215).

### Bounds và trạng thái dừng

CLI hiện cấp exploration120s sau frontend/CFG, tối đa100 **completed tests + bounded attempts**, query tối đa5s. Mỗi input đã được nhận có allowance60s riêng để materialize/compile/replay; mỗi process vẫn15s. Bởi vậy120s không phải end-to-end SLA. Caller khác có thể truyền deadline riêng. Input String16 UTF-16/container8; default loop3 có các source/hash-pinned overrides, không nên coi mọi loop đều3. Nguồn: [execution-budget.md](/Users/hahoangloc/Working/ConcolicTool/finaltool/docs/execution-budget.md), [ExecutionBounds.java](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/ExecutionBounds.java).

Explorer dừng khi queue hết hoặc chạm budget/cancellation. Nó **không dừng theo “mọi coverage goal đã witnessed”**, cũng không ưu tiên candidate theo goals còn thiếu. Dedup query dùng biểu diễn chuỗi cấu trúc term, không chứng minh equivalence logic của hai query khác cấu trúc. Dedup input có sort/bits và UTF-16 units, thay cho `Arrays.deepToString` ở original.

Path chạm execution bound được ghi qua bounded sink rồi `continue`, không được replay như completed test và không sinh prefix queries từ path đó. Điều này bảo đảm không trao coverage credit cho incomplete path nhưng có thể hạn chế khả năng thoát khỏi một seed/path dài.

## 4. Ví dụ để thấy khác biệt

Ví dụ minh họa suy từ thuật toán, **không phải run đo**:

```java
if (x > 0) {
    if (y == 7) return 1;
}
return 0;
```

Final bắt đầu `x=0,y=0`: chỉ quan sát outer false, giải `x>0`. Nếu model chọn `y!=7`, đường mới quan sát outer true + inner false; sau đó giải `x>0 ∧ y==7`. Original có thể chọn inner uncovered goal ngay và tìm prefix outer true → inner target trước khi solving. Tuy nhiên thứ tự original tùy markings/heuristic và random; model Z3 không được giả định luôn chọn cùng số cụ thể.

Ví dụ giới hạn đáng chú ý:

```java
int i = 0;
while (i < 10) {
    if (x != 0) break;
    i++;
}
return i;
```

Trong policy loop3 mặc định, seed final `x=0` chạm bound. Nếu CFG/model thuộc slice hỗ trợ, code explorer ghi bounded path rồi bỏ qua sinh queries, nên không tự khai thác decision `x!=0` để tìm đường thoát sớm. Đây là **rủi ro suy từ control flow**, chưa tái hiện bằng test trong lượt khảo sát. Original có seed int8 và hướng tìm uncovered target nên có thể tiếp cận break theo cách khác; không coi đó là bằng chứng original vượt final trong mọi loop.

## 5. Coverage và MC/DC không tương đương

Original dựng CFG riêng cho MCDC, phân rã condition; nhưng bộ chọn goal và tử số báo cáo vẫn dùng marked branches. Luồng chính khảo sát không tạo/kiểm tra cặp input chứng minh independent effect. Vì vậy % MCDC của original không thể trực tiếp so với masking MC/DC witnesses của final. Nguồn: [ASTHelper.java:953](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/cfg/utils/ASTHelper.java:953), [coverage calculation:704](/Users/hahoangloc/Working/ConcolicTool/original-tool/core-engine/cfg/src/main/java/core/testGeneration/ConcolicTestGeneration/ConcolicTestingWithStub/ConcolicTestingWithStub4Libs.java:704).

Final `McDcReport` tìm cặp ở hai inputs khác nhau: condition được quan sát đổi giá trị, decision outcome đổi, các condition khác được quan sát ở cả hai không xung đột; giữ evaluation ordinal của loop. Thiếu pair là NOT_WITNESSED; không phải proof infeasible/unique-cause MC/DC. Bộ sinh vẫn prefix-negation, MC/DC là bước phân tích witnesses sau exploration: [McDcReport.java:33](/Users/hahoangloc/Working/ConcolicTool/finaltool/src/main/java/jcat/domain/McDcReport.java:33).

## 6. Đánh giá kỹ thuật và hướng cải thiện

**Ưu điểm original:** chọn trực tiếp mục tiêu chưa phủ; penalty/randomness giúp thử đường khác khi đường trước thất bại. **Hạn chế:** đường DFS mang tính cấu trúc có thể bất khả thi; repeated solving; fake-mark/timeout không chứng minh infeasible; ngẫu nhiên và state static làm tái lập/isolation khó hơn. RuntimeException trong `solveAndRunTest` được log nhưng còn rơi xuống decode, không có verdict boundary rõ như final.

**Ưu điểm final:** prefix lấy từ execution đã verified, kiểm tra SAT-prefix explicit, typed input dedup, state exploration local, phân biệt UNKNOWN/ERROR và bounded paths. **Hạn chế:** FIFO không tối ưu trực tiếp coverage; không early-stop theo goals, có thể dùng budget cho paths không tăng coverage; không sinh candidates từ bounded path; mỗi completed candidate phải trả chi phí original + instrumented replay trước expansion. Những điều này là tradeoff từ source, chưa có số liệu tốc độ.

Khuyến nghị phát triển tiếp là giữ hợp đồng semantics/replay của final, thử một strategy coverage-directed qua SPI hiện có: ưu tiên candidate có khả năng đạt source goal chưa witnessed; cân nhắc khai thác tiền tố hợp lệ trước bound nhưng không trao completed coverage cho path bị cắt; giữ UNKNOWN riêng, không fake-mark thành infeasible. Đây là đề xuất, chưa đăng ký/triển khai thuật toán mới.

Muốn so sánh hiệu quả công bằng, dùng cùng source snapshot/profile/oracle, input/loop/query/time budgets và coverage goals chuẩn hóa; đo verified unique tests, query count/status, newly witnessed goals/query, time to coverage, replay cost và missing-goal dispositions qua nhiều fresh processes. Original hiện10s và final120s, khác seed/input bounds/MC/DC metric, nên raw % và runtime không đủ kết luận. Không dùng output legacy làm oracle Java.

## Phạm vi xác minh

Đã đối chiếu đường gọi và implementation hiện hành, không dựa riêng README vốn còn các đoạn trạng thái lịch sử. Không chạy tests hay revalidate saved acceptance; không sửa engine, oracle, cache, corpus, spike-results hoặc quyền milestone. Báo cáo và canvas là artifacts mới của khảo sát này.
