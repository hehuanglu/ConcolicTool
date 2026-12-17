"""Read saved M2 evidence; never execute commands or treat timing as certification."""
import argparse
from collections import Counter
import hashlib
import json
import os
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]


def digest(data):
    return hashlib.sha256(data).hexdigest()


def inspect(run):
    counts = Counter()
    receipts, suites, stages, errors, text_timings = [], {}, Counter(), [], Counter()
    fingerprints = []
    seen_receipts = set()
    log_markers = Counter()
    for directory, dirs, files in os.walk(run, followlinks=False):
        dirs[:] = sorted(d for d in dirs if not (Path(directory) / d).is_symlink())
        for name in sorted(files):
            path = Path(directory) / name
            relative = str(path.relative_to(run))
            if path.is_symlink():
                counts['symlinksNotRead'] += 1
                continue
            counts['files'] += 1
            counts['bytes'] += path.stat().st_size
            kind = ('receipt' if name == 'receipt.json' else
                    'summary' if name == 'summary.json' else
                    'stage' if name == 'run-status.json' else
                    'junit' if name.startswith('TEST-') and name.endswith('.xml') else
                    'timing' if name in ('compile-receipt.txt', 'replay-receipt.txt') else
                    'log' if name in ('stdout.txt', 'stderr.txt', 'compile-stdout.txt',
                                     'compile-stderr.txt', 'replay-stdout.txt', 'replay-stderr.txt',
                                     'run-log.txt', 'run.log') else None)
            if kind is None:
                continue
            counts[kind + 'FilesRead'] += 1
            data = path.read_bytes()
            fingerprints.append(dict(path=relative, sha256=digest(data), bytes=len(data)))
            try:
                if kind in ('receipt', 'summary', 'stage'):
                    value = json.loads(data)
                    if kind == 'summary' and isinstance(value, list):
                        continue  # Older checker summaries are lists, not malformed evidence.
                    if not isinstance(value, dict):
                        raise ValueError('Expected JSON object')
                    if kind == 'receipt':
                        key = digest(json.dumps(value, sort_keys=True).encode())
                        if key in seen_receipts:
                            counts['duplicateReceiptCopies'] += 1
                            continue
                        seen_receipts.add(key)
                        command = value.get('command', [])
                        receipts.append(dict(path=relative, command=command,
                            startedEpoch=value.get('startedEpoch'),
                            durationSeconds=value.get('durationSeconds'),
                            exitCode=value.get('exitCode'), timedOut=value.get('timedOut'),
                            interrupted=value.get('interrupted')))
                    elif kind == 'stage':
                        coverage = value.get('coverage', 'MISSING')
                        stages.update([str(coverage.get('status', 'MISSING'))
                                       if isinstance(coverage, dict) else str(coverage)])
                elif kind == 'junit':
                    element = ET.fromstring(data)
                    key = (element.attrib.get('name'), digest(data))
                    suites.setdefault(key, dict(path=relative, **element.attrib))
                elif kind == 'timing':
                    match = re.search(rb'^elapsedNanos=(\d+)$', data, re.M)
                    if match:
                        text_timings[name] += int(match.group(1)) / 1e9
                        text_timings[name + ':count'] += 1
                else:
                    for marker in (b'Exception', b'AssertionError', b'FAILURE', b'Timeout', b'ERROR'):
                        if marker in data:
                            log_markers[marker.decode()] += 1
            except (ValueError, TypeError, ET.ParseError) as error:
                errors.append(dict(path=relative, error=str(error)))
    timed = [r for r in receipts if isinstance(r['startedEpoch'], (int, float))
             and isinstance(r['durationSeconds'], (int, float))]
    cli = [r for r in receipts if isinstance(r['command'], list)
           and 'jcat.cli.PrimitiveCheck' in r['command']]
    full_tests = [r for r in receipts if isinstance(r['command'], list)
                  and r['command'][:1] == ['mvn'] and 'test' in r['command']]
    return dict(run=run.name, inventory=dict(counts), inspectedFiles=fingerprints,
        receipts=receipts, cliReceipts=len(cli), mavenTestReceipts=full_tests,
        junit=list(suites.values()), stageCoverage=dict(stages),
        driverTimingSeconds=dict(text_timings), logMarkerFileCounts=dict(log_markers),
        readErrors=errors,
        observedReceiptSpanSeconds=(max(r['startedEpoch'] + r['durationSeconds'] for r in timed)
                                   - min(r['startedEpoch'] for r in timed)) if timed else None,
        note='Receipt spans include gaps, overlap and possibly copied historical records; not total active work. '
             'Log markers can be expected negative controls. No semantic or integrity certification.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    out = args.output.resolve()
    runs = ROOT / 'acceptance/runs'
    if out.parent != runs or out.name.startswith('m2-'):
        parser.error('Use a new direct child of acceptance/runs, outside the m2-* scan')
    sources = sorted(p for p in runs.glob('m2-*') if p.is_dir() and not p.is_symlink())
    if not sources:
        parser.error('No M2 evidence found')
    out.mkdir()
    report = dict(schemaVersion=1, scope='Saved acceptance/runs/m2-* only',
                  scannerSha256=digest(Path(__file__).read_bytes()), runs=[inspect(p) for p in sources])
    (out / 'inventory.json').write_text(json.dumps(report, indent=2) + '\n')
    compact = dict(runDirectories=len(sources), files=sum(r['inventory']['files'] for r in report['runs']),
        bytes=sum(r['inventory']['bytes'] for r in report['runs']),
        inspectedFiles=sum(len(r['inspectedFiles']) for r in report['runs']),
        receiptFiles=sum(r['inventory'].get('receiptFilesRead', 0) for r in report['runs']),
        readErrors=sum(len(r['readErrors']) for r in report['runs']),
        verdict='WORKFLOW_INVENTORY_NOT_SEMANTIC_VALIDATION')
    (out / 'summary.json').write_text(json.dumps(compact, indent=2) + '\n')
    print(json.dumps(compact))


if __name__ == '__main__':
    main()
