"""Plan by default. --execute creates an isolated candidate; --promote is local only."""
from __future__ import annotations
import argparse,json,os,pathlib,re,subprocess,sys,uuid
from common import Failure,digest,ensure_clean,git,plan,read,save,timestamp

def qualification_gates(manifest,tests=(),modules=(),windows_zip=False):
    mode=manifest.get('qualification_mode','QUICK')
    if mode not in ('QUICK','STANDARD','FULL'):raise Failure('Unknown qualification mode')
    if mode=='QUICK':
        from build import quick_maven_args
        quick_maven_args(tests,modules)
    elif tests or modules or windows_zip:
        raise Failure('Test selection and optional ZIP are QUICK-only')
    gates=[]
    for gate in manifest['gates']:
        if mode=='QUICK':
            if gate['name'] not in {'source-publication-audit','full-build-and-tests'}:continue
        elif mode not in gate.get('modes',['STANDARD','FULL']):continue
        gate={**gate,'argv':list(gate['argv'])}
        if gate['name']=='full-build-and-tests':
            if mode!='FULL':gate['argv']=[a for a in gate['argv'] if a not in {'--installer','--linux-archive'}]
            gate['argv']+=['--mode',mode]
            if mode=='QUICK':
                gate['name']='targeted-development-tests'
                gate['argv']+=[v for test in tests for v in ('--test',test)]
                gate['argv']+=[v for module in modules for v in ('--module',module)]
                if windows_zip:gate['argv'].append('--windows-zip')
        gates.append(gate)
    if mode!='FULL' and any('sandbox_validate.py' in a or a in {'--installer','--linux-archive'} for g in gates for a in g['argv']):
        raise Failure('Installer, Sandbox and Linux packaging require FULL')
    if manifest.get('distribution',{}).get('channel')=='custom':
        required={'source-publication-audit','targeted-development-tests' if mode=='QUICK' else 'full-build-and-tests'}
        if mode=='FULL':required.add('isolated-installer-and-runtime')
        if not required<={g['name'] for g in gates}:raise Failure('Missing required qualification gate')
    return mode,gates

def reusable_build(path,home,candidate,tree,manifest_file,controller,mode='FULL'):
    path=pathlib.Path(path).resolve();home=pathlib.Path(home).resolve();controller=pathlib.Path(controller).resolve()
    if not path.is_relative_to(home/'build-results'):raise Failure('Reusable build must be inside this workspace')
    b=read(path)
    if mode=='QUICK' or b.get('qualification_mode')=='QUICK' or b.get('development_only'):raise Failure('QUICK evidence cannot be reused for qualification')
    if b['status']!='passed' or b.get('maven_returncode')!=0:raise Failure('A successful complete Maven build is required for reuse')
    if b['source_sha']!=candidate or b['source_tree']!=tree:raise Failure('Reusable build source differs from this candidate')
    for key,file in [('distribution_manifest_sha256',manifest_file),('toolchain_lock_sha256',controller/'distribution/toolchains.lock.json'),('build_runner_sha256',controller/'distribution/build.py')]:
        if b[key]!=digest(file):raise Failure('Reusable build input changed: '+key)
    if not b['tests']['tests'] or b['tests']['failures'] or b['tests']['errors']:raise Failure('Reusable build lacks passing test evidence')
    if not any(a['file'].endswith('.zip') for a in b['artifacts']):raise Failure('Reusable build lacks the ZIP')
    if mode=='FULL' and not any(a['file'].endswith('-setup.exe') for a in b['artifacts']):raise Failure('FULL requires the installer')
    if mode=='FULL' and read(manifest_file)['distribution'].get('channel')=='custom' and not any(a['file'].endswith('.tar.gz') for a in b['artifacts']):
        raise Failure('Custom FULL requires the Linux archive')
    for artifact in b['artifacts']:
        file=(path.parent/artifact['file']).resolve()
        if not file.is_relative_to(path.parent) or not file.is_file() or digest(file)!=artifact['sha256']:raise Failure('Reusable artifact checksum/path changed')
    return {'result':str(path),'source_sha':candidate}

def documentation_changes_only(paths):
    fixed={'README.md','README.upstream.md','CHANGELOG.md','AGENTS.md','patches.yml',
             'distribution/README.template.md','distribution/render_docs.py','distribution/LINUX-VALIDATION.md',
             'distribution/screenshots/README.md','distribution/CI-BUILDS.md'}
    screenshot = re.compile(r'distribution/screenshots/[a-z0-9]+(?:-[a-z0-9]+)*\.(?:png|webp|jpg|jpeg)')
    return all(p in fixed or (p.startswith('distribution/patches/') and p.endswith('.md'))
               or screenshot.fullmatch(p) for p in paths)

