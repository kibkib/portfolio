"""Render public documentation from the pinned registry; no builds or network."""
import argparse,json,pathlib,re

PATCH_TYPES = {'New feature', 'Enhancement', 'Bug fix', 'Localization'}
TAG_PATTERN = re.compile(r'kibkib-v(\d+)\.(\d+)\.(\d+)-r(\d+)')
TAG_URL = 'https://github.com/kibkib/portfolio/tree/'

def release_version(tag):
    match = TAG_PATTERN.fullmatch(tag)
    if not match:
        raise ValueError(f'Invalid Custom release tag: {tag}')
    return tuple(map(int, match.groups()))

def revision_link(tag, full_label=False):
    version=release_version(tag)
    label=tag.removeprefix('kibkib-v') if full_label else f'r{version[-1]}'
    return f'[{label}]({TAG_URL}{tag})'

def public_registry(manifest):
    patches = []
    for patch in manifest['patches']:
        if (patch.get('retirement') or {}).get('status') == 'Already upstream':
            if patch.get('enabled'):
                raise ValueError(f'An upstreamed patch cannot be active: {patch["id"]}')
            continue
        patches.append(patch)
    return {**manifest, 'patches': patches}

def render(repo,manifest,patch_docs,check=False):
    manifest = public_registry(manifest)
    repo=pathlib.Path(repo);patch_docs=pathlib.Path(patch_docs)
    template=(repo/'distribution/README.template.md').read_text(encoding='utf-8')
    entries=sorted((p for p in manifest['patches'] if p.get('enabled') or p.get('retirement')),
                   key=lambda p:(p['order'],p['id']))
    rows=[];history=[];outputs={}
    changelog = (repo/'CHANGELOG.md').read_text(encoding='utf-8')
    releases = set(re.findall(r'^## (kibkib-v\S+)', changelog, re.MULTILINE))
    release = manifest['distribution']['release_tag']
    if release not in releases:
        raise ValueError('Update CHANGELOG.md for the current release')
    series = {release_version(release)[:3]}
    series.update(release_version(p['documentation'][field])[:3] for p in entries
                  for field in ('introduced_in','last_updated_in'))
    full_labels = len(series) > 1
    for p in entries:
        info=p['documentation'];path=pathlib.PurePosixPath(p['test_plan'])
        if len(path.parts)!=3 or path.parts[:2]!=('distribution','patches') or path.suffix!='.md' or '.cs.' in path.name or '..' in path.parts or '\\' in str(path):
            raise ValueError('Invalid English patch document path')
        if str(path) in outputs:
            raise ValueError(f'Duplicate patch documentation path: {path}')
        content=(patch_docs/path.name).read_text(encoding='utf-8')
        outputs[str(path)]=content
        patch_type = info['type']
        if patch_type not in PATCH_TYPES:
            raise ValueError(f'Invalid public patch type for {p["id"]}: {patch_type}')
        first, last = info['introduced_in'], info['last_updated_in']
        if not release_version(first) <= release_version(last) <= release_version(release):
            raise ValueError(f'Invalid release order for {p["id"]}')
        if {first, last} - releases:
            raise ValueError(f'Patch revision missing from changelog: {p["id"]}')
        cells = (f'[{info["title"]}]({path})', patch_type, info['benefit'],
                 revision_link(first, full_labels), revision_link(last, full_labels))
        retirement=p.get('retirement')
        if retirement:
            status=retirement['status']
            reason=retirement['reason']
            since=retirement.get('upstream_since')
            if p.get('enabled') or status not in {'Already upstream','Obsolete','Retired'} or not reason.strip():
                raise ValueError(f'Invalid historical patch state: {p["id"]}')
            if status=='Already upstream':
                if not since or not re.fullmatch(r'\d+\.\d+\.\d+',since):
                    raise ValueError(f'Historical upstream version is missing: {p["id"]}')
                status+=f' since official PP {since}'
            history.append(f'- {cells[0]} ({patch_type}, {cells[3]} to {cells[4]}). **{status}.** {reason}')
        else:
            rows.append('| ' + ' | '.join(cell.replace('|', r'\|') for cell in cells) + ' |')
    if history:
        rows.extend(['','## Historical patches','',*history])
    scopes={
        'QUICK':'QUICK is a development build with selected tests and an optional Windows ZIP. It is not qualified for release.',
        'STANDARD':'STANDARD covers full automated tests and a portable Windows x64 ZIP; interactive GUI and installer qualification are excluded.',
        'FULL':'FULL includes the automated build/test gates and isolated installer/runtime qualification.',
    }
    scope=scopes[manifest.get('qualification_mode','FULL')]
    readme=template.replace('{{release}}',manifest['distribution']['release_tag']).replace('{{upstream}}',manifest['upstream']['tag']).replace('{{patch_table}}','\n'.join(rows)).replace('{{qualification}}',scope)
    outputs['README.md']=readme
    outputs['patches.yml']=json.dumps(manifest,ensure_ascii=False,indent=2)+'\n'
    outputs['distribution/render_docs.py']=pathlib.Path(__file__).read_text(encoding='utf-8')
    for path,content in outputs.items():
        target=repo/path
        if check:
            if not target.is_file() or target.read_text(encoding='utf-8')!=content:raise ValueError('Stale documentation: '+path)
        else:
            target.parent.mkdir(parents=True,exist_ok=True);target.write_text(content,encoding='utf-8',newline='\n')
    return sorted(outputs)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--repo',type=pathlib.Path,default=pathlib.Path(__file__).resolve().parents[1])
    parser.add_argument('--manifest',type=pathlib.Path);parser.add_argument('--patch-docs',type=pathlib.Path)
    parser.add_argument('--check',action='store_true');args=parser.parse_args()
    manifest=json.loads((args.manifest or args.repo/'patches.yml').read_text(encoding='utf-8-sig'))
    render(args.repo,manifest,args.patch_docs or args.repo/'distribution/patches',args.check)
    print('Public documentation is current' if args.check else 'Public documentation generated')
