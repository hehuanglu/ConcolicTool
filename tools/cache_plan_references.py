"""Fetch a versioned, non-overwriting reference snapshot; never executes sources."""
import argparse
import concurrent.futures
import datetime
import hashlib
import io
import json
import ssl
from pathlib import Path
import urllib.request
import zipfile


def catalog():
    base = 'https://docs.oracle.com/javase/specs/jls/se11/html/'
    entries = [(f'jls-{n}.html', base + f'jls-{n}.html', 'Java SE 11', b'Java Language Specification') for n in (3, 4, 5, 6, 10, 11, 14, 15)]
    api = 'https://docs.oracle.com/en/java/javase/11/docs/api/java.base/'
    entries += [(name + '.html', api + path + '.html', 'Java SE 11', name.encode()) for name, path in [('String', 'java/lang/String'), ('List', 'java/util/List'), ('Integer', 'java/lang/Integer')]]
    entries += [
        ('jdt-sources.jar', 'https://repo.maven.apache.org/maven2/org/eclipse/jdt/org.eclipse.jdt.core/3.33.0/org.eclipse.jdt.core-3.33.0-sources.jar', 'JDT 3.33.0', b'PK'),
        ('mockito-sources.jar', 'https://repo.maven.apache.org/maven2/org/mockito/mockito-core/4.11.0/mockito-core-4.11.0-sources.jar', 'Mockito 4.11.0', b'PK'),
        ('z3-Context.java', 'https://raw.githubusercontent.com/Z3Prover/z3/z3-4.16.0/src/api/java/Context.java', 'Z3 4.16.0', b'class Context'),
        ('z3-Model.java', 'https://raw.githubusercontent.com/Z3Prover/z3/z3-4.16.0/src/api/java/Model.java', 'Z3 4.16.0', b'class Model'),
    ]
    return entries


def fetch(entry, root):
    name, url, version, marker = entry
    result = dict(file=name, source_url=url, version=version)
    try:
        # Use the macOS CA bundle where present; never disable TLS verification.
        context = ssl.create_default_context(cafile='/etc/ssl/cert.pem' if Path('/etc/ssl/cert.pem').is_file() else None)
        with urllib.request.urlopen(url, timeout=45, context=context) as response:
            data = response.read()
            result.update(effective_url=response.url, content_type=response.headers.get('Content-Type'), http_status=response.status)
        if marker not in data:
            raise ValueError('Expected content marker missing')
        if name.endswith('.jar'):
            with zipfile.ZipFile(io.BytesIO(data)) as archive:
                if archive.testzip() is not None:
                    raise ValueError('Invalid archive CRC')
        with (root / name).open('xb') as stream:
            stream.write(data)
        result.update(status='FETCHED', bytes=len(data), sha256=hashlib.sha256(data).hexdigest())
    except Exception as exc:
        result.update(status='FAILED', error=str(exc))
    result['retrieved_at_utc'] = datetime.datetime.now(datetime.timezone.utc).isoformat()
    return result


def verify(root):
    records = json.loads((root / 'manifest.json').read_text())['sources']
    if not records:
        raise ValueError('Empty manifest')
    for record in records:
        if record['status'] != 'FETCHED':
            raise ValueError(f"Missing source: {record['file']}")
        path = root / record['file']
        if path.is_symlink() or path.parent.resolve() != root.resolve():
            raise ValueError('Unsafe cache path')
        data = path.read_bytes()
        if len(data) != record['bytes'] or hashlib.sha256(data).hexdigest() != record['sha256']:
            raise ValueError(f"Hash/size mismatch: {record['file']}")
    print(json.dumps(dict(status='PASS', sources=len(records), scope='byte integrity only')))


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('command', choices=['fetch', 'verify'])
    parser.add_argument('directory', type=Path)
    args = parser.parse_args()
    if args.command == 'verify':
        verify(args.directory)
    else:
        args.directory.mkdir(parents=True, exist_ok=False)
        with concurrent.futures.ThreadPoolExecutor(max_workers=5) as executor:
            records = list(executor.map(lambda entry: fetch(entry, args.directory), catalog()))
        with (args.directory / 'manifest.json').open('x') as stream:
            json.dump(dict(schema=1, sources=records), stream, indent=2)
            stream.write('\n')
        print(json.dumps(records, indent=2))
        raise SystemExit(0 if all(r['status'] == 'FETCHED' for r in records) else 1)
