# PP – čtvrtá etapa vlastní distribuce

Datum zahájení: 29. 11. 2026. Navazuje na STAGE1–3 a zachovává stávající
integrátor, registr, build i poslední funkční artefakty. Tato etapa neprovádí
žádné vzdálené změny, PR, aktivaci Actions ani vlastního updateru.
Dokumentace dokončena 30. 11. 2026.

## Nezávislé funkční patche

První patch security-performance-info-period zůstává na původním commitu
`f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b` včetně všech devíti regresních testů.

Druhý patch vychází výhradně z dodaného pp-calculation-items.patch.
Samostatná větev `feature/calculation-items-labels` má commit
`fee71a8f1e62aacfcfa6e07e17976ecb15343044` nad čistým PP 0.90.0
`789cbb149c2d891d9c353dbac467a15f91e5890b`. Čtyři produkční soubory zachovávají
předanou implementaci; pátým souborem je šest regresních testů.

CalculationLineItemPane dostal samostatný název Calculation Items / Podklady
výpočtu a rozlišuje existující typy ValuationAtStart/ValuationAtEnd pomocí
UI klíčů LabelValuationAtStart/LabelValuationAtEnd. CalculationLineItem.java,
core LabelQuotation, původní SecurityTabTransactions, výpočty i datový model
zůstávají beze změny. Ostatní panely transakcí dál používají původní klíč.

Samostatná lokální větev `upstream-pr/calculation-items-labels`, commit
`5f569801431146616ab04fa0ae5c7a71e8e45354`, obsahuje pouze druhý patch nad
aktuálním upstream masterem `024294dd4a7f58aa6b9417126a3f56cb1cc622ab`.
Cherry-pick proběhl bez konfliktů a všech šest cílených testů prošlo i zde.
Na čisté stabilní baseline prošlo stejných šest testů. Žádný PR nevznikl.

Patches.yml eviduje oba patche samostatně: pořadí 10 a 20, oba bez závislostí.
Distribuční fronta je nadále oddělena a aplikuje se poslední, v pořadí 10000.
Pořadí nepředstavuje závislost druhého patche na prvním.

CONTRIBUTING.md upstreamu popisuje překlady přes POEditor a v pokynech pro
autory kódu uvádí překlad nových popisků do všech jazyků. Dodaný rozsah EN/CS
je zachován; dalších 17 jazyků má
existující anglický fallback, jeho použitelnost ověřuje test. Před případným
upstream PR je potřeba doplnit překlady podle oficiálního postupu nebo rozsah
projednat s maintainery. Překlady nebyly odesílány žádné externí službě.

## Dodatečná distribuční oprava titulku

Skutečnou příčinou r1 v titulku po aktualizaci na r2 není chybný instalátor
ani staré JVM metadata. Původní Application.e4xmi měl pevný titulek včetně
release. Eclipse tento label uloží do
`workspace/.metadata/.plugins/org.eclipse.e4.workbench/workbench.xmi` a při
dalším spuštění obnoví. Změna výchozího Application.e4xmi proto nestačí.

LifeCycleManager.checkForModelChanges porovnává uložené model.version s verzí
OSGi bootstrap bundle, která je v r1/r2/r3 stejná 0.90.0. Výměna vlastní
revize tedy model automaticky nepřegeneruje. AboutDialog a WelcomePart již
správně používají DistributionInfo a JVM vlastnost
`name.kibkib.portfolio.release`; titulek byl samostatný historický zdroj.

Oprava v distribuční větvi `feature/custom-distribution`, commit
`1511c93f1e75211d39c137a47b18f8189696fbc6`, přidává do existujícího StartupAddon
obnovení labelu hlavního okna po načtení modelu z
DistributionInfo.getWindowTitle(). Ten používá stejnou JVM vlastnost jako
About a Welcome. Výchozí model má už jen název aplikace bez release.
Existující addon je přítomen i ve starém uloženém modelu; nově přidaný addon
v samotném výchozím modelu by tuto záruku neměl.

