"""Plan by default. --execute creates an isolated candidate; --promote is local only."""
from __future__ import annotations
import argparse,json,os,pathlib,subprocess,sys,uuid
from common import Failure,digest,ensure_clean,git,plan,read,save,timestamp

def qualification_gates(manifest):
    mode=manifest.get('qualification_mode','FULL')
    if mode not in ('STANDARD','FULL'):raise Failure('Unknown qualification mode')
    gates=[]
    for gate in manifest['gates']:
        if mode not in gate.get('modes',['STANDARD','FULL']):continue
        gate={**gate,'argv':list(gate['argv'])}
        if gate['name']=='full-build-and-tests':
            if mode=='STANDARD':gate['argv']=[a for a in gate['argv'] if a!='--installer']
            gate['argv']+=['--mode',mode]
        gates.append(gate)
    if mode=='STANDARD' and any('sandbox_validate.py' in a or a=='--installer' for g in gates for a in g['argv']):
        raise Failure('STANDARD cannot install or run Sandbox')
    if manifest.get('distribution',{}).get('channel')=='custom':
        required={'source-publication-audit','full-build-and-tests'}
        if mode=='FULL':required.add('isolated-installer-and-runtime')
        if not required<={g['name'] for g in gates}:raise Failure('Missing required qualification gate')
    return mode,gates

def reusable_build(path,home,candidate,tree,manifest_file,controller,mode='FULL'):
    path=pathlib.Path(path).resolve();home=pathlib.Path(home).resolve();controller=pathlib.Path(controller).resolve()
    if not path.is_relative_to(home/'build-results'):raise Failure('Reusable build must be inside this workspace')
    b=read(path)
    if b['status']!='passed' or b.get('maven_returncode')!=0:raise Failure('A successful complete Maven build is required for reuse')
    if b['source_sha']!=candidate or b['source_tree']!=tree:raise Failure('Reusable build source differs from this candidate')
    for key,file in [('distribution_manifest_sha256',manifest_file),('toolchain_lock_sha256',controller/'distribution/toolchains.lock.json'),('build_runner_sha256',controller/'distribution/build.py')]:
        if b[key]!=digest(file):raise Failure('Reusable build input changed: '+key)
    if not b['tests']['tests'] or b['tests']['failures'] or b['tests']['errors']:raise Failure('Reusable build lacks passing test evidence')
    if not any(a['file'].endswith('.zip') for a in b['artifacts']):raise Failure('Reusable build lacks the ZIP')
    if mode=='FULL' and not any(a['file'].endswith('-setup.exe') for a in b['artifacts']):raise Failure('FULL requires the installer')
    for artifact in b['artifacts']:
        file=(path.parent/artifact['file']).resolve()
        if not file.is_relative_to(path.parent) or not file.is_file() or digest(file)!=artifact['sha256']:raise Failure('Reusable artifact checksum/path changed')
    return {'result':str(path),'source_sha':candidate}

def documentation_changes_only(paths):
    fixed={'README.md','README.upstream.md','CHANGELOG.md','AGENTS.md','patches.yml',
             'distribution/README.template.md','distribution/render_docs.py','distribution/LINUX-VALIDATION.md'}
    return all(p in fixed or (p.startswith('distribution/patches/') and p.endswith('.md')) for p in paths)

def execute(repo,manifest,home,*,promote=False,controller=None,reuse_build_result=None,documentation_only=False):
    repo=pathlib.Path(repo).resolve();home=pathlib.Path(home).resolve();controller=pathlib.Path(controller or repo).resolve()
    p=plan(repo,manifest)
    mode,gates=qualification_gates(manifest)
    if documentation_only:
        if not manifest.get('public_documentation') or reuse_build_result:raise Failure('Documentation-only requires generated docs and forbids build reuse')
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
        if documentation_only:
            changed=git(wt,'diff','--name-only',old,result['candidate']).splitlines()
            if not documentation_changes_only(changed):raise Failure('Documentation-only would change application files')
            result.update(documentation_only=True,application_equivalent_to=old,qualification_mode='DOCUMENTATION_ONLY')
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
            if evidence['status']!='passed' or evidence['source_sha']!=result['candidate']:raise Failure('Build evidence does not match this candidate')
            reusable_build(build_result,home,result['candidate'],result['tree'],run/'patches.yml',controller,mode)
            result['build_result']=str(build_result)
        if promote:
            # Preserve the former known-good head before atomic compare-and-swap.
            archive='refs/archive/custom/'+old
            git(repo,'update-ref',archive,old)
            git(repo,'update-ref','refs/heads/custom',result['candidate'],old)
            result['promoted']=True
        else:result['promoted']=False
        result.update(status='passed',finished_at=timestamp());save(run/'integration.json',result)
        # A failed run never touches this success pointer or previous artifacts.
        if not documentation_only:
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
    parser.add_argument('--documentation-only',action='store_true',help='Only docs may differ from custom; no build and no qualification pointer update')
    args=parser.parse_args();manifest=read(args.manifest or args.repo/'patches.yml')
    try:
        if args.promote and not args.execute:raise Failure('--promote requires --execute and all gates')
        if args.reuse_build_result and not args.execute:raise Failure('--reuse-build-result requires --execute')
        if args.documentation_only and not args.execute:raise Failure('--documentation-only requires --execute')
        result=execute(args.repo,manifest,args.home,promote=args.promote,reuse_build_result=args.reuse_build_result,documentation_only=args.documentation_only) if args.execute else plan(args.repo,manifest)
        print(json.dumps(result,ensure_ascii=False,indent=2))
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
