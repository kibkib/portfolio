"""Offline Czech-only POEditor import using pinned PP context mapping and formatter.

Use the latest user-provided POEditor export for every update. No API credentials
or remote writes. Apply official technical apostrophe escaping without editing
the language or trimming the definitions.
The source export stays outside Git. Reports record every classification.
"""
import argparse,base64,collections,hashlib,json,pathlib,re,subprocess,xml.etree.ElementTree as ET

def encoded(value):return base64.b64encode(value.encode('utf-8')).decode('ascii')
def decoded(value):return base64.b64decode(value).decode('utf-8')
def git(repo,*args):
    return subprocess.check_output(['git','-c','credential.helper=','-C',str(repo),*args],encoding='utf-8')
def context_map(xml):
    result={}
    for artifact in ET.fromstring(xml).findall('./artifacts/artifact'):
        context=artifact.findtext('context');directory=artifact.findtext('path');name=artifact.findtext('filename')
        if context in result:raise ValueError('Duplicate context: '+context)
        result[context]={'base':directory+'/'+name+'.properties','target':directory+'/'+name+'_cs.properties','excludes':[e.text for e in artifact.findall('./excludes/string')]}
    return result

PRINTF=re.compile(r'%(?:(\d+)\$)?([-#+ 0,(<]*)(\d+)?(?:\.(\d+))?([tT])?([a-zA-Z%])')
def printf_arguments(text):
    result=[];implicit=0;last=None
    for m in PRINTF.finditer(text):
        index,flags,_,_,date,conversion=m.groups()
        # Literal prose such as "% of Total" is not a Formatter directive.
        if ' ' in flags and m.end()<len(text) and text[m.end()].isalpha() and not index and not m.group(3):continue
        if conversion in ('%','n') and not date:continue
        if not date and conversion not in 'bBhHsScCdoxXeEfgGaA':continue
        if '<' in flags:
            if last is None:raise ValueError('Formatter relative argument without predecessor')
            arg=last
        elif index:arg=int(index)
        else:implicit+=1;arg=implicit
        last=arg;result.append((arg,('t'+conversion) if date else conversion.lower()))
    return sorted(result)

def fix_apostrophes(value):
    # Same technical normalization as portfolio-releng DownloadTranslationsTask.
    return re.sub(r"''|'", "''", value) if '{' in value else value

# Both call sites pass numeric collection/transaction counts in stable 0.90.0.
NUMERIC_CHOICE={('ui.messages','LabelNumberDataSeries'),('ui.messages','LabelTransactionCount')}

def syntax_issues(source,target):
    issues=[]
    if printf_arguments(source)!=printf_arguments(target):issues.append('Formatter argument indices/conversions differ')
    if '\x00' in target:issues.append('NUL character')
    # A tab separates menu labels from accelerators. Preserve the actual shortcut.
    if '\t' in source and source.rsplit('\t',1)[1]!=target.rsplit('\t',1)[-1]:issues.append('Tab-separated accelerator differs')
    return issues