Nemění se model.version, nenařizuje se clearPersistedState a workspace se
nemaže. Opravuje se pouze label hlavního okna, nikoli obsah, rozměry,
uživatelská nastavení, dokumentová okna či nedávné soubory. Nevzniká závislost
bootstrap bundle na UI ani změna formátu portfolia/settings.

Produktové soubory a custom-distribution.json zůstávají verzovanými vstupy
existujícího buildu. Commit r3 identity je
`2cadf864b8181fa161651a20e00dc5b5ba922727`. Stávající build kontroluje jejich
shodu s release v manifestu a s vygenerovanými JVM argumenty; všechna tři
zobrazení za běhu nyní čtou centrální DistributionInfo.

Dva DistributionWindowTitleTest případy prošly: obnovený label r1 přechází na
r2 i r3 při zachování stejných objektů modelu, rozměrů a persisted state;
oficiální produkt bez Custom property a jiné dokumentové okno se nemění.
Sandbox kontrola custom-title byla zpřísněna i na přesný aktuální release.
Příprava testovacích preferences nově zachovává jejich existující obsah.

## Skutečný aktualizační scénář

V izolovaném Windows Sandboxu byl instalován původní nezměněný r1 instalátor,
otevřena a zavřena syntetická kopie C:/TestData/upgrade.xml a vytvořena
kontrolní preference distribution.upgrade.sentinel=keep-stage4. Použit byl
výchozí vlastní workspace, bez argumentu -data a bez clearPersistedState.

Instalace původního r2 přes r1 skutečně reprodukovala závadu: titulek r1,
Welcome r2 a About r2. Jcmd potvrdil aktuální JVM property r2. Uložený
r2-workbench.xmi stále obsahuje label r1. Výchozí adresář workspace,
kontrolní preference a RECENT_FILES s upgrade.xml se zachovaly.

Lokální důkazy: `C:/Codex/PortfolioPerformance/distribution-work/stage2-sandbox/output/stage4-upgrade/`
obsahuje r1/r2 properties, uložené modely, preferences a ready-r3.json.
R2 program byl následně odinstalován při zachování téhož workspace pro
standardní instalační gate r3. Workspace ani model nebyl odstraněn či resetován.
Závěrečná kvalifikace níže uvádí výsledek pokračování na opravenou r3.

Opakovatelná regresní kontrola při dalších vydáních: na původním instalátoru
otevřít syntetický soubor, upravit nefinanční nastavení a uložit model;
aktualizovat aplikaci se stejným výchozím workspace; ověřit titulek, Welcome,
About, JVM release, uloženou preferenci, rozložení a nedávné soubory. Čistý
workspace je doplňková kontrola, nikoli náhrada tohoto scénáře.

## Infrastruktura a publikování

Všech 21 existujících infrastrukturních testů znovu prošlo: deterministické
pořadí, odnímatelnost patche, konflikty, cykly, změněné piny, neúspěšný gate,
ochrana custom a posledního success pointeru, přesné podmínky reuse buildu,
audit zakázaného obsahu i integrita závislostní cache.
Po plném sestavení byla ověřena také shoda všech 8 743 souborů baseline
Maven cache s existujícím zámkem závislostí.

Integrátor a build.py zůstávají beze změny. Kvalifikační controller commit je
`6753b2f97` (celé SHA je v integration.json). Plný release gate používá
clean verify -Ppackage-distro --offline s kompletní sadou testů a instalátorem.
Poslední funkční custom se přesouvá teprve po úspěchu všech gates a jeho
předchozí SHA zůstává v refs/archive/custom. Každé vydání má vlastní tag.

Návrh řízeného zveřejňování přestavěné custom je v
[CUSTOM-PUBLICATION.cs.md](CUSTOM-PUBLICATION.cs.md): výhradně explicitní
force-with-lease se schváleným předchozím SHA pro custom, ideálně atomicky s
novými neměnnými tagy, po auditu a dry-run. Zamítnutí lease vede k zastavení,
nikoli k automatickému přepsání očekávaného SHA. V této etapě se žádný push
ani změna pravidel GitHub neprovádí.

