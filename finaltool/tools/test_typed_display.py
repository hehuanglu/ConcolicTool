import json
import tempfile
import unittest
from pathlib import Path
import run_report as r

class TypedDisplayTest(unittest.TestCase):
    def test_actual_string_and_parameter_order_not_reference_ids(self):
        with tempfile.TemporaryDirectory() as directory:
            run=Path(directory);path=run/'input-0';path.mkdir()
            (run/'run-status.json').write_text(json.dumps({'inputs':[{'id':'input-0','compile':'PASS','replay':'PASS','branchTrace':'PASS'}]}))
            (path/'values.txt').write_text('s:java.lang.String/REFERENCE=3\nx:int/BV32=0\noutcome=0\n')
            (path/'input-parameters.json').write_text(json.dumps([{'id':'z','name':'s','type':'java.lang.String'},{'id':'a','name':'x','type':'int'}]))
            (path/'pre-input-graph.json').write_text(json.dumps({'roots':{'a':{'type':'int','kind':'PRIMITIVE','bits':'0'},'z':{'type':'java.lang.String','kind':'REFERENCE','id':'3'}},'nodes':{'3':{'type':'java.lang.String','units':[65,66,67]}}}))
            test=r.read_results(run,'Sample#f(Ljava/lang/String;I)I','BRANCH')['tests'][0]
            self.assertEqual('Sample.f("ABC", 0)',test['invocation'])
            self.assertEqual('3',test['parameters'][0]['identity'])
    def test_failed_input_without_values_is_not_a_zero_argument_call(self):
        with tempfile.TemporaryDirectory() as directory:
            run=Path(directory);(run/"run-status.json").write_text(json.dumps({"inputs":[{"id":"input-0","compile":"FAIL"}]}))
            invocation=r.read_results(run,"Sample#f(I)I","BRANCH")["tests"][0]["invocation"]
            self.assertIn("chưa khả dụng",invocation)
            self.assertNotEqual("Sample.f()",invocation)

    def test_typed_expected_return_value_is_concrete(self):
        with tempfile.TemporaryDirectory() as directory:
            run=Path(directory);path=run/'input-0';path.mkdir()
            (run/'run-status.json').write_text(json.dumps({'inputs':[{'id':'input-0'}]}))
            (path/'values.txt').write_text('returnType=java.lang.String\noutcome=3\n')
            (path/'expected-post-graph.json').write_text(json.dumps({'roots':{'$outcome':{'type':'java.lang.String','kind':'REFERENCE','id':'r'}},'nodes':{'r':{'type':'java.lang.String','units':[65,66,67]}}}))
            self.assertEqual('"ABC"',r.read_results(run,'Sample#f()Ljava/lang/String;','BRANCH')['tests'][0]['predictedOutcome'])

    def test_strings_keep_utf16_and_escaping(self):
        value={'kind':'REFERENCE','type':'java.lang.String','id':'s'}
        graph={'nodes':{'s':{'type':'java.lang.String','units':[34,92,10,0xd800]}}}
        self.assertEqual('"\\"\\\\\\u000a\\ud800"',r.graph_display(value,graph))
    def test_null_empty_array_wrapper_and_full_long(self):
        self.assertEqual('null',r.graph_display({'kind':'NULL','type':'int[]'},{}))
        for typ,items,expected in [('int[]',[],'[]'),('char[]',[{'kind':'PRIMITIVE','type':'char','bits':'65'}],"['A']"),('java.lang.Boolean',[{'kind':'PRIMITIVE','type':'boolean','bits':'1'}],'Boolean(true)')]:
            self.assertEqual(expected,r.graph_display({'kind':'REFERENCE','type':typ,'id':'r'},{'nodes':{'r':{'type':typ,'elements':items}}}))
        self.assertEqual('9223372036854775807L',r.primitive_display('long','9223372036854775807'))
    def test_nested_int_array_displays_null_jagged_and_shared_rows(self):
        matrix = {'kind': 'REFERENCE', 'type': 'int[][]', 'id': 'matrix'}
        row = {'kind': 'REFERENCE', 'type': 'int[]', 'id': 'row'}
        empty = {'kind': 'REFERENCE', 'type': 'int[]', 'id': 'empty'}
        graph = {'nodes': {
            'matrix': {'type': 'int[][]', 'elements': [row, {'kind': 'NULL', 'type': 'int[]'}, empty, row]},
            'row': {'type': 'int[]', 'elements': [{'kind': 'PRIMITIVE', 'type': 'int', 'bits': '37'}]},
            'empty': {'type': 'int[]', 'elements': []},
        }}
        self.assertEqual('[[37], null, [], <alias row>]', r.graph_display(matrix, graph))
        graph['nodes']['matrix']['elements'][1] = {'kind': 'NULL', 'type': 'long[]'}
        with self.assertRaisesRegex(ValueError, 'ARRAY_ELEMENT_TYPE'):
            r.graph_display(matrix, graph)

    def test_nested_boolean_and_long_are_displayed_as_java_values(self):
        for typ, bits, expected in [('boolean', '1', '[[true]]'), ('long', '9223372036854775807', '[[9223372036854775807L]]')]:
            value = {'kind': 'REFERENCE', 'type': typ + '[][]', 'id': 'a'}
            graph = {'nodes': {
                'a': {'type': typ + '[][]', 'elements': [{'kind': 'REFERENCE', 'type': typ + '[]', 'id': 'row'}]},
                'row': {'type': typ + '[]', 'elements': [{'kind': 'PRIMITIVE', 'type': typ, 'bits': bits}]},
            }}
            self.assertEqual(expected, r.graph_display(value, graph))

    def test_missing_reference_content_is_explicit(self):
        with tempfile.TemporaryDirectory() as directory:
            parameters=[{'name':'s','javaType':'java.lang.String','bits':'3','value':'3'}]
            r.display_parameters(Path(directory),parameters)
            self.assertEqual('UNAVAILABLE',parameters[0]['displayStatus'])
            self.assertNotEqual('3',parameters[0]['value'])
    def test_invalid_primitive_range_and_wrapper_payload_rejected(self):
        with self.assertRaises(ValueError):r.primitive_display("byte", "128")
        with self.assertRaises(ValueError):r.graph_display({"kind":"REFERENCE","type":"java.lang.Integer","id":"r"},{"nodes":{"r":{"type":"java.lang.Integer","elements":[{"kind":"PRIMITIVE","type":"boolean","bits":"1"}]}}})

    def test_malformed_graph_cannot_become_null(self):
        with self.assertRaises(KeyError):
            r.graph_display({'kind':'REFERENCE','type':'java.lang.String','id':'missing'},{'nodes':{}})

if __name__=='__main__':unittest.main()
