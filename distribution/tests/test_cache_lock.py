import pathlib,sys,tempfile,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from cache_lock import inventory,verify
from common import Failure,save

class CacheTests(unittest.TestCase):
    def test_content_is_verified_and_volatile_locks_are_ignored(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=pathlib.Path(tmp);repo=root/'m2';repo.mkdir()
            (repo/'artifact.jar').write_bytes(b'pinned')
            lock=root/'lock.json';save(lock,{'schema_version':1,'files':inventory(repo)})
            (repo/'download.lastUpdated').write_bytes(b'volatile')
            (repo/'.locks').mkdir();(repo/'.locks'/'download').write_bytes(b'volatile')
            self.assertEqual(verify(repo,lock),1)
    def test_changed_missing_or_added_dependency_is_rejected(self):
        for kind in ['changed','missing','added']:
            with self.subTest(kind=kind),tempfile.TemporaryDirectory() as tmp:
                root=pathlib.Path(tmp);repo=root/'m2';repo.mkdir()
                artifact=repo/'artifact.jar';artifact.write_bytes(b'pinned')
                lock=root/'lock.json';save(lock,{'schema_version':1,'files':inventory(repo)})
                if kind=='changed':artifact.write_bytes(b'changed')
                elif kind=='missing':artifact.unlink()
                else:(repo/'extra.jar').write_bytes(b'extra')
                with self.assertRaises(Failure):verify(repo,lock)