def run(args):
    repo=args.repo.resolve();output=args.output.resolve();output.mkdir(parents=True,exist_ok=False)
    tool=pathlib.Path(__file__).with_name('TranslationBundleTool.java')
    classes=output/'classes';classes.mkdir()
    subprocess.run([str(args.jdk/'bin/javac.exe'),'-encoding','UTF-8','-cp',str(args.build_tools),'-d',str(classes),str(tool)],check=True,capture_output=True,text=True)
    cp=str(classes)+';'+str(args.build_tools)
    def java(mode,*values):
        p=subprocess.run([str(args.jdk/'bin/java.exe'),'-Dfile.encoding=UTF-8','-cp',cp,'TranslationBundleTool',mode,*map(str,values)],check=True,capture_output=True,text=True,encoding='utf-8')
        return p.stdout
    export=args.export.read_bytes();items=json.loads(export.decode('utf-8-sig'))
    identities=[(p['context'],p['term']) for p in items]
    if len(identities)!=len(set(identities)):raise ValueError('Duplicate context + term')
    for item in items:
        if not isinstance(item['definition'],str) or not item['definition'].strip() or item.get('fuzzy') or item.get('term_plural'):raise ValueError('Empty, fuzzy or plural definition: '+str(item['term']))
    mapping=context_map(git(repo,'show',args.base_ref+':portfolio-app/releng/translation-config.xml'))
    unknown=set(p['context'] for p in items)-mapping.keys()
    if unknown:raise ValueError('Unknown contexts: '+str(sorted(unknown)))
    files=[];base_paths={};targets={}
    for context,m in mapping.items():
        base=output/'baseline'/m['base'];base.parent.mkdir(parents=True,exist_ok=True)
        base.write_text(git(repo,'show',args.base_ref+':'+m['base']),encoding='utf-8')
        base_paths[context]=base;files.append(base)
        target=repo/m['target'];targets[context]=target
        if target.exists():files.append(target)
    listing=output/'files.txt';listing.write_text('\n'.join(map(str,files)),encoding='utf-8')
    properties={str(p):{} for p in files}
    for line in java('dump',listing).splitlines():
        file,key,value=map(decoded,line.split('\t'));properties[file][key]=value
    records=[];mf=[];updates=collections.defaultdict(dict);warnings=[]
    for item in items:
        context,key=item['context'],item['term'];value=fix_apostrophes(item['definition']);m=mapping[context]
        base=properties[str(base_paths[context])];existing=properties.get(str(targets[context]),{})
        row={'context':context,'term':key,'file':m['target']}
        if key not in base:row.update(status='skipped',reason='not in baseline English bundle')
        elif any(re.fullmatch(pattern,key) for pattern in m['excludes']):row.update(status='skipped',reason='excluded by official translation configuration')
        else:
            row.update(status='same' if existing.get(key)==value else 'changed',source=base[key],definition=value)
            if value!=item['definition']:row.update(technical_apostrophe_escape=True,export_definition=item['definition'])
            issues=syntax_issues(base[key],value)
            if re.search(r'\{\d+\s*(?:[,}])',base[key]):mf.append((len(records),base[key],value,'numeric-choice' if (context,key) in NUMERIC_CHOICE else 'strict'))
            if issues:row['issues']=issues
            if base[key].count('&')!=value.count('&'):warnings.append({'context':context,'term':key,'kind':'mnemonic marker count differs','source':base[key],'definition':value})
            if any(c in value for c in '\n\r\t') or "'" in value:row['special_characters']=True
        records.append(row)
    batch=output/'message-format.tsv';batch.write_text('\n'.join(encoded(s)+'\t'+encoded(t)+'\t'+kind for _,s,t,kind in mf),encoding='utf-8')
    answers=java('message-format',batch).splitlines();assert len(answers)==len(mf),(len(answers),len(mf))
    for (index,_,_,_),answer in zip(mf,answers):
        issue=decoded(answer)
        if issue:records[index].setdefault('issues',[]).append(issue)
    for row in records:
        if row.get('issues'):
            row['previous_status']=row['status'];row['status']='incompatible'
        if row['status']=='changed':updates[row['file']][row['term']]=row['definition']
    before={}
    if args.write:
        for file,changes in updates.items():
            target=repo/file;before[file]=properties.get(str(target),{})
            updatefile=output/('updates-'+str(len(before))+'.tsv')
            updatefile.write_text('\n'.join(encoded(k)+'\t'+encoded(v) for k,v in changes.items()),encoding='utf-8')
            java('write',target,updatefile)
        # Native Java Properties must exactly recover every imported value and
        # retain every untouched key (including keys added by Custom patches).
        listing.write_text('\n'.join(str(repo/f) for f in updates),encoding='utf-8')
        actual={str(repo/f):{} for f in updates}
        for line in java('dump',listing).splitlines():
            file,key,value=map(decoded,line.split('\t'));actual[file][key]=value
        for file,changes in updates.items():
            if actual[str(repo/file)]!={**before[file],**changes}:raise ValueError('Runtime round-trip differs: '+file)
    counts=dict(collections.Counter(r['status'] for r in records))
    report={'source_file':args.export.name,'source_sha256':hashlib.sha256(export).hexdigest(),'base_commit':git(repo,'rev-parse',args.base_ref+'^{commit}').strip(),'write':args.write,'total':len(items),'counts':counts,'contexts':{c:{**m,'counts':dict(collections.Counter(r['status'] for r in records if r['context']==c))} for c,m in mapping.items()},'changed_files':sorted(updates),'incompatible':[r for r in records if r['status']=='incompatible'],'warnings':warnings,'records':records}
    (output/'report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print(json.dumps({k:report[k] for k in ['source_file','source_sha256','total','counts','changed_files']},indent=2))
    return report

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--repo',type=pathlib.Path,required=True);p.add_argument('--export',type=pathlib.Path,required=True)
    p.add_argument('--base-ref',default='0.90.0');p.add_argument('--jdk',type=pathlib.Path,required=True)
    p.add_argument('--build-tools',type=pathlib.Path,required=True);p.add_argument('--output',type=pathlib.Path,required=True)
    p.add_argument('--write',action='store_true');run(p.parse_args())
