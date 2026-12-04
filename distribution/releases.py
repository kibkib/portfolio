"""Prepare immutable Release assets and an approval-bound explicit publication plan.

Preparation never writes to GitHub. Publication requires both --execute and the
SHA-256 of the exact approved plan. No implicit tags, clobber, push-all or Actions.
"""
import argparse,json,pathlib,re,shutil,subprocess,tempfile
from common import Failure,git,read,save,digest,timestamp
from audit import audit

REPOSITORY='kibkib/portfolio'
RELEASE_TAG=re.compile(r'kibkib-v(\d+)\.(\d+)\.(\d+)-r(\d+)$')

def verify_origin(repo):
    url=git(repo,'remote','get-url','--push','origin')
    if url not in ['https://github.com/kibkib/portfolio.git','https://github.com/kibkib/portfolio','git@github.com:kibkib/portfolio.git']:
        raise Failure('Origin push URL is not the approved kibkib/portfolio fork')
    return url

def command(argv,check=True):
    p=subprocess.run(list(map(str,argv)),capture_output=True,text=True,encoding='utf-8',errors='replace')
    if check and p.returncode:raise Failure('Command failed: '+str(argv[0])+' '+p.stderr.strip())
    return p

def remote_refs(repo):
    return {ref:sha for sha,ref in (line.split() for line in git(repo,'ls-remote','--heads','--tags','origin').splitlines())}

def gh_json(*args):return json.loads(command(['gh','api',*args]).stdout)

def release_section(changelog,tag):
    match=re.search(r'^## '+re.escape(tag)+r'\s*\n(.*?)(?=^## |\Z)',changelog,re.S|re.M)
    if not match:raise Failure('Release is missing from CHANGELOG.md')
    return match.group(1).strip()

def newest_local_release(repo):
    tags=git(repo,'tag','--list','kibkib-v*').splitlines()
    parsed=[(tuple(map(int,m.groups())),tag) for tag in tags if (m:=RELEASE_TAG.fullmatch(tag))]
    if not parsed:raise Failure('No qualified Custom release tags')
    return max(parsed)[1]

def validate_assets(plan):
    expected=plan['source_commit'];tag=plan['tag']
    if not RELEASE_TAG.fullmatch(tag):raise Failure('Invalid Custom tag')
    if len(plan['assets'])!=4:raise Failure('Expected three platform packages and SHA256SUMS.txt')
    names=set()
    for asset in plan['assets']:
        path=pathlib.Path(asset['path'])
        if path.name!=asset['name'] or path.name in names or not path.is_file():raise Failure('Invalid asset path/name')
        names.add(path.name)
        if path.stat().st_size!=asset['bytes'] or digest(path)!=asset['sha256']:raise Failure('Release asset changed: '+path.name)
    required={f'PortfolioPerformanceCustom-{tag}-win32-x86_64.zip',f'PortfolioPerformanceCustom-{tag}-setup.exe',f'PortfolioPerformanceCustom-{tag}-linux-gtk-x86_64.tar.gz','SHA256SUMS.txt'}
    if names!=required:raise Failure('Release assets do not match the approved version/platform set')
    if digest(pathlib.Path(plan['notes_file']))!=plan['notes_sha256']:raise Failure('Release notes changed')

def default_branch_state():
    state=gh_json('repos/'+REPOSITORY)
    if state['full_name']!=REPOSITORY or not state.get('permissions',{}).get('admin'):
        raise Failure('Repository admin access is required to change its default branch')
    return {'repository_id':state['id'],'expected':state['default_branch'],'target':'custom'}

def verify_default_branch(change):
    if change != default_branch_state():
        raise Failure('Repository or default branch changed; approve a new plan')

def require_release_build(built):
    if built.get('hosted_ci'):
        raise Failure('GitHub Actions artifacts do not qualify for release')
    if built.get('qualification_mode')!='FULL' or built.get('development_only'):
        raise Failure('Publication requires FULL build evidence')
    if built['status']!='passed' or built['tests']['failures'] or built['tests']['errors'] or not built['tests']['tests']:
        raise Failure('Successful build/tests required')

