"""Regression checks of integration isolation/promotion; synthetic Git data only."""
import copy,json,os,pathlib,shutil,stat,sys,tempfile,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from common import Failure,digest,git,plan,read,save
from integrate import execute,reusable_build
from audit import audit
from build import test_results,verified_maven_witness

class IntegrationTests(unittest.TestCase):
    def setUp(self):
        self.area=pathlib.Path(__file__).parent/'_tmp';self.area.mkdir(exist_ok=True)
        self.root=pathlib.Path(tempfile.mkdtemp(dir=self.area)).resolve()
        self.repo=self.root/'repo';self.repo.mkdir();git(self.repo,'init','-b','master')
        git(self.repo,'config','user.name','Fixture');git(self.repo,'config','user.email','fixture@local.invalid')
        git(self.repo,'config','core.autocrlf','false')
        (self.repo/'value.txt').write_text('base\n',encoding='utf-8');git(self.repo,'add','.');git(self.repo,'commit','-m','base')
        self.base=git(self.repo,'rev-parse','HEAD');git(self.repo,'tag','stable');git(self.repo,'branch','custom')
        self.manifest={'schema_version':1,'upstream':{'tag':'stable','commit':self.base},'distribution':{'data_format_changes':False},'patches':[],
                       'qualification_mode':'STANDARD','gates':[{'name':'test','argv':[sys.executable,'-c','pass']}]}
    def tearDown(self):
        assert self.root.is_relative_to(self.area.resolve())
        def writable(function,path,exc):
            assert pathlib.Path(path).resolve().is_relative_to(self.root)
            os.chmod(path,stat.S_IWRITE);function(path)
        shutil.rmtree(self.root,onerror=writable)
    def patch(self,id,file=None,text='feature\n',base=None,depends=None,order=1):
        start=base or self.base;branch='feature/'+id
        git(self.repo,'switch','-c',branch,start)
        (self.repo/(file or (id+'.txt'))).write_text(text,encoding='utf-8');git(self.repo,'add','.');git(self.repo,'commit','-m',id)
        tip=git(self.repo,'rev-parse','HEAD');git(self.repo,'switch','master')
        return {'id':id,'enabled':True,'status':'reviewed','source_branch':branch,'base':start,'tip':tip,'commits':[tip],'order':order,'depends_on':depends or [],'conflicts_with':[]}
    def test_dependency_order_is_deterministic(self):
        a=self.patch('a',order=20);b=self.patch('b',depends=['a'],order=1)
        self.manifest['patches']=[b,a]
        self.assertEqual(plan(self.repo,self.manifest)['order'],['a','b'])
    def test_missing_dependency_and_cycle_are_rejected(self):
        a=self.patch('a',depends=['missing']);self.manifest['patches']=[a]
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
        b=self.patch('b',depends=['a']);a['depends_on']=['b'];self.manifest['patches']=[a,b]
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_incompatible_patches_are_rejected(self):
        a=self.patch('a');b=self.patch('b');a['conflicts_with']=['b'];self.manifest['patches']=[a,b]
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_moved_feature_ref_is_rejected(self):
        a=self.patch('a');self.manifest['patches']=[a]
        git(self.repo,'switch','feature/a');git(self.repo,'commit','--allow-empty','-m','moved');git(self.repo,'switch','master')
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_same_queue_produces_same_commit_and_can_remove_patch(self):
        self.manifest['patches']=[self.patch('a')]
        one=execute(self.repo,self.manifest,self.root,promote=True)
        two=execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(one['candidate'],two['candidate'])
        self.assertEqual(git(self.repo,'rev-parse','refs/archive/custom/'+self.base),self.base)
        self.manifest['patches']=[]
        empty=execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(empty['candidate'],self.base)
        self.assertEqual(git(self.repo,'rev-parse','custom'),self.base)
    def test_conflict_preserves_last_good_ref_and_pointer(self):
        self.manifest['patches']=[self.patch('a','value.txt','a\n'),self.patch('b','value.txt','b\n')]
        pointer=self.root/'integrations/latest-success.json';save(pointer,{'previous':'keep'})
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(git(self.repo,'rev-parse','custom'),self.base);self.assertEqual(read(pointer),{'previous':'keep'})
    def test_quick_candidate_keeps_both_qualification_pointers(self):
        pointers=[self.root/'integrations/latest-success.json',self.root/'build-results/latest-success.json']
        for pointer in pointers:save(pointer,{'previous':'keep'})
        output=self.root/'build-results/development.json'
        gate = (
            'import json,subprocess;from pathlib import Path;'
            "sha=subprocess.check_output(['git','rev-parse','HEAD'],text=True).strip();"
            "Path(r'%s').write_text(json.dumps(dict(status='development-passed',"
            "source_sha=sha,qualification_mode='QUICK',development_only=True)));"
            "Path(r'{run}/build-result.json').write_text(json.dumps(dict(result=r'%s')))"
        ) % (output,output)
        self.manifest.update(qualification_mode='QUICK',
                             gates=[{'name':'full-build-and-tests','argv':[sys.executable,'-c',gate]}])
        result=execute(self.repo,self.manifest,self.root,tests=['example.WidgetTest'])
        self.assertEqual('development-passed',result['status'])
        self.assertEqual(str(output),result['build_result'])
        self.assertFalse(result['promoted'])
        self.assertEqual(self.base,git(self.repo,'rev-parse','custom'))
        for pointer in pointers:self.assertEqual({'previous':'keep'},read(pointer))
    def test_failed_test_gate_preserves_custom(self):
        self.manifest['patches']=[self.patch('a')];self.manifest['gates'][0]['argv']=[sys.executable,'-c','raise SystemExit(7)']
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(git(self.repo,'rev-parse','custom'),self.base)
    def test_build_may_not_edit_source(self):
        self.manifest['gates'][0]['argv']=[sys.executable,'-c',"from pathlib import Path;Path('value.txt').write_text('changed')"]
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(git(self.repo,'rev-parse','custom'),self.base)
    def test_checked_out_custom_is_not_moved(self):
        git(self.repo,'switch','custom')
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
    def test_expected_tycho_metadata_is_allowed(self):
        self.manifest['gates'][0]['argv']=[sys.executable,'-c',"from pathlib import Path;Path('.tycho-consumer-pom.xml').write_text('<project/>')"]
        result=execute(self.repo,self.manifest,self.root)
        self.assertEqual(result['generated_consumer_poms'],['.tycho-consumer-pom.xml'])
    def test_unexpected_build_output_in_source_is_rejected(self):
        self.manifest['gates'][0]['argv']=[sys.executable,'-c',"from pathlib import Path;Path('unexpected.txt').write_text('unexpected')"]
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
    def test_gate_may_not_replace_candidate_commit(self):
        self.manifest['gates'][0]['argv']=['git','-c','commit.gpgsign=false','commit','--allow-empty','-m','unexpected']
        with self.assertRaises(Failure):execute(self.repo,self.manifest,self.root,promote=True)
        self.assertEqual(git(self.repo,'rev-parse','custom'),self.base)
    def test_enabled_patch_cannot_use_unprotected_baseline_channel(self):
        self.manifest['patches']=[self.patch('a')]
        self.manifest['distribution']['channel']='baseline'
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_distribution_is_recorded_separately_and_applied_last(self):
        feature=self.patch('feature',order=100)
        branding=self.patch('branding',order=-100)
        self.manifest['patches']=[feature]
        self.manifest['distribution_patches']=[branding]
        result=plan(self.repo,self.manifest)
        self.assertEqual(result['order'],['feature','branding'])
        self.assertEqual([p['kind'] for p in result['queue']],['functional','distribution'])
    def test_functional_patch_cannot_depend_on_distribution(self):
        self.manifest['distribution_patches']=[self.patch('branding')]
        self.manifest['patches']=[self.patch('feature',depends=['branding'])]
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_duplicate_gate_names_cannot_overwrite_logs(self):
        self.manifest['gates']*=2
        with self.assertRaises(Failure):plan(self.repo,self.manifest)
    def test_publication_audit_rejects_packages_credentials_and_portfolios(self):
        for id,file,text in [('package','installer.exe','binary'),('credential','token.txt','gh'+'p_'+'A'*30),('portfolio','private.xml','<client>private fixture</client>')]:
            with self.subTest(id=id):
                patch=self.patch(id,file,text)
                with self.assertRaises(Failure):audit(self.repo,patch['source_branch'],self.base)
    def test_build_reuse_requires_exact_inputs_and_unchanged_artifacts(self):
        controller=pathlib.Path(__file__).resolve().parents[2]
        out=self.root/'build-results/verified';out.mkdir(parents=True)
        manifest=self.root/'patches.yml';save(manifest,self.manifest)
        artifacts=[]
        for name in ['custom.zip','custom-setup.exe']:
            p=out/name;p.write_bytes(b'verified fixture')
            artifacts.append({'file':name,'sha256':digest(p)})
        tree=git(self.repo,'rev-parse','HEAD^{tree}')
        record={'status':'passed','maven_returncode':0,'source_sha':self.base,'source_tree':tree,
                'distribution_manifest_sha256':digest(manifest),'toolchain_lock_sha256':digest(controller/'distribution/toolchains.lock.json'),
                'build_runner_sha256':digest(controller/'distribution/build.py'),'tests':{'tests':1,'failures':0,'errors':0},'artifacts':artifacts}
        path=out/'result.json';save(path,record)
        self.assertEqual(reusable_build(path,self.root,self.base,tree,manifest,controller)['source_sha'],self.base)
        for key in ['source_sha','source_tree','distribution_manifest_sha256','toolchain_lock_sha256','build_runner_sha256']:
            with self.subTest(key=key):
                wrong={**record,key:'0'*40};save(path,wrong)
                with self.assertRaises(Failure):reusable_build(path,self.root,self.base,tree,manifest,controller)
        save(path,record);(out/'custom.zip').write_bytes(b'modified')
        with self.assertRaises(Failure):reusable_build(path,self.root,self.base,tree,manifest,controller)
    def test_packaging_resume_rejects_failed_or_changed_maven_evidence(self):
        controller=pathlib.Path(__file__).resolve().parents[2]
        out=self.root/'build-results/witness';(out/'runner').mkdir(parents=True)
        runner=out/'runner/build.py';runner.write_bytes(b'reviewed Maven runner fixture')
        log=out/'maven.log';log.write_text('[INFO] BUILD SUCCESS\n',encoding='utf-8')
        reports=self.repo/'module/target/surefire-reports';reports.mkdir(parents=True)
        xml=reports/'TEST-fixture.xml';xml.write_text('<testsuite tests="1" failures="0" errors="0" skipped="0"/>')
        manifest=self.root/'patches.yml';save(manifest,self.manifest)
        tools=controller/'distribution/toolchains.lock.json'
        record={'status':'failed','maven_returncode':0,'source_sha':self.base,'source_tree':git(self.repo,'rev-parse','HEAD^{tree}'),
                'tests':test_results(self.repo),'distribution_manifest_sha256':digest(manifest),'toolchain_lock_sha256':digest(tools),
                'build_runner_sha256':digest(runner),'command':['mvn','clean','verify','-Ppackage-distro']}
        path=out/'result.json';save(path,record)
        self.assertEqual(verified_maven_witness(path,self.repo,manifest,tools)['maven_returncode'],0)
        for key,value in [('maven_returncode',1),('source_sha','0'*40),('source_tree','0'*40),('distribution_manifest_sha256','changed'),('toolchain_lock_sha256','changed')]:
            with self.subTest(key=key):
                save(path,{**record,key:value})
                with self.assertRaises(Failure):verified_maven_witness(path,self.repo,manifest,tools)
        save(path,{**record,'command':record['command']+['-DskipTests']})
        with self.assertRaises(Failure):verified_maven_witness(path,self.repo,manifest,tools)
        save(path,record);xml.write_text('<testsuite tests="2" failures="0" errors="0" skipped="0"/>')
        with self.assertRaises(Failure):verified_maven_witness(path,self.repo,manifest,tools)

if __name__=='__main__':unittest.main()
