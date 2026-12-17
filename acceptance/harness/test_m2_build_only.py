"""Synthetic orchestration controls: no Java, Maven, JNI or protected source runs."""
import argparse
import json
from pathlib import Path
import runpy
import sys
from unittest.mock import patch
import run_m0 as h


def control(out, fail_snapshot):
    root = out / 'synthetic-root'
    for directory in ('finaltool/src', 'acceptance/oracles', 'acceptance/runs',
                      'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'):
        (root / directory).mkdir(parents=True, exist_ok=False)
    (root / 'finaltool/src/Example.java').write_text('class Example {}\n')
    domain=root/'finaltool/src/main/java/jcat/domain'
    (domain/'exploration/algorithms').mkdir(parents=True)
    (domain/'Facade.java').write_text('package jcat.domain; class Facade {}\n')
    (domain/'exploration/Algorithm.java').write_text('package jcat.domain.exploration; interface Algorithm {}\n')
    (domain/'exploration/algorithms/Impl.java').write_text('package jcat.domain.exploration.algorithms; class Impl {}\n')
    (root / 'finaltool/pom.xml').write_text('<project/>\n')
    oracle = root / 'acceptance/oracles/candidates.json'
    oracle.write_text('{"cases": []}\n')
    h.write(root / 'acceptance/oracles/approval-v1.json', dict(oracleSha256=h.sha(oracle)))
    native = root / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
    for name in ('libz3.dylib', 'libz3java.dylib'):
        (native / name).write_text('SYNTHETIC_NOT_A_LIBRARY\n')
    jar = root / 'synthetic.jar'
    jar.write_text('SYNTHETIC_NOT_A_JAR\n')
    calls = []

    def fake_command(command, cwd, output, timeout=60):
        command = [str(x) for x in command]
        calls.append(command)
        output.mkdir(parents=True)
        if command[:1] == ['mvn'] and 'test' in command:
            cp = next(x.split('=', 1)[1] for x in command if x.startswith('-Dmdep.outputFile='))
            Path(cp).write_text(str(jar))
        code = 1 if fail_snapshot and 'snapshot' in command else 0
        receipt = dict(command=command, exitCode=code, timedOut=False, interrupted=False,
                       synthetic=True, scope='Recorded orchestration; commands NOT executed')
        h.write(output / 'receipt.json', receipt)
        return receipt

    stopped = False
    with patch.object(h, 'ROOT', root), patch.object(h, 'command', fake_command), \
            patch.object(sys, 'argv', ['run_m2.py', 'acceptance/runs/build-only', '--build-only']):
        try:
            runpy.run_path(str(Path(__file__).with_name('run_m2.py')), run_name='__main__')
        except RuntimeError:
            if not fail_snapshot:
                raise
            stopped = True
        except SystemExit as exit_result:
            if exit_result.code != 0:
                raise
    if fail_snapshot:
        assert stopped and not any(c[:1] in (['mvn'], ['java'], ['javac']) for c in calls)
    else:
        assert not stopped and any(c[:1] == ['mvn'] and 'test' in c for c in calls)
        compile_command=next(c for c in calls if c[:1] == ['javac'])
        compiled={Path(x).relative_to(root/'acceptance/runs/build-only/build/src/main/java/jcat/domain').as_posix()
                  for x in compile_command if x.endswith('.java')}
        assert compiled=={'Facade.java','exploration/Algorithm.java','exploration/algorithms/Impl.java'}
        assert not any(x.startswith('-Dtest=') for c in calls for x in c)
        assert sum('verify' in c for c in calls) == 4
        assert not any('jcat.cli.PrimitiveCheck' in c for c in calls)
        summary = json.loads((root / 'acceptance/runs/build-only/summary.json').read_text())
        assert summary['executionScope'] == 'BUILD_ONLY' and summary['fullM2'] == 'INCOMPLETE'
        assert (root / 'acceptance/runs/build-only/dependency-hashes.json').is_file()
    return dict(passed=True, failSnapshot=fail_snapshot, capturedCalls=len(calls), synthetic=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', required=True, type=Path)
    args = parser.parse_args()
    out = args.output.resolve()
    if out.parent != h.ROOT / 'acceptance/runs':
        parser.error('Use a new direct child of acceptance/runs')
    out.mkdir()
    checks = []
    for label, fail in [('build-only', False), ('snapshot-refusal', True)]:
        target = out / label
        target.mkdir()
        checks.append(control(target, fail))
    h.write(out / 'summary.json', dict(checks=checks, scope=__doc__))
    print(json.dumps(checks))


if __name__ == '__main__':
    main()
