"""Adapt reviewed source builds to hosted CI using the existing build runner."""
import argparse
import os
import pathlib
import shutil
import subprocess
import sys

from audit import audit
from build import custom_identity, quick_maven_args, run
from common import Failure, digest, ensure_clean, full_sha, git, read, save
from verify_czech_translation import verify

HERE = pathlib.Path(__file__).resolve().parent
DEFAULT_TEST = 'name.abuchen.portfolio.ui.views.dashboard.WidgetResetLabelTest'


def reviewed_source(value, sources):
    matches = [(tag, pin) for tag, pin in sources.items() if value in (tag, pin['commit'])]
    if len(matches) != 1:
        raise Failure('Choose a reviewed Custom Git tag or its full commit SHA')
    return matches[0]


def request(platform, mode, quick_tests, quick_zip):
    tests = tuple(quick_tests.split())
    if mode == 'QUICK':
        tests = tests or (DEFAULT_TEST,)
        quick_maven_args(tests)
    elif tests or quick_zip:
        raise Failure('Test selection and optional ZIP require QUICK')
    if mode != 'FULL' and platform != 'windows':
        raise Failure('Linux and all-platform artifact sets require FULL')
    return tests


def verify_checkout(source, tag, pin):
    expected = {
        'HEAD': pin['commit'],
        'HEAD^{tree}': pin['tree'],
        f'refs/tags/{tag}': pin['tag_object'],
        f'refs/tags/{tag}^{{commit}}': pin['commit'],
    }
    for ref, sha in expected.items():
        if git(source, 'rev-parse', '--verify', ref) != full_sha(sha):
            raise Failure(f'Source identity mismatch: {ref}')
    ensure_clean(source)
    manifest = read(source / 'patches.yml')
    if manifest['distribution']['release_tag'] != tag:
        raise Failure('The source registry release differs from the reviewed tag')
    if not custom_identity(source, manifest):
        raise Failure('Hosted build requires Custom identity')
    return manifest


def stage(out, bundle, result, platform, mode, evidence):
    extensions = {'.zip', '.exe'} if platform == 'windows' else {'.tar.gz'}
    if platform == 'all':
        extensions = {'.zip', '.exe', '.tar.gz'}
    if mode != 'FULL':
        extensions = {'.zip'} if result['artifacts'] or mode == 'STANDARD' else set()
    artifacts = {}
    for item in result['artifacts']:
        name = item['file']
        if pathlib.Path(name).name != name or '\\' in name:
            raise Failure('Unexpected build artifact path')
        extension = '.tar.gz' if name.endswith('.tar.gz') else pathlib.Path(name).suffix
        if extension in extensions:
            if extension in artifacts or digest(out / name) != item['sha256']:
                raise Failure('Duplicate or mismatched build artifact')
            artifacts[extension] = item
    if artifacts.keys() != extensions:
        raise Failure('Build did not supply the selected artifact set')
    bundle.mkdir(parents=True, exist_ok=False)
    ordered = sorted(artifacts.values(), key=lambda item: item['file'])
    sums = []
    for item in ordered:
        name = item['file']
        shutil.copyfile(out / name, bundle / name)
        sums.append(f"{item['sha256']}  {name}\n")
    (bundle / 'SHA256SUMS.txt').write_text(''.join(sums), encoding='ascii', newline='\n')
    save(bundle / 'result.json', {**result, 'artifacts': ordered, 'hosted_ci': True})
    save(bundle / 'qualification.json', {
        **evidence, 'release_qualified': False, 'mode': mode, 'platform': platform,
        'windows_sandbox': 'not-run', 'linux_smoke': 'separate-job' if '.tar.gz' in extensions else 'not-requested',
    })
    for name in ('test-reports.zip', 'toolchains.lock.json', 'patches.yml', 'linux-inspection.json'):
        if (out / name).is_file() and (name != 'linux-inspection.json' or '.tar.gz' in extensions):
            shutil.copyfile(out / name, bundle / name)


def build(args, tag, pin, tests):
    source, home = args.source.resolve(), args.home.resolve()
    controller = HERE.parent
    if git(controller, 'rev-parse', 'HEAD') != full_sha(args.controller_sha):
        raise Failure('Controller identity mismatch')
    manifest = verify_checkout(source, tag, pin)
    if args.mode != 'QUICK':
        translation_inputs = [full_sha(p['tip']) for p in manifest['patches'] if p['enabled']]
        if translation_inputs:
            git(source, 'fetch', '--depth=1', '--no-tags', 'origin', *translation_inputs)
    git(source, 'fetch', '--depth=1', '--no-tags', 'origin', full_sha(manifest['upstream']['commit']))
    audit(source, pin['commit'], manifest['upstream']['commit'], pin.get('workflow_blob'))
    subprocess.run([sys.executable, str(HERE / 'bootstrap_tools.py'), '--home', str(home)], check=True)
    pointer = home / 'ci-result-pointer.json'
    result = run(source, home, distribution_manifest=source / 'patches.yml', defer_success=True,
                 result_pointer=pointer, mode=args.mode, tests=tests, windows_zip=args.quick_windows_zip)
    out = pathlib.Path(read(pointer)['result']).parent
    evidence = {'source': pin, 'tag': tag, 'controller_sha': args.controller_sha,
                'source_audit': 'passed', 'runner_image': os.getenv('ImageVersion'),
                'workflow_sha': os.getenv('GITHUB_SHA')}
    if args.mode != 'QUICK' and any(
        p['id'] == 'czech-translation-update' and p['enabled'] for p in manifest['patches']
    ):
        evidence['czech_translation'] = verify(source, manifest, home, out / 'translation-verification')
    stage(out, args.bundle, result, args.platform, args.mode, evidence)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('phase', choices=['resolve', 'build'])
    parser.add_argument('--source', type=pathlib.Path)
    parser.add_argument('--home', type=pathlib.Path)
    parser.add_argument('--bundle', type=pathlib.Path)
    parser.add_argument('--controller-sha')
    parser.add_argument('--mode', choices=['QUICK', 'STANDARD', 'FULL'], required=True)
    parser.add_argument('--platform', choices=['windows', 'linux', 'all'], required=True)
    parser.add_argument('--quick-windows-zip', action='store_true')
    args = parser.parse_args()
    tag, pin = reviewed_source(os.environ['PP_SOURCE_REF'], read(HERE / 'ci-sources.json'))
    tests = request(args.platform, args.mode, os.getenv('PP_QUICK_TESTS', ''), args.quick_windows_zip)
    if args.phase == 'resolve':
        with pathlib.Path(os.environ['GITHUB_OUTPUT']).open('a', encoding='utf-8') as output:
            print('source=' + full_sha(pin['commit']), file=output)
            print('tag=' + tag, file=output)
    else:
        build(args, tag, pin, tests)


if __name__ == '__main__':
    try:
        main()
    except Failure as error:
        sys.exit(str(error))
