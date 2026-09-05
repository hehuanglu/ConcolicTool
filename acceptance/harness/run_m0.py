"""M0: isolated source replay and unchanged legacy entrypoint, with raw receipts.

Only trusted, repository-owned fixture sources/catalog are executed. This is not
a sandbox for arbitrary uploaded projects and not the M6 service E2E runner.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import signal
import subprocess
import tempfile
import time
import uuid

ROOT = Path(__file__).resolve().parents[2]
EVIDENCE = ROOT / 'skills/jcat-evidence-validation/scripts/evidence.py'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def write(path, value):
    with path.open('x') as stream:
        json.dump(value, stream, indent=2, ensure_ascii=False)
        stream.write('\n')


def command(args, cwd, output, timeout=60):
    output.mkdir(parents=True, exist_ok=False)
    started = time.time()
    with (output / 'stdout.txt').open('xb') as stdout, (output / 'stderr.txt').open('xb') as stderr:
        process = subprocess.Popen([str(x) for x in args], cwd=cwd, stdout=stdout,
                                   stderr=stderr, start_new_session=True)
        write(output / 'launch.json', dict(pid=process.pid, processGroup=process.pid))
        timed_out = False
        interrupted = False
        try:
            code = process.wait(timeout=timeout)
        except subprocess.TimeoutExpired:
            timed_out = True
            os.killpg(process.pid, signal.SIGKILL)
            code = process.wait()
        except KeyboardInterrupt:
            interrupted = True
            os.killpg(process.pid, signal.SIGKILL)
            code = process.wait()
    receipt = dict(command=[str(x) for x in args], cwd=str(cwd), startedEpoch=started,
                   durationSeconds=time.time()-started, exitCode=code, timedOut=timed_out, interrupted=interrupted)
    write(output / 'receipt.json', receipt)
    if interrupted:
        raise KeyboardInterrupt
    return receipt


def source_copy(case, output):
    source_root = output / 'project/src/main/java'
    dest = source_root / case.get('package', '').replace('.', '/')
    dest.mkdir(parents=True)
    origin = ROOT / 'corpus' / case['category'] / case['id']
    source = dest / (case['class'] + '.java')
    shutil.copyfile(origin / 'input.java', source)
    extra = origin / 'src/main/java'
    if extra.exists():
        shutil.copytree(extra, source_root, dirs_exist_ok=True)
    write(output / 'source-inventory.json', {str(p.relative_to(source_root)): sha(p) for p in sorted(source_root.rglob('*.java'))})
    return source_root, source


def replay(case, output):
    output.mkdir()
    source_root, _ = source_copy(case, output)
    assertions = ';\n'.join(case['assertions']) + ';'
    runner = output / 'OracleCandidate.java'
    runner.write_text('''public class OracleCandidate {
  static void eq(Object actual, Object expected) {
    if (!java.util.Objects.equals(actual, expected)) throw new AssertionError("expected="+expected+", actual="+actual);
  }
  interface Action { void run(); }
  static void throwsType(Class<? extends Throwable> type, Action action) {
    try { action.run(); } catch (Throwable t) {
      if (t.getClass().equals(type)) return;
      throw new AssertionError("wrong exception",t);
    }
    throw new AssertionError("expected exception: "+type);
  }
  public static void main(String[] args) {
''' + assertions + '\nSystem.out.println("CANDIDATE_ASSERTIONS_PASS");\n}}\n')
    classes = output / 'classes'
    classes.mkdir()
    compiled = command(['javac', '--release', '11', '-proc:none', '-d', classes, *sorted(source_root.rglob('*.java')), runner], output, output / 'compile')
    result = None
    if compiled['exitCode'] == 0:
        result = command(['java', '-cp', classes, 'OracleCandidate'], output, output / 'replay')
    write(output / 'result.json', dict(caseId=case['id'], oracleSha256=sha(ROOT / 'acceptance/oracles/candidates.json'),
          runnerSha256=sha(runner), candidatePass=result is not None and result['exitCode'] == 0,
          reviewStatus='PENDING_USER_REVIEW', coverageStatus='NOT_MEASURED'))


def prepare_legacy(output):
    module = output / 'build/core-engine/cfg'
    module.mkdir(parents=True)
    shutil.copyfile(ROOT / 'original-tool/core-engine/cfg/pom.xml', module / 'pom.xml')
    shutil.copytree(ROOT / 'original-tool/core-engine/cfg/src', module / 'src', ignore=shutil.ignore_patterns('data', '*.class'))
    cpfile = output / 'dependency-classpath.txt'
    result = command(['mvn', '-o', '-f', module / 'pom.xml', 'compile', 'dependency:build-classpath',
                      '-Dmdep.outputFile=' + str(cpfile)], output, output / 'build-receipt', 180)
    if result['exitCode'] != 0:
        return None
    dependencies = cpfile.read_text().strip()
    cp = str(module / 'target/classes') + os.pathsep + dependencies
    classes = output / 'runner-classes'
    classes.mkdir()
    result = command(['javac', '--release', '11', '-proc:none', '-cp', cp, '-d', classes,
                      ROOT / 'corpus/tools/CorpusRunner.java'], output, output / 'runner-compile')
    if result['exitCode'] != 0:
        return None
    return str(classes) + os.pathsep + cp


def legacy(case, output, cp):
    output.mkdir()
    source_root, source = source_copy(case, output)
    # Legacy truncates absolute input paths to seven slash-separated components.
    # Match the original runner's shallow /tmp layout, with a fresh physical root.
    scratch = Path(tempfile.mkdtemp(prefix='jcat-m0-', dir='/private/tmp'))
    staged_root = scratch / 'project/src/main/java'
    shutil.copytree(source_root, staged_root)
    source = staged_root / source.relative_to(source_root)
    write(output / 'input-location.json', dict(path=str(source), retainedWorkspace=str(scratch),
          reason='legacy seven-component root discovery compatibility; not a product fix'))
    # Preserve original relative FilePath layout, rooted at this fresh cwd.
    (output / 'core-engine/cfg/src/main/java/data/testDriverData').mkdir(parents=True)
    (output / 'core-engine/cfg/src/main/java/data/clonedProject').mkdir()
    (output / 'core-engine/cfg/target/classes').mkdir(parents=True)
    native = ROOT / 'original-tool/processing-service/unitTesting/z3/z3-4.16.0-arm64-osx-15.7.3/bin'
    receipt = command(['java', '-cp', cp, '-Dz3.native.dir=' + str(native), 'corpus.tools.CorpusRunner',
                       source, case['method'], case['class'] + '.java'], output, output / 'process')
    artifacts = {}
    for path in sorted((output / 'core-engine').rglob('*')):
        if path.is_file():
            artifacts[str(path.relative_to(output))] = sha(path)
    write(output / 'capture.json', dict(runId=output.name, caseId=case['id'], artifactHashes=artifacts,
          captureStatus='FRESH_WORKSPACE_FINAL_ARTIFACTS_ONLY',
          missing=['per-path constraints', 'per-path models', 'typed values', 'oracle-approved replay'],
          processExitCode=receipt['exitCode'], semanticStatus='NOT_CERTIFIED',
          note='Files belong to this invocation; intermediate path overwrites inside legacy are not reconstructed. Exit zero is not stage success.'))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--output', required=True, type=Path)
    parser.add_argument('--legacy', action='store_true')
    args = parser.parse_args()
    output = args.output.resolve()
    # Fresh output cannot be inside protected evidence or source directories.
    allowed = ROOT / 'acceptance/runs'
    if output.parent != allowed:
        parser.error('output must be a new direct child of acceptance/runs')
    allowed.mkdir(exist_ok=True)
    output.mkdir()
    catalog = json.loads((ROOT / 'acceptance/oracles/candidates.json').read_text())
    shutil.copyfile(ROOT / 'acceptance/oracles/candidates.json', output / 'oracle-candidates.json')
    shutil.copyfile(ROOT / 'acceptance/config.json', output / 'config.json')
    write(output / 'run.json', dict(runId=str(uuid.uuid4()), harnessSha256=sha(Path(__file__)), oracleReview='PENDING_USER_REVIEW'))
    targets = ['corpus', 'spike-results', 'CORPUS_MANIFEST.md', 'original-tool/core-engine/cfg/src']
    import sys
    for index, target in enumerate(targets):
        result = command([sys.executable, '-B', EVIDENCE, 'snapshot', ROOT / target, '--output', output / f'before-{index}.json'], ROOT, output / f'snapshot-{index}')
        if result['exitCode'] != 0:
            raise RuntimeError('Cannot preserve baseline')
    try:
        for name, cmd in [('java', ['java','-version']), ('maven',['mvn','-version']), ('git',['git','rev-parse','HEAD']), ('dirty',['git','diff','--binary'])]:
            command(cmd, ROOT, output / ('environment-' + name))
        for case in catalog['cases']:
            replay(case, output / ('oracle-' + case['id']))
        if args.legacy:
            cp = prepare_legacy(output)
            if cp is None:
                raise RuntimeError('Isolated legacy build failed; inspect receipts')
            for case in catalog['cases']:
                legacy(case, output / ('legacy-' + case['id']), cp)
                if case['category'] == 'determinism':
                    legacy(case, output / ('legacy-' + case['id'] + '-repeat'), cp)
    finally:
        failures = []
        for index, target in enumerate(targets):
            result = command([sys.executable, '-B', EVIDENCE, 'verify', ROOT / target, output / f'before-{index}.json'], ROOT, output / f'verify-{index}')
            if result['exitCode'] != 0:
                failures.append(target)
        write(output / 'preservation.json', dict(passed=not failures, changed=failures))
        if failures:
            raise RuntimeError('Protected files changed')
    print(output)


if __name__ == '__main__':
    main()
