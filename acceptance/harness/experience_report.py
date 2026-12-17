"""Render the one Vietnamese report from immutable manifest and audit receipts."""
from pathlib import Path
from collections import Counter
import json,sys
from datetime import datetime,timezone,timedelta
import run_m0 as h
from experience_session import BASE,ROOT

def read(name):return json.loads((BASE/name).read_text())
def link(label,path):
    p=Path(path);p=p if p.is_absolute() else ROOT/p
    return f'[{label}]({p})'
def text(value):return str(value).replace('|','\\|').replace('\n',' ').replace('\r',' ')
def render():
    manifest=read('execution-manifest.json');result=read('evaluation/summary.json');matrix=read('capability-matrix-v1.json')
    preservation=read('preservation.json');gate=read('final-gate-eligible-summary.json')
    assert result['allDeclarationsDisposed'] and result['executionManifestSha256']==h.sha(BASE/'execution-manifest.json')
    by={(r['declarationId'],r['mode']):r for r in result['attempts']}
    report=ROOT/'acceptance/EXPERIENCE_DATA_RUN_REPORT_20261003_01.md'
    lines=['# Báo cáo đánh giá JCAT trên experienceData — 03/10/2026','',
      'Session `experience-data-20261003-01`. Engine được đánh giá là `finaltool/`; targets là các bản sao byte-identical của `original-tool/experienceData`.',
      '', 'Thời điểm hoàn tất ledger: '+datetime.fromtimestamp(result['completedEpoch'],timezone(timedelta(hours=7))).isoformat()+'. Đây là timestamp thực thi, không là approval timestamp.',
      '',f"Đã xử lý đủ **{len(manifest['declarations'])} declarations trong 141 Java files** và bảo toàn 22 files khác. Frozen manifest có **{manifest['summary']['dispositions'].get('RUN',0)} RUN methods**, mỗi method đúng một BRANCH và một MCDC attempt. Kết quả mode: `{text(result['attemptCounts'])}`. Các lỗi sau freeze được giữ nguyên, không sửa hay retry.",
      '',link('Frozen manifest',BASE/'execution-manifest.json')+' · '+link('Toàn bộ outcomes và dispositions',BASE/'evaluation/summary.json')+' · '+link('AST/binding/conversion/API/mock matrix',BASE/'capability-matrix-v2.json'),
      '', '## Phạm vi, authority và audit','',
      'Quyền chạy local benchmark copies và sửa nhỏ đến từ prompt user nguyên văn đã định vị trong session log; '+link('record chứa timestamp và vị trí log',BASE/'authorization-source.json')+'. Không suy đoán danh tính, không thêm approval giả vào ledger. Không thực hiện milestone acceptance, M4 handoff, M6–M7, upstream/real projects, merge/deploy/cutover.',
      '', 'Bounds giữ nguyên: String ≤16 UTF-16 units, arrays/containers ≤8, loop=3, depth=3, paths=100, query=5000ms, job=60000ms, seed=0. Không thêm ASCII-only, loại null, hoặc precondition từ lời giải đề bài.',
      '', 'Survey dùng JDT AST và resolved bindings theo sáu source roots, không dùng tên method qua regex để kết luận support. Tất cả overloads, receiver/owner, conversion context, field read/write và constructor/initializer prerequisites được ghi vào matrix. Freeze kiểm tra lại lowering/CFG/instrumentation và compile Java 11 trên dependency closure được chọn; không thực thi data ở pha này.',
      '', link('Binding call-site / fields / mock audit',BASE/'boundary-audit-v1.json')+' ghi 856 call sites, source helper targets và lexical nested-call relationships. Thứ tự receiver rồi arguments trái sang phải là contract Java; unsupported helper calls chưa có runtime order/alias/exception proof. Không có Mockito API trong data. Legacy có generator MockedStatic và POM 4.11.0, nhưng finaltool không có MockPlanner/MockPlan, explicit rule hay driver runtime tương ứng. Không chạy legacy runner và không chọn mock probe khi chưa có finaltool contract.',
      '', link('Source/toolchain identity ban đầu',BASE/'identity-start.json')+' · '+link('Reference/skill identities',BASE/'references-skill-identities.json')+' · '+link('Document hashes bổ sung',BASE/'additional-document-hashes.json')+' · '+link('Dirty snapshot trước session',BASE/'dirty-status/stdout.txt'),
      '', link('Parameter/local graph và codec matrix',BASE/'parameter-local-graph-matrix.json')+' giữ typed roots, locals và codec policy; không coi static inventory là actual replay proof.',
      '', link('Exact receiver/argument expression và binding identities',BASE/'receiver-binding-audit/summary.json')+' ghi đủ 858 boundaries, gồm hai calls ở initialization, và join đủ 856 call sites ban đầu. '+link('Typed boundary contracts revision 2',BASE/'typed-boundary-contract-review-v2.json')+' đối chiếu exact expression types của 856 method call sites; hai initialization expression types chưa được xác minh và không có finaltool runtime rule. Candidates không có declared fields/initializer blocks.',
      '', '## Những sửa nhỏ trước freeze','',
      '- Hạ resolved static compile-time constants trong phạm vi byte/short/char/int/long/boolean qua binding/value/type; giữ shadowed locals. Expression-qualified constants vẫn bị từ chối để không bỏ qualifier side effects hoặc class-init semantics; không mở FP.',
      '- Thêm exact virtual `java.lang.String#isEmpty()Z` và `substring(I)Ljava/lang/String;`, dùng chung UTF-16/typed-reference/bounds infrastructure. Null receiver, signed begin index và argument side effects có oracle Java 11. Derived substring identity vẫn guard, không claim universal identity/alias.',
      '- CLI scope semantic diagnostics theo selected declaration; Java compile errors vẫn block dependency source closure. Unused unsupported helper body không tự block entry độc lập.',
      '- Sửa focused replay harness dùng cùng MCDC mode cho outcome và instrumentation; thêm wrong kind/owner/overload/qualifier/field-state controls. Hai exclusions cũ cho isEmpty/substring(int) đổi thành positive Java 11 assertions theo scope user cấp; các negatives khác giữ nguyên.',
      '', 'Mỗi thay đổi mở khóa một candidate cụ thể sau khi xét blockers: `prob_0008#myAtoi`, `CharactersSame#isAllCharactersSame`, `SplitStringIntoFourDistinctStrings#isPossible`. Không sửa thuật toán data hoặc expected behavior của data.',
      '', 'Authority: '+ '[Java 11 String API](https://docs.oracle.com/en/java/javase/11/docs/api/java.base/java/lang/String.html)'+' và '+'[JLS 12.4.1](https://docs.oracle.com/javase/specs/jls/se11/html/jls-12.html#jls-12.4.1)'+', cùng cached JLS/API/JDT binding references được pin. '+link('Independent Java 11 oracle',BASE/'independent-oracle/runtime/stdout.txt')+' · '+link('Semantic review',BASE/'small-change-review.json')+' · '+link('Scope/test delta review',BASE/'scope-test-delta-review.json'),
      '', '**Giới hạn capture:** preliminary first-red đã capture code/tests/checkers và profiles có sẵn, nhưng additive `experience-small-v1` chưa được draft/capture trước first-red đó. Profile được capture trước reviewed-red và implementation sau đó. Raw phase đầu được giữ; không công nhận capture ban đầu là đầy đủ hoặc retroactively thay bằng phase sau.',
      '', '## Gate và mức trưởng thành','',
      f"Gate summary: **{gate['status']}** trên exact copied build `{text(manifest['eligibleBuild'])}`. "+link('Receipts/validators/controls',BASE/'final-gate-eligible-summary.json')+'. Full unfiltered JUnit 236/0/0/0, M2 primitive 176 + supplements 84, reference/String/array 154, wrapper/Math 138 và additive API 32 jobs; repeats và controls đi đủ. Offline Maven, pinned Java11/JDT/Z3/JNI/dependencies, `-proc:none`; không tải hoặc nâng tools.',
      '', '| Capability | Mức trưởng thành của lượt này | Giới hạn |','|---|---|---|',
      '| Primitive integral/boolean/char, conversion, CFG | Full scoped regression + independent Java replay | Bounds cố định; PARTIAL không thành proof infeasible |',
      '| Reference/String/1D integral arrays | Complete checkpoint profiles và typed pre/post replay | Không multidimensional/reference arrays, general Object/fields |',
      '| Integer/Boolean/Character và integral Math | Complete wrapper/Math checkpoint | Không parsing/formatting, Unicode classification/case, FP |',
      '| Primitive constants / hai String APIs mới | Implemented, Java11 oracle và additive scoped gate | Constants phải resolved; substring identity escaping/equality còn guard |',
      '| List<Integer> | Chỉ capability đã kiểm định size/get/value/null/unboxing | Không general collections, mutation hoặc expanded alias identity |',
      '| Fields/helper inline/Mockito | DESIGN_ONLY / DEFERRED ngoài scoped library models | Không dựng pipeline mới; không mock algorithm helpers |',
      '', 'Gate development red/green/repeats không được tính là data evaluation. Raw oracle PARTIAL và raw failed JUnit phases được giữ. Full gate không được thay bằng focused tests.',
      '', 'Additive profile giữ nguyên ba missing goals của `constantKinds()J`: FALSE edge ở mỗi mode và một MCDC condition goal. '+link('Raw profile validator exit 1',BASE/'new-api-validation-red/profile.json')+' được giữ riêng. '+link('Exact resolved-constant source argument và 8 corruption controls',BASE/'constant-source-argument-green/summary.json')+' cung cấp disposition theo JLS11 cho đúng ba goals; không đổi goals/coverage/raw PARTIAL và không claim engine có infeasibility proof. '+link('Identity reuse receipt',BASE/'new-api-validation/summary.json')+' kiểm tra đầy đủ 32 jobs cùng structural/repeat checks; source argument là scoped review bổ sung.',
      '', 'Full run trước gate cuối đã chạy hết 236 tests, ghi 1 failure/5 errors/0 skips tại compile/replay. '+link('Failure audit và artifact thiếu không tái dựng',BASE/'development-full-failure-audit.json')+' · '+link('Raw full run lỗi',BASE/'final-full/tests/stdout.txt')+' · '+link('Neighbors cùng source/expectations',BASE/'environment-neighbors/tests/receipt.json')+'. Build lỗi đó không được dùng để freeze. Tải IDE được quan sát đồng thời; timeout receipts là bằng chứng trực tiếp, quan hệ nhân quả độc quyền với VS Code chưa được chứng minh.',
      '', link('Retained timeout receipts và ba temporary replay directories thiếu',BASE/'development-full-failure-availability.json')+'. Full unfiltered gate cuối có 236 tests, 0 failure/error/skip; source và expectations không đổi giữa hai full runs.',
      '', 'M2 development đầu đi đủ 260 jobs nhưng có seed compile timeout ở shortCircuit repeat 2; outer capture thiếu sau turn bị ngắt. '+link('Interrupted gate audit',BASE/'interrupted-gate-audit.json')+' · '+link('Raw failed seed compile receipt',BASE/'m2-regression/matrix/cfg-BRANCH-shortCircuit-2/input-0/compile-receipt.txt')+'. Lượt M2 mới đi đủ 260 jobs và pass, không thay full gate bằng selected retry. Orchestrator từng lỗi exclusive progress-file creation; '+link('review sửa receipt output',BASE/'gate-orchestration-repair-review.json')+' giữ raw progress cũ.',
      '', 'Gate summary trước đó '+link('giữ BLOCKED nguyên vẹn',BASE/'final-gate-summary.json')+' do corruption sample integerReturn chỉ có null seed, không có reference-return replay để sửa thử. '+link('Sample review',BASE/'wrapper-control-sample-review.json')+' chọn existing referenceTernary non-null outcome trên cùng exact profile; '+link('đầy đủ replacement controls',BASE/'wrapper-controls-v2/summary.json')+' pass. Product/oracle/source/bounds không đổi; '+link('eligible summary mới',BASE/'final-gate-eligible-summary.json')+' giữ provenance và không rewrite summary lỗi.',
      '', 'Frontend không cần cho CLI và đã dừng theo steering của user. '+link('Authority ban đầu',BASE/'steering-authorization-source.json')+' · '+link('IDE config delta',BASE/'ide-config-delta.json')+' · '+link('Live confirmation ban đầu 12 GiB',BASE/'ide-runtime-heap-receipt.json')+'. Sau đó workspace đổi sang Xmx24G; '+link('user reply nguyên văn “Giữ 24 GB”',BASE/'ide-24gb-steering-source.json')+' cấp quyền giữ cấu hình mới. '+link('Config observation cuối',BASE/'ide-final-config-observation.json')+' pin Xmx24G; live heap 24 GiB chưa tái xác minh. Xms giữ 100 MiB, generated evidence/snapshots bị loại khỏi import. Đây là trần heap từng JVM, không là nâng RAM vật lý hoặc giới hạn tổng RAM VS Code. Cấu hình theo '+ '[tài liệu chính thức vscode-java](https://github.com/redhat-developer/vscode-java)' +'; Java 11/JDT/Z3 của JCAT không đổi.',
      '', link('Derived String alias policy review',BASE/'string-derived-alias-policy-review.json')+' giữ tám synthetic original replays có `$outcome` alias unchecked: chỉ content/type/null được kiểm tra cho derived String return. Caller roots có independent alias observations; derived identity equality vẫn guard. Không có String-return candidate trong data; không claim universal String identity hoặc full derived-return alias verification.',
      '', '## Kết quả coverage của lượt cuối','',
      'BRANCH: witnessed frozen source-mapped TRUE/FALSE/CASE/DEFAULT edge goals / toàn bộ goals đó. MCDC: observed witness pairs theo `MASKING_SHORT_CIRCUIT` / toàn bộ frozen condition-goal pairs. Chỉ completed replay witnesses được tính; bounded prefixes không nhận credit. `N/A` nghĩa denominator=0; `ERROR` nghĩa mode lỗi hoặc evidence missing/corrupt. Bounds không xóa goals và không chứng minh infeasibility.',
      '', 'Mode hoàn tất chỉ có bounded prefixes và không có completed Java input giữ 0 witnessed goals; materialization/driver/oracle vẫn `NOT_RUN`, không thành oracle PASS. '+link('Exact-build bounded-only và corrupt-prefix controls',BASE/'bounded-extractor-final/controls/summary.json')+' kiểm tra chính sách này.',
      '', '| Source / exact selector | % BRANCH | % MCDC | Raw evidence |','|---|---:|---:|---|']
    for d in manifest['declarations']:
        if d['disposition']!='RUN':continue
        a=[by[(d['declarationId'],m)] for m in ['BRANCH','MCDC']]
        lines.append('| '+text(d['file']+' — '+d['selector'])+' | '+' | '.join(x['display'] if x['status']!='ERROR' else 'ERROR' for x in a)+' | '+' · '.join(link(x['mode'],ROOT/x['rawEvidence']) for x in a)+' |')
    lines.extend(['','Không gộp trung bình hay loại các mode lỗi khỏi inventory. Không thêm performance/query/path/test metrics vào bảng coverage. Các target exceptions đúng Java khác tool errors.','', '## Errors, solver và evidence','',
      'Process, solver, materialization, driver và oracle có verdict riêng trong '+link('attempt ledger',BASE/'evaluation/attempts.jsonl')+'. SAT/UNSAT/UNKNOWN/ERROR không hoán đổi; UNKNOWN/ERROR không tạo default null/zero. Original và instrumented replay dùng immutable pre-input riêng expected post-state; Java invocation một lần mỗi replay, actual typed outcome/caller post-state/alias classes được thu độc lập. Numeric object IDs khác nhau không được dùng để so alias classes.',
      '',f"Solver status ledger toàn lượt: `{text(result['solverStatuses'])}`. Đây là metadata chẩn đoán, không là bảng benchmark thành công.",'', '| Selector / mode | Error | Receipt / raw |','|---|---|---|'])
    failures=[r for r in result['attempts'] if r['status']=='ERROR']
    for r in failures:
        folder=ROOT/r['rawEvidence'];lines.append('| '+text(r['selector']+' / '+r['mode'])+' | '+text('; '.join(r['errors']))+' | '+link('audit',folder.parent/'audit/result.json')+' · '+link('process stderr',folder.parent/'process/stderr.txt')+' · '+link('output',folder)+' |')
    if not failures:lines.append('| — | Không có ERROR trong lượt cuối | '+link('ledger',BASE/'evaluation/summary.json')+' |')
    lines.extend(['','## Disposition đầy đủ','',
      'Mỗi declaration bên dưới đều thuộc denominator inventory, gồm helpers, constructors, main và skips. SKIP_HARD không phải semantic FAIL của thuật toán. Mọi lý do đầy đủ, spans/binding IDs/conversions/API/initializer details giữ trong matrix; row dưới trỏ đến source copy nguyên vẹn.','',
      '| Java file | Declarations / dispositions |','|---|---|'])
    for f in matrix['files']:
        ds=[d for d in manifest['declarations'] if d['file']==f['file']]
        counts=Counter(d['disposition'] for d in ds)
        lines.append('| '+link(text(f['file']),BASE/'data-copy'/f['file'])+' | '+text(dict(counts))+' |')
    lines.extend(['','| Exact selector | Disposition | Lý do |','|---|---|---|'])
    for d in manifest['declarations']:
        lines.append('| '+text(d['file']+' — '+(d.get('selector') or d['declarationId']))+' | '+d['disposition']+' | '+text('; '.join(d['reasons']))+' |')
    lines.extend(['','22 non-Java files có disposition `NON_JAVA_PRESERVED_NOT_TARGET`, paths/hashes riêng trong '+link('matrix',BASE/'capability-matrix-v1.json')+'. Không file/declaration nào bị bỏ khỏi manifest.','',
      '## Preservation và giới hạn kết luận','',
      f"Protected before/after snapshot: **{preservation['status']}**, {preservation['beforeCount']} files trước và {preservation['afterCount']} files sau. "+link('Preservation receipt',BASE/'preservation.json')+' xác minh corpus, spike-results, CORPUS_MANIFEST, toàn bộ original-tool/data/legacy drivers, reference cache và saved evidence. Dirty work ban đầu giữ nguyên; chỉ source/harness/tests được liệt kê trong session delta và index/handoff links là thay đổi chủ đích.',
      '', 'Kết quả này là evidence bounded của local benchmark copies trên build đã pin. Không là nghiệm thu milestone, project-wide concolic correctness, M6 determinism, M7 real-project trial hoặc proof rằng goals chưa witnessed là infeasible. Thiếu contract/identity hoặc capability ngoài scope được ghi skips/errors; không mở kiến trúc để cố chạy hết data.', ''])
    report.write_text('\n'.join(lines));print(report)

if __name__=='__main__':render()
