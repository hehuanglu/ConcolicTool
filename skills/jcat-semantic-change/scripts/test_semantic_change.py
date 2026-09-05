#!/usr/bin/env python3
"""Retained black-box boundary tests plus a standalone Java red/green example."""
import argparse
import hashlib
import json
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def write(path, data):
    path.write_text(data if isinstance(data, str) else json.dumps(data, indent=2), encoding='utf-8')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    out = args.output.resolve()
    out.mkdir(parents=True, exist_ok=False)
    checker = Path(__file__).with_name('check_boundaries.py').resolve()
    tests = []

    def run(name, command, expected, token):
        try:
            p = subprocess.run([str(x) for x in command], capture_output=True, text=True, timeout=30)
            record = {'exitCode': p.returncode, 'stdout': p.stdout, 'stderr': p.stderr}
            passed = p.returncode == expected and token in (p.stdout + p.stderr)
        except (OSError, subprocess.TimeoutExpired) as e:
            record, passed = {'error': str(e)}, False
        receipt = {'name': name, 'command': [str(x) for x in command], 'expectedExit': expected,
                   'expectedToken': token, 'passed': passed, **record,
                   'timestamp': datetime.now(timezone.utc).isoformat()}
        write(out / (f'{len(tests):02d}-' + name + '.json'), receipt)
        tests.append({'name': name, 'passed': passed})
        print(('PASS ' if passed else 'FAIL ') + name, flush=True)

    def scan(name, source, code, token):
        root = out / name
        root.mkdir()
        write(root / 'Example.java', source)
        run(name, [sys.executable, '-B', checker, root], code, token)
        return root

    clean = scan('clean-domain', 'package domain; class Example { int n; }', 0, 'NO_DIRECT_REFERENCES_FOUND')
    cases = [
        ('jdt-import', 'import org.eclipse.jdt.core.dom.ASTNode;', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('z3-import', 'import com.microsoft.z3.*;', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('static-import', 'import static com.microsoft.z3.Context.*;', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('fully-qualified', 'class X { org.eclipse.jdt.core.dom.ASTNode x; }', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('spaced-reference', 'import org . eclipse . jdt . core.*;', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('comment-between-tokens', 'import org./* kept */eclipse.jdt.core.*;', 1, 'FORBIDDEN_DOMAIN_REFERENCE'),
        ('line-comment', '// import org.eclipse.jdt.core.*;\nclass X {}', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('block-comment', '/* com.microsoft.z3.Context */ class X {}', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('string-literal', 'class X { String s="org.eclipse.jdt.core"; }', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('escaped-quote', 'class X { String s="\\\"com.microsoft.z3.Context"; }', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('text-block', 'class X { String s="""\ncom.microsoft.z3.Context\n"""; }', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('prefix-lookalike', 'import org.eclipse.jdtExtra.X;', 0, 'NO_DIRECT_REFERENCES_FOUND'),
        ('correct-line', '// first\n/* second */\nimport com.microsoft.z3.*;', 1, '"line": 3'),
        ('unterminated-comment', '/* not closed', 2, 'UNTERMINATED_COMMENT'),
        ('unterminated-string', 'class X { String s="not closed', 2, 'UNTERMINATED_LITERAL'),
        ('unterminated-textblock', 'class X { String s="""not closed', 2, 'UNTERMINATED_TEXT_BLOCK'),
        ('unicode-escape', 'import org.\\u0065clipse.jdt.core.*;', 2, 'UNICODE_ESCAPE_REQUIRES_JAVA_PARSER'),
        ('empty-java', '', 2, 'EMPTY_JAVA_SOURCE'),
        ('whitespace-java', ' \n\t', 2, 'EMPTY_JAVA_SOURCE'),
        ('comment-only-java', '// text only\n/* nothing executable */', 2, 'EMPTY_JAVA_SOURCE'),
    ]
    for name, source, code, token in cases:
        scan(name, source, code, token)
    empty = out / 'empty'
    empty.mkdir()
    run('empty-root', [sys.executable, '-B', checker, empty], 1, 'NO_JAVA_FILES')
    run('empty-second-root', [sys.executable, '-B', checker, clean, empty], 1, 'NO_JAVA_FILES')
    run('missing-root', [sys.executable, '-B', checker, out / 'missing'], 1, 'MISSING_DOMAIN_ROOT')
    link = out / 'linked'
    link.symlink_to(clean, target_is_directory=True)
    run('symlink-root', [sys.executable, '-B', checker, link], 1, 'SYMLINK_PATH')
    links = out / 'symlink-file'
    links.mkdir()
    (links / 'Example.java').symlink_to(clean / 'Example.java')
    run('symlink-file', [sys.executable, '-B', checker, links], 1, 'SYMLINK_PATH')
    # Every Java file must be inspected, including nested source directories.
    nested = out / 'nested'
    (nested / 'a').mkdir(parents=True)
    write(nested / 'Clean.java', 'class Clean {}')
    write(nested / 'a' / 'Bad.java', 'class Bad { com.microsoft.z3.Context c; }')
    run('nested-file', [sys.executable, '-B', checker, nested], 1, 'FORBIDDEN_DOMAIN_REFERENCE')

    java, javac = shutil.which('java'), shutil.which('javac')
    java_sources = []
    if not java or not javac:
        tests.append({'name': 'java-workflow', 'passed': False, 'reason': 'JDK_NOT_AVAILABLE'})
    else:
        run('java-version', [java, '-version'], 0, 'version')
        run('javac-version', [javac, '-version'], 0, 'javac')
        oracle = '''public class OracleMain {
    public static void main(String[] args) {
        int[] inputs = {0, -1, 1, Integer.MIN_VALUE, Integer.MAX_VALUE};
        for (int x : inputs) {
            int expected = (int) ((long) x + 1L);
            final int actual;
            try { actual = Candidate.next(x); }
            catch (ArithmeticException e) {
                throw new AssertionError("SEMANTIC_MISMATCH: checked instead of wrapping addition", e);
            }
            if (actual != expected) throw new AssertionError("SEMANTIC_MISMATCH at " + x);
        }
        System.out.println("ORACLE_PASS cases=" + inputs.length);
    }
}
'''
        for name, expression, exit_code, expected in [
                ('red-control', 'Math.addExact(x, 1)', 1, 'SEMANTIC_MISMATCH'),
                ('green-example', 'x + 1', 0, 'ORACLE_PASS cases=5')]:
            root = out / name
            root.mkdir()
            write(root / 'OracleMain.java', oracle)
            write(root / 'Candidate.java', 'public class Candidate { static int next(int x) { return ' + expression + '; } }\n')
            (root / 'classes').mkdir()
            run(name + '-compile', [javac, '--release', '11', '-d', root / 'classes', root / 'OracleMain.java', root / 'Candidate.java'], 0, '')
            run(name + '-replay', [java, '-cp', root / 'classes', 'OracleMain'], exit_code, expected)
            java_sources.append({'run': name, 'oracleSha256': sha(root / 'OracleMain.java'),
                                 'candidateSha256': sha(root / 'Candidate.java')})
    summary = {'syntheticTestsOnly': True, 'checkerSha256': sha(checker),
               'testScriptSha256': sha(Path(__file__)), 'tests': tests,
               'javaSources': java_sources, 'passed': sum(x['passed'] for x in tests), 'total': len(tests)}
    write(out / 'summary.json', summary)
    return 0 if summary['passed'] == summary['total'] else 1


if __name__ == '__main__':
    sys.exit(main())
