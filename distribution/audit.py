"""Read-only source publication audit. Reports paths, never secret values."""
import argparse,pathlib,re,sys
from common import BASE_SHA,Failure,git,save

def audit(repo,ref='HEAD',base=BASE_SHA):
    repo=pathlib.Path(repo).resolve();git(repo,'rev-parse','--verify',ref+'^{commit}')
    original=set(git(repo,'ls-tree','-r','--name-only',base).splitlines())
    tracked=git(repo,'ls-tree','-r','--name-only',ref).splitlines()
    changed=git(repo,'diff','--name-only',base,ref).splitlines()
    prohibited={'build-cache','build-results','toolchains','integrations','distribution-work','validation-results','user-data','portfolios','private','.aws','.ssh','.codex'}
    findings=[]
    for name in tracked:
        p=pathlib.PurePosixPath(name)
        if prohibited.intersection(p.parts) or (p.name.startswith('.env') and p.name!='.env.example'):
            findings.append({'path':name,'reason':'private/cache/output path is tracked'})
    tokens=[re.compile(rb'gh[pousr]_[A-Za-z0-9_]{20,}'),re.compile(rb'github_pat_[A-Za-z0-9_]{30,}'),re.compile(rb'AKIA[0-9A-Z]{16}'),re.compile(rb'-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----')]
    for name in changed:
        if name not in tracked:continue
        if name.startswith('.github/workflows/'):
            findings.append({'path':name,'reason':'workflow activation/change is not approved'})
        if name.lower().endswith(('.exe','.msi','.zip','.tar','.tar.gz','.7z','.p12','.pfx','.key','.pem','.portfolio','.settings')):
            findings.append({'path':name,'reason':'package, portfolio, credential or settings payload'})
        raw=git(repo,'show',ref+':'+name).encode('utf-8',errors='replace')
        if any(pattern.search(raw) for pattern in tokens):findings.append({'path':name,'reason':'possible access token/private key'})
        if name.endswith('.xml') and b'<client>' in raw and name not in original and '.tests/' not in name:
            findings.append({'path':name,'reason':'unapproved portfolio XML outside test fixtures'})
    if findings:raise Failure('Source publication audit rejected paths: '+str(findings))
    return {'ref':ref,'sha':git(repo,'rev-parse',ref+'^{commit}'),'tracked_files':len(tracked),'reviewed_changed_files':len(changed),'findings':[]}

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--repo',type=pathlib.Path,required=True);p.add_argument('--refs',nargs='+',default=['HEAD']);p.add_argument('--base',default=BASE_SHA);p.add_argument('--output',type=pathlib.Path);a=p.parse_args()
    try:
        result=[audit(a.repo,ref,a.base) for ref in a.refs]
        if a.output:save(a.output,result)
        print('Source publication audit passed:',len(result),'refs; no findings')
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
