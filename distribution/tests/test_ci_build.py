import pathlib
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from audit import DISPATCH_WORKFLOW, audit
from ci_build import DEFAULT_TEST, request, reviewed_source, stage, verify_checkout
from common import Failure, digest, read
from integrate import execute
from releases import require_release_build


class HostedBuildTests(unittest.TestCase):
    def test_only_reviewed_tag_or_exact_commit_can_resolve(self):
        pin = {'commit': 'a' * 40}
        sources = {'kibkib-v0.90.0-r11': pin}
        for value in (pin['commit'], 'kibkib-v0.90.0-r11'):
            self.assertEqual(reviewed_source(value, sources), ('kibkib-v0.90.0-r11', pin))
        for value in ('custom', 'a' * 8, 'a' * 39 + 'b', '--help'):
            with self.assertRaises(Failure):
                reviewed_source(value, sources)

    def test_mode_matrix_and_test_selector(self):
        self.assertEqual(request('windows', 'QUICK', '', False), (DEFAULT_TEST,))
        self.assertEqual(request('windows', 'STANDARD', '', False), ())
        self.assertEqual(request('all', 'FULL', '', False), ())
        self.assertEqual(request('linux', 'FULL', '', False), ())
        for args in (('all', 'STANDARD', '', False), ('linux', 'QUICK', '', True),
                     ('windows', 'FULL', '', True), ('windows', 'QUICK', '-DskipTests', False)):
            with self.assertRaises(Failure):
                request(*args)

    @patch('ci_build.git')
    def test_checkout_rejects_retargeted_tag(self, git):
        pin = {'commit': 'a' * 40, 'tree': 'b' * 40, 'tag_object': 'c' * 40}
        git.side_effect = [pin['commit'], pin['tree'], 'd' * 40]
        with self.assertRaisesRegex(Failure, 'Source identity mismatch'):
            verify_checkout(pathlib.Path('.'), 'kibkib-v0.90.0-r11', pin)

    @patch('audit.git')
    def test_workflow_audit_pins_the_blob_and_only_accepts_custom_dispatch_path(self, git):
        blob = 'a' * 40
        sha = 'b' * 40
        def commands(_, *args):
            if args[0] == 'ls-tree':
                return DISPATCH_WORKFLOW if args[-1] == 'HEAD' else ''
            if args[0] == 'diff':
                return DISPATCH_WORKFLOW
            if args[0] == 'show':
                return 'on: workflow_dispatch'
            return blob if args[-1] == 'HEAD:'+DISPATCH_WORKFLOW else sha
        git.side_effect = commands
        self.assertEqual(audit('.', reviewed_workflow_blob=blob)['findings'], [])
        for reviewed in (None, 'c' * 40):
            with self.assertRaisesRegex(Failure, 'workflow differs'):
                audit('.', reviewed_workflow_blob=reviewed)

    def test_workflow_review_cannot_promote_custom(self):
        with self.assertRaisesRegex(Failure, 'cannot promote'):
            execute('.', {}, '.', promote=True, workflow_infrastructure_only=True)

    def test_only_selected_verified_artifacts_are_exposed(self):
        with tempfile.TemporaryDirectory() as area:
            out = pathlib.Path(area)
            artifacts = []
            for name in ('win.zip', 'setup.exe', 'linux.tar.gz'):
                path = out / name
                path.write_bytes(name.encode())
                artifacts.append({'file': name, 'sha256': digest(path)})
            result = {'artifacts': artifacts, 'qualification_mode': 'FULL'}
            bundle = out / 'bundle'
            stage(out, bundle, result, 'linux', 'FULL', {})
            saved = read(bundle / 'result.json')
            self.assertTrue(saved['hosted_ci'])
            self.assertEqual(saved['artifacts'], artifacts[2:])
            self.assertEqual((bundle/'SHA256SUMS.txt').read_text(), artifacts[2]['sha256'] + '  linux.tar.gz\n')
            self.assertFalse(read(bundle/'qualification.json')['release_qualified'])
            with self.assertRaisesRegex(Failure, 'do not qualify'):
                require_release_build(saved)
            (out/'linux.tar.gz').write_bytes(b'changed')
            with self.assertRaisesRegex(Failure, 'mismatched'):
                stage(out, out/'rejected', result, 'all', 'FULL', {})
