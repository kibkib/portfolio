"""Download pinned portable tools only into --home/toolchains; no system install."""
import argparse,pathlib,urllib.request,zipfile
from common import Failure,digest,read
if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__);parser.add_argument('--home',type=pathlib.Path,required=True);args=parser.parse_args()
    root=(args.home.resolve()/'toolchains');root.mkdir(parents=True,exist_ok=True)
    tools=read(pathlib.Path(__file__).with_name('toolchains.lock.json'))['tools']
    for item in tools:
        archive=root/item['file']
        if not archive.exists():
            with urllib.request.urlopen(urllib.request.Request(item['url'],headers={'User-Agent':'PP-kibkib-build'}),timeout=180) as response:archive.write_bytes(response.read())
        if digest(archive)!=item['sha256']:raise Failure('Checksum mismatch: '+item['name'])
        if item['name']=='nsis-accesscontrol':
            with zipfile.ZipFile(archive) as z:(root/next(x['directory'] for x in tools if x['name']=='nsis')/'Plugins/x86-unicode/AccessControl.dll').write_bytes(z.read('Plugins/i386-unicode/AccessControl.dll'))
        elif not (root/item['directory']).exists():
            with zipfile.ZipFile(archive) as z:
                if any(not (root/n).resolve().is_relative_to(root) for n in z.namelist()):raise Failure('Unsafe archive member')
                z.extractall(root)
        print(item['name'],item['version'],'verified')
