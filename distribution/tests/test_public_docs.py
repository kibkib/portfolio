import pathlib,sys,tempfile,unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]))
from render_docs import render
from integrate import documentation_changes_only

class PublicDocsTests(unittest.TestCase):
    def test_registry_controls_enabled_rows_and_stale_check(self):
        with tempfile.TemporaryDirectory() as area:
            repo=pathlib.Path(area);docs=repo/'distribution/patches';docs.mkdir(parents=True)
            (repo/'distribution/README.template.md').write_text('{{release}}\n{{upstream}}\n{{patch_table}}\n{{qualification}}',encoding='utf-8')
            (repo/'CHANGELOG.md').write_text('## kibkib-v0.90.0-r4\n## kibkib-v0.90.0-r2',encoding='utf-8')
            (docs/'fix.md').write_text('# English implementation and test plan',encoding='utf-8')
            p={'id':'fix','enabled':True,'order':10,'test_plan':'distribution/patches/fix.md','upstream_pr':'https://example.invalid/pr/1','documentation':{'title':'Fix','type':'Bug fix','benefit':'Refreshes details','introduced_in':'kibkib-v0.90.0-r2','last_updated_in':'kibkib-v0.90.0-r4','original_author':'Example author'}}
            m={'upstream':{'tag':'0.90.0'},'distribution':{'release_tag':'kibkib-v0.90.0-r4'},'qualification_mode':'STANDARD','patches':[p]}
            render(repo,m,docs);render(repo,m,docs,check=True)
            text=(repo/'README.md').read_text(encoding='utf-8')
            self.assertIn('| [Fix](distribution/patches/fix.md) | Bug fix | Refreshes details | '
                          '[r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2) | '
                          '[r4](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r4) |', text)
            self.assertNotIn('Example author',text);self.assertNotIn('https://example.invalid/pr/1',text)
            registry=(repo/'patches.yml').read_text(encoding='utf-8')
            self.assertIn('Example author',registry);self.assertIn('https://example.invalid/pr/1',registry)
            self.assertIn('English implementation and test plan',(docs/'fix.md').read_text(encoding='utf-8'))
            for key, invalid, message in (
                ('type','Other','Invalid public patch type'),
                ('last_updated_in','kibkib-v0.90.0-r1','Invalid release order'),
                ('last_updated_in','kibkib-v0.90.0-r3','Patch revision missing from changelog'),
            ):
                with self.subTest(key=key,invalid=invalid):
                    previous=p['documentation'][key]
                    p['documentation'][key]=invalid
                    with self.assertRaisesRegex(ValueError,message):
                        render(repo,m,docs)
                    p['documentation'][key]=previous
            p['enabled']=False
            with self.assertRaises(ValueError):render(repo,m,docs,check=True)
            render(repo,m,docs);self.assertNotIn('Refreshes details',(repo/'README.md').read_text(encoding='utf-8'))
    def test_application_changes_are_not_documentation_only(self):
        self.assertTrue(documentation_changes_only(['README.md','patches.yml','distribution/patches/fix.md']))
        self.assertFalse(documentation_changes_only(['name.abuchen.portfolio/Trade.java']))
        self.assertFalse(documentation_changes_only(['portfolio-product/name.abuchen.portfolio.product']))
    def test_screenshot_allowlist(self):
        self.assertTrue(documentation_changes_only([
            'distribution/screenshots/README.md', 'distribution/screenshots/widget-reset.png',
        ]))
        for path in ('../widget.png', 'Widget.png', 'widget.png.exe', 'widget.svg', 'nested/widget.png'):
            self.assertFalse(documentation_changes_only(['distribution/screenshots/'+path]), path)
