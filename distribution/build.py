"""Full Maven/Tycho verification from an unchanged candidate and pinned tools.

Outputs are immutable per run. latest-success.json changes only after successful
tests and runtime inspection. No installed PP or portfolio data is opened.
"""
from __future__ import annotations
import argparse,datetime as dt,hashlib,json,os,pathlib,re,shutil,subprocess,sys,time,uuid,xml.etree.ElementTree as ET,zipfile
from contextlib import contextmanager
from common import Failure,commit_epoch,digest,ensure_clean,git,read,save,timestamp

def custom_identity(source,registry):
    if registry['distribution']['channel']=='baseline':return None
    identity=read(source/'portfolio-product/custom-distribution.json')
    expected=f"kibkib-v{registry['upstream']['tag']}-r{registry['distribution']['revision']}"
    if identity['release']!=expected or registry['distribution']['release_tag']!=expected:raise Failure('Custom release identity does not match the reviewed manifest')
    if identity['id']!='kibkib.pp.custom' or identity['name']!='Portfolio Performance Custom' or identity['launcher']!='PortfolioPerformanceCustom':raise Failure('Unexpected Custom identity')
    if identity['archive_root']!='portfolio-custom' or identity['windows_folder']!='PortfolioPerformanceCustom':raise Failure('Custom directories must be isolated')
    if identity['data_format_changes'] is not False or identity['file_associations']!='none':raise Failure('Data/association changes are outside the distribution contract')
    if identity['java_version']!='21.0.5':raise Failure('Changing the bundled runtime requires separate approval')
    return identity

@contextmanager
def short_path(directory):
    """Use the existing NSIS path-shortening mechanism also for native Java."""
    drive=None;last_error=''
    subst=str(pathlib.Path(os.environ['SystemRoot'])/'System32/subst.exe')
    try:
        for letter in 'ZYXWVUTSRQPONMLKJIHGFED':
            candidate=letter+':'
            if pathlib.Path(candidate+'/').exists():continue
            p=subprocess.run([subst,candidate,str(directory)],capture_output=True,creationflags=subprocess.CREATE_NO_WINDOW)
            if p.returncode==0:
                drive=candidate;break
            last_error=(p.stderr or p.stdout).decode(errors='replace').strip()
        if drive is None:raise Failure('Cannot create a free drive alias: '+last_error)
        yield pathlib.Path(drive+'/')
    finally:
        if drive:
            p=subprocess.run([subst,drive,'/D'],capture_output=True,creationflags=subprocess.CREATE_NO_WINDOW)
            if p.returncode:raise Failure('Could not release the temporary drive alias '+drive)

def compile_installer(source,nsis,env,out,identity=None):
    pom=ET.parse(source/'portfolio-app/pom.xml').getroot()
    version=pom.findtext('{http://maven.apache.org/POM/4.0.0}version')
    if not version:raise Failure('Product version not found')
    with short_path(source/'portfolio-product') as directory:
        command=[str(nsis/'makensis.exe'),'/V2','/DSOFTWARE_VERSION='+version,'installer.nsi']
        if identity:command.insert(-1,'/DCUSTOM_RELEASE='+identity['release'])
        with (out/'installer.log').open('w',encoding='utf-8') as log:
            code=subprocess.run(command,cwd=directory/'installer',env=env,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW).returncode
        if code:raise Failure('NSIS failed; see installer.log')
        filename=f"{identity['launcher']}-{identity['release']}-setup.exe" if identity else f'PortfolioPerformance-{version}-setup.exe'
        artifact=source/'portfolio-product/target/products'/filename
        if not artifact.is_file():raise Failure('NSIS did not create the expected installer')
        return artifact

def test_results(source, files=None):
    suites=[]
    for p in sorted(source.glob('*/target/surefire-reports/TEST-*.xml')) if files is None else files:
        root=ET.parse(p).getroot()
        for suite in ([root] if root.tag=='testsuite' else root.findall('testsuite')):
            suites.append({'file':str(p.relative_to(source)),'tests':int(suite.get('tests',0)),'failures':int(suite.get('failures',0)),'errors':int(suite.get('errors',0)),'skipped':int(suite.get('skipped',0))})
    return {'suites':sorted(suites,key=lambda suite:suite['file']),
            **{k:sum(s[k] for s in suites) for k in ['tests','failures','errors','skipped']}}

