"""Capture document deltas and declared draft inputs before authorized commands.

Workflow observations only: no approval parsing, semantic verdict or baseline
replacement. Commands come from the caller's argv, never from saved metadata.
"""
import argparse
import difflib
import hashlib
import json
from pathlib import Path
import sys
import time

import run_m0 as capture

DOCUMENTS = (
    'FINAL_APPROVAL.md', 'AGENTS.md', 'VALIDATION_INDEX.md',
    'JAVA_SEMANTICS_PROFILE.md', 'TOOLCHAIN.md', 'references/README.md',
    'PROPOSED_ARCHITECTURE.md', 'ACCEPTANCE_CRITERIA.md',
    'IMPLEMENTATION_PLAN.md', 'M2_CONTEXT_HANDOFF.md', 'acceptance/M2_WORKFLOW.md',
    'skills/jcat-semantic-change/SKILL.md',
    'skills/jcat-evidence-validation/SKILL.md',
)
TOOLS = ('acceptance/harness/change_session.py', 'acceptance/harness/run_m0.py')


def digest(data):
    return hashlib.sha256(data).hexdigest()


def local(root, name):
    """Require explicit relative paths and reject symlinks in every component."""
    path = Path(name)
    if not name or path.is_absolute() or '\\' in name or '..' in path.parts or path == Path('.'):
        raise ValueError('Expected a nonempty repository-relative path: ' + name)
    current = root
    for part in path.parts:
        current = current / part
        if current.is_symlink():
            raise ValueError('Symlink path: ' + name)
    return current


def inputs(root, names):
    result = {}
    for name in names:
        name = Path(name).as_posix()
        if name in result:
            raise ValueError('Duplicate input: ' + name)
        path = local(root, name)
        if not path.is_file():
            raise ValueError('Missing regular input: ' + name)
        result[name] = path.read_bytes()
    if not result:
        raise ValueError('No declared inputs')
    return result


def new_output(root, name):
    output = local(root, name)
    if not output.is_relative_to(root / 'acceptance/runs') or output == root / 'acceptance/runs':
        raise ValueError('Output must be a new directory under acceptance/runs')
    output.mkdir(parents=True, exist_ok=False)
    return output


def snapshot(output, data):
    hashes = {}
    for name, content in data.items():
        dest = output / 'inputs' / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        with dest.open('xb') as stream:
            stream.write(content)
        hashes[name] = digest(content)
    capture.write(output / 'inputs.json', hashes)
    return hashes


def previous_inputs(root, name):
    previous = local(root, name)
    if not previous.is_relative_to(root / 'acceptance/runs'):
        raise ValueError('Previous snapshot must be under acceptance/runs')
    manifest = local(root, (Path(name) / 'inputs.json').as_posix())
    hashes = json.loads(manifest.read_text())
    if not isinstance(hashes, dict) or not hashes:
        raise ValueError('Invalid previous inventory')
    saved = {}
    for item, expected in hashes.items():
        source = local(root, (Path(name) / 'inputs' / item).as_posix())
        data = source.read_bytes()
        if digest(data) != expected:
            raise ValueError('Previous snapshot hash mismatch: ' + item)
        saved[item] = data
    return saved


def documents(root, output_name, previous=None, names=DOCUMENTS):
    data = inputs(root, names)
    old = previous_inputs(root, previous) if previous else {}
    output = new_output(root, output_name)
    hashes = snapshot(output, data)
    changed = [name for name in data if old.get(name) != data[name]]
    removed = sorted(set(old) - set(data))
    diffs = []
    if previous:
        for name in changed + removed:
            diffs.extend(difflib.unified_diff(
                old.get(name, b'').decode('utf-8').splitlines(keepends=True),
                data.get(name, b'').decode('utf-8').splitlines(keepends=True),
                fromfile='previous/' + name, tofile='current/' + name))
    (output / 'changed.diff').write_text(''.join(diffs))
    report = dict(schemaVersion=1, kind='DOCUMENT_DELTA_NOT_READ_PROOF',
                  capturedEpoch=time.time(), repository=str(root),
                  previous=previous, changed=changed, removed=removed,
                  unchanged=sorted(set(data) - set(changed)), hashes=hashes)
    capture.write(output / 'documents.json', report)
    return report


def run(root, output_name, names, command, timeout):
    if not command or timeout <= 0:
        raise ValueError('Explicit command and positive timeout required')
    data = inputs(root, names)
    output = new_output(root, output_name)
    before = snapshot(output, data)
    receipt = None
    error = None
    try:
        receipt = capture.command(command, root, output / 'process', timeout)
    except (OSError, KeyboardInterrupt) as failure:
        error = type(failure).__name__ + ': ' + str(failure)
    after = {}
    for name in data:
        try:
            after[name] = digest(local(root, name).read_bytes())
        except (OSError, ValueError):
            after[name] = None
    changed = [name for name in before if after[name] != before[name]]
    report = dict(schemaVersion=1, kind='DECLARED_INPUT_CAPTURE_NOT_CERTIFIED',
                  repository=str(root), command=list(command), before=before,
                  after=after, changedDuringRun=changed, process=receipt,
                  captureError=error,
                  status='CAPTURE_ERROR' if error else
                  'INPUTS_CHANGED' if changed else 'CAPTURED')
    capture.write(output / 'phase.json', report)
    code = 1 if error or changed or receipt['timedOut'] else receipt['exitCode']
    return report, code if 0 <= code <= 255 else 1


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='operation', required=True)
    docs = sub.add_parser('docs')
    docs.add_argument('--output', required=True)
    docs.add_argument('--previous')
    phase = sub.add_parser('run')
    phase.add_argument('--output', required=True)
    phase.add_argument('--input', action='append', required=True)
    phase.add_argument('--timeout', type=float, default=60)
    phase.add_argument('command', nargs=argparse.REMAINDER)
    args = parser.parse_args()
    try:
        if args.operation == 'docs':
            report = documents(capture.ROOT, args.output, args.previous)
            # Full text is saved once; print only routing information.
            print(json.dumps({key: report[key] for key in
                              ('kind', 'changed', 'removed', 'unchanged')}))
            return 0
        command = args.command[1:] if args.command[:1] == ['--'] else args.command
        names = list(dict.fromkeys(args.input + list(TOOLS)))
        report, code = run(capture.ROOT, args.output, names, command, args.timeout)
        print(json.dumps(dict(status=report['status'],
                              changedDuringRun=report['changedDuringRun'],
                              childExitCode=report['process']['exitCode'] if report['process'] else None)))
        return code
    except (OSError, ValueError) as error:
        print(json.dumps(dict(status='INVALID_INPUT', error=str(error))), file=sys.stderr)
        return 1


if __name__ == '__main__':
    sys.exit(main())