def prepare(repo,build_result,qualification,output,make_custom_default=False):
    repo=pathlib.Path(repo).resolve();build_result=pathlib.Path(build_result).resolve();output=pathlib.Path(output).resolve()
    if output.exists():raise Failure('Publication preparation directory already exists')
    worktrees=[pathlib.Path(line.removeprefix('worktree ')).resolve() for line in git(repo,'worktree','list','--porcelain').splitlines() if line.startswith('worktree ')]
    if any(output.is_relative_to(worktree) for worktree in worktrees):raise Failure('Release binaries must remain outside every Git worktree')
    built=read(build_result)
    require_release_build(built)
    verify_origin(repo)
    scope=read(qualification);source=built['source_sha'];tag=built['custom_identity']['release']
    if git(repo,'rev-parse',tag+'^{commit}')!=source or newest_local_release(repo)!=tag:raise Failure('Only the newest qualified source tag may have a Release')
    if scope['source_commit']!=source:raise Failure('Qualification is for a different source commit')
    if not scope['windows']['status']=='passed':raise Failure('Windows packaging/runtime qualification is incomplete')
    if scope['linux']['status'] not in ['runtime-tested','static-only']:raise Failure('Linux qualification is unspecified')
    output.mkdir(parents=True,exist_ok=False)
    assets=[]
    for entry in built['artifacts']:
        path=build_result.parent/entry['file']
        if digest(path)!=entry['sha256']:raise Failure('Packaged artifact checksum differs')
        dest=output/path.name;shutil.copy2(path,dest)
        assets.append({'name':dest.name,'path':str(dest),'bytes':dest.stat().st_size,'sha256':digest(dest)})
    if len(assets)!=3:raise Failure('All three platform artifacts are required')
    sums=output/'SHA256SUMS.txt';sums.write_text(''.join(a['sha256']+'  '+a['name']+'\n' for a in sorted(assets,key=lambda a:a['name'])),encoding='utf-8',newline='\n')
    assets.append({'name':sums.name,'path':str(sums),'bytes':sums.stat().st_size,'sha256':digest(sums)})
    body=release_section(git(repo,'show',source+':CHANGELOG.md'),tag)
    notes=output/'RELEASE-NOTES.md'
    notes.write_text('# Portfolio Performance Custom '+tag+'\n\n'+body+'\n\n## Packages and verification\n\n'
        +'- All three packages use source commit `'+source+'` and include the platform-specific Zulu 21.0.5 runtime.\n'
        +'- Windows x86_64: portable ZIP and EXE installer. Linux GTK x86_64: tar.gz.\n'
        +'- Full Maven suite: '+str(built['tests']['tests'])+' cases, 0 failures/errors, '+str(built['tests']['skipped'])+' existing upstream skip. Tests are reused from the exact qualified source; packaging did not rerun them.\n'
        +'- Windows qualification: '+scope['windows']['summary']+'\n'
        +'- Linux qualification: '+scope['linux']['summary']+'\n'
        +('- User verification: '+scope['user_verification']['summary']+'\n' if 'user_verification' in scope else '')
        +'- Verify downloads using SHA256SUMS.txt. The official in-app updater is disabled; no Custom updater or GitHub Actions was activated.\n',encoding='utf-8')
    remote=remote_refs(repo);local={ref:sha for ref,sha in (line.split() for line in git(repo,'for-each-ref','--format=%(refname) %(objectname)','refs/heads','refs/tags/kibkib*').splitlines())}
    updates=[];unchanged=[]
    for ref,sha in sorted(local.items()):
        if not (ref.startswith(('refs/heads/feature/','refs/heads/upstream-pr/','refs/heads/integration-resolution/','refs/tags/kibkib-v')) or ref=='refs/heads/custom'):continue
        old=remote.get(ref)
        if old==sha:unchanged.append({'ref':ref,'sha':sha});continue
        if ref.startswith('refs/tags/') and old:raise Failure('Published tag differs; will never overwrite: '+ref)
        nonfast=False
        if old and not ref.startswith('refs/tags/'):
            nonfast=git(repo,'merge-base','--is-ancestor',old,sha,check=False).returncode!=0
            if nonfast and ref!='refs/heads/custom':raise Failure('Non-fast-forward is allowed only for generated custom')
            if nonfast and old not in {value for key,value in remote.items() if key.startswith('refs/tags/kibkib-v')}:
                raise Failure('Previous remote custom must first be retained by an immutable release tag')
        audit(repo,ref)
        updates.append({'ref':ref,'old':old,'new':sha,'refspec':ref+':'+ref,'force_with_lease':nonfast})
    protected={r:remote.get(r) for r in ['refs/heads/master','refs/heads/upstream-baseline']}
    current_releases=gh_json('repos/'+REPOSITORY+'/releases')
    if any(r['tag_name']==tag for r in current_releases):raise Failure('This Release already exists; preserve it and create an explicit recovery plan')
    workflows=gh_json('repos/'+REPOSITORY+'/actions/workflows')['workflows']
    active=[w['path'] for w in workflows if w['state']=='active']
    if active:raise Failure('Active remote workflows require trigger review before source publication: '+str(active))
    plan={'schema_version':1,'created_at':timestamp(),'repository':REPOSITORY,'tag':tag,'source_commit':source,'tag_object':git(repo,'rev-parse',tag),'custom_documentation_head':git(repo,'rev-parse','custom'),'build_result':str(build_result),'qualification_file':str(pathlib.Path(qualification).resolve()),'qualification_sha256':digest(qualification),'qualification':scope,'updates':updates,'unchanged_managed_refs':unchanged,'protected_refs':protected,'existing_tags':{r:s for r,s in remote.items() if r.startswith('refs/tags/kibkib-')},'assets':assets,'notes_file':str(notes),'notes_sha256':digest(notes),'remote_release_ids':sorted(r['id'] for r in current_releases),'remote_active_workflows':active,'publication_order':['audit and exact ref checks','atomic explicit dry-run','atomic explicit push, custom lease only','verify all remote refs','create draft for existing tag','upload assets without clobber','download and verify uploaded assets','publish verified draft as latest'],'requires_new_explicit_user_approval':True,'executed':False}
    if make_custom_default:
        plan['default_branch_change']=default_branch_state()
        plan['publication_order'].append('verify custom and set it as the default branch after Release verification')
    plan['build_result_sha256']=digest(build_result)
    validate_assets(plan);save(output/'publication-plan.json',plan)
    print(json.dumps({'plan':str(output/'publication-plan.json'),'approval_sha256':digest(output/'publication-plan.json'),'refs_to_publish':len(updates),'tag':tag,'assets':[a['name'] for a in assets]}))
    return plan

