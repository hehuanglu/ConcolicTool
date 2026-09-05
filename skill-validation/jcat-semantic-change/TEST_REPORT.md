# jcat-semantic-change — kiểm thử, evidence và repair

Ngày: 2026-09-03. Phạm vi: skill, helper và fixtures độc lập; không sửa engine JCAT, corpus/oracle thật, hồ sơ phê duyệt hoặc triển khai milestone.

## Kết quả

- [Skill nguồn](../../skills/jcat-semantic-change/SKILL.md) và [bản đã cài](/Users/hahoangloc/.codex/skills/jcat-semantic-change/SKILL.md) có bốn files trùng SHA-256: [integrity receipt](integrity-receipt.json).
- Validator cấu trúc skill: PASS, [receipt](frontmatter-receipt.json).
- Lượt đầu: **29/31**, [summary](run-001/summary.json).
- Sau sửa hai lỗi và bổ sung hai regression tests: **33/33**, [summary](run-002/summary.json).
- Rerun từ bản cài: **33/33**, [summary](run-003-installed/summary.json), [command/output receipt](installed-tests-receipt.json).

Đây là validation cho helper và ví dụ thực thi quy trình của skill, không phải chứng nhận JCAT semantics hoặc milestone pass. Chưa chạy independent model/session evaluation cho prose/automatic skill selection; không tuyên bố model luôn tuân thủ các bước từ kết quả CLI tests.

## Hai lỗi helper đã sửa

1. **File Java rỗng được báo sạch.** Bản đầu không kiểm tra phần code sau khi bỏ comment/literal; test [empty-java lỗi](run-001/18-empty-java.json) bắt được false clean. Sửa để phần code rỗng trả `INCONCLUSIVE`, exit 2, mã `EMPTY_JAVA_SOURCE`; [test sau sửa](run-002/18-empty-java.json). Thêm whitespace-only và comment-only tests để ngăn tái phát.
2. **Root rỗng bị root hợp lệ che mất.** Bản đầu gộp toàn bộ files rồi chỉ kiểm tra tổng không rỗng; test [empty-second-root lỗi](run-001/20-empty-second-root.json) bắt được bỏ sót root. Sửa kiểm tra từng root và trả `NO_JAVA_FILES`, exit 1; [test sau sửa](run-002/22-empty-second-root.json).

Không đổi expected result để làm xanh. Lưu [checker cũ](run-001/check_boundaries.py) và [test runner cũ](run-001/test_semantic_change.py); hash checker snapshot khớp summary lỗi. Các lượt lỗi/sau sửa/bản cài có thư mục riêng và receipts riêng, không overwrite lịch sử.

## Java oracle — test workflow thật, fixture tổng hợp

JDK thực tế được gọi qua subprocess (`javac --release 11`, sau đó `java`); versions lưu trong [javac receipt](run-003-installed/28-javac-version.json) và [java receipt](run-003-installed/27-java-version.json).

Invariant của ví dụ: `int` cộng 1 theo wrapping semantics, với inputs 0, -1, 1, MIN_VALUE và MAX_VALUE. Oracle tính qua long rồi narrow về int. Hai candidates:

- Negative control chủ động dùng `Math.addExact(x, 1)`: compile thành công, runtime bị oracle bắt lỗi checked addition tại overflow, [replay đỏ](run-003-installed/30-red-control-replay.json).
- Candidate sửa của ví dụ dùng `x + 1`: compile thành công, oracle pass cả năm inputs, [replay xanh](run-003-installed/32-green-example-replay.json).

Hash oracle giống nhau giữa đỏ/xanh; hash candidate khác nhau, xác minh trong [integrity receipt](integrity-receipt.json). Negative control là lỗi cố ý của fixture để chứng minh test phân biệt được semantics, **không phải lỗi skill thật hay lỗi engine JCAT được phát hiện**. Compile failure không được dùng thay semantic failure. Đây không phải oracle corpus đã được người dùng phê duyệt.

## Phạm vi 33 tests

27 scanner tests: clean source; JDT/Z3 imports/static/FQN; whitespace/comment giữa tokens; comment/string/text block false-positive controls; lookalike prefix; line provenance; unterminated lexical forms; Unicode escape inconclusive; empty/whitespace/comment-only source; empty/missing/mixed roots; symlink root/file; nested sources. Sáu kiểm tra còn lại ghi JDK versions và compile/replay hai candidates.

Receipts ghi actual command, stdout, stderr, expected/actual exit, timestamp và verdict từng test. Scanner hashes từng Java file được đọc. Một số lexical fixtures chỉ dùng kiểm tra tokenizer, không được quảng bá là chương trình Java compile được.

## Bảo toàn dữ liệu thật và giới hạn

Đã dùng `jcat-evidence-validation` verify against snapshots lưu từ tác vụ skill trước: [149 corpus files](baseline-verify-receipt.json), [76 spike files](spike-verify-receipt.json), [CORPUS_MANIFEST.md](manifest-verify-receipt.json) đều UNCHANGED. Không sửa/replay engine thật. Không dùng test fixtures hay giấy tờ tổng hợp để ghi approval.

Scanner chỉ phát hiện direct lexical JDT/Z3 references trong roots chỉ định. Không chứng minh transitive dependency, reflection strings, generated code, type correctness hoặc Java semantics; những phần đó cần compile/build architecture tests và oracle/replay của dự án khi triển khai thật. Skill ghi rõ ranh giới này, kiểm tra authority từ log gốc khi ledger có thể cũ, giữ nguyên oracle và dừng khi thiếu quyết định hoặc quyền cần thiết.

## Dùng lại

Gọi `$jcat-semantic-change` cùng phạm vi thay đổi đã được cho phép. Skill hướng dẫn invariant → oracle/reproducer → narrow fix → regression/boundary checks → evidence/documentation. Để rerun riêng bộ kiểm thử skill:

```sh
python3 -B /Users/hahoangloc/.codex/skills/jcat-semantic-change/scripts/test_semantic_change.py --output /absolute/path/to/new-test-evidence
```

Output phải là thư mục chưa tồn tại. Python helper không cần dependency bên ngoài; Java example cần JDK hỗ trợ release 11. Validator frontmatter đi kèm skill-creator cần PyYAML (lượt này tái dùng dependency tạm của lần kiểm định skill trước).