## Průběžné problémy

První verze nového testovacího kódu potřebovala upravit přístup k interní
Column API a konstrukci původních panelů vyžadujících SWT. Test nyní zkoumá
skutečný produkční label provider bez vytváření nepotřebných widgetů.
Následný čistý cílený build prošel. Produkční implementace dodaného patche
se kvůli tomu neměnila.

Ovládací nástroj dvakrát nedokázal aktivovat minimalizovaný Sandbox; po ručním
otevření okna uživatelem bylo možné pokračovat v GUI kontrole. Nejde o chybu PP.

Konečné výsledky plného sestavení, GUI, artefakty a neměnnost předchozích
vydání jsou uvedeny v závěrečné kvalifikaci níže.

## Závěrečná kvalifikace r3

**R3 je úspěšně sestavená a ověřená lokálně.** Všech 17 modulů: BUILD SUCCESS
za 08:08 min, kompletní clean verify -Ppackage-distro --offline, bez
vynechání testů a bez local-dev. Checkstyle, JaCoCo a NLS kontroly byly zapnuté.

| Modul | Případy | Failures | Errors | Skip |
|---|---:|---:|---:|---:|
| Core | 4 890 | 0 | 0 | 1 |
| REST | 354 | 0 | 0 | 0 |
| UI | 364 | 0 | 0 | 0 |
| Build tools | 2 | 0 | 0 | 0 |
| **Celkem** | **5 610** | **0** | **0** | **1** |

Jediný skip je původní CalculationLineItemComparatorTest. Devět původních,
šest nových funkčních a dva distribuční testy všechny prošly v plné sadě.

Kandidát / custom: `1145dddde2cbe80d7527b96be440fd6a261cf3f0`.
Tree: `134001e4399fab1b3a45126cb05f2c13e491ded8`.
Qualification controller: `6753b2f979978d90a6ea6b69625a4d08047aa9ff`.
Lokální anotovaný tag **kibkib-v0.90.0-r3**, object `bc1bb2c3f37c276ce6ba1b37e1739f5f9d3428d2`, ukazuje
na tento commit. Všech 281 předchozích tagů včetně r1/r2 je beze změny.
Předchozí custom r2 je navíc zachován pod refs/archive/custom/d146caaeca56f0ab16d1d377a4b0221fd400ee2c.

| Windows x64 artefakt s JRE | Bytů | SHA-256 |
|---|---:|---|
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r3-win32-x86_64.zip` | 116059589 | `008b7889823c36fd4564b5849aea631c77f571dac0deec72f08d53cf496483f2` |
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r3-setup.exe` | 115113681 | `1a751209c8b1c2df8fe6f0dcc90b2d003a1a978c8ec7c80959b0cba7c287ca7c` |

Výstupní adresář: `C:/Codex/PortfolioPerformance/build-results/1145dddde2cb-1528f063cbc44057bd2720e3447f01da`.
Integrační záznam: `C:/Codex/PortfolioPerformance/integrations/7df9b457a06447f6adc3aaa90f843685/integration.json`.
Sandbox důkazy: `C:/Codex/PortfolioPerformance/distribution-work/stage2-sandbox/output/a5a40e8854cd40e9bdceed6932d65773`.

Skutečné GUI ověření v izolovaném profilu potvrdilo současný běh oficiálního
PP a Custom. V původním workspace po r1/r2 nyní titulek, Welcome i About
ukazují shodně kibkib-v0.90.0-r3. Zůstala preference sentinel, DEFAULT_OPEN_PATH,
RECENT_FILES s upgrade.xml a původní identita/pozice modelu okna. Před uložením
r3 byl na disku stále původní workbench.xmi s r1; správný běžící titulek tedy
nevznikl smazáním modelu. About potvrzuje nezměněný runtime 21.0.5+11-LTS.
Nabídka oficiální aktualizace v Custom chybí a JVM updater property je disable.