def execute(repo,manifest,home,*,promote=False,controller=None,reuse_build_result=None,documentation_only=False,
            workflow_infrastructure_only=False,tests=(),modules=(),windows_zip=False):
    audit_only = documentation_only or workflow_infrastructure_only
    if workflow_infrastructure_only and (documentation_only or promote):
        raise Failure('Workflow infrastructure review is isolated and cannot promote custom')
    repo=pathlib.Path(repo).resolve();home=pathlib.Path(home).resolve();controller=pathlib.Path(controller or repo).resolve()
    quick=manifest.get('qualification_mode','QUICK')=='QUICK' and not audit_only
    if quick and (promote or reuse_build_result):raise Failure('QUICK cannot promote custom or reuse qualified evidence')
    p=plan(repo,manifest)
    gate_manifest={**manifest,'qualification_mode':'STANDARD'} if audit_only else manifest
    mode,gates=qualification_gates(gate_manifest,tests,modules,windows_zip)
    if audit_only:
        if not manifest.get('public_documentation') or reuse_build_result or manifest.get('qualification_mode')=='QUICK':
            raise Failure('Documentation-only requires generated release docs and forbids QUICK or build reuse')
        gates=[g for g in gates if g['name']=='source-publication-audit']
        if not gates:raise Failure('Documentation-only still requires the source audit')
    ensure_clean(repo)
    old=git(repo,'rev-parse','refs/heads/custom')
    worktrees=git(repo,'worktree','list','--porcelain')
    if promote and 'branch refs/heads/custom' in worktrees:raise Failure('custom is checked out; refuse to move its ref')
    run=home/'integrations'/uuid.uuid4().hex
    run.mkdir(parents=True,exist_ok=False);wt=run/'source'
    if not wt.resolve().is_relative_to(home):raise Failure('Candidate path escapes workspace')
    result={**p,'qualification_mode':mode,'started_at':timestamp(),'status':'running','previous_custom':old,'worktree':str(wt),'gates':[],'controller_sha':git(controller,'rev-parse','HEAD')}
    save(run/'patches.yml',manifest)
    save(run/'integration.json',result)
    try:
        git(repo,'worktree','add','--detach',wt,p['base'])
        for index,item in enumerate(p['queue'],1):
            picked=git(wt,'cherry-pick','--no-commit',item['sha'],check=False)
            if picked.returncode:
                from reviewed_conflicts import apply
                reviewed=apply(wt,item.get('reviewed_conflicts',[]))
                result.setdefault('applied_reviewed_conflicts',[]).extend(reviewed)
                save(run/'integration.json',result)
            if not git(wt,'diff','--cached','--name-only'):raise Failure('Patch is empty/already present: '+item['patch'])
            git(wt,'-c','core.hooksPath='+str(run/'no-hooks'),'commit','--reuse-message='+item['sha'],extra_env={
                'GIT_COMMITTER_NAME':'PP Integration','GIT_COMMITTER_EMAIL':'pp-integration@local.invalid',
                'GIT_COMMITTER_DATE':f'@{p["epoch"]+index} +0000'})
        if manifest.get('public_documentation'):
            from render_docs import render
            files=render(wt,manifest,controller/'distribution/patches')
            git(wt,'add','--',*files)
            git(wt,'-c','user.name=PP Documentation','-c','user.email=pp-documentation@local.invalid',
                'commit','-m','Generate public distribution documentation from pinned patches',extra_env={
                    'GIT_AUTHOR_DATE':f'@{p["epoch"]+len(p["queue"])+1} +0000',
                    'GIT_COMMITTER_DATE':f'@{p["epoch"]+len(p["queue"])+1} +0000'})
        result['candidate']=git(wt,'rev-parse','HEAD');result['tree']=git(wt,'rev-parse','HEAD^{tree}')
        if audit_only:
            changed=git(wt,'diff','--name-only',old,result['candidate']).splitlines()
            if workflow_infrastructure_only:
                from audit import DISPATCH_WORKFLOW
                allowed={DISPATCH_WORKFLOW,'distribution/actions-controller.txt','distribution/linux-smoke.sh'}
                changed=[path for path in changed if path not in allowed]
            if not documentation_changes_only(changed):raise Failure('Documentation-only would change application files')
            result.update(application_equivalent_to=old)
            if workflow_infrastructure_only:
                result.update(workflow_infrastructure_only=True,qualification_mode='WORKFLOW_INFRASTRUCTURE_ONLY')
            else:
                result.update(documentation_only=True,qualification_mode='DOCUMENTATION_ONLY')
        reuse=reusable_build(reuse_build_result,home,result['candidate'],result['tree'],run/'patches.yml',controller,mode) if reuse_build_result else None
        if reuse and not any(g['name']=='full-build-and-tests' for g in manifest['gates']):raise Failure('The manifest has no full-build gate to reuse')
        if reuse:result['reused_build_result']=reuse['result']
        substitutions={'python':sys.executable,'controller':str(controller),'worktree':str(wt),'home':str(home),'run':str(run),'manifest':str(run/'patches.yml'),'baseline':p['base']}
        for gate in gates:
            argv=[arg.format_map(substitutions) for arg in gate['argv']]
            logfile=run/(gate['name']+'.log')
            with logfile.open('w',encoding='utf-8') as log:
                if reuse and gate['name']=='full-build-and-tests':
                    save(run/'build-result.json',reuse);log.write('Reused complete verified build and tests: '+reuse['result']+'\n');code=0
                else:code=subprocess.run(argv,cwd=wt,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW if os.name=='nt' else 0).returncode
            record={'name':gate['name'],'argv':argv,'returncode':code,'log':str(logfile)}
            if reuse and gate['name']=='full-build-and-tests':record['reused_build_result']=reuse['result']
            result['gates'].append(record)
            save(run/'integration.json',result)
            if code:raise Failure('Gate failed: '+gate['name'])
        result['generated_consumer_poms']=ensure_clean(wt)
        if git(wt,'rev-parse','HEAD')!=result['candidate']:raise Failure('Gate changed the candidate commit')
        build_pointer=run/'build-result.json'
        if build_pointer.exists():
            built=read(build_pointer);build_result=pathlib.Path(built['result']).resolve()
            if not build_result.is_relative_to(home/'build-results'):raise Failure('Build evidence escaped the designated output directory')
            evidence=read(build_result)
            expected_status='development-passed' if quick else 'passed'
            if evidence['status']!=expected_status or evidence['source_sha']!=result['candidate']:raise Failure('Build evidence does not match this candidate')
            if quick:
                if evidence.get('qualification_mode')!='QUICK' or not evidence.get('development_only'):
                    raise Failure('Missing QUICK evidence')
            else:
                reusable_build(build_result,home,result['candidate'],result['tree'],run/'patches.yml',controller,mode)
            result['build_result']=str(build_result)
        if quick and not build_pointer.exists():raise Failure('Missing targeted build result pointer')
        if promote:
            # Preserve the former known-good head before atomic compare-and-swap.
            archive='refs/archive/custom/'+old
            git(repo,'update-ref',archive,old)
            git(repo,'update-ref','refs/heads/custom',result['candidate'],old)
            result['promoted']=True
        else:result['promoted']=False
        result.update(status='development-passed' if quick else 'passed',finished_at=timestamp());save(run/'integration.json',result)
        # A failed run never touches this success pointer or previous artifacts.
        if not audit_only and not quick:
            save(home/'integrations/latest-success.json',{'manifest':str(run/'integration.json'),'candidate':result['candidate'],'promoted':result['promoted']})
            if build_pointer.exists():save(home/'build-results/latest-success.json',built)
        return result
    except BaseException as exc:
        result.update(status='failed',error=str(exc),finished_at=timestamp());save(run/'integration.json',result)
        raise

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--repo',type=pathlib.Path,default=pathlib.Path(__file__).resolve().parents[1])
    parser.add_argument('--manifest',type=pathlib.Path)
    parser.add_argument('--home',type=pathlib.Path,required=True)
    parser.add_argument('--execute',action='store_true');parser.add_argument('--promote',action='store_true')
    parser.add_argument('--reuse-build-result',type=pathlib.Path)
    parser.add_argument('--mode',choices=['QUICK','STANDARD','FULL'])
    parser.add_argument('--test',action='append',default=[])
    parser.add_argument('--module',action='append',default=[])
    parser.add_argument('--windows-zip',action='store_true')
    parser.add_argument('--json',action='store_true',help='Print the full execution record')
    parser.add_argument('--documentation-only',action='store_true',help='Only docs may differ from custom; no build and no qualification pointer update')
    parser.add_argument('--workflow-infrastructure-only',action='store_true',
                        help='Review only the Custom workflow, its helpers and docs; no build or promotion')
    args=parser.parse_args();manifest=read(args.manifest or args.repo/'patches.yml')
    if args.mode or (not args.manifest and not (args.documentation_only or args.workflow_infrastructure_only)):
        manifest={**manifest,'qualification_mode':args.mode or 'QUICK'}
    try:
        if args.promote and not args.execute:raise Failure('--promote requires --execute and all gates')
        if args.reuse_build_result and not args.execute:raise Failure('--reuse-build-result requires --execute')
        if (args.documentation_only or args.workflow_infrastructure_only) and not args.execute:
            raise Failure('Audit-only flags require --execute')
        result=execute(args.repo,manifest,args.home,promote=args.promote,reuse_build_result=args.reuse_build_result,documentation_only=args.documentation_only,workflow_infrastructure_only=args.workflow_infrastructure_only,tests=args.test,modules=args.module,windows_zip=args.windows_zip) if args.execute else plan(args.repo,manifest)
        if args.execute and not args.json:
            result={k:result[k] for k in ('status','qualification_mode','candidate','worktree','build_result','promoted') if k in result}
        print(json.dumps(result,ensure_ascii=False,indent=2))
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
