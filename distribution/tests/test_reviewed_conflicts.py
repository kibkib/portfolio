import pathlib,sys,unittest
from unittest.mock import patch
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from common import Failure
from reviewed_conflicts import apply

class ReviewedConflictTest(unittest.TestCase):
    rule={'path':'ui/messages_cs.properties','base_blob':'a'*40,'ours_blob':'b'*40,'theirs_blob':'c'*40,'resolution_commit':'d'*40,'resolution_blob':'e'*40}
    def test_unknown_conflict_stops(self):
        with self.assertRaises(Failure):apply(None,[])
    def test_changed_input_stops_before_mutation(self):
        with patch('reviewed_conflicts.git',return_value='100644 '+ 'f'*40+' 1\tui/messages_cs.properties') as git:
            with self.assertRaises(Failure):apply(None,[self.rule])
            self.assertEqual(1,git.call_count)
    def test_additional_conflict_stops_before_mutation(self):
        with patch('reviewed_conflicts.git',return_value='100644 '+ 'a'*40+' 1\tui/other_cs.properties') as git:
            with self.assertRaises(Failure):apply(None,[self.rule])
            self.assertEqual(1,git.call_count)
    def test_exact_reviewed_inputs_apply_only_pinned_output(self):
        unmerged='\n'.join('100644 '+self.rule[key]+' '+stage+'\t'+self.rule['path'] for stage,key in [('1','base_blob'),('2','ours_blob'),('3','theirs_blob')])
        with patch('reviewed_conflicts.git',side_effect=[unmerged,'',self.rule['resolution_blob'],'']) as git:
            self.assertEqual([self.rule],apply(None,[self.rule]))
            self.assertEqual((None,'checkout',self.rule['resolution_commit'],'--',self.rule['path']),git.call_args_list[1].args)

if __name__=='__main__':unittest.main()