EN a CS byly ověřeny nad dvěma kopiemi stejného syntetického portfolia.
Calculation Items / Podklady výpočtu, Initial Valuation / Počáteční ocenění
a Final Valuation / Konečné ocenění se zobrazují správně. Původní Transactions
/ Transakce ve Statement of Assets / Výkazu majetku zůstávají zachované.
Přechod 2023 → 2024 zachoval Alpha a bez opětovného výběru zobrazil březnovou
transakci i obě ocenění. V EN byla navíc znovu ověřena změna na Beta
(květnová transakce) a zmizení Closed s vyprázdněním spodního panelu.

Finanční součty odpovídají r2: tržní hodnota 2023 = 300 EUR; 2024 = 600 EUR,
pořizovací hodnota 640 EUR, absolutní výkon -40 EUR. Uložené EN/CS kopie a
kopie otevřená v r1 mají shodnou finanční projekci, tři cenné papíry a šest
transakcí. XML verze zůstala 70; změněna byla jen původní UI konfigurace.
Originální uživatelská portfolia nebyla otevřena. Všech 39 instalačních,
runtime a odinstalačních kontrol včetně spuštění z přenosného ZIPu prošlo.

Po řádném zavření aplikace a dokončení odinstalačních kontrol byl ověřen
také uložený r3-workbench model: stejné XMI ID hlavního okna jako v r2,
nový label r3 a zachované preferences včetně upgrade.xml i po odinstalaci.
Doklad je v stage4-upgrade/post-gate-verification.json.

Porovnání r2/r3 potvrzuje 964 identických core .class souborů,
323 identických souborů přibaleného JRE a stejný ClientInput.class pro settings.
Core Git tree je stále `5b409583d04fc06292780bdd95b3c986741c0f6c`.
První patch i blob jeho devíti testů zůstávají přesně stejné.
Všech osm předchozích ZIP/EXE artefaktů bylo znovu ověřeno původními SHA-256.

## Připravené lokální reference

| Větev | Přesný commit |
|---|---|
| feature/security-performance-info-period | `f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b` |
| feature/calculation-items-labels | `fee71a8f1e62aacfcfa6e07e17976ecb15343044` |
| upstream-pr/security-performance-info-period | `d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0` |
| upstream-pr/calculation-items-labels | `5f569801431146616ab04fa0ae5c7a71e8e45354` |
| feature/custom-distribution | `1511c93f1e75211d39c137a47b18f8189696fbc6` |
| custom | `1145dddde2cbe80d7527b96be440fd6a261cf3f0` |

Controller pro kvalifikaci je uveden výše; finální dokumentační HEAD je
v lokálním stage4-completion.json. Vzdálené refs byly znovu porovnány s
celým předchozím ls-remote snapshotem: žádná změna. Origin/custom zůstává
`adc0e076c94b0bef7547b03486a3f1596cf0f669`, origin/master
`024294dd4a7f58aa6b9417126a3f56cb1cc622ab`. Nové patche, r2/r3 ani novější
infrastrukturní/distribuční commity nebyly zveřejněny.

## Omezení a další postup

Balíčky jsou lokální a nepodepsané. GUI a instalace byly ověřeny na Windows
x64; pro případný Linux CI zůstává potřeba grafické relace/Xvfb pro původní
SWT testy. Ostatní jazyky používají anglický fallback nových klíčů.
Přibalený runtime Zulu 21.0.5+11-LTS zůstává úmyslně nezměněný.

Oprava titulku je součástí r3. Původní r2 balíčky ani tag se nepřepisují;
pro odstranění závady se aktualizuje aplikace na r3 při zachování workspace.
Doporučený další krok je uživatelská kontrola lokální r3 a samostatné schválení
konkrétního plánu zveřejnění nových refs/tagů podle CUSTOM-PUBLICATION.cs.md.
Případné upstream PR mají vzniknout zvlášť z obou upstream-pr větví,
bez distribučních změn; u druhého patche nejprve vyřešit zbývající překlady.
Actions ani vlastní updater se touto etapou neaktivují.
