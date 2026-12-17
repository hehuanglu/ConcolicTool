"""Shared paths, builds and engine subprocesses for the local CLI tools."""
import json
import os
from pathlib import Path
import signal
import subprocess
import tempfile
import time

TOOLS = Path(__file__).resolve().parent
FINALTOOL = TOOLS.parent
ROOT = FINALTOOL.parent
LOCAL = FINALTOOL / '.local'
CACHE = LOCAL / 'maven-repository'
NATIVE = LOCAL / 'z3'
RUNS = LOCAL / 'runs'


def new_output(path, prefix):
    if path is not None:
        output = path.resolve()
        output.mkdir(parents=True, exist_ok=False)
        return output
    RUNS.mkdir(parents=True, exist_ok=True)
    return Path(tempfile.mkdtemp(prefix=prefix, dir=RUNS))


def write_json(path, value):
    with path.open('x', encoding='utf-8') as stream:
        json.dump(value, stream, indent=2, ensure_ascii=False)
        stream.write('\n')


def command(argv, directory, cwd, timeout):
    directory.mkdir()
    started = time.monotonic_ns()
    interrupted = False
    timed_out = False
    with (directory / 'stdout.txt').open('x') as stdout, (directory / 'stderr.txt').open('x') as stderr:
        process = subprocess.Popen(argv, cwd=cwd, stdout=stdout, stderr=stderr, start_new_session=True)
        try:
            code = process.wait(timeout=timeout)
        except (subprocess.TimeoutExpired, KeyboardInterrupt) as failure:
            interrupted = isinstance(failure, KeyboardInterrupt)
            timed_out = not interrupted
            os.killpg(process.pid, signal.SIGKILL)
            code = process.wait()
    receipt = {'command': argv, 'cwd': str(cwd), 'exitCode': code, 'interrupted': interrupted,
               'timedOut': timed_out, 'elapsedNanos': time.monotonic_ns() - started}
    write_json(directory / 'receipt.json', receipt)
    return receipt


def build_classpath(output, cache):
    classpath_file = output / 'runtime-classpath.txt'
    argv = [
        'mvn', '-o', '-Dmaven.repo.local=' + str(cache.resolve()), '-f', str(FINALTOOL / 'pom.xml'),
        'compile', 'dependency:build-classpath', '-Dmdep.includeScope=runtime',
        '-Dmdep.outputFile=' + str(classpath_file),
    ]
    receipt = command(argv, output / 'build', ROOT, 180)
    if receipt['exitCode'] != 0:
        return None, receipt
    classpath = os.pathsep.join((str(FINALTOOL / 'target/classes'), classpath_file.read_text().strip()))
    return classpath, receipt


def discovery(classpath, output):
    receipt = command(['java', '-cp', classpath, 'jcat.cli.PrimitiveCheck', '--list-exploration'], output, ROOT, 30)
    if receipt['exitCode'] != 0:
        raise ValueError('EXPLORATION_DISCOVERY_FAILED')
    catalog = json.loads((output / 'stdout.txt').read_text())
    if catalog.get('schemaVersion') != 1 or catalog.get('default') not in {x['explorationAlgorithm'] for x in catalog['algorithms']}:
        raise ValueError('INVALID_EXPLORATION_DISCOVERY')
    return catalog


def validate_algorithm(catalog, requested):
    selected = catalog['default'] if requested is None else requested
    if not isinstance(selected, str) or selected not in {x['explorationAlgorithm'] for x in catalog['algorithms']}:
        raise ValueError('UNKNOWN_EXPLORATION_ALGORITHM: ' + str(selected))
    return selected
