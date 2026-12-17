"""Validate candidate source-anchored goldens and inventory actual M2 goals; no execution."""
import argparse
import fnmatch
import json
import re
from pathlib import Path
import sys
import run_m0 as h
import validate_cfg_run as cfg
from source_spans import source_span


def require(condition, code):
    if not condition:
        raise ValueError(code)


def json_object(path):
    def unique(pairs):
        result = {}
        for key, value in pairs:
            require(key not in result, 'DUPLICATE_JSON_KEY')
            result[key] = value
        return result
    return json.loads(path.read_text(), object_pairs_hook=unique)


def read_graph(folder, mode):
    nodes, edges, sites = {}, [], {}
    for line in (folder / ('cfg-' + mode + '.txt')).read_text().splitlines():
        parts = line.split('\t')
        if parts[0] == 'NODE':
            _, node, kind, file, start, length, origin, role = parts
            text = source_span(folder, file, node, int(start), int(length))
            nodes[node] = dict(kind=kind, text=text, file=file, origin=origin, role=role)
        elif parts[0] == 'EDGE':
            edges.append(dict(id=parts[1], source=parts[2], target=parts[3], kind=parts[4]))
        elif parts[0] == 'DECISION_SITE':
            sites[parts[1]] = parts[2]
    return nodes, edges, sites


def text_matches(text, rule, prefix=''):
    exact = rule.get(prefix + 'Exact' if prefix else 'exact')
    contains = rule.get(prefix + 'Contains' if prefix else 'contains')
    require(exact is not None or contains is not None, 'EMPTY_SOURCE_ANCHOR')
    return (exact is None or text == exact) and (contains is None or contains in text)


def trace_patterns(folder, case, measured):
    if 'tracePatterns' not in case:
        return []
    require(case.get('tracePatternScope') == 'PROJECTED_SINGLE_EVALUATION', 'GOLDEN_TRACE_PATTERN_SCOPE')
    patterns = case['tracePatterns']
    require(isinstance(patterns, list) and patterns, 'GOLDEN_TRACE_PATTERN_CONTRACT')
    predicates = case.get('measuredPredicates', [])
    require(predicates and len(predicates) == len(set(predicates)), 'GOLDEN_TRACE_PATTERN_CONTRACT')
    require(all(list(measured.values()).count(p) == 1 for p in predicates), 'GOLDEN_TRACE_PATTERN_ANCHOR')
    signatures = []
    for pattern in patterns:
        require(isinstance(pattern, dict) and isinstance(pattern.get('events'), list), 'GOLDEN_TRACE_PATTERN_CONTRACT')
        signature = []
        for event in pattern['events']:
            require(isinstance(event, dict) and isinstance(event.get('predicate'), str)
                    and type(event.get('value')) is bool, 'GOLDEN_TRACE_PATTERN_CONTRACT')
            require(event['predicate'] in predicates, 'GOLDEN_TRACE_PATTERN_ANCHOR')
            signature.append((event['predicate'], event['value']))
        require(len({p for p, _ in signature}) == len(signature), 'GOLDEN_TRACE_PATTERN_CONTRACT')
        if 'outcome' in pattern:
            require(isinstance(pattern['outcome'], str)
                    and re.fullmatch(r'-?\d+|java\.lang\.ArithmeticException', pattern['outcome']),
                    'GOLDEN_TRACE_PATTERN_CONTRACT')
        signatures.append(signature)
    require(len({tuple(s) for s in signatures}) == len(signatures), 'GOLDEN_TRACE_PATTERN_CONTRACT')
    witnesses = [[] for _ in patterns]
    for path in sorted(folder.glob('input-*/branch-replay/branch-trace.txt')):
        actual = []
        for line in path.read_text().splitlines():
            site, value = line.rsplit('=', 1)
            predicate = measured.get(site)
            if predicate in predicates:
                require(value in ('true', 'false'), 'GOLDEN_TRACE_PATTERN_CONTRACT')
                actual.append((predicate, value == 'true'))
        require(actual in signatures, 'GOLDEN_TRACE_PATTERN_UNEXPECTED')
        index = signatures.index(actual)
        if 'outcome' in patterns[index]:
            values = path.parent.parent / 'values.txt'
            require(values.is_file(), 'MISSING_GOLDEN_VALUES')
            outcomes = [line[len('outcome='):] for line in values.read_text().splitlines()
                        if line.startswith('outcome=')]
            require(outcomes == [patterns[index]['outcome']], 'GOLDEN_TRACE_OUTCOME')
        witnesses[index].append(dict(path=str(path.relative_to(folder)), traceSha256=h.sha(path)))
    require(all(witnesses), 'GOLDEN_TRACE_PATTERN_UNWITNESSED')
    return [dict(events=p['events'], expectedOutcome=p.get('outcome'), witnesses=w)
            for p, w in zip(patterns, witnesses)]


