"""Focused offline importer regressions; no application or GUI launch."""
import base64,os,pathlib,subprocess,sys,tempfile,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from poeditor_update import context_map,fix_apostrophes,printf_arguments,syntax_issues

class ImportPolicyTest(unittest.TestCase):
    def test_context_and_term_are_independent(self):
        contexts=context_map('<translations><artifacts><artifact><context>a</context><path>x</path><filename>labels</filename></artifact><artifact><context>b</context><path>y</path><filename>labels</filename></artifact></artifacts></translations>')
        self.assertNotEqual(contexts['a']['target'],contexts['b']['target'])
    def test_duplicate_context_is_rejected(self):
        with self.assertRaises(ValueError):
            context_map('<translations><artifacts>'+2*'<artifact><context>a</context><path>x</path><filename>labels</filename></artifact>'+'</artifacts></translations>')
    def test_official_apostrophe_encoding_is_idempotent(self):
        for value in ["'{0}'", "''{0}''", "isn't {0}", "plain apostrophe's"]:
            escaped=fix_apostrophes(value)
            self.assertEqual(escaped,fix_apostrophes(escaped))
        self.assertEqual("''{0}''",fix_apostrophes("'{0}'"))
        self.assertEqual("plain apostrophe's",fix_apostrophes("plain apostrophe's"))
    def test_formatter_indices_reordering_and_literal_percent(self):
        self.assertEqual(printf_arguments('%s %d'),printf_arguments('%2$d %1$s'))
        self.assertEqual([],printf_arguments('TARGET % of Total'))
        self.assertEqual([(1,'d')],printf_arguments('number % d'))
        self.assertTrue(syntax_issues('%s %d','%s'))
        self.assertTrue(syntax_issues('%d','%s'))
    def test_accelerator_is_preserved(self):
        self.assertEqual([],syntax_issues('Save\tCtrl+S','Uložit\tCtrl+S'))
        self.assertTrue(syntax_issues('Save\tCtrl+S','Uložit\tCtrl+X'))

class JavaResourceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.temp=tempfile.TemporaryDirectory();cls.root=pathlib.Path(cls.temp.name)
        cls.jdk=pathlib.Path(os.environ['JAVA_HOME']);cls.jar=pathlib.Path(os.environ['PP_TRANSLATION_BUILD_TOOLS'])
        source=pathlib.Path(__file__).resolve().parents[1]/'TranslationBundleTool.java'
        subprocess.run([str(cls.jdk/'bin/javac.exe'),'-encoding','UTF-8','-cp',str(cls.jar),'-d',str(cls.root),str(source)],check=True,capture_output=True)
    @classmethod
    def tearDownClass(cls):cls.temp.cleanup()
    def java(self,mode,*args,check=True):
        return subprocess.run([str(self.jdk/'bin/java.exe'),'-cp',str(self.root)+';'+str(self.jar),'TranslationBundleTool',mode,*map(str,args)],check=check,capture_output=True,text=True,encoding='utf-8')
    def test_native_duplicate_key_detection(self):
        file=self.root/'duplicate.properties';file.write_text('a=1\na=2\n',encoding='utf-8')
        listing=self.root/'duplicate-files.txt';listing.write_text(str(file),encoding='utf-8')
        self.assertNotEqual(0,self.java('dump',listing,check=False).returncode)
    def test_canonical_unicode_multiline_escaping_and_untouched_custom_key(self):
        file=self.root/'roundtrip.properties';file.write_text('Existing = old\nCustomKey = retain\n',encoding='utf-8')
        value="  Žluťoučký\nsecond\r\nthird\tCtrl+S\\path's  "
        enc=lambda s:base64.b64encode(s.encode()).decode()
        updates=self.root/'updates.tsv';updates.write_text(enc('Existing')+'\t'+enc(value),encoding='utf-8')
        self.java('write',file,updates)
        listing=self.root/'roundtrip-files.txt';listing.write_text(str(file),encoding='utf-8')
        values={base64.b64decode(r.split('\t')[1]).decode():base64.b64decode(r.split('\t')[2]).decode() for r in self.java('dump',listing).stdout.splitlines()}
        self.assertEqual(value,values['Existing']);self.assertEqual('retain',values['CustomKey'])
        self.assertIn('\\u017D',file.read_text(encoding='utf-8'))
    def test_message_format_placeholders_quotes_and_czech_choices(self):
        pairs=[("''{0}''",fix_apostrophes("'{0}'"),'strict'),('{0} {1}','{0}','strict'),('{0}',"'{0}'",'strict'),('{0,number}','{0,date}','strict'),('{0,choice,0#zero|1<{0} rows}','{0,choice,0#nula|1<{0} řádky|4<{0} řádků}','strict'),('{0} transactions','{0,choice,0#0 transakcí|1#1 transakce|1<{0} transakce|4<{0} transakcí}','numeric-choice')]
        enc=lambda s:base64.b64encode(s.encode()).decode()
        file=self.root/'message-format.tsv';file.write_text('\n'.join(enc(s)+'\t'+enc(t)+'\t'+kind for s,t,kind in pairs),encoding='utf-8')
        issues=[base64.b64decode(line).decode() for line in self.java('message-format',file).stdout.splitlines()]
        self.assertEqual('',issues[0]);self.assertTrue(all(issues[1:4]));self.assertEqual(['',''],issues[4:])

if __name__=='__main__':unittest.main()
