#!/usr/bin/env python3
"""Conservative lexical direct-reference scan; never executes source/build code."""
import argparse
import hashlib
import json
import re
import sys
from pathlib import Path

FORBIDDEN = re.compile(r'\b(?:org\s*\.\s*eclipse\s*\.\s*jdt|com\s*\.\s*microsoft\s*\.\s*z3)\b')
UNICODE_ESCAPE = re.compile(r'\\u+[0-9a-fA-F]{4}')


class Inconclusive(ValueError):
    pass


def mask(text):
    """Replace non-code spans with spaces while retaining every newline/offset."""
    if UNICODE_ESCAPE.search(text):
        raise Inconclusive('UNICODE_ESCAPE_REQUIRES_JAVA_PARSER')
    output = list(text)
    i = 0
    while i < len(text):
        start = i
        if text.startswith('//', i):
            end = text.find('\n', i + 2)
            i = len(text) if end < 0 else end
        elif text.startswith('/*', i):
            end = text.find('*/', i + 2)
            if end < 0:
                raise Inconclusive('UNTERMINATED_COMMENT')
            i = end + 2
        elif text.startswith('"""', i):
            i += 3
            while True:
                end = text.find('"""', i)
                if end < 0:
                    raise Inconclusive('UNTERMINATED_TEXT_BLOCK')
                k = end - 1
                while k >= start and text[k] == '\\':
                    k -= 1
                if (end - 1 - k) % 2 == 0:
                    i = end + 3
                    break
                i = end + 1
        elif text[i] in ('"', "'"):
            quote = text[i]
            i += 1
            while i < len(text) and text[i] != quote:
                if text[i] in '\r\n':
                    raise Inconclusive('UNTERMINATED_LITERAL')
                i += 2 if text[i] == '\\' else 1
            if i >= len(text):
                raise Inconclusive('UNTERMINATED_LITERAL')
            i += 1
        else:
            i += 1
            continue
        for k in range(start, i):
            if output[k] not in '\r\n':
                output[k] = ' '
    return ''.join(output)


def no_symlink(path):
    for part in (path.absolute(), *path.absolute().parents):
        if part.is_symlink():
            raise ValueError('SYMLINK_PATH:' + str(part))


def scan(roots):
    files = set()
    for root in roots:
        no_symlink(root)
        if not root.is_dir():
            raise ValueError('MISSING_DOMAIN_ROOT:' + str(root))
        root_files = set()
        for p in sorted(root.rglob('*')):
            if p.is_symlink():
                raise ValueError('SYMLINK_PATH:' + str(p))
            if p.is_file() and p.suffix == '.java':
                root_files.add(p.resolve())
        if not root_files:
            raise ValueError('NO_JAVA_FILES:' + str(root))
        files.update(root_files)
    if not files:
        raise ValueError('NO_JAVA_FILES')
    results, violations, inconclusive = [], [], []
    for p in sorted(files):
        raw = p.read_bytes()
        text = raw.decode('utf-8')
        results.append({'path': str(p), 'sha256': hashlib.sha256(raw).hexdigest()})
        try:
            code = mask(text)
            if not code.strip():
                raise Inconclusive('EMPTY_JAVA_SOURCE')
        except Inconclusive as e:
            inconclusive.append({'path': str(p), 'code': str(e)})
            continue
        for match in FORBIDDEN.finditer(code):
            violations.append({'path': str(p), 'line': code.count('\n', 0, match.start()) + 1,
                               'reference': re.sub(r'\s+', '', match.group()),
                               'code': 'FORBIDDEN_DOMAIN_REFERENCE'})
    exit_code = 1 if violations else 2 if inconclusive else 0
    return {'verdict': 'VIOLATION' if violations else 'INCONCLUSIVE' if inconclusive else 'NO_DIRECT_REFERENCES_FOUND',
            'files': results, 'violations': violations, 'inconclusive': inconclusive,
            'semanticCorrectness': 'NOT_CERTIFIED', 'transitiveDependencies': 'NOT_CHECKED'}, exit_code


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('roots', nargs='+', type=Path)
    args = parser.parse_args()
    try:
        result, code = scan(args.roots)
    except (OSError, ValueError) as e:
        result, code = {'verdict': 'INVALID', 'error': str(e)}, 1
    print(json.dumps(result, ensure_ascii=False, indent=2))
    return code


if __name__ == '__main__':
    sys.exit(main())
