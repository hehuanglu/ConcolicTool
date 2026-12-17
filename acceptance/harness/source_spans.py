"""Read raw UTF-8 source using JDT UTF-16 offsets; never normalize newlines."""
import hashlib
import json
from pathlib import Path, PurePosixPath


class SourceSpanError(ValueError):
    def __init__(self, code, **context):
        self.diagnostic = dict(code=code, **context)
        super().__init__(json.dumps(self.diagnostic, sort_keys=True))


def source_span(folder, file, node, start, length, expected_sha=None, snapshot=None):
    root = Path(folder) / 'snapshot'
    context = dict(node=node, path=file, start=start, length=length)
    def fail(code, **extra):
        raise SourceSpanError(code, **context, **extra)
    relative = PurePosixPath(file)
    if not file or relative.is_absolute() or '\\' in file or '..' in relative.parts:
        fail('SOURCE_PATH')
    source = root / file
    if root.is_symlink() or any(p.is_symlink() for p in [source, *source.parents]
                               if p.is_relative_to(root)):
        fail('SOURCE_PATH')
    if not source.resolve().is_relative_to(root.resolve()) or not source.is_file():
        fail('SOURCE_PATH')
    raw = source.read_bytes()
    actual_sha = hashlib.sha256(raw).hexdigest()
    # The frontend fingerprint pins raw source bytes independently of spans.
    fingerprint = root / 'snapshot.txt'
    if fingerprint.is_file():
        header, separator, body = fingerprint.read_bytes().partition(b'\n')
        body_sha = hashlib.sha256(body).hexdigest()
        if not separator or header.decode('ascii') != body_sha or (snapshot is not None and snapshot != body_sha):
            fail('SOURCE_SNAPSHOT_MISMATCH')
        entries = [line.rsplit(':', 1)[1] for line in body.decode('utf-8').splitlines()
                   if line.startswith(file + ':')]
        if entries != [actual_sha]:
            fail('SOURCE_HASH_MISMATCH', actualSha256=actual_sha)
    elif snapshot is not None:
        fail('SOURCE_SNAPSHOT_MISSING')
    if expected_sha is not None and expected_sha != actual_sha:
        fail('SOURCE_HASH_MISMATCH', actualSha256=actual_sha, expectedSha256=expected_sha)
    if not raw:
        fail('SOURCE_EMPTY')
    try:
        data = raw.decode('utf-8', errors='strict').encode('utf-16-le')
    except UnicodeError:
        fail('SOURCE_ENCODING', encoding='UTF-8')
    units = len(data) // 2
    if type(start) is not int or type(length) is not int or start < 0 or length < 0 or start + length > units:
        fail('SOURCE_SPAN_RANGE', sourceUtf16Length=units)
    # A span can contain a single surrogate code unit; retain it faithfully.
    return data[2 * start:2 * (start + length)].decode('utf-16-le', errors='surrogatepass')
