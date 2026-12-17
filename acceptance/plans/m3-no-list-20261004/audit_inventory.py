"""Read-only saved-evidence inventory. Does not execute JCAT or alter historical verdicts."""
from pathlib import Path
import collections, hashlib, json, statistics, subprocess
ROOT=Path(__file__).resolve().parents[3]
OUT=Path(__file__).resolve().parent/'audit'
BASE=ROOT/'acceptance/runs/experience-data-20261003-01'
read={}
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def load(p):
    p=Path(p); raw=p.read_bytes();read[str(p.relative_to(ROOT))]=hashlib.sha256(raw).hexdigest();return json.loads(raw)
def save(name,d):
    with (OUT/name).open('x') as f:json.dump(d,f,ensure_ascii=False,indent=2);f.write('\n')
m=load(BASE/'execution-manifest.json');review=load(BASE/'final-report-verdict-review.json');s=load(BASE/'evaluation/summary.json');matrix=load(BASE/'capability-matrix-v2.json')
assert len(m['declarations'])==272 and len(s['attempts'])==100 and len(review['attempts'])==100
assert len({r['attemptId'] for r in review['attempts']})==100
assert sha(BASE/'evaluation/summary.json')==review['rawSummarySha256']
assert sha(BASE/'final-replay-integrity-audit.json')==review['replayIntegrityAuditSha256']
assert all(sha(ROOT/'original-tool/experienceData'/r['file'])==r['sourceSha256'] for r in m['declarations'])
for p in sorted((ROOT/'finaltool/src').rglob('*')):
    if p.is_file():read[str(p.relative_to(ROOT))]=sha(p)
source=load(BASE/'final-full-v2/source-hashes.json')
matches={k:sha(ROOT/'finaltool'/k)==v for k,v in source.items()}
raw={r['attemptId']:r for r in review['attempts']}
groups=collections.defaultdict(list);compile_seconds=[];replay_seconds=[];bad_compiles=[]
for a in s['attempts']:
    folder=ROOT/a['rawEvidence']; aid=folder.parent.name
    for p in folder.rglob('*-receipt.txt'):
        if p.name not in ('compile-receipt.txt','replay-receipt.txt'):continue
        data=p.read_bytes();read[str(p.relative_to(ROOT))]=hashlib.sha256(data).hexdigest()
        d=dict(x.split('=',1) for x in data.decode().splitlines() if '=' in x)
        if 'elapsedNanos' in d:(compile_seconds if p.name=='compile-receipt.txt' else replay_seconds).append(int(d['elapsedNanos'])/1e9)
        if p.name=='compile-receipt.txt' and d.get('finished')=='false':bad_compiles.append(dict(attemptId=aid,path=str(p.relative_to(ROOT)),**d))
    if raw[aid]['status']!='ERROR':continue
    # Disjoint report-level buckets, symptoms not a proved common root cause.
    if aid.split('-')[0] in ('d000','d003','d004','d005'):g='CRLF_CHECKER'
    elif aid.split('-')[0]=='d064':g='MISSING_TYPED_OBSERVATION'
    elif aid.split('-')[0] in ('d110','d133'):g='PREFIX_MISMATCH'
    elif aid in ('d040-BRANCH','d116-BRANCH'):g='SOLVER_UNKNOWN'
    else:g='REPLAY_COMPILE_UNFINISHED'
    groups[g].append(aid)
    for f in ['prefix-replay.json','run-status.json']:
        if (folder/f).is_file():load(folder/f)
    for f in ['failure-events.jsonl','diagnostic-exception.txt']:
        if (folder/f).is_file():read[str((folder/f).relative_to(ROOT))]=sha(folder/f)
for p in BASE.glob('*.json'):
    # Inventory hashes only. This loop does not claim that every document was reviewed.
    read[str(p.relative_to(ROOT))]=sha(p)
ledger=[]
for d in m['declarations']:
    original=next(x for x in matrix['declarations'] if x['declarationId']==d['declarationId'])
    ledger.append(dict(declarationId=d['declarationId'],selector=d['selector'],source=d['file'],sourceSha256=d['sourceSha256'],historicalDisposition=d['disposition'],historicalReasons=d['reasons'],scopeDecision='PENDING_CONTRACT_REVIEW',reviewPriority='SEED_KEEP_FAILURES' if d['disposition']=='RUN' else 'REVIEW_SKIP_AGAINST_M3_CONTRACT',calls=original['calls'],syntax=original['syntax'],dependencyClosure=original['dependencyClosure']))
save('declaration-review-ledger.json',dict(status='PLANNING_ONLY_NOT_NORMALIZED_DATASET',sourceManifest=str(BASE.relative_to(ROOT)/'execution-manifest.json'),declarations=ledger))
times=[x['receipt']['durationSeconds'] for x in s['attempts']]
starts=[x['receipt']['startedEpoch'] for x in s['attempts']]; ends=[x['receipt']['startedEpoch']+x['receipt']['durationSeconds'] for x in s['attempts']]
summary=dict(status='READ_ONLY_AUDIT_NOT_SEMANTIC_CERTIFICATION',manifest=m['summary'],reviewCounts=dict(collections.Counter(r['status'] for r in review['attempts'])),errorBuckets={k:dict(count=len(v),attemptIds=v) for k,v in groups.items()},unfinishedCompiles=bad_compiles,currentSourceMatchesFinalBuild=all(matches.values()),sourceFilesCompared=len(matches),sourceMismatches=[k for k,v in matches.items() if not v],evaluationTiming=dict(attempts=len(times),sumAttemptSeconds=sum(times),firstStartToLastEndSeconds=max(ends)-min(starts),medianAttemptSeconds=statistics.median(times),compileReceiptCount=len(compile_seconds),sumCompileSeconds=sum(compile_seconds),replayReceiptCount=len(replay_seconds),sumReplaySeconds=sum(replay_seconds),policy='Only unique receipt paths under final evaluation. Compile/replay sums are nested in attempt time; never add them to it. Wall interval includes gaps.'),fullGate=load(BASE/'final-gate-eligible-summary.json'),limitations=['No engine rerun','No new full semantic validation','Historical summaries are not current acceptance','Read-input hashes include inventories, not all files read in depth'])
save('summary.json',summary)
# Pin relevant source/docs/skills for review and later preservation comparison.
for pattern in ('*.md','acceptance/*.md','acceptance/harness/*.py','acceptance/harness/*.java','skills/*/SKILL.md'):
    for p in ROOT.glob(pattern):
        if p.is_file():read[str(p.relative_to(ROOT))]=sha(p)
for skill in ['jcat-semantic-change','jcat-evidence-validation']:
    installed=Path('/Users/hahoangloc/.codex/skills')/skill/'SKILL.md';repo=ROOT/'skills'/skill/'SKILL.md'
    summary.setdefault('skillCopies',{})[skill]=dict(installedSha256=sha(installed),repoSha256=sha(repo),same=sha(installed)==sha(repo))
save('skill-copies.json',summary['skillCopies'])
save('input-hashes-before.json',read)
(OUT/'git-status-before.txt').write_text(subprocess.check_output(['git','status','--porcelain=v1'],cwd=ROOT,text=True))
print(json.dumps({k:v for k,v in summary.items() if k not in ('fullGate','unfinishedCompiles')},ensure_ascii=False,indent=2))
