"""Record or verify the isolated Maven/p2 cache after a successful online build."""
import argparse,pathlib,sys
from common import Failure,digest,read,save

def inventory(repository):
    repository=pathlib.Path(repository).resolve()
    if not repository.is_dir():raise Failure('Dependency cache is missing')
    # Lock/last-attempt files are not dependency content.
    return {p.relative_to(repository).as_posix():digest(p)
            for p in sorted(repository.rglob('*')) if p.is_file()
            and '.locks' not in p.relative_to(repository).parts
            and not p.name.endswith(('.lastUpdated','.lock'))}

def verify(repository,lock):
    expected=read(lock)
    if expected.get('schema_version')!=1:raise Failure('Unsupported cache lock')
    actual=inventory(repository)
    missing=set(expected['files'])-set(actual)
    changed=[p for p,h in expected['files'].items() if p in actual and actual[p]!=h]
    extra=set(actual)-set(expected['files'])
    if missing or changed or extra:raise Failure(f'Dependency cache mismatch: missing={len(missing)}, changed={len(changed)}, extra={len(extra)}')
    return len(actual)

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--repository',type=pathlib.Path,required=True)
    p.add_argument('--lock',type=pathlib.Path,required=True)
    p.add_argument('--verify',action='store_true');args=p.parse_args()
    try:
        if args.verify:print('Verified cache files:',verify(args.repository,args.lock))
        else:
            if args.lock.exists():raise Failure('Refuse to overwrite an existing cache lock; choose a new filename')
            files=inventory(args.repository);save(args.lock,{'schema_version':1,'algorithm':'sha256','files':files})
            print('Recorded cache files:',len(files))
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
