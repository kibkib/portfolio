import pathlib,sys,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from common import Failure
from integrate import qualification_gates
from build import run

class ModeTests(unittest.TestCase):
    def manifest(self,mode=None):
        m={'gates':[{'name':'source-publication-audit','argv':['audit.py']},
            {'name':'full-build-and-tests','argv':['build.py','--installer']},
            {'name':'isolated-installer-and-runtime','modes':['FULL'],'argv':['sandbox_validate.py']}]}
        if mode:m['qualification_mode']=mode
        return m
    def test_standard_keeps_full_tests_but_excludes_installation(self):
        mode,gates=qualification_gates(self.manifest('STANDARD'))
        self.assertEqual(mode,'STANDARD')
        self.assertEqual([g['name'] for g in gates],['source-publication-audit','full-build-and-tests'])
        self.assertEqual(gates[1]['argv'],['build.py','--mode','STANDARD'])
    def test_full_is_backward_compatible_default(self):
        mode,gates=qualification_gates(self.manifest())
        self.assertEqual(mode,'FULL');self.assertEqual(len(gates),3)
        self.assertIn('--installer',gates[1]['argv'])
    def test_unknown_mode_and_accidental_sandbox_are_rejected(self):
        with self.assertRaises(Failure):qualification_gates(self.manifest('FAST'))
        m=self.manifest('STANDARD');del m['gates'][2]['modes']
        with self.assertRaises(Failure):qualification_gates(m)
    def test_standard_cannot_request_installer_even_via_build_api(self):
        with self.assertRaises(Failure):run(None,None,installer=True,mode='STANDARD')
    def test_custom_mode_cannot_skip_required_build(self):
        m=self.manifest('STANDARD');m['distribution']={'channel':'custom'}
        m['gates']=[m['gates'][0]]
        with self.assertRaises(Failure):qualification_gates(m)
