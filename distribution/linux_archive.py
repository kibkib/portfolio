"""Validate and package Tycho's Linux product on Windows without rebuilding it.

Windows materialization loses Unix execute bits. Normalize only archive metadata;
preserve every file's contents and require the approved Linux runtime/identity.
This module never claims a Linux runtime test.
"""
import copy,gzip,hashlib,pathlib,posixpath,tarfile
from common import Failure

def safe_member(member,root='portfolio-custom'):
    p=pathlib.PurePosixPath(member.name)
    if p.is_absolute() or '..' in p.parts or '\\' in member.name or ':' in member.name or not p.parts or p.parts[0]!=root:
        raise Failure('Unsafe Linux archive path: '+member.name)
    if not (member.isfile() or member.isdir() or member.issym() or member.islnk()):raise Failure('Unsupported tar member type')
    if member.issym() or member.islnk():
        target=member.linkname
        resolved=posixpath.normpath(posixpath.join(posixpath.dirname(member.name) if member.issym() else '',target))
        if target.startswith('/') or '\\' in target or ':' in target or not resolved.startswith(root+'/'):
            raise Failure('Unsafe Linux archive link: '+member.name)

def executable(name,head):
    return head.startswith(b'\x7fELF') or head.startswith(b'#!')

def inspect(path,identity,require_execute=True):
    root=identity['archive_root'];launcher=root+'/'+identity['launcher'];hashes={};executables=[]
    with tarfile.open(path,'r:gz') as archive:
        names={}
        for member in archive:
            safe_member(member,root)
            if member.name in names:raise Failure('Duplicate tar member: '+member.name)
            names[member.name]=member
            if member.isfile():
                data=archive.extractfile(member).read();hashes[member.name]=hashlib.sha256(data).hexdigest()
                if executable(member.name,data[:4]):
                    executables.append(member.name)
                    if require_execute and member.mode&0o111!=0o111:raise Failure('Missing execute bits: '+member.name)
        def contents(name):
            if name not in names or not names[name].isfile():raise Failure('Missing Linux product member: '+name)
            return archive.extractfile(names[name]).read()
        runtime=root+'/plugins/name.abuchen.zulu.jre.linux.x86_64_'+identity['java_version']+'/jre'
        for name in [launcher,runtime+'/bin/java']:
            raw=contents(name)
            if raw[:5]!=b'\x7fELF\x02' or raw[5]!=1 or int.from_bytes(raw[18:20],'little')!=62:raise Failure('Linux executable is not ELF64 AMD64: '+name)
        ini=contents(launcher+'.ini').decode('utf-8-sig').splitlines()
        if ini[ini.index('-vm')+1]!=runtime.removeprefix(root+'/')+'/bin':raise Failure('Linux product does not select its bundled runtime')
        vm=ini[ini.index('-vmargs')+1:]
        if '-Dname.abuchen.portfolio.in-app-update=disable' not in vm or '-Dname.kibkib.portfolio.release='+identity['release'] not in vm:raise Failure('Missing Custom Linux identity/updater flags')
        config=contents(root+'/configuration/config.ini').decode('utf-8-sig')
        if 'osgi.instance.area.default=@user.home/.PortfolioPerformanceCustom/workspace' not in config:raise Failure('Wrong Linux workspace')
        if 'eclipse.buildId='+identity['release'] not in config:raise Failure('Wrong Linux build ID')
        release=contents(runtime+'/release').decode('utf-8')
        if 'JAVA_VERSION="'+identity['java_version']+'"' not in release or 'OS_NAME="Linux"' not in release or 'OS_ARCH="x86_64"' not in release:raise Failure('Wrong Linux runtime')
        if not any('org.eclipse.swt.gtk.linux.x86_64_' in n for n in names):raise Failure('Linux SWT GTK bundle is missing')
    return {'status':'passed','members':len(names),'executable_members':executables,'content_sha256':hashes,'workspace':'~/.PortfolioPerformanceCustom/workspace','runtime_version':identity['java_version'],'runtime_qualification':'not-run','execute_bits_checked':require_execute}

def package(original,destination,identity,epoch):
    original=pathlib.Path(original);destination=pathlib.Path(destination)
    if destination.exists():raise Failure('Refusing to overwrite an existing Linux artifact')
    before=inspect(original,identity,require_execute=False)
    with tarfile.open(original,'r:gz') as source, destination.open('xb') as raw:
        with gzip.GzipFile(filename='',mode='wb',fileobj=raw,mtime=epoch) as compressed:
            with tarfile.open(fileobj=compressed,mode='w',format=tarfile.PAX_FORMAT) as target:
                for member in source:
                    safe_member(member,identity['archive_root']);new=copy.copy(member)
                    new.uid=new.gid=0;new.uname=new.gname='root';new.mtime=epoch;new.pax_headers={}
                    content=source.extractfile(member) if member.isfile() else None
                    if member.isdir():new.mode=0o755
                    elif member.isfile():
                        head=content.read(4);content.seek(0);new.mode=0o755 if executable(member.name,head) else 0o644
                    else:new.mode=0o777
                    target.addfile(new,content)
    after=inspect(destination,identity)
    if before['content_sha256']!=after['content_sha256']:raise Failure('Linux packaging changed file contents')
    after['metadata_only_normalization']=True
    return after
