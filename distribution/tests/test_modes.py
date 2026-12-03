import pathlib,sys,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from common import Failure
from integrate import execute,qualification_gates
from build import quick_maven_args,run
from releases import require_release_build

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
    def test_full_keeps_installer_and_sandbox(self):
        mode,gates=qualification_gates(self.manifest('FULL'))
        self.assertEqual(mode,'FULL');self.assertEqual(len(gates),3)
        self.assertIn('--installer',gates[1]['argv'])
    def test_unknown_mode_and_accidental_sandbox_are_rejected(self):
        with self.assertRaises(Failure):qualification_gates(self.manifest('FAST'))
        m=self.manifest('STANDARD');del m['gates'][2]['modes']
        with self.assertRaises(Failure):qualification_gates(m)

    def test_quick_is_default_and_only_runs_targeted_build_and_audit(self):
        selected='example.WidgetTest'
        m=self.manifest()
        m['gates'].append({'name':'other-release-check','argv':['check.py']})
        mode,gates=qualification_gates(m,[selected])
        self.assertEqual('QUICK',mode)
        self.assertEqual(['source-publication-audit','targeted-development-tests'],[g['name'] for g in gates])
        self.assertEqual(['build.py','--mode','QUICK','--test',selected],gates[1]['argv'])
        self.assertIn('-Dtest='+selected,quick_maven_args([selected],['ui.tests']))
        for bad in [[],['*Test'],['example.WidgetTest,OtherTest']]:
            with self.assertRaises(Failure):quick_maven_args(bad)

    def test_quick_rejects_release_actions_before_worktree_access(self):
        with self.assertRaisesRegex(Failure,'cannot promote'):
            execute('.',self.manifest(),'.',promote=True,tests=['example.WidgetTest'])
        with self.assertRaisesRegex(Failure,'Installer and Linux packaging require FULL'):
            run(None,None,linux_archive=True)
        with self.assertRaisesRegex(Failure,'FULL build evidence'):
            require_release_build({'qualification_mode':'QUICK','status':'development-passed'})
        with self.assertRaisesRegex(Failure,'FULL build evidence'):
            require_release_build({'qualification_mode':'STANDARD','status':'passed'})
    def test_standard_cannot_request_installer_even_via_build_api(self):
        with self.assertRaises(Failure):run(None,None,installer=True,mode='STANDARD')
    def test_custom_mode_cannot_skip_required_build(self):
        m=self.manifest('STANDARD');m['distribution']={'channel':'custom'}
        m['gates']=[m['gates'][0]]
        with self.assertRaises(Failure):qualification_gates(m)