def golden(folder, case, nodes, edges):
    require((folder / 'method.txt').read_text().splitlines()[0] == case['method'], 'METHOD_MISMATCH')
    source = h.ROOT / case['source']
    require(source.is_file(), 'MISSING_CANDIDATE_SOURCE')
    snapshot_files = {n['file'] for n in nodes.values()}
    require(len(snapshot_files) == 1, 'UNEXPECTED_GOLDEN_SOURCE_SET')
    file = next(iter(snapshot_files))
    require(h.sha(folder / 'snapshot' / file) == h.sha(source), 'SOURCE_CHANGED_SINCE_CANDIDATE')
    for rule in case.get('nodes', []):
        matches = [node for node, record in nodes.items()
                   if record['kind'] == rule['kind'] and text_matches(record['text'], rule)]
        require(len(matches) == 1, 'GOLDEN_NODE_NOT_UNIQUE:' + case['id'])
        actual = sorted(e['kind'] for e in edges if e['source'] == matches[0])
        require(actual == sorted(rule['outgoing']), 'GOLDEN_EDGE_KINDS:' + case['id'])
    for connection in case.get('connections', []):
        origins = [node for node, record in nodes.items()
                   if text_matches(record['text'], connection, 'from')]
        destinations = [node for node, record in nodes.items()
                        if record['kind'] == connection['toKind']
                        and text_matches(record['text'], connection, 'to')]
        # Several lowered EVAL nodes may share one source construct and role.
        # Reject ambiguous constructs, while retaining their derived node IDs.
        require(origins and destinations
                and len({(nodes[n]['file'], nodes[n]['origin'], nodes[n]['role']) for n in origins}) == 1
                and len({(nodes[n]['file'], nodes[n]['origin'], nodes[n]['role']) for n in destinations}) == 1,
                'GOLDEN_CONTROL_ANCHOR_NOT_UNIQUE:' + case['id'])
        matches = [e for e in edges if e['kind'] == connection['edge']
                   and e['source'] in origins and e['target'] in destinations]
        require(len(matches) == 1, 'GOLDEN_CONTROL_TARGET:' + case['id'])
    require(sum(e['kind'] == 'THROW' for e in edges) >= case.get('minThrowEdges', 0), 'MISSING_EXCEPTION_EDGES')
    measured = {}
    excluded = []
    for line in (folder / 'instrumented-source/branch-sites.txt').read_text().splitlines()[1:]:
        parts = line.split('\t')
        if parts[0] == 'EXCLUDED_CONSTANT':
            excluded.append(parts[1])
        elif parts[0] not in ('SWITCH_ALTERNATIVE','EXCLUDED_ARITHMETIC_CONSTANT','EXCLUDED_IMPLICIT_ARRAY_LOOP') and \
                '/boolean-value/' not in parts[0] and '/divisor-nonzero/' not in parts[0]:
            # This golden projects CONTROL events. The new channels have
            # independent source/model/ordinal validation, not duplicate
            # control anchors for the same original Boolean expression.
            site, source_file, start, length = parts
            measured[site] = source_span(folder, source_file, site, int(start), int(length))
    for predicate in case.get('measuredPredicates', []):
        require(predicate in measured.values(), 'MISSING_GOLDEN_PROBE:' + predicate)
    if 'excludedConstantSites' in case:
        require(len(excluded) == case['excludedConstantSites'] and not measured, 'CONSTANT_TRACE_POLICY_CHANGED')
    order = case.get('traceOrder', [])
    if 'traceOrder' in case:
        require(isinstance(order, list) and len(order) >= 2
                and all(isinstance(p, str) and p for p in order)
                and len(set(order)) == len(order), 'GOLDEN_TRACE_ORDER_CONTRACT')
        require(all(p in case.get('measuredPredicates', []) and list(measured.values()).count(p) == 1
                    for p in order), 'GOLDEN_TRACE_ORDER_ANCHOR')
        # This contract describes one evaluation, not iteration pairing in loops.
        require(case.get('traceOrderScope', 'SINGLE_EVALUATION') == 'SINGLE_EVALUATION',
                'GOLDEN_TRACE_ORDER_SCOPE')
    witnesses = {pair: [] for pair in zip(order, order[1:])}
    for path in sorted(folder.glob('input-*/branch-replay/branch-trace.txt')):
        events = [measured.get(line.rsplit('=', 1)[0]) for line in path.read_text().splitlines()]
        require(all(events.count(p) <= 1 for p in order), 'GOLDEN_TRACE_ORDER_MULTIPLE_EVALUATIONS')
        for before, after in zip(order, order[1:]):
            if after in events:
                require(before in events and events.index(before) < events.index(after), 'GOLDEN_TRACE_ORDER')
                witnesses[(before, after)].append(str(path.relative_to(folder)))
    require(all(paths for paths in witnesses.values()), 'GOLDEN_TRACE_ORDER_UNWITNESSED')
    return dict(id=case['id'], sourceSha256=h.sha(source), rules=case['rules'],
                tracePatternWitnesses=trace_patterns(folder, case, measured),
                traceOrderWitnesses=[dict(before=a, after=b, paths=paths)
                                     | dict(beforeSite=next(s for s, p in measured.items() if p == a),
                                            afterSite=next(s for s, p in measured.items() if p == b))
                                     for (a, b), paths in witnesses.items()],
                reviewStatus='CANDIDATE_NOT_APPROVED')


