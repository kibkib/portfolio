import io,json,pathlib,sys,tarfile,tempfile,unittest
from unittest.mock import patch
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from common import Failure,digest
from linux_archive import safe_member,package,inspect
from releases import push_argv,release_section,publish,validate_assets,verify_default_branch

class LinuxPackageTest(unittest.TestCase):
    identity={'archive_root':'portfolio-custom','launcher':'PortfolioPerformanceCustom','release':'kibkib-v0.90.0-r7','java_version':'21.0.5'}
    def fixture(self,path):
        root='portfolio-custom/';runtime='plugins/name.abuchen.zulu.jre.linux.x86_64_21.0.5/jre'
        elf=bytearray(64);elf[:6]=b'\x7fELF\x02\x01';elf[18:20]=(62).to_bytes(2,'little')
        files={'PortfolioPerformanceCustom':bytes(elf),runtime+'/bin/java':bytes(elf),runtime+'/lib/jspawnhelper':bytes(elf),runtime+'/release':b'JAVA_VERSION="21.0.5"\nOS_NAME="Linux"\nOS_ARCH="x86_64"\n','PortfolioPerformanceCustom.ini':('-vm\n'+runtime+'/bin\n-vmargs\n-Dname.abuchen.portfolio.in-app-update=disable\n-Dname.kibkib.portfolio.release=kibkib-v0.90.0-r7\n').encode(),'configuration/config.ini':b'osgi.instance.area.default=@user.home/.PortfolioPerformanceCustom/workspace\neclipse.buildId=kibkib-v0.90.0-r7\n','plugins/org.eclipse.swt.gtk.linux.x86_64_test.jar':b'test'}
        with tarfile.open(path,'w:gz') as tar:
            for name,raw in files.items():
                member=tarfile.TarInfo(root+name);member.size=len(raw);member.mode=0o644;tar.addfile(member,io.BytesIO(raw))
    def test_metadata_only_permissions_are_deterministic(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp=pathlib.Path(tmp);original=tmp/'input.tar.gz';self.fixture(original)
            with self.assertRaises(Failure):inspect(original,self.identity)
            first=package(original,tmp/'a.tar.gz',self.identity,123456789)
            second=package(original,tmp/'b.tar.gz',self.identity,123456789)
            self.assertEqual(digest(tmp/'a.tar.gz'),digest(tmp/'b.tar.gz'))
            self.assertEqual(3,len(first['executable_members']))
            self.assertEqual('not-run',first['runtime_qualification'])
    def test_overwrite_is_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=pathlib.Path(tmp)/'exists.tar.gz';path.touch()
            with self.assertRaises(Failure):package(path,path,self.identity,1)
    def test_unsafe_members_and_links_are_rejected(self):
        for name in ['../bad','/absolute','portfolio-custom/../bad','C:/bad','portfolio-custom\\bad']:
            with self.assertRaises(Failure):safe_member(tarfile.TarInfo(name))
        member=tarfile.TarInfo('portfolio-custom/link');member.type=tarfile.SYMTYPE;member.linkname='../../outside'
        with self.assertRaises(Failure):safe_member(member)

class ReleasePlanTest(unittest.TestCase):
    def test_default_branch_check_rejects_drift_and_missing_admin_access(self):
        state={'full_name':'kibkib/portfolio','id':42,'default_branch':'master','permissions':{'admin':True}}
        approved={'repository_id':42,'expected':'master','target':'custom'}
        with patch('releases.gh_json',return_value=state) as api:
            verify_default_branch(approved)
            state['default_branch']='another-branch'
            with self.assertRaisesRegex(Failure,'default branch changed'):
                verify_default_branch(approved)
            state['permissions']['admin']=False
            with self.assertRaisesRegex(Failure,'admin access'):
                verify_default_branch(approved)
            self.assertTrue(all(call.args==('repos/kibkib/portfolio',) for call in api.call_args_list))

    def test_revoked_plan_stops_before_remote_access(self):
        with tempfile.TemporaryDirectory() as tmp:
            path=pathlib.Path(tmp)/'plan.json';path.write_text('{}')
            path.with_suffix('.json.revoked.json').write_text('{}')
            with patch('releases.verify_origin') as origin,patch('releases.command') as command:
                with self.assertRaisesRegex(Failure,'revoked'):publish('.',path,digest(path),True)
                origin.assert_not_called();command.assert_not_called()
    def test_changelog_uses_only_requested_version(self):
        self.assertEqual('current',release_section('## r7\n\ncurrent\n\n## r6\nold\n','r7'))
        with self.assertRaises(Failure):release_section('## r7\ncurrent','r8')
    def test_explicit_lease_is_only_for_custom(self):
        plan={'updates':[{'ref':'refs/heads/custom','old':'a'*40,'refspec':'refs/heads/custom:refs/heads/custom','force_with_lease':True}]}
        argv=push_argv('.',plan,True)
        self.assertIn('--atomic',argv);self.assertIn('--dry-run',argv)
        self.assertIn('--force-with-lease=refs/heads/custom:'+'a'*40,argv)
        self.assertFalse(any(x in argv for x in ['--all','--mirror','--force']))
        plan['updates'][0]['ref']='refs/heads/master'
        with self.assertRaises(Failure):push_argv('.',plan,False)
    def test_publication_requires_exact_plan_approval(self):
        with tempfile.TemporaryDirectory() as tmp:
            p=pathlib.Path(tmp)/'plan.json';p.write_text(json.dumps({'repository':'kibkib/portfolio'}))
            with patch('releases.command') as command:
                with self.assertRaises(Failure):publish('.',p,'incorrect',True)
                command.assert_not_called()
    def test_asset_tampering_is_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=pathlib.Path(tmp);tag='kibkib-v0.90.0-r7'
            names=[f'PortfolioPerformanceCustom-{tag}-win32-x86_64.zip',f'PortfolioPerformanceCustom-{tag}-setup.exe',f'PortfolioPerformanceCustom-{tag}-linux-gtk-x86_64.tar.gz','SHA256SUMS.txt']
            plan={'tag':tag,'source_commit':'a'*40,'assets':[],'notes_file':str(root/'notes.md')}
            (root/'notes.md').write_text('notes');plan['notes_sha256']=digest(root/'notes.md')
            for name in names:
                p=root/name;p.write_bytes(b'original');plan['assets'].append({'path':str(p),'name':name,'bytes':8,'sha256':digest(p)})
            validate_assets(plan);(root/names[0]).write_bytes(b'tampered')
            with self.assertRaises(Failure):validate_assets(plan)
    def test_changed_draft_is_never_published(self):
        with tempfile.TemporaryDirectory() as tmp:
            root=pathlib.Path(tmp);tag='kibkib-v0.90.0-r7';source='c'*40
            names=[f'PortfolioPerformanceCustom-{tag}-win32-x86_64.zip',f'PortfolioPerformanceCustom-{tag}-setup.exe',f'PortfolioPerformanceCustom-{tag}-linux-gtk-x86_64.tar.gz','SHA256SUMS.txt']
            notes=root/'notes.md';notes.write_text('approved notes');q=root/'qualification.json';q.write_text('{}')
            plan={'repository':'kibkib/portfolio','tag':tag,'source_commit':source,'tag_object':'d'*40,'assets':[],'notes_file':str(notes),'notes_sha256':digest(notes),'qualification_file':str(q),'qualification_sha256':digest(q),'updates':[{'ref':'refs/heads/custom','old':'a'*40,'new':'b'*40,'refspec':'refs/heads/custom:refs/heads/custom','force_with_lease':True}],'protected_refs':{},'existing_tags':{},'remote_release_ids':[]}
            result=root/'result.json'
            result.write_text(json.dumps({'qualification_mode':'FULL','status':'passed','source_sha':source,
                                          'tests':{'tests':1,'failures':0,'errors':0}}))
            plan['build_result']=str(result)
            for name in names:
                p=root/name;p.write_bytes(b'original');plan['assets'].append({'path':str(p),'name':name,'bytes':8,'sha256':digest(p)})
            file=root/'plan.json';file.write_text(json.dumps(plan))
            draft={'id':1,'tag_name':tag,'draft':True,'body':'approved notes','assets':[{'id':i,'name':n} for i,n in enumerate(names)]}
            def execute(argv,check=True):
                if argv[:3]==['gh','release','download']:
                    dest=pathlib.Path(argv[argv.index('--dir')+1])
                    for name in names:(dest/name).write_bytes(b'original')
            def local_git(repo,*args,**kwargs):
                if args==('rev-parse',tag+'^{commit}'):return source
                if args==('rev-parse',tag):return plan['tag_object']
                return 'b'*40
            from types import SimpleNamespace
            with patch('releases.verify_origin'),patch('releases.newest_local_release',return_value=tag),patch('releases.git',side_effect=local_git),patch('releases.audit'),patch('releases.remote_refs',side_effect=[{'refs/heads/custom':'a'*40},{'refs/heads/custom':'b'*40}]),patch('releases.gh_json',side_effect=[[],{'workflows':[]},draft,[draft],{**draft,'body':'unapproved replacement'}]),patch('releases.command',side_effect=execute) as commands:
                with self.assertRaisesRegex(Failure,'Verified draft changed'):publish(root,file,digest(file),True)
                self.assertFalse(any(c.args[0][:3]==['gh','release','edit'] for c in commands.call_args_list))

if __name__=='__main__':unittest.main()
