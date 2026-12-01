"""Local-only infrastructure. No push, GitHub writes, or user-data migration."""
from __future__ import annotations
import datetime as dt, hashlib, json, os, pathlib, re, subprocess, uuid

BASE_SHA='789cbb149c2d891d9c353dbac467a15f91e5890b'
class Failure(RuntimeError):pass
def save(path,obj):
    path=pathlib.Path(path);path.parent.mkdir(parents=True,exist_ok=True)
    tmp=path.with_suffix(path.suffix+'.'+uuid.uuid4().hex+'.tmp')
    tmp.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n',encoding='utf-8',newline='\n');tmp.replace(path)
def read(path):return json.loads(pathlib.Path(path).read_text(encoding='utf-8-sig'))
def digest(path):
    h=hashlib.sha256()
    with pathlib.Path(path).open('rb') as f:
        for block in iter(lambda:f.read(1024*1024),b''):h.update(block)
    return h.hexdigest()
def git(repo,*args,check=True,extra_env=None):
    env={**os.environ,'GIT_TERMINAL_PROMPT':'0','GCM_INTERACTIVE':'never','GIT_NO_LAZY_FETCH':'1',**(extra_env or {})}
    p=subprocess.run(['git','-c','credential.helper=','-c','commit.gpgsign=false','-c','core.autocrlf=false','-C',str(repo),*map(str,args)],env=env,capture_output=True,text=True,encoding='utf-8',errors='replace')
    if check and p.returncode:raise Failure('git '+ ' '.join(map(str,args))+': '+p.stderr.strip())
    return p.stdout.strip() if check else p
def full_sha(value):
    if not isinstance(value,str) or not re.fullmatch('[0-9a-f]{40}',value):raise Failure('Expected full lowercase Git SHA')
    return value
def commit_epoch(repo,sha):
    text=git(repo,'cat-file','commit',sha)
    return int(re.search(r'^committer .* (\d+) [+-]\d{4}$',text,re.M).group(1))
def timestamp():return dt.datetime.now(dt.timezone.utc).isoformat()
def ensure_clean(repo):
    # Protoc may change the worktree's line endings/stat cache; Git's normalized
    # content diff is authoritative. Tycho creates consumer POMs beside POMs.
    if git(repo,'diff','--name-only') or git(repo,'diff','--cached','--name-only'):raise Failure('Tracked source content is changed')
    others=git(repo,'ls-files','--others','--exclude-standard').splitlines()
    unexpected=[p for p in others if pathlib.PurePosixPath(p).name!='.tycho-consumer-pom.xml']
    if unexpected:raise Failure('Unexpected untracked source files: '+', '.join(unexpected[:8]))
    return [p for p in others if p not in unexpected]

def plan(repo,manifest):
    """Validate pinned sources, explicit dependencies and a linear commit queue."""
    if manifest.get('schema_version')!=1:raise Failure('Unsupported manifest schema')
    upstream=manifest['upstream'];base=full_sha(upstream['commit'])
    tagref='refs/tags/'+upstream['tag'];git(repo,'check-ref-format',tagref)
    if git(repo,'rev-parse',tagref+'^{commit}')!=base:raise Failure('Upstream tag does not match pinned commit')
    if 'tag_object' in upstream and git(repo,'rev-parse',tagref)!=upstream['tag_object']:raise Failure('Upstream tag object changed')
    if manifest['distribution'].get('data_format_changes') is not False:raise Failure('Data-format changes are outside this distribution contract')
    functional=manifest.get('patches',[]);distribution=manifest.get('distribution_patches',[])
    patches=functional+distribution;ids=[p['id'] for p in patches]
    distribution_ids={p['id'] for p in distribution}
    if len(ids)!=len(set(ids)):raise Failure('Duplicate patch id')
    enabled={p['id']:p for p in patches if p.get('enabled') is True}
    if enabled and manifest['distribution'].get('channel')=='baseline':raise Failure('Enabled patches require a custom channel and update protection')
    for id,p in enabled.items():
        if not re.fullmatch(r'[a-z0-9][a-z0-9-]*',id):raise Failure('Invalid patch id '+id)
        if not p.get('source_branch','').startswith('feature/'):raise Failure('Only reviewed feature branches can enter custom')
        git(repo,'check-ref-format','--branch',p['source_branch'])
        if p.get('status') not in ['reviewed','upstream-pending']:raise Failure('Patch is not reviewed: '+id)
        tip=full_sha(p['tip']);start=full_sha(p['base'])
        if git(repo,'rev-parse',p['source_branch'])!=tip:raise Failure('Source branch moved; update the reviewed pin: '+id)
        commits=[full_sha(s) for s in p['commits']]
        if not commits or len(commits)!=len(set(commits)):raise Failure('Empty or duplicate commit list: '+id)
        if p.get('reviewed_conflicts'):
            from reviewed_conflicts import validate
            for rule in p['reviewed_conflicts']:validate(repo,rule,commits)
        actual=git(repo,'rev-list','--reverse',start+'..'+tip).splitlines()
        if actual!=commits:raise Failure('Pinned commit list is not the complete linear source branch: '+id)
        parent=start
        for sha in commits:
            parents=git(repo,'rev-list','--parents','-n','1',sha).split()[1:]
            if parents!=[parent]:raise Failure('Merge or non-linear commit in '+id)
            parent=sha
        for dep in p.get('depends_on',[]):
            if dep not in enabled:raise Failure('Missing or disabled dependency '+dep+' for '+id)
            if id not in distribution_ids and dep in distribution_ids:raise Failure('Functional patches must remain independent of distribution branding')
        allowed_bases={base}|{enabled[d]['tip'] for d in p.get('depends_on',[])}
        if start not in allowed_bases:raise Failure('Patch base must be baseline or a declared dependency tip: '+id)
        for other in p.get('conflicts_with',[]):
            if other in enabled:raise Failure('Incompatible patches: '+id+' / '+other)
    ordered=[];pending=dict(enabled)
    while pending:
        ready=[p for p in pending.values() if set(p.get('depends_on',[]))<=set(ordered)]
        if not ready:raise Failure('Cyclic patch dependencies')
        pick=min(ready,key=lambda p:(p['id'] in distribution_ids,p['order'],p['id']))
        ordered.append(pick['id']);del pending[pick['id']]
    queue=[]
    for id in ordered:
        for s in enabled[id]['commits']:
            item={'patch':id,'sha':s,'kind':'distribution' if id in distribution_ids else 'functional'}
            resolutions=[r for r in enabled[id].get('reviewed_conflicts',[]) if r['source_sha']==s]
            if resolutions:item['reviewed_conflicts']=resolutions
            queue.append(item)
    if len({q['sha'] for q in queue})!=len(queue):raise Failure('A commit is selected by more than one patch')
    if not manifest.get('gates') or any(not g.get('argv') for g in manifest['gates']):raise Failure('At least one executable build/test gate is required')
    for gate in manifest['gates']:
        if not re.fullmatch(r'[a-z0-9][a-z0-9-]*',gate['name']):raise Failure('Invalid gate name')
        if not isinstance(gate['argv'],list) or not all(isinstance(s,str) for s in gate['argv']):raise Failure('Gate argv must be a string array, never a shell command')
    if len({g['name'] for g in manifest['gates']})!=len(manifest['gates']):raise Failure('Gate names must be unique so logs cannot overwrite one another')
    return {'base':base,'tag':upstream['tag'],'order':ordered,'queue':queue,'epoch':commit_epoch(repo,base),'manifest_sha256':hashlib.sha256(json.dumps(manifest,sort_keys=True,separators=(',',':')).encode()).hexdigest()}