def push_argv(repo,plan,dry_run):
    args=['git','-C',str(repo),'push','--atomic']
    if dry_run:args.append('--dry-run')
    for item in plan['updates']:
        if item['force_with_lease']:
            if item['ref']!='refs/heads/custom' or not item['old']:raise Failure('Invalid custom lease')
            args.append('--force-with-lease='+item['ref']+':'+item['old'])
    return args+['origin']+[i['refspec'] for i in plan['updates']]

def publish(repo,path,approval,execute=False):
    repo=pathlib.Path(repo).resolve();path=pathlib.Path(path).resolve();plan=read(path)
    if path.with_suffix(path.suffix+'.revoked.json').exists():raise Failure('Publication plan revoked; prepare and approve a new plan')
    if plan['repository']!=REPOSITORY or not approval or digest(path)!=approval:raise Failure('Exact approved plan SHA-256 required')
    if plan.get('build_result_sha256') and digest(plan['build_result'])!=plan['build_result_sha256']:
        raise Failure('Publication build evidence changed')
    built=read(plan['build_result'])
    require_release_build(built)
    if built['source_sha']!=plan['source_commit']:raise Failure('Publication build source changed')
    verify_origin(repo)
    validate_assets(plan)
    if digest(plan['qualification_file'])!=plan['qualification_sha256']:raise Failure('Qualification changed')
    if newest_local_release(repo)!=plan['tag'] or git(repo,'rev-parse',plan['tag']+'^{commit}')!=plan['source_commit'] or git(repo,'rev-parse',plan['tag'])!=plan['tag_object']:raise Failure('Qualified release tag changed')
    remote=remote_refs(repo)
    for item in plan['updates']:
        if git(repo,'rev-parse',item['ref'])!=item['new'] or remote.get(item['ref'])!=item['old']:raise Failure('Publication ref changed; stop without updating the lease: '+item['ref'])
        audit(repo,item['ref'])
    for ref,sha in {**plan['protected_refs'],**plan['existing_tags']}.items():
        if remote.get(ref)!=sha:raise Failure('Protected remote ref changed: '+ref)
    releases=gh_json('repos/'+REPOSITORY+'/releases')
    if sorted(r['id'] for r in releases)!=plan['remote_release_ids']:raise Failure('Remote Releases changed; a new plan is required')
    if any(w['state']=='active' for w in gh_json('repos/'+REPOSITORY+'/actions/workflows')['workflows']):raise Failure('Remote workflow state changed')
    default_change=plan.get('default_branch_change')
    if default_change:
        verify_default_branch(default_change)
        if git(repo,'rev-parse','refs/heads/custom')!=plan['custom_documentation_head']:
            raise Failure('Custom documentation head changed')
    command(push_argv(repo,plan,True))
    if not execute:
        print('Dry-run passed. No remote writes. --execute requires user approval of this exact plan.');return
    evidence=path.parent/'publication-result.json'
    if evidence.exists():raise Failure('Publication evidence already exists; prepare an explicit recovery plan')
    result={'started_at':timestamp(),'status':'running','approved_plan_sha256':approval};save(evidence,result)
    try:
        command(push_argv(repo,plan,False))
        actual=remote_refs(repo)
        if any(actual.get(i['ref'])!=i['new'] for i in plan['updates']):raise Failure('Remote ref verification failed')
        if any(actual.get(ref)!=sha for ref,sha in {**plan['protected_refs'],**plan['existing_tags']}.items()):raise Failure('Protected remote reference changed')
        result['refs_verified']=True;save(evidence,result)
        command(['gh','release','create',plan['tag'],'--repo',REPOSITORY,'--verify-tag','--draft','--title','Portfolio Performance Custom '+plan['tag'],'--notes-file',plan['notes_file']])
        command(['gh','release','upload',plan['tag'],'--repo',REPOSITORY,*[a['path'] for a in plan['assets']]])
        draft=gh_json('repos/'+REPOSITORY+'/releases/tags/'+plan['tag'])
        expected_names={a['name'] for a in plan['assets']}
        if not draft['draft'] or {a['name'] for a in draft['assets']}!=expected_names:raise Failure('Draft assets differ from the approved plan')
        verified_asset_ids={a['id'] for a in draft['assets']}
        with tempfile.TemporaryDirectory(prefix='pp-release-verify-') as tmp:
            command(['gh','release','download',plan['tag'],'--repo',REPOSITORY,'--dir',tmp,*[v for a in plan['assets'] for v in ['--pattern',a['name']]]])
            for a in plan['assets']:
                if digest(pathlib.Path(tmp)/a['name'])!=a['sha256']:raise Failure('Uploaded asset verification failed: '+a['name'])
        result['assets_verified']=True;save(evidence,result)
        # A concurrent publication must not be hidden by silently changing latest.
        releases=gh_json('repos/'+REPOSITORY+'/releases')
        if sorted(r['id'] for r in releases if r['tag_name']!=plan['tag'])!=plan['remote_release_ids']:raise Failure('Another Release appeared; leave this one as a draft')
        draft=gh_json('repos/'+REPOSITORY+'/releases/tags/'+plan['tag'])
        if not draft['draft'] or {a['id'] for a in draft['assets']}!=verified_asset_ids or {a['name'] for a in draft['assets']}!=expected_names or draft['body'].strip()!=pathlib.Path(plan['notes_file']).read_text(encoding='utf-8').strip():raise Failure('Verified draft changed; do not publish')
        if remote_refs(repo).get('refs/tags/'+plan['tag'])!=plan['tag_object']:raise Failure('Release tag changed before publication')
        command(['gh','release','edit',plan['tag'],'--repo',REPOSITORY,'--draft=false','--latest'])
        final=gh_json('repos/'+REPOSITORY+'/releases/tags/'+plan['tag'])
        if final['draft'] or {a['name'] for a in final['assets']}!={a['name'] for a in plan['assets']}:raise Failure('Published Release verification failed')
        result['release_url']=final['html_url'];save(evidence,result)
        if default_change:
            verify_default_branch(default_change)
            if remote_refs(repo).get('refs/heads/custom')!=plan['custom_documentation_head']:
                raise Failure('Remote custom changed before default branch update')
            if default_change['expected']!='custom':
                gh_json('repos/'+REPOSITORY,'--method','PATCH','-f','default_branch=custom')
            expected={**default_change,'expected':'custom'}
            verify_default_branch(expected)
            result['default_branch_verified']='custom'
        result.update(status='published',finished_at=timestamp(),url=final['html_url']);save(evidence,result)
    except BaseException as ex:
        result.update(status='failed',finished_at=timestamp(),error=str(ex));save(evidence,result);raise

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);sub=p.add_subparsers(dest='action',required=True)
    a=sub.add_parser('prepare');a.add_argument('--repo',type=pathlib.Path,required=True);a.add_argument('--build-result',type=pathlib.Path,required=True);a.add_argument('--qualification',type=pathlib.Path,required=True);a.add_argument('--output',type=pathlib.Path,required=True);a.add_argument('--make-custom-default',action='store_true')
    a=sub.add_parser('publish');a.add_argument('--repo',type=pathlib.Path,required=True);a.add_argument('--plan',type=pathlib.Path,required=True);a.add_argument('--approval-sha256',required=True);a.add_argument('--execute',action='store_true')
    a=p.parse_args()
    if a.action=='prepare':prepare(a.repo,a.build_result,a.qualification,a.output,a.make_custom_default)
    else:publish(a.repo,a.plan,a.approval_sha256,a.execute)