def quick_maven_args(tests, modules=()):
    if not tests or not all(re.fullmatch(r'(?:[\w$]+\.)+[\w$]+', test, re.ASCII) for test in tests):
        raise Failure('QUICK requires at least one fully qualified --test class')
    if any(not re.fullmatch(r'[\w.-]+', module, re.ASCII) or module == 'portfolio.product' for module in modules):
        raise Failure('Use a Maven artifact ID for each QUICK --module')
    args = ['-Dtest='+','.join(tests), '-DfailIfNoTests=false', '-Dsurefire.failIfNoSpecifiedTests=false']
    selectors = [':'+module for module in modules]
    return args+['-Plocal-dev']+(['-pl',','.join(selectors),'--also-make'] if modules else [])

def verified_maven_witness(path,source,manifest_file,tool_lock):
    path=pathlib.Path(path).resolve();source=pathlib.Path(source).resolve();b=read(path)
    if b.get('qualification_mode')=='QUICK' or b.get('development_only'):raise Failure('QUICK evidence cannot be reused for qualification')
    if b.get('maven_returncode')!=0 or not b.get('tests',{}).get('tests') or b['tests']['failures'] or b['tests']['errors']:raise Failure('Only a completed successful full Maven/test phase can be resumed')
    if b['source_sha']!=git(source,'rev-parse','HEAD') or b['source_tree']!=git(source,'rev-parse','HEAD^{tree}'):raise Failure('Maven witness source changed')
    if b['distribution_manifest_sha256']!=digest(manifest_file) or b['toolchain_lock_sha256']!=digest(tool_lock):raise Failure('Maven witness manifest/toolchain changed')
    if digest(path.parent/'runner/build.py')!=b['build_runner_sha256']:raise Failure('Original Maven runner snapshot changed')
    if not {'clean','verify','-Ppackage-distro'}<=set(b['command']) or any(
        'skipTests' in a or 'maven.test.skip' in a or 'local-dev' in a or
        a in {'-pl','--projects'} or a.startswith('-Dtest=') for a in b['command']
    ):raise Failure('Maven witness was not a full distribution verification')
    if '[INFO] BUILD SUCCESS' not in (path.parent/'maven.log').read_text(encoding='utf-8',errors='replace'):raise Failure('Successful Maven log is missing')
    expected={**b['tests'],'suites':sorted(b['tests']['suites'],key=lambda suite:suite['file'])}
    if test_results(source)!=expected:raise Failure('Maven test reports changed or were removed')
    return b

