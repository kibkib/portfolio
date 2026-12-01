"""Apply only an exact, previously reviewed Czech resource conflict resolution.

Unknown conflicts still stop integration. Never choose ours/theirs wholesale.
Resolution commits are independently retained Git objects, outside feature PRs.
"""
import pathlib
from common import Failure,git,full_sha

def validate(repo,rule,commits):
    for key in ['source_sha','base_blob','ours_blob','theirs_blob','resolution_commit','resolution_blob']:
        full_sha(rule.get(key))
    path=rule.get('path','');p=pathlib.PurePosixPath(path)
    if p.is_absolute() or '..' in p.parts or '\\' in path or ':' in path or not path.endswith('_cs.properties'):
        raise Failure('Reviewed resolutions are restricted to relative Czech properties paths')
    sha=rule['source_sha'];resolution=rule['resolution_commit']
    if sha not in commits:raise Failure('Resolution source is not an enabled source commit')
    if git(repo,'rev-list','--parents','-n','1',resolution).split()[1:]!=[sha]:raise Failure('Resolution must be a single child of its original feature commit')
    if git(repo,'diff','--name-only',sha,resolution).splitlines()!=[path]:raise Failure('Resolution changed unexpected files')
    for key,ref in [('base_blob',sha+'^'),('theirs_blob',sha),('resolution_blob',resolution)]:
        if git(repo,'rev-parse',ref+':'+path)!=rule[key]:raise Failure('Reviewed resolution blob pin changed')
    if git(repo,'cat-file','-t',rule['ours_blob'])!='blob':raise Failure('Missing reviewed pre-integration resource blob')

def apply(repo,rules):
    if not rules:raise Failure('Unreviewed conflict; integration stopped')
    expected={r['path']:r for r in rules}
    if len(expected)!=len(rules):raise Failure('Duplicate resolution paths')
    actual={}
    for line in git(repo,'ls-files','--unmerged').splitlines():
        fields,path=line.split('\t',1);mode,sha,stage=fields.split()
        if mode!='100644':raise Failure('Unexpected conflict file mode')
        actual.setdefault(path,{})[stage]=sha
    if set(actual)!=set(expected):raise Failure('Unexpected conflict paths; integration stopped')
    for path,rule in expected.items():
        if actual[path]!={'1':rule['base_blob'],'2':rule['ours_blob'],'3':rule['theirs_blob']}:
            raise Failure('Conflict inputs changed; integration stopped: '+path)
    # Mutate only after every conflict has passed the exact input checks.
    for path,rule in expected.items():
        git(repo,'checkout',rule['resolution_commit'],'--',path)
        if git(repo,'rev-parse',':'+path)!=rule['resolution_blob']:raise Failure('Resolution output differs')
    if git(repo,'ls-files','--unmerged'):raise Failure('Conflict is not fully resolved')
    return list(rules)