def validate(profile, run, selected=False):
    require(profile['schema'] == 'jcat-m2-a03-profile' and profile['schemaVersion'] == 1, 'PROFILE_SCHEMA')
    require(profile['reviewStatus'] == 'CANDIDATE_NOT_APPROVED', 'UNREVIEWED_APPROVAL_CLAIM')
    require(profile['javaRelease'] == 11 and profile['loopBound'] == 3
            and profile['mcdcPolicy'] == 'MASKING_SHORT_CIRCUIT', 'PROFILE_POLICY_CHANGED')
    cases = profile['cases']
    require(cases and len({c['id'] for c in cases}) == len(cases), 'EMPTY_OR_DUPLICATE_GOLDEN')
    require(all(c.get('nodes') or c.get('connections') for c in cases), 'EMPTY_GOLDEN_CONTRACT')
    require(set(profile['sourceHashes']) == {c['source'] for c in cases}, 'GOLDEN_SOURCE_INVENTORY')
    catalog = json_object(h.ROOT / 'acceptance/oracles/candidates.json')
    corpus_sources = {(h.ROOT / 'corpus' / c['category'] / c['id'] / 'input.java').resolve()
                      for c in catalog['cases']}
    for source, expected_hash in profile['sourceHashes'].items():
        path = (h.ROOT / source).resolve()
        require((path.is_relative_to((h.ROOT / 'acceptance/fixtures').resolve()) or path in corpus_sources)
                and path.is_file() and not (h.ROOT / source).is_symlink(), 'GOLDEN_SOURCE_SCOPE')
        require(h.sha(path) == expected_hash, 'GOLDEN_SOURCE_HASH_CHANGED')
    require(profile['baseOracleSha256'] == h.sha(h.ROOT / 'acceptance/oracles/candidates.json')
            and profile['baseApprovalSha256'] == h.sha(h.ROOT / 'acceptance/oracles/approval-v1.json'),
            'BASE_ORACLE_OR_APPROVAL_CHANGED')
    trusted_sources = {h.sha(p) for p in (h.ROOT / 'acceptance/fixtures').glob('*.java')}
    trusted_sources.update(h.sha(p) for p in (h.ROOT / 'corpus').glob('*/*/input.java'))
    folders = sorted(p.parent for p in run.glob('*/run-status.json'))
    require(folders, 'EMPTY_RUN')
    records, exercised = [], set()
    for folder in folders:
        config = dict(line.split('=', 1) for line in (folder / 'coverage-config.txt').read_text().splitlines())
        mode = config['coverage']
        cfg_verdict = cfg.validate(folder)
        nodes, edges, sites = read_graph(folder, mode)
        sources = {file: h.sha(folder / 'snapshot' / file) for file in {n['file'] for n in nodes.values()}}
        require(set(sources.values()) <= trusted_sources, 'SNAPSHOT_NOT_REPOSITORY_FIXTURE')
        report = json_object(folder / 'run-status.json')
        matching = [c for c in cases if fnmatch.fnmatchcase(folder.name, c['selector'])]
        require(len(matching) <= 1, 'AMBIGUOUS_GOLDEN_SELECTION')
        checked = []
        for case in matching:
            require(mode in case['modes'], 'GOLDEN_MODE')
            checked.append(golden(folder, case, nodes, edges))
            exercised.add((case['id'], mode))
        excluded = {line.split('\t')[1] for line in
                    (folder / 'instrumented-source/branch-sites.txt').read_text().splitlines()
                    if line.startswith('EXCLUDED_CONSTANT\t')}
        edge_by_id = {e['id']: e for e in edges}
        bound_nodes = {p['boundNode'] for p in report.get('boundedPaths', [])}
        missing = []
        for edge in report['coverage']['unwitnessedEdgeIds']:
            record = edge_by_id[edge]
            node = nodes[record['source']]
            reason = ('CONSTANT_TRACE_EXCLUDED_REVIEW_REQUIRED' if sites.get(record['source']) in excluded else
                      'BOUND_FRONTIER_NO_INFEASIBILITY_PROOF' if record['source'] in bound_nodes else
                      'NO_OBSERVED_WITNESS')
            missing.append(dict(edge=edge, sourceText=node['text'], origin=node['origin'],
                                role=node['role'], reason=reason, infeasibility='NOT_PRODUCED'))
        records.append(dict(case=folder.name.rsplit('-', 1)[0], repeat=folder.name.rsplit('-', 1)[1],
            run=folder.name, mode=mode, method=(folder / 'method.txt').read_text().splitlines()[0],
            sources=sources,
            golden=checked, coverage=report['coverage']['status'], missingEdges=missing,
            missingMcdc=[dict(condition=c, reason='MASKING_PAIR_NOT_OBSERVED')
                         for c in report['coverage']['missingMcdcConditions']],
            excludedConstants=sorted(excluded), cfgVerdict=cfg_verdict['status'],
            artifacts={name: h.sha(folder / name) for name in
                       ['cfg-' + mode + '.txt', 'cfg-source-map.txt', 'cfg-goals.txt', 'run-status.json',
                        'instrumented-source/branch-sites.txt', 'mcdc-witnesses.txt']}))
    expected = {(c['id'], mode) for c in cases for mode in c['modes']}
    require(exercised == expected, 'GOLDEN_CASE_OR_MODE_NOT_EXERCISED')
    if not selected:
        require(len(records) == 176 and len({r['case'] for r in records}) == 88, 'INCOMPLETE_PINNED_MATRIX')
        require(all({r['repeat'] for r in records if r['case'] == case} == {'1', '2'}
                    for case in {r['case'] for r in records}), 'MISSING_REPEAT')
    return dict(schemaVersion=1, profileRevision=profile['revision'], records=records,
        goldenCaseModes=len(exercised), runs=len(records), partialRuns=sum(r['coverage'] == 'PARTIAL' for r in records),
        configurationsWithoutGolden=sorted({r['case'] for r in records if not r['golden']}),
        goldenReview='CANDIDATE_NOT_APPROVED', fullM2='INCOMPLETE',
        scope='SELECTED_FRESH_EVIDENCE' if selected else 'FULL_SAVED_MATRIX',
        verdict='CONSISTENT_CANDIDATE_NOT_CERTIFIED')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('profile', type=Path)
    parser.add_argument('run', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--selected', action='store_true')
    args = parser.parse_args()
    try:
        result = validate(json_object(args.profile), args.run.resolve(), args.selected)
        result['profileSha256'] = h.sha(args.profile)
        result['checkerSha256'] = h.sha(Path(__file__))
        result['checkerDependencies'] = {p.name: h.sha(p) for p in
                                        [Path(__file__).with_name('source_spans.py'), Path(cfg.__file__)]}
    except (ValueError, AssertionError, KeyError, OSError, TypeError) as error:
        result = dict(verdict='INVALID', error=str(error), fullM2='INCOMPLETE')
    with args.output.open('x') as stream:
        json.dump(result, stream, indent=2, ensure_ascii=False)
        stream.write('\n')
    print(json.dumps({k: v for k, v in result.items() if k != 'records'}))
    return 1 if result['verdict'] == 'INVALID' else 0


if __name__ == '__main__':
    sys.exit(main())
