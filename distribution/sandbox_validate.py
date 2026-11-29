"""Isolated Windows installer/runtime gate. UI proof is supplied after Computer Use checks.

Only public test fixtures and built artifacts enter the disposable guest.
No host user portfolio or host installation is opened or changed.
"""
import argparse,json,os,pathlib,shutil,subprocess,sys,time,uuid
from xml.sax.saxutils import escape
from common import Failure,digest,read,save,timestamp

def validate(home,source,build_pointer):
    home=pathlib.Path(home).resolve();source=pathlib.Path(source).resolve()
    pointer=read(build_pointer);resultpath=pathlib.Path(pointer['result']).resolve()
    if not resultpath.is_relative_to(home/'build-results'):raise Failure('Build result is outside this workspace')
    built=read(resultpath)
    if built['status']!='passed' or not built.get('custom_identity'):raise Failure('Successful Custom build required')
    if shutil.disk_usage(home).free<2*1024**3:raise Failure('At least 2 GiB of free disk space is required for isolated validation')
    registry=read(resultpath.parent/'patches.yml')
    control=registry['distribution']['official_control']
    baseline=(home/'build-results'/control['build_id']).resolve()
    if not baseline.is_relative_to(home/'build-results'):raise Failure('Official control path escaped the workspace')
    official=read(baseline/'result.json')
    if official['source_sha']!=control['commit'] or control['commit']!=registry['upstream']['commit']:raise Failure('Wrong official control build')
    control_installer=next(a for a in official['artifacts'] if a['file'].endswith('-setup.exe'))
    if control_installer['sha256']!=control['installer_sha256']:raise Failure('Official control installer pin changed')
    workspace=home/'distribution-work/stage2-sandbox';inputs=workspace/'input';outputs=workspace/'output'
    runid=uuid.uuid4().hex;inp=inputs/runid;out=outputs/runid
    inp.mkdir(parents=True,exist_ok=False);out.mkdir(parents=True,exist_ok=False)
    def copy_artifact(directory,record,name):
        p=(directory/record['file']).resolve()
        if not p.is_relative_to(directory.resolve()) or digest(p)!=record['sha256']:raise Failure('Artifact checksum/path mismatch')
        shutil.copy2(p,inp/name)
    copy_artifact(baseline,control_installer,'official-setup.exe')
    copy_artifact(resultpath.parent,next(a for a in built['artifacts'] if a['file'].endswith('-setup.exe')),'custom-setup.exe')
    copy_artifact(resultpath.parent,next(a for a in built['artifacts'] if a['file'].endswith('.zip')),'custom.zip')
    shutil.copy2(source/'name.abuchen.portfolio.tests/src/fileversions/client69.xml',inp/'sample.xml')
    shutil.copy2(pathlib.Path(__file__).with_name('sandbox_guest.ps1'),inp/'guest.ps1')
    tools=read(pathlib.Path(__file__).with_name('toolchains.lock.json'))['tools']
    jdk=home/'toolchains'/next(t['directory'] for t in tools if t['name']=='jdk')
    guest_jdk=inputs/'tools/jdk'
    if not guest_jdk.exists():shutil.copytree(jdk,guest_jdk)
    config={'input':f'C:/Inputs/{runid}','output':f'C:/Evidence/{runid}','candidate':built['source_sha'],'release':built['custom_identity']['release']}
    save(inp/'config.json',config)
    wsb=shutil.which('wsb.exe')
    if not wsb:raise Failure('Windows Sandbox CLI is not installed')
    sandbox_id=os.environ.get('PP_TEST_SANDBOX_ID')
    if sandbox_id:
        sandbox_id=str(uuid.UUID(sandbox_id))
    else:
        before=subprocess.check_output([wsb,'list'],text=True).strip()
        if before:raise Failure('An existing Sandbox must not be reused without an explicit owned PP_TEST_SANDBOX_ID')
        wsbfile=workspace/(runid+'.wsb')
        wsbfile.write_text('<Configuration><VGpu>Disable</VGpu><Networking>Disable</Networking><ClipboardRedirection>Disable</ClipboardRedirection><MemoryInMB>4096</MemoryInMB><MappedFolders>'+''.join(f'<MappedFolder><HostFolder>{escape(str(host))}</HostFolder><SandboxFolder>{guest}</SandboxFolder><ReadOnly>{readonly}</ReadOnly></MappedFolder>' for host,guest,readonly in [(inputs,'C:\\Inputs','true'),(outputs,'C:\\Evidence','false')])+'</MappedFolders></Configuration>',encoding='utf-8')
        subprocess.Popen([str(pathlib.Path(os.environ['SystemRoot'])/'System32/WindowsSandbox.exe'),str(wsbfile)],creationflags=subprocess.CREATE_NO_WINDOW)
        for _ in range(120):
            ids=subprocess.check_output([wsb,'list'],text=True).strip().splitlines()
            if len(ids)==1:
                sandbox_id=str(uuid.UUID(ids[0]));break
            time.sleep(1)
        if not sandbox_id:raise Failure('Windows Sandbox did not start')
    # The VM appears in `list` before its interactive logon session is ready.
    for _ in range(120):
        try:
            probe=subprocess.run([wsb,'exec','--id',sandbox_id,'--run-as','ExistingLogin','--command','whoami.exe','--raw'],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,timeout=10,creationflags=subprocess.CREATE_NO_WINDOW)
            if probe.returncode==0:break
        except subprocess.TimeoutExpired:pass
        time.sleep(1)
    else:raise Failure('Windows Sandbox interactive session did not become ready')
    command=f'powershell.exe -NoProfile -ExecutionPolicy Bypass -File "C:\\Inputs\\{runid}\\guest.ps1" -Config "C:\\Inputs\\{runid}\\config.json"'
    save(out/'host.json',{'candidate':built['source_sha'],'build_result':str(resultpath),'sandbox_id':sandbox_id,'started_at':timestamp(),'ui_proof_path':str(out/'ui-proof.json')})
    print('SANDBOX_EVIDENCE',out,flush=True)
    print('UI_PROOF_REQUIRED',out/'ui-proof.json',flush=True)
    with (out/'wsb-exec.log').open('w',encoding='utf-8') as log:
        proc=subprocess.Popen([wsb,'exec','--id',sandbox_id,'--run-as','ExistingLogin','--command',command,'--raw'],stdout=log,stderr=subprocess.STDOUT,creationflags=subprocess.CREATE_NO_WINDOW)
        deadline=time.monotonic()+2100
        while time.monotonic()<deadline:
            report=out/'validation.json'
            if report.exists():
                verdict=read(report)
                if verdict['status']!='passed':raise Failure('Sandbox validation failed: '+str(verdict.get('error')))
                if verdict['candidate']!=built['source_sha']:raise Failure('Sandbox result is for another candidate')
                save(resultpath.parent/'sandbox-validation.json',{'evidence':str(out),'verdict':verdict})
                print('SANDBOX_PASSED',len(verdict['checks']),flush=True)
                return verdict
            if proc.poll() is not None:raise Failure('Sandbox command exited without validation evidence: '+str(out))
            time.sleep(2)
        raise Failure('Sandbox gate timed out; see '+str(out))

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--home',type=pathlib.Path,required=True);p.add_argument('--source',type=pathlib.Path,required=True);p.add_argument('--build-pointer',type=pathlib.Path,required=True);a=p.parse_args()
    try:validate(a.home,a.source,a.build_pointer)
    except Failure as exc:print(str(exc),file=sys.stderr);sys.exit(1)