def run(source,home,offline=False,installer=False,distribution_manifest=None,cache_lock=None,defer_success=False,result_pointer=None,resume_maven=None,mode='QUICK',linux_archive=False,*,tests=(),modules=(),windows_zip=False):
    if mode not in ('QUICK','STANDARD','FULL'):raise Failure('Unknown qualification mode')
    if mode!='FULL' and (installer or linux_archive):raise Failure('Installer and Linux packaging require FULL')
    quick=mode=='QUICK'
    if quick and resume_maven:raise Failure('QUICK requires fresh targeted tests')
    if not quick and (tests or modules or windows_zip):raise Failure('Test selection and optional ZIP are QUICK-only')
    maven_args=quick_maven_args(tests,modules) if quick else ['-Ppackage-distro']
    source=pathlib.Path(source).resolve();home=pathlib.Path(home).resolve()
    if not source.is_relative_to(home):raise Failure('Source checkout must be inside the designated workspace home')
    if resume_maven and not pathlib.Path(resume_maven).resolve().is_relative_to(home/'build-results'):raise Failure('Maven witness must be inside the workspace build results')
    minimum=(1 if resume_maven else 2 if quick and not windows_zip else 8)*1024**3
    if shutil.disk_usage(home).free<minimum:raise Failure(f'Insufficient free space: require {minimum//1024**3} GiB for this build phase')
    ensure_clean(source)
    if cache_lock:
        if not offline:raise Failure('A locked cache build must run --offline')
        from cache_lock import verify
        verify(home/'build-cache/m2',cache_lock)
    sha=git(source,'rev-parse','HEAD');epoch=commit_epoch(source,sha)
    registry=read(distribution_manifest or pathlib.Path(__file__).resolve().parents[1]/'patches.yml')
    if registry['distribution']['channel']=='baseline' and sha!=registry['upstream']['commit']:
        raise Failure('Baseline package must use the exact official pinned commit')
    identity=custom_identity(source,registry) if not quick or windows_zip else None
    if mode=='FULL' and identity:
        installer=linux_archive=True
    rootfolder=identity['archive_root'] if identity else 'portfolio'
    launcher=identity['launcher'] if identity else 'PortfolioPerformance'
    tool_lock=read(pathlib.Path(__file__).with_name('toolchains.lock.json'))
    toolmap={t['name']:t for t in tool_lock['tools']}
    for tool in tool_lock['tools']:
        p=home/'toolchains'/tool['file']
        if not p.is_file() or digest(p)!=tool['sha256']:raise Failure('Missing or modified pinned tool archive: '+tool['name'])
    jdk=home/'toolchains'/toolmap['jdk']['directory'];maven=home/'toolchains'/toolmap['maven']['directory']
    nsis=home/'toolchains'/toolmap['nsis']['directory']
    out=home/'build-results'/(sha[:12]+'-'+uuid.uuid4().hex)
    out.mkdir(parents=True,exist_ok=False)
    env={**os.environ,'JAVA_HOME':str(jdk),'SOURCE_DATE_EPOCH':str(epoch)}
    env['PATH']=str(jdk/'bin')+os.pathsep+str(nsis)+os.pathsep+'C:/Program Files/Git/usr/bin'+os.pathsep+env['PATH']
    version=subprocess.check_output([str(jdk/'bin/java.exe'),'-version'],env=env,stderr=subprocess.STDOUT,text=True)
    mvn=[str(jdk/'bin/java.exe'),'-Xmx3g','-Dfile.encoding=UTF-8','-Dmaven.home='+str(maven),'-Dmaven.multiModuleProjectDirectory='+str(source),'-Dclassworlds.conf='+str(maven/'bin/m2.conf'),'-cp',str(next((maven/'boot').glob('plexus-classworlds-*.jar'))),'org.codehaus.plexus.classworlds.launcher.Launcher','--batch-mode','--no-transfer-progress','-Dmaven.repo.local='+str(home/'build-cache/m2'),'-Dproject.build.outputTimestamp='+str(epoch),'-DforceContextQualifier='+dt.datetime.fromtimestamp(epoch,dt.timezone.utc).strftime('%Y%m%d%H%M'),'-f',str(source/'portfolio-app/pom.xml')]
    if offline:mvn.append('--offline')
    cmd=[*mvn,'clean','verify',*maven_args]
    result={'qualification_mode':mode,'source_sha':sha,'source_tree':git(source,'rev-parse','HEAD^{tree}'),'started_at':timestamp(),'status':'running','source_date_epoch':epoch,'command':cmd,'java':version,'toolchain_lock_sha256':digest(pathlib.Path(__file__).with_name('toolchains.lock.json')),'artifacts':[]}
    save(out/'patches.yml',registry);save(out/'toolchains.lock.json',tool_lock)
    result['distribution_manifest_sha256']=digest(out/'patches.yml')
    result['build_runner_sha256']=digest(pathlib.Path(__file__))
    result['python_version']=sys.version
    result['git_version']=subprocess.check_output(['git','--version'],text=True).strip()
    result['custom_identity']=identity
    result['development_only']=quick
    runner=out/'runner';runner.mkdir()
    for name in ['build.py','common.py','cache_lock.py','linux_archive.py']:
        shutil.copy2(pathlib.Path(__file__).with_name(name),runner/name)
    if cache_lock:
        shutil.copy2(cache_lock,out/'dependency-cache.lock.json')
        result['dependency_cache_lock_sha256']=digest(out/'dependency-cache.lock.json')
    save(out/'result.json',result);print('BUILD_DIRECTORY',out,flush=True)
    def finish():
        status='development-passed' if quick else 'passed'
        result.update(status=status,finished_at=timestamp());save(out/'result.json',result)
        pointer={'result':str(out/'result.json'),'source_sha':sha}
        if result_pointer:save(result_pointer,pointer)
        if not quick and not defer_success and identity is None:save(home/'build-results/latest-success.json',pointer)
        print(json.dumps({'status':status,'tests':result['tests']['tests'],'output':str(out)}),flush=True)
        return result
    try:
        started_ns=time.time_ns()
        if resume_maven:
            witness=verified_maven_witness(resume_maven,source,out/'patches.yml',pathlib.Path(__file__).with_name('toolchains.lock.json'))
            result['maven_reused_from']=str(pathlib.Path(resume_maven).resolve())
            result['maven_runner_sha256']=witness['build_runner_sha256'];result['command']=witness['command']
            shutil.copy2(pathlib.Path(resume_maven).parent/'maven.log',out/'maven.log')
            shutil.copytree(pathlib.Path(resume_maven).parent/'runner',out/'maven-runner')
            code=0
        else:
            with (out/'maven.log').open('w',encoding='utf-8') as log:
                code=subprocess.run(cmd,cwd=source,env=env,stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW if os.name=='nt' else 0).returncode
        result['maven_returncode']=code
        files = sorted(source.glob('*/target/surefire-reports/TEST-*.xml'))
        if quick:
            expected={'TEST-'+test+'.xml' for test in tests}
            files=[p for p in files if p.name in expected and p.stat().st_mtime_ns>=started_ns]
        with zipfile.ZipFile(out/'test-reports.zip','w',zipfile.ZIP_DEFLATED) as reports:
            for p in files:
                reports.write(p,p.relative_to(source))
        result['tests']=test_results(source,files)
        if code:raise Failure('Maven failed; see '+str(out/'maven.log'))
        if result['tests']['tests']==0 or result['tests']['failures'] or result['tests']['errors']:raise Failure('No successful nonempty test evidence')
        if quick and expected!={pathlib.Path(s['file']).name for s in result['tests']['suites'] if s['tests']>s['skipped']}:
            raise Failure('Each requested QUICK test class must run at least one test')
        result['generated_consumer_poms']=ensure_clean(source)
        if git(source,'rev-parse','HEAD')!=sha:raise Failure('Build changed the source commit')
        if quick and not windows_zip:return finish()
        products=source/'portfolio-product/target/products'
        runtime_root=products/'name.abuchen.portfolio.distro.product/win32/win32/x86_64'
        if quick:
            # Tycho materializes products at package. Its archive/installer
            # executions run in later phases, which this command never enters.
            packaging=[*mvn,'clean','package','-Ppackage-distro','-DskipTests']
            result['development_zip_command']=packaging
            with (out/'development-zip.log').open('w',encoding='utf-8') as log:
                code=subprocess.run(packaging,cwd=source,env=env,stdout=log,stderr=subprocess.STDOUT,
                                    creationflags=subprocess.CREATE_NO_WINDOW if os.name=='nt' else 0).returncode
            if code:raise Failure('Development product packaging failed; see '+str(out/'development-zip.log'))
            ensure_clean(source)
            if git(source,'rev-parse','HEAD')!=sha:raise Failure('Packaging changed the source commit')
            product=runtime_root/rootfolder
            if not product.is_dir():raise Failure('Missing materialized Windows x64 product')
            version=identity['release'] if identity else registry['upstream']['tag']
            development_zip=out/f'development-{launcher}-{version}-win32-x86_64.zip'
            with zipfile.ZipFile(development_zip,'x',zipfile.ZIP_DEFLATED) as archive:
                for file in sorted(product.rglob('*')):
                    if file.is_file():archive.write(file,file.relative_to(runtime_root))
            zips=[development_zip]
        else:
            zips=list(products.glob('PortfolioPerformance-distro-*-win32.win32.x86_64.zip'))
            linux_products=list(products.glob('PortfolioPerformance-distro-*-linux.gtk.x86_64.tar.gz'))
            if identity and len(linux_products)==1:
                result['maven_product_linux_sha256']=digest(linux_products[0])
        if len(zips)!=1:raise Failure('Expected one Windows x64 distro ZIP with runtime')
        result['maven_product_zip_sha256']=digest(zips[0])
        if resume_maven and result['maven_product_zip_sha256']!=witness.get('maven_product_zip_sha256'):
            raise Failure('Maven product ZIP no longer matches the original witness')
        with zipfile.ZipFile(zips[0]) as z:
            runtime_files=[n for n in z.namelist() if n.endswith('/bin/javaw.exe')]
            if not runtime_files:raise Failure('Packaged Java runtime not found in ZIP')
            exe=z.read(runtime_files[0]);pe=int.from_bytes(exe[0x3c:0x40],'little')
            if exe[:2]!=b'MZ' or int.from_bytes(exe[pe+4:pe+6],'little')!=0x8664:raise Failure('Packaged runtime is not Windows AMD64')
            result['runtime_javaw']=runtime_files
            if registry['distribution']['channel']!='baseline':
                ini=z.read(f'{rootfolder}/{launcher}.ini').decode('utf-8-sig').splitlines()
                marker=ini.index('-vmargs')
                if '-Dname.abuchen.portfolio.in-app-update=disable' not in ini[marker+1:]:raise Failure('Custom package would still accept official in-app updates')
                if registry['distribution']['update_policy']!='disabled':raise Failure('Custom update policy must be disabled')
                result['official_in_app_updates_disabled']=True
                if '-Dname.kibkib.portfolio.release='+identity['release'] not in ini[marker+1:]:raise Failure('Custom release label is missing')
                if f'{rootfolder}/{launcher}.exe' not in z.namelist() or f'{rootfolder}/PortfolioPerformance.exe' in z.namelist():raise Failure('Custom launcher is not isolated')
                config=z.read(f'{rootfolder}/configuration/config.ini').decode('utf-8-sig')
                if 'PortfolioPerformanceCustom' not in config or identity['release'] not in config:raise Failure('Custom workspace/build identity missing from config.ini')
                if '/jre/' not in runtime_files[0] or '_21.0.5/' not in runtime_files[0]:raise Failure('Bundled Java differs from the approved runtime')
        java=runtime_root/runtime_files[0].replace('javaw.exe','java.exe')
        if not java.is_file():raise Failure('Packaged Java executable is missing from the unpacked product')
        with short_path(runtime_root) as directory:
            if resume_maven:
                with zipfile.ZipFile(zips[0]) as z:
                    for entry in z.infolist():
                        if not entry.is_dir():
                            actual=directory/pathlib.PurePosixPath(entry.filename)
                            if not actual.is_file() or digest(actual)!=hashlib.sha256(z.read(entry.filename)).hexdigest():raise Failure('Unpacked Maven product differs from its verified ZIP: '+entry.filename)
                result['resumed_product_matches_zip']=True
            result['bundled_java_version']=subprocess.check_output([str(directory/java.relative_to(runtime_root)),'-version'],stderr=subprocess.STDOUT,text=True,creationflags=subprocess.CREATE_NO_WINDOW)
        selected=[zips[0]]
        if linux_archive:
            if not identity:raise Failure('Linux release packaging requires Custom identity')
            from linux_archive import package
            if len(linux_products)!=1:raise Failure('Expected one Linux GTK x64 Tycho archive')
            if resume_maven and result['maven_product_linux_sha256']!=witness.get('maven_product_linux_sha256'):
                raise Failure('Linux product has no matching hash in the Maven witness; use a fresh FULL build')
            linux_name=f"{launcher}-{identity['release']}-linux-gtk-x86_64.tar.gz"
            linux_path=out/linux_name
            linux_result=package(linux_products[0],linux_path,identity,epoch)
            save(out/'linux-inspection.json',linux_result)
            result['linux_inspection']='linux-inspection.json'
            result['artifacts'].append({'file':linux_name,'bytes':linux_path.stat().st_size,'sha256':digest(linux_path)})
        if installer:
            selected.append(compile_installer(source,nsis,env,out,identity))
            result['installer_returncode']=0
        for p in selected:
            filename=f"{launcher}-{identity['release']}-win32-x86_64.zip" if identity and p.suffix=='.zip' else p.name
            dest=p if quick else out/filename
            if not quick:shutil.copy2(p,dest)
            result['artifacts'].append({'file':dest.name,'bytes':dest.stat().st_size,'sha256':digest(dest)})
        return finish()
    except BaseException as exc:
        result.update(status='failed',error=str(exc),finished_at=timestamp());save(out/'result.json',result)
        raise

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--home',type=pathlib.Path,required=True);p.add_argument('--source',type=pathlib.Path,required=True);p.add_argument('--offline',action='store_true');p.add_argument('--installer',action='store_true');p.add_argument('--distribution-manifest',type=pathlib.Path);p.add_argument('--cache-lock',type=pathlib.Path);p.add_argument('--defer-success',action='store_true');p.add_argument('--result-pointer',type=pathlib.Path);p.add_argument('--resume-maven',type=pathlib.Path);p.add_argument('--mode',choices=['QUICK','STANDARD','FULL'],default='QUICK');p.add_argument('--linux-archive',action='store_true')
    p.add_argument('--test',action='append',default=[],help='QUICK test class, repeatable')
    p.add_argument('--module',action='append',default=[],help='QUICK Maven artifact ID, repeatable')
    p.add_argument('--windows-zip',action='store_true',help='Also build a development Windows ZIP in QUICK')
    args=p.parse_args()
    try:run(args.source,args.home,args.offline,args.installer,args.distribution_manifest,args.cache_lock,args.defer_success,args.result_pointer,args.resume_maven,args.mode,args.linux_archive,tests=args.test,modules=args.module,windows_zip=args.windows_zip)
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
