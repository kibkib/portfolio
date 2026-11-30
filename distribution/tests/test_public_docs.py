import json,pathlib,sys,tempfile,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from render_docs import render
from integrate import documentation_changes_only

class PublicDocsTests(unittest.TestCase):
    def test_registry_controls_enabled_rows_and_stale_check(self):
        with tempfile.TemporaryDirectory() as area:
            repo=pathlib.Path(area);docs=repo/'distribution/patches';docs.mkdir(parents=True)
            (repo/'distribution/README.template.md').write_text('{{release}}\n{{upstream}}\n{{patch_table}}\n{{qualification}}',encoding='utf-8')
            (repo/'CHANGELOG.md').write_text('## r4\n## r2',encoding='utf-8')
            (docs/'fix.md').write_text('# English implementation and test plan',encoding='utf-8')
            p={'id':'fix','enabled':True,'order':10,'test_plan':'distribution/patches/fix.md','upstream_pr':'https://example.invalid/pr/1','documentation':{'title':'Fix','benefit':'Refreshes details','introduced_in':'r2','original_author':'Example author'}}
            m={'upstream':{'tag':'0.90.0'},'distribution':{'release_tag':'r4'},'qualification_mode':'STANDARD','patches':[p]}
            render(repo,m,docs);render(repo,m,docs,check=True)
            text=(repo/'README.md').read_text(encoding='utf-8')
            self.assertIn('Example author',text);self.assertIn('https://example.invalid/pr/1',text)
            p['enabled']=False
            with self.assertRaises(ValueError):render(repo,m,docs,check=True)
            render(repo,m,docs);self.assertNotIn('Refreshes details',(repo/'README.md').read_text(encoding='utf-8'))
    def test_application_changes_are_not_documentation_only(self):
        self.assertTrue(documentation_changes_only(['README.md','patches.yml','distribution/patches/fix.md']))
        self.assertFalse(documentation_changes_only(['name.abuchen.portfolio/Trade.java']))
        self.assertFalse(documentation_changes_only(['portfolio-product/name.abuchen.portfolio.product']))
