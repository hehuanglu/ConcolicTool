# M2 A03 candidate profile

`m2-a03-candidate-v1.json` là structural golden **candidate**, không phải oracle
đã được user phê duyệt hoặc full A03 sign-off. Các expectations được viết từ
source/JLS Java 11: switch alternatives, short-circuit predicates, continue/break
targets, recursive conditions/selectors, exceptional edges và constant exclusion.
Không lấy serialized CFG của engine làm expected golden rồi so lại với chính nó.

Phiên bản đầu có 10 nhóm golden / 19 method-mode configurations. NodeIds và source
map thực được join khi kiểm định; golden dùng text anchors + node/edge roles để
không phụ thuộc preorder ordinal của JDT. Source hashes, baseline oracle và
approval hashes được pin; đổi source/expectation phải tạo revision được review.

Checker đọc full saved matrix (176 runs/88 configurations), ghi method/source
hashes, CFG/source-map/trace/goal artifacts, từng missing edge và MC/DC pair, các
constant exclusions và bound frontier. Nó gọi CFG consistency checker hiện có,
không execute commands trong evidence. Những rule này chưa là full CFG graph
equivalence, mọi numeric composition, boolean-value/divisor runtime trace hoặc
infeasibility proof.

```sh
python3 -B acceptance/harness/validate_a03_profile.py acceptance/profiles/m2-a03-candidate-v1.json acceptance/runs/<matrix> acceptance/runs/<validation>/a03.json
python3 -B acceptance/harness/validate_a03_profile.py acceptance/profiles/m2-a03-candidate-v1.json acceptance/runs/<selected-profile> acceptance/runs/<validation>/a03-selected.json --selected
python3 -B acceptance/harness/test_a03_profile.py --output acceptance/runs/<fresh-controls>
```

`--selected` vẫn yêu cầu đủ 19 golden case-modes; chỉ bỏ yêu cầu toàn matrix 176.
Đây là kiểm tra candidate consistency, không làm selected evidence trở thành full
regression. Process exit 0 có verdict `CONSISTENT_CANDIDATE_NOT_CERTIFIED`;
invalid/missing/hash mismatch/forged approval trả exit 1. Không thay các stage
verdicts, không bỏ goals, không suy infeasible từ thiếu witness hoặc queue rỗng.

Review cần xác nhận structural expectations và cách giữ exclusions của candidate,
không xin lại quyền triển khai M0–M5 hay duyệt lại M0 oracle. Không đồng nhất review
candidate này với nghiệm thu A03/A04/A05 hoặc quyền chuyển M3.
