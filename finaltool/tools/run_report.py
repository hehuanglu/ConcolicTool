#!/usr/bin/env python3
"""Local build → PrimitiveCheck → human report. No service or semantic certification."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import threading
import time

from local_runtime import (
    CACHE, NATIVE, ROOT, build_classpath, command, discovery, new_output,
    validate_algorithm, write_json,
)


def tree_rss(rows, root_pid, excluded_pid):
    """Sum a simultaneous ps snapshot, excluding the measuring ps process."""
    pids = {root_pid}
    while True:
        children = {pid for pid, parent, rss in rows if parent in pids and pid != excluded_pid}
        added = children - pids
        if not added:
            break
        pids.update(added)
    return sum(rss * 1024 for pid, parent, rss in rows if pid in pids and pid != excluded_pid)


class MemorySampler:
    def __init__(self, interval=0.1):
        self.interval = interval
        self.stop = threading.Event()
        self.samples = []
        self.errors = []
        self.thread = threading.Thread(target=self.loop, daemon=True)

    def sample(self):
        try:
            process = subprocess.Popen(['ps', '-axo', 'pid=,ppid=,rss='], stdout=subprocess.PIPE,
                                       stderr=subprocess.PIPE, text=True)
            stdout, stderr = process.communicate(timeout=2)
            if process.returncode:
                raise RuntimeError(stderr.strip() or 'ps failed')
            rows = [tuple(map(int, line.split())) for line in stdout.splitlines() if line.strip()]
            self.samples.append((time.monotonic_ns(), tree_rss(rows, os.getpid(), process.pid)))
        except (OSError, ValueError, RuntimeError, subprocess.TimeoutExpired) as failure:
            self.errors.append(str(failure))
            if 'process' in locals() and process.poll() is None:
                process.kill()
                process.communicate()

    def loop(self):
        while not self.stop.is_set():
            self.sample()
            self.stop.wait(self.interval)

    def __enter__(self):
        self.thread.start()
        return self

    def __exit__(self, *args):
        self.stop.set()
        self.thread.join(timeout=3)
        self.sample()

    def result(self):
        return {'status': 'SAMPLED' if self.samples else 'NOT_MEASURED',
                'peakTreeRssBytes': max((rss for _, rss in self.samples), default=None),
                'sampleCount': len(self.samples), 'requestedIntervalSeconds': self.interval,
                'scope': 'runner+Maven+engine/native+compiler+replay-descendants;excludes-sampler-ps',
                'method': 'maximum simultaneous sum of process RSS from ps; shared pages may be counted more than once',
                'limitation': 'sampled lower bound on instantaneous peak; short-lived processes/peaks may be missed',
                'errors': self.errors}


def text_lines(path):
    return path.read_text(encoding='utf-8').splitlines() if path.is_file() else []


def timing(path):
    if not path.is_file():
        return None
    try:
        value = int(path.read_text().strip())
        return value if value >= 0 else None
    except ValueError:
        return None


def source_location(run, node):
    file, start, length = node['file'], node['start'], node['length']
    path = run / 'snapshot' / file
    if not path.is_file():
        return {'file': file, 'status': 'MISSING_SOURCE'}
    # JDT source offsets are UTF-16 code units, not Python code points.
    data = path.read_text(encoding='utf-8').encode('utf-16-le')
    prefix = data[:start * 2].decode('utf-16-le')
    snippet = data[start * 2:(start + length) * 2].decode('utf-16-le')
    return {'file': file, 'line': prefix.count('\n') + 1, 'offsetUtf16': start,
            'snippet': ' '.join(snippet.split()), 'status': 'MAPPED'}


def primitive_display(java_type, bits):
    if java_type == 'boolean':
        if str(bits) not in ('0', '1'):
            raise ValueError('INVALID_BOOLEAN')
        return 'true' if str(bits) == '1' else 'false'
    if java_type == 'char':
        return "'" + escaped_units([int(bits)], "'") + "'"
    if java_type not in ('byte', 'short', 'int', 'long'):
        raise ValueError('UNSUPPORTED_VALUE_TYPE')
    ranges = {'byte': (-128, 127), 'short': (-32768, 32767),
              'int': (-2147483648, 2147483647), 'long': (-9223372036854775808, 9223372036854775807)}
    number = int(bits)
    if not ranges[java_type][0] <= number <= ranges[java_type][1]:
        raise ValueError('PRIMITIVE_VALUE_OUT_OF_RANGE')
    return str(number) + ('L' if java_type == 'long' else '')


def escaped_units(units, quote='"'):
    text = ''
    for unit in units:
        if not isinstance(unit, int) or not 0 <= unit <= 65535:
            raise ValueError('INVALID_UTF16_UNIT')
        char = chr(unit)
        if char in (quote, '\\'):
            text += '\\' + char
        elif unit < 32 or unit >= 127:
            text += '\\u%04x' % unit
        else:
            text += char
    return text


def graph_display(value, graph, seen=None):
    kind, typ = value['kind'], value['type']
    if kind == 'NULL':
        return 'null'
    if kind == 'PRIMITIVE':
        return primitive_display(typ, value['bits'])
    if kind != 'REFERENCE':
        raise ValueError('UNSUPPORTED_VALUE_KIND')
    identity = value['id']
    node = graph['nodes'][identity]
    if node['type'] != typ:
        raise ValueError('GRAPH_TYPE_MISMATCH')
    if typ == 'java.lang.String':
        return '"' + escaped_units(node['units']) + '"'
    if typ.endswith('[]'):
        component = typ[:-2]
        allowed_kinds = ('REFERENCE', 'NULL') if component.endswith('[]') else ('PRIMITIVE',)
        if any(v['type'] != component or v['kind'] not in allowed_kinds for v in node['elements']):
            raise ValueError('ARRAY_ELEMENT_TYPE')
        if seen is None:
            seen = set()
        if identity in seen:
            return '<alias ' + identity + '>'
        seen.add(identity)
        return '[' + ', '.join(graph_display(v, graph, seen) for v in node['elements']) + ']'
    items = [graph_display(v, graph, seen) for v in node['elements']]
    if typ in ('java.lang.Integer', 'java.lang.Boolean', 'java.lang.Character'):
        primitive = {'java.lang.Integer': 'int', 'java.lang.Boolean': 'boolean', 'java.lang.Character': 'char'}[typ]
        if len(items) != 1 or node['elements'][0]['kind'] != 'PRIMITIVE' or node['elements'][0]['type'] != primitive:
            raise ValueError('INVALID_WRAPPER')
        return typ.rsplit('.', 1)[1] + '(' + items[0] + ')'
    if typ == 'java.util.List<java.lang.Integer>':
        return '[' + ', '.join(items) + ']'
    raise ValueError('UNSUPPORTED_VALUE_TYPE')


def display_parameters(path, parameters):
    metadata, graph = path / 'input-parameters.json', path / 'pre-input-graph.json'
    try:
        if metadata.is_file() and graph.is_file():
            rows, typed = json.loads(metadata.read_text()), json.loads(graph.read_text())
            if len(rows) != len(parameters):
                raise ValueError('PARAMETER_COUNT_MISMATCH')
            for row, parameter in zip(rows, parameters):
                if row['name'] != parameter['name'] or row['type'] != parameter['javaType']:
                    raise ValueError('PARAMETER_ORDER_MISMATCH')
                value = typed['roots'][row['id']]
                if value['type'] != row['type']:
                    raise ValueError('PARAMETER_TYPE_MISMATCH')
                parameter['value'] = graph_display(value, typed)
                parameter['identity'] = value.get('id')
                parameter['displayStatus'] = 'TYPED_PRE_INPUT'
            return
        for parameter in parameters:
            parameter['value'] = primitive_display(parameter['javaType'], parameter['bits'])
            parameter['displayStatus'] = 'PRIMITIVE_BITS'
    except (KeyError, TypeError, ValueError, OSError) as failure:
        for parameter in parameters:
            parameter['value'] = '<giá trị không khả dụng>'
            parameter['displayStatus'] = 'UNAVAILABLE'
            parameter['displayDiagnostic'] = str(failure)


def read_results(run, method, mode):
    raw_path = run / 'run-status.json'
    raw = json.loads(raw_path.read_text()) if raw_path.is_file() else {}
    nodes, edges, cfg_meta = {}, {}, {}
    for line in text_lines(run / ('cfg-' + mode + '.txt')):
        if line.startswith('entry='):
            cfg_meta['entry'] = line.split('=', 1)[1]
        elif line.startswith('exit='):
            cfg_meta['exit'] = line.split('=', 1)[1]
        elif line.startswith('exceptionalExit='):
            cfg_meta['exceptionalExit'] = line.split('=', 1)[1]
        fields = line.split('\t')
        if fields[0] == 'NODE' and len(fields) >= 6:
            nodes[fields[1]] = {'file': fields[3], 'start': int(fields[4]), 'length': int(fields[5]),
                                'kind': fields[2]}
        elif fields[0] == 'EDGE' and len(fields) >= 7:
            edges[fields[1]] = {'from': fields[2], 'to': fields[3], 'kind': fields[4],
                                'predicate': fields[5], 'isGoal': fields[6] == 'goal=true'}
    tests = []
    for entry in raw.get('inputs', []):
        path = run / entry['id']
        parameters, outcome, return_type = [], None, None
        for line in text_lines(path / 'values.txt'):
            if line.startswith('returnType='):
                return_type = line.split('=', 1)[1]
            elif line.startswith('outcome='):
                outcome = line.split('=', 1)[1]
            elif ':' in line and '=' in line:
                name_type, bits = line.split('=', 1)
                name, type_sort = name_type.split(':', 1)
                java_type = type_sort.split('/')[0]
                value = ('true' if bits == '1' else 'false') if java_type == 'boolean' else bits
                parameters.append({'name': name, 'javaType': java_type, 'value': value, 'bits': bits})
        display_parameters(path, parameters)
        try:
            post_path = path / 'expected-post-graph.json'
            if post_path.is_file():
                post = json.loads(post_path.read_text())
                if '$outcome' in post['roots']:
                    outcome = graph_display(post['roots']['$outcome'], post)
            elif outcome is not None and return_type in ('boolean', 'byte', 'short', 'char', 'int', 'long') and outcome.lstrip('-').isdigit():
                outcome = primitive_display(return_type, outcome)
        except (KeyError, TypeError, ValueError, OSError):
            outcome = '<giá trị không khả dụng>'
        passed = entry.get('compile') == entry.get('replay') == entry.get('branchTrace') == 'PASS'
        invocation = method.split('(', 1)[0].replace('#', '.') + '(' + ', '.join(p['value'] for p in parameters) + ')'
        if not (path / 'values.txt').is_file():
            invocation = method.split('(', 1)[0].replace('#', '.') + '(<giá trị input chưa khả dụng>)'
        tests.append({'id': entry['id'], 'parameters': parameters,
                      'invocation': invocation,
                      'predictedOutcome': outcome, 'compile': entry.get('compile', 'NOT_RUN'),
                      'replay': entry.get('replay', 'NOT_RUN'), 'branchTrace': entry.get('branchTrace', 'NOT_RUN'),
                      'verified': passed, 'targetInvocationNanos': timing(path / 'target-time-nanos.txt'),
                      'instrumentedInvocationNanos': timing(path / 'branch-replay/target-time-nanos.txt'),
                      'edges': text_lines(path / 'cfg-edge-trace.txt') if passed else [],
                      'driver': str(Path('result') / entry['id'] / 'JcatReplay.java')})
    branches = []
    for line in text_lines(run / 'cfg-goals.txt'):
        if '\t' not in line:
            continue
        edge_id, producer_verdict = line.split('\t', 1)
        edge = edges.get(edge_id, {})
        witnesses = [t['id'] for t in tests if edge_id in t['edges']]
        location = source_location(run, nodes[edge['from']]) if edge.get('from') in nodes else {'status': 'NOT_MAPPED'}
        branches.append({'id': edge_id, 'kind': edge.get('kind', 'UNKNOWN'), 'predicate': edge.get('predicate'),
                         'source': location, 'witnessTests': witnesses,
                         'status': 'WITNESSED' if witnesses else 'NOT_WITNESSED', 'producerStatus': producer_verdict})
    mcdc = []
    if mode == 'MCDC':
        for line in text_lines(run / 'mcdc-witnesses.txt'):
            f = line.split('\t')
            if f[0] not in ('WITNESS', 'NOT_WITNESSED'):
                continue
            pair = f[3:5] if f[0] == 'WITNESS' else []
            valid = len(pair) == 2 and all(any(t['id'] == i and t['verified'] for t in tests) for i in pair)
            mcdc.append({'decisionId': f[1], 'conditionId': f[2], 'witnessPair': pair,
                         'status': 'WITNESSED' if valid else 'NOT_WITNESSED', 'evidence': f[5:],
                         'source': source_location(run, nodes[f[2]]) if f[2] in nodes else {'status': 'NOT_MAPPED'}})
    known = (run / 'cfg-goals.txt').is_file()
    covered = sum(b['status'] == 'WITNESSED' for b in branches)
    mcovered = sum(c['status'] == 'WITNESSED' for c in mcdc)
    measured = [t for t in tests if t['targetInvocationNanos'] is not None]
    complete_times = len(measured) == len(tests) and bool(tests)
    # Build CFG graph data for frontend visualization
    edge_witness_map = {}
    for t in tests:
        for eid in t['edges']:
            edge_witness_map.setdefault(eid, []).append(t['id'])
    cfg_graph = None
    if nodes:
        cfg_nodes_out = []
        for nid in sorted(nodes):
            cfg_nodes_out.append({'id': nid, 'kind': nodes[nid].get('kind', 'UNKNOWN'),
                                  'source': source_location(run, nodes[nid])})
        cfg_edges_out = []
        for eid in sorted(edges):
            edata = edges[eid]
            is_goal = edata.get('isGoal', False)
            witnesses = edge_witness_map.get(eid, [])
            cfg_edges_out.append({'id': eid, 'from': edata['from'], 'to': edata.get('to', ''),
                                  'kind': edata['kind'], 'isGoal': is_goal,
                                  'witnessed': len(witnesses) > 0 if is_goal else None,
                                  'witnessTests': witnesses})
        cfg_graph = {'nodes': cfg_nodes_out, 'edges': cfg_edges_out,
                     'entry': cfg_meta.get('entry'), 'exit': cfg_meta.get('exit'),
                     'exceptionalExit': cfg_meta.get('exceptionalExit')}
    return {'exploration': raw.get('exploration', 'NOT_COMPLETED'),
            'explorationAlgorithm': raw.get('explorationAlgorithm', 'prefix-negation'),
            'algorithmRevision': raw.get('algorithmRevision', 'HISTORICAL_IMPLICIT_DEFAULT'),
            'explorationStopReason': raw.get('explorationStopReason', 'NONE'),
            'stages': raw.get('stages', {}), 'diagnostics': raw.get('diagnostics', []),
            'rawFullM2': raw.get('fullM2', 'NOT_PRODUCED'), 'tests': tests, 'branches': branches,
            'cfgGraph': cfg_graph,
            'coverage': {'status': raw.get('coverage', {}).get('status', 'NOT_RUN'),
                         'scope': 'CFG goal edges of selected method; not whole-project/line/path coverage',
                         'total': len(branches) if known else None, 'covered': covered if known else None,
                         'percent': covered * 100 / len(branches) if branches else None,
                         'uncovered': [b['id'] for b in branches if b['status'] != 'WITNESSED'],
                         'bounded': raw.get('coverage', {}).get('bounded', False)},
            'mcdc': {'policy': 'MASKING_SHORT_CIRCUIT' if mode == 'MCDC' else 'NOT_APPLICABLE',
                     'conditions': mcdc, 'total': len(mcdc) if mode == 'MCDC' else None,
                     'covered': mcovered if mode == 'MCDC' else None,
                     'percent': mcovered * 100 / len(mcdc) if mcdc else None},
            'targetTiming': {'status': 'COMPLETE' if complete_times else 'INCOMPLETE' if tests else 'NOT_RUN',
                             'totalNanos': sum(t['targetInvocationNanos'] for t in measured) if complete_times else None,
                             'measuredSubtotalNanos': sum(t['targetInvocationNanos'] for t in measured) if measured else None,
                             'measuredCount': len(measured), 'inputCount': len(tests),
                             'scope': 'one original method invocation per generated test; excludes instrumented replay, JVM startup, compilation and assertions',
                             'limitation': 'cold JVM; includes first class initialization and call/clock overhead; not a warmed microbenchmark'}}


def cell(value):
    return str(value).replace('|', '\\|').replace('\n', ' ')


def markdown(report):
    result, metrics = report['result'], report['telemetry']
    cov = result['coverage']
    percent = 'N/A' if cov['percent'] is None else f"{cov['percent']:.2f}%"
    memory = metrics['memory']['peakTreeRssBytes']
    nanos = result['targetTiming']['totalNanos']
    lines = ['# Báo cáo kiểm thử', '', f"Method: `{report['method']}`", '',
             f"Exploration: **{report.get('explorationAlgorithm', 'prefix-negation')}**. Loại test: **{report['coverageMode']}**; trạng thái workflow: **{report['workflowStatus']}**.", '',
             f"Độ phủ cạnh CFG mục tiêu: **{percent}** ({cov['covered']}/{cov['total']}); coverage status: {cov['status']}.",
             f"Thời gian toàn quy trình: **{metrics['workflowSeconds']:.3f} giây** (bao gồm build, CLI và tạo nội dung báo cáo; không gồm khởi động Python và ghi file cuối).",
             'RAM đỉnh tổng RSS quan sát được: **' + (f'{memory / 1048576:.2f} MiB' if memory is not None else 'NOT_MEASURED') + '**.',
             'Tổng thời gian lời gọi method trên Java gốc: **' + (f'{nanos / 1000000:.6f} ms ({nanos} ns)' if nanos is not None else result['targetTiming']['status']) + '**.', '',
             'RAM lấy mẫu mỗi 100 ms cho runner và process con, bao gồm Maven/compiler/JVM/native; shared pages có thể bị tính nhiều lần, peak ngắn có thể bị bỏ lỡ. Thời gian method đo một lần mỗi input, cold JVM và có class initialization/call/clock overhead; không gồm compile/JVM startup/assertion. Không cộng thời gian bản instrumented vào thời gian source gốc.', '',
             '## Các test sinh được', '', '| Test | Lời gọi | Outcome dự kiến | Replay / trace | Thời gian method (ns) |', '|---|---|---|---|---:|']
    if result.get('explorationStopReason') == 'TIME_LIMIT':
        lines[4:4] = ['Exploration đã hết ngân sách 120 giây; các test đã xác minh được giữ lại. Kết quả partial.', '']
    for t in result['tests']:
        lines.append('| ' + ' | '.join(cell(x) for x in [t['id'], t['invocation'], t['predictedOutcome'], t['replay'] + ' / ' + t['branchTrace'], t['targetInvocationNanos'] if t['targetInvocationNanos'] is not None else 'NOT_MEASURED']) + ' |')
    lines += ['', 'Java assertion runners nằm trong `result/input-N/JcatReplay.java`; chưa phải JUnit suite xuất sẵn.', '', '## Nhánh đã phủ và chưa phủ', '', '| Vị trí source | Nội dung source | Hướng cạnh | Trạng thái | Test phủ |', '|---|---|---|---|---|']
    for b in result['branches']:
        loc = b['source']
        lines.append('| ' + ' | '.join(cell(x) for x in [str(loc.get('file', '')) + ':' + str(loc.get('line', '?')), loc.get('snippet', 'NOT_MAPPED'), b['kind'], b['status'], ', '.join(b['witnessTests']) or '—']) + ' |')
    if cov['total'] is None:
        lines += ['', 'CFG goals chưa được tạo; không tính coverage 0% hoặc 100%.']
    elif not cov['uncovered']:
        lines += ['', 'Không còn cạnh mục tiêu chưa có witness.' if cov['total'] else 'Không có cạnh mục tiêu trong graph; coverage percentage N/A.']
    else:
        lines += ['', f"Còn {len(cov['uncovered'])} cạnh chưa có witness; không suy ra infeasible. IDs đầy đủ nằm trong report.json."]
    if report['coverageMode'] == 'MCDC':
        mc = result['mcdc']
        pct = 'N/A' if mc['percent'] is None else f"{mc['percent']:.2f}%"
        lines += ['', '## Masking MC/DC', '', f"Độ phủ điều kiện có cặp witness: **{pct}** ({mc['covered']}/{mc['total']}). Tách riêng với phần trăm cạnh CFG; không phải unique-cause MC/DC.", '', '| Điều kiện / vị trí | Trạng thái | Cặp test | Evidence |', '|---|---|---|---|']
        for c in mc['conditions']:
            loc = c['source']
            label = str(loc.get('file', c['conditionId'])) + ':' + str(loc.get('line', '?')) + ' ' + loc.get('snippet', '')
            lines.append('| ' + ' | '.join(cell(x) for x in [label, c['status'], ' ↔ '.join(c['witnessPair']) or '—', '; '.join(c['evidence'])]) + ' |')
    lines += ['', '## Phạm vi và trạng thái', '', 'Stages: `' + json.dumps(result['stages'], ensure_ascii=False) + '`.', '',
              'Độ phủ chỉ áp dụng method và CFG goals được engine công bố; không phải toàn project, statement/line/path coverage hoặc chứng nhận mọi Java 11 input. Oracle vẫn độc lập với replay/coverage. Bounded prefixes không nhận witness credit.', '',
              f"Raw fullM2: {result['rawFullM2']}. Xem raw result/run-status.json và workflow receipts để phân biệt build/run failure với missing coverage."]
    if report['errors'] or result['diagnostics']:
        lines += ['', 'Diagnostics: ' + '; '.join(report['errors'] + result['diagnostics'])]
    return '\n'.join(lines) + '\n'


def main():
    started = time.monotonic_ns()
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--project', type=Path, default=ROOT / 'finaltool/examples/primitive')
    parser.add_argument('--source', type=Path, help='Defaults to PROJECT/src/main/java')
    parser.add_argument('--method', default='demo.Calculator#classify(IZ)I')
    parser.add_argument('--exploration', help='Installed exploration algorithm ID; default from Java registry')
    parser.add_argument('--classpath', help='Use an explicit installed/tested build classpath')
    parser.add_argument('--coverage', choices=['BRANCH', 'MCDC'], default='BRANCH')
    parser.add_argument('--output', type=Path, help='New report directory; defaults to finaltool/.local/runs/report-*')
    parser.add_argument('--cache', type=Path, default=CACHE)
    parser.add_argument('--native', type=Path, default=NATIVE)
    args = parser.parse_args()
    project = args.project.resolve()
    source = args.source.resolve() if args.source else project / 'src/main/java'
    output = new_output(args.output, 'report-')
    print('OUTPUT=' + str(output), flush=True)
    errors, receipts = [], {}
    code = 1
    sampler = MemorySampler()
    with sampler:
        try:
            if not project.is_dir() or not source.is_dir():
                raise ValueError('PROJECT/SOURCE directory missing')
            if args.classpath:
                cp = args.classpath
                receipts['build'] = {'status': 'EXPLICIT_CLASSPATH', 'classpath': cp}
            else:
                cp, receipts['build'] = build_classpath(output, args.cache)
                if cp is None:
                    raise RuntimeError('BUILD_FAILED: see build/stdout.txt and stderr.txt')
            catalog = discovery(cp, output / 'algorithm-discovery')
            algorithm = validate_algorithm(catalog, args.exploration)
            cli = ['java', '-cp', cp, 'jcat.cli.PrimitiveCheck', str(project), str(source), args.method,
                   str(output / 'result'), str(args.native.resolve()), args.coverage, '--exploration', algorithm]
            receipts['cli'] = command(cli, output / 'cli', ROOT, 240)
            code = receipts['cli']['exitCode']
            if code != 0:
                errors.append('CLI_FAILED: see cli/stderr.txt and result/run-status.json')
        except (OSError, ValueError, RuntimeError) as failure:
            errors.append(str(failure))
        result = read_results(output / 'result', args.method, args.coverage)
        report = {'schema': 'jcat-user-run-report', 'schemaVersion': 1, 'method': args.method,
                  'explorationAlgorithm': locals().get('algorithm', args.exploration),
                  'coverageMode': args.coverage, 'workflowStatus': 'PASS' if code == 0 else 'FAIL',
                  'result': result, 'errors': errors, 'receipts': receipts,
                  'sourceEngine': str(ROOT / 'finaltool/src'), 'runnerSha256': hashlib.sha256(Path(__file__).read_bytes()).hexdigest(),
                  'telemetry': {'workflowSeconds': 0, 'memory': sampler.result()}}
        # Assemble the human-readable body while sampling, then finalize metrics.
        markdown(report)
    report['telemetry'] = {'workflowSeconds': (time.monotonic_ns() - started) / 1e9, 'memory': sampler.result()}
    write_json(output / 'report.json', report)
    (output / 'report.md').write_text(markdown(report), encoding='utf-8')
    print('REPORT=' + str(output / 'report.md'), flush=True)
    print('COVERAGE=' + str(result['coverage']['percent']) + '%', flush=True)
    return 0 if code == 0 else 1


if __name__ == '__main__':
    raise SystemExit(main())
