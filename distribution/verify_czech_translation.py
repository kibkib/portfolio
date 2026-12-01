"""Verify the integrated Czech resources against independent pinned sources."""
import argparse,json,pathlib,subprocess
from common import git,read,save
from poeditor_update import context_map,decoded

def verify(repo,manifest,home,output):
    repo=pathlib.Path(repo);home=pathlib.Path(home);output=pathlib.Path(output);output.mkdir(parents=True,exist_ok=False)
    entry=next(p for p in manifest['patches'] if p['id']=='czech-translation-update' and p['enabled'])
    base=manifest['upstream']['commit'];feature=entry['tip'];mapping=context_map(git(repo,'show',base+':portfolio-app/releng/translation-config.xml'))
    changed=git(repo,'diff','--name-only',base,feature).splitlines()
    if not changed or any(not p.endswith('_cs.properties') for p in changed):raise ValueError('Translation feature changes non-Czech resources')
    if any(p not in {m['target'] for m in mapping.values()} for p in changed):raise ValueError('Unmapped Czech file')
    refs=[base,feature]+[p['tip'] for p in manifest['patches'] if p['enabled'] and p['order']<entry['order']]
    paths={};files=[]
    for ref in dict.fromkeys(refs):
        for context,m in mapping.items():
            for kind in (['base','target'] if ref==base else ['target']):
                path=m[kind];file=output/ref/path;file.parent.mkdir(parents=True,exist_ok=True)
                raw=git(repo,'show',ref+':'+path,check=False)
                if raw.returncode:
                    if kind=='base':raise ValueError('Missing base resource')
                    text=''
                else:text=raw.stdout
                file.write_text(text,encoding='utf-8');paths[(ref,context,kind)]=file;files.append(file)
    for context,m in mapping.items():
        file=repo/m['target'];paths[('candidate',context,'target')]=file;files.append(file)
    jdk=home/'toolchains/jdk-21.0.13.1+2';jar=repo/'portfolio-build-tools/target/portfolio-build-tools-0.90.0.jar'
    classes=output/'classes';classes.mkdir()
    subprocess.run([str(jdk/'bin/javac.exe'),'-encoding','UTF-8','-cp',str(jar),'-d',str(classes),str(pathlib.Path(__file__).with_name('TranslationBundleTool.java'))],check=True,capture_output=True)
    listing=output/'files.txt';listing.write_text('\n'.join(map(str,files)),encoding='utf-8')
    p=subprocess.run([str(jdk/'bin/java.exe'),'-cp',str(classes)+';'+str(jar),'TranslationBundleTool','dump',str(listing)],check=True,capture_output=True,text=True,encoding='utf-8')
    values={str(f):{} for f in files}
    for line in p.stdout.splitlines():
        file,key,value=map(decoded,line.split('\t'));values[file][key]=value
    def bundle(ref,context,kind='target'):return values[str(paths[(ref,context,kind)])]
    preserved=[];actual_changes=0
    for context,m in mapping.items():
        original=bundle(base,context);english=bundle(base,context,'base');translated=bundle(feature,context)
        if not original.keys()<=translated.keys():raise ValueError('Missing original Czech key: '+context)
        diff={k for k in set(original)|set(translated) if original.get(k)!=translated.get(k)}
        if not diff<=english.keys():raise ValueError('Translation changed keys outside baseline: '+context)
        actual_changes+=len(diff);expected=dict(translated)
        for ref in refs[2:]:
            for key,value in bundle(ref,context).items():
                if key not in english:
                    if key in expected and expected[key]!=value:raise ValueError('Conflicting custom key: '+key)
                    expected[key]=value
                    if (context,key) not in preserved:preserved.append((context,key))
        if bundle('candidate',context)!=expected:raise ValueError('Integrated Czech values differ: '+context)
    if actual_changes!=entry['source_export']['changed']:raise ValueError('Actual translation count differs')
    result={'status':'passed','contexts':len(mapping),'changed_translations':actual_changes,'changed_files':changed,'preserved_custom_keys':preserved,'only_czech_resources_in_feature':True}
    save(output/'result.json',result);print(json.dumps(result,ensure_ascii=True));return result

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('--repo',type=pathlib.Path,required=True);p.add_argument('--manifest',type=pathlib.Path,required=True);p.add_argument('--home',type=pathlib.Path,required=True);p.add_argument('--output',type=pathlib.Path,required=True);a=p.parse_args()
    verify(a.repo,read(a.manifest),a.home,a.output)
