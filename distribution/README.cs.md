# Vlastní distribuce PP – infrastruktura

Výsledky: [první etapa](STAGE1.cs.md), [druhá etapa](STAGE2.cs.md),
[třetí etapa](STAGE3.cs.md) a [ruční GitHub Actions](STAGE17.cs.md).

Řídicí větev: `feature/distribution-infrastructure`. Výpočty, importéry a uživatelský
datový formát se nemění. `patches.yml` odděluje `distribution_patches` od funkčních
`patches`. Soubory `actions/*.yml.in` zůstávají historickými návrhy.
Ruční workflow STAGE17 a anglický návod jsou součástí distribuční větve.
Pro kontrolu tohoto workflow bez sestavení a povýšení použij
`integrate.py --execute --workflow-infrastructure-only --home <workspace>`.
Audit očekává přesný Git blob distribučního workflow v registru patchů.

## Výchozí stav a větve

Oficiální stabilní vydání: **0.90.0**, publikováno 1. 11. 2026.
Anotovaný tag objekt: `ef4288ed32d78a65df18764015fd7aa03ae90b3f`.
Commit: `789cbb149c2d891d9c353dbac467a15f91e5890b`.

| Větev | Úloha |
|---|---|
| `master` | Čistý upstream vývoj; žádné vlastní integrační commity. Lokálně odpovídá novému forku. |
| `upstream-baseline` | Poslední ručně schválené stabilní oficiální vydání. Není automaticky posouvána na master. |
| `feature/<id>` | Jediný patch, lineární historie, základ baseline; při skutečné závislosti explicitně deklarovaný závislý patch. |
| `upstream-pr/<id>` | Samostatná pracovní kopie patche pro PR, připravená vůči aktuálnímu upstream masteru. Neodvozovat z custom. |
| `experimental/<id>` | Nehotové pokusy. Integrátor je přímo nepřijme; po kontrole převést na feature větev. |
| `custom` | Odvozený lokální výsledek vybraných patchů po úspěšných testech. Není vývojovým základem feature větví. |
| `feature/distribution-infrastructure` | Řídicí nástroje a dokumentace tohoto forku; nejsou přimíchány do samostatných funkčních PR. |
| `feature/custom-distribution` | Oddělená distribuční identita, launcher, workspace a installer; základ je čistý tag 0.90.0. |

`origin` je `https://github.com/kibkib/portfolio.git`; `upstream` je originál PP.
Upstream push URL je lokálně `no-push://upstream`. Žádný zdejší skript nevolá
`git push`, GitHub write API, vytváření PR či zveřejnění Release. Lokální custom
promotion přes `update-ref` není vzdálený force-push.

Pro každé další ručně schvalované zveřejnění použít
[CUSTOM-PUBLICATION.cs.md](CUSTOM-PUBLICATION.cs.md): nový plán přesných SHA,
audit, kontrola vzdáleného stavu, dry-run, explicitní refspecy a atomický push;
explicitní force-with-lease pouze pro generovanou custom a pouze s konkrétním
schváleným předchozím SHA. Ověřený příklad r3 je v
[STAGE4-PUBLICATION.cs.md](STAGE4-PUBLICATION.cs.md). Publikace není automatický gate.

V tomto workspace je nezměněný referenční checkout v `portfolio/`, řídicí worktree
v `distribution-work/controller/`. Sdílejí Git objektový sklad; jiné pracovní
stromy pro kandidáty se zakládají až při explicitním `--execute`.

## Nástroje a build

Z aktuálního adresáře controlleru, za HOME dosadit celý kořen workspace:

```powershell
python distribution/bootstrap_tools.py --home C:/Codex/PortfolioPerformance
python distribution/integrate.py --home C:/Codex/PortfolioPerformance
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --mode STANDARD
# Teprve požadované lokální povýšení po všech gates:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --mode STANDARD --promote
```

Aktuální výchozí manifest vytváří Custom. Pro opakování oficiální reference
z první etapy předat `build.py` explicitně její archivovaný baseline manifest:
`--distribution-manifest C:/Codex/PortfolioPerformance/build-results/789cbb149c2d-0ef84a33ae6843098732ba011c9aa282/patches.yml`.
Zdroj pak zůstává `C:/Codex/PortfolioPerformance/portfolio` na oficiálním tagu.

`toolchains.lock.json` připíná konkrétní JDK 21, Maven 3.9.16, NSIS a plugin.
Nástroje se rozbalují pouze do `HOME/toolchains`, bez systémové instalace.
Build používá `HOME/build-cache/m2`, nepoužívá uživatelovu globální `.m2`.
Podpisy originálu nelze vytvářet bez jeho klíčů; lokální installer zůstává nepodepsaný.

PP 0.90.0 používá Tycho 5.0.4, Eclipse RCP/OSGi a šest cílových kombinací
OS/architektur. Standardní `default` profil zahrnuje product, kontroly překladů,
Checkstyle a coverage. `local-dev` přeskočí část kontrol i product modul; nelze
jej zaměnit za úplné distribuční sestavení. `package-distro` přidá produkt se
Zulu JRE z oficiálního p2 zdroje 21.0.5. Verze build JDK a distribuovaného JRE
jsou dvě samostatné veličiny; v této etapě se bundled JRE svévolně nevyměňuje.

Build log a `result.json` jsou v novém neměnném podadresáři `HOME/build-results`.
Skript neprovádí deploy. Každá verze má vlastní soubory a SHA-256; ukazatel
`latest-success.json` se změní jen po úspěšných testech a kontrole Windows AMD64
runtime v ZIPu. Neúspěch nepřepíše předchozí balíček ani jeho manifest.

Po prvním naplnění cache lze přidat `--offline`. Uchovat také celou cache nebo
její archiv s hash manifestem: samotné Git SHA neuzamkne obsah vzdálených Maven/p2
serverů. Výstupní timestamp a Tycho qualifier vycházejí z commit time.
Toto zlepšuje opakovatelnost; bitovou shodu všech upstream ZIP/installer výstupů
nelze tvrdit bez dvou porovnaných sestavení. Podpisy a NSIS mohou přidávat další
nedeterministická metadata.

```powershell
# Až po dokončení online buildu, bez souběžného zápisu do cache:
python distribution/cache_lock.py --repository C:/Codex/PortfolioPerformance/build-cache/m2 --lock C:/Codex/PortfolioPerformance/build-cache/baseline-0.90.0.lock.json
python distribution/build.py --home C:/Codex/PortfolioPerformance --source C:/Codex/PortfolioPerformance/portfolio --distribution-manifest C:/Codex/PortfolioPerformance/build-results/789cbb149c2d-0ef84a33ae6843098732ba011c9aa282/patches.yml --offline --mode FULL --cache-lock C:/Codex/PortfolioPerformance/build-cache/baseline-0.90.0.lock.json --installer
```

Před uzamčeným během se porovnají součty všech obsahových souborů cache;
chybějící, změněné i přidané soubory běh zastaví. Pracovní zámky a záznamy
neúspěšných downloadů nejsou závislosti. Uchovat původní cache; samotný seznam
hashů neobnoví soubory, které ze serveru zmizely. Po dalším online buildu vytvořit
nový lock, starý se nepřepisuje. Nesdílet cache souběžně mezi buildy.
Offline opakování je ověřeno v tomto Windows workspace. p2 metadata mohou
obsahovat absolutní lokální cesty; obnovu pod jinou cestou a běh na čistém CI
runneru je nutné samostatně ověřit před aktivací Actions.

NSIS sestavení používá dočasné volné písmeno disku přes `subst`, aby se zkrátily
cesty. Existující mapování nepřepisuje a svoje mapování nakonec odstraní.
Tycho vytváří `.tycho-consumer-pom.xml`; protoc může změnit pouze konce řádků
generovaných Java souborů. Kontrola ověřuje normalizovaný Git diff, původní HEAD
a odmítá ostatní neočekávané soubory i skutečné obsahové změny.

## Evidence a integrace patchů

`patches.yml` je YAML 1.2 zapsaný v jeho JSON podmnožině; načítá se bezpečným
standardním JSON parserem, není nutné instalovat PyYAML. Zachovat tuto podmnožinu
(uvozovky, žádné YAML komentáře/tagy/aliasy). Příklad pole je v
`patch.example.yml`; není to implementovaný patch.

Každý patch má ID, enabled, stav kontroly, feature větev, přesný base/tip a
úplný seřazený seznam commit SHA, pořadí, závislosti, konflikty a odkaz na PR.
Po posunu feature větve se musí znovu schválit piny. Zakázány jsou merge commity,
neúplné výběry historie, opakované commity, chybějící závislosti a cykly.
Závislost není automaticky zapnuta. Odebrání patche znamená nový build z baseline,
nikoli revert na dlouhé custom historii.

Distribuční položky mají stejnou evidenci v `distribution_patches`. Integrátor
vždy zařadí funkční patche před distribuční vrstvu; funkční patch nesmí záviset
na brandingu. `distribution.official_control` připíná kontrolní oficiální build,
jeho commit a hash instalátoru pro souběžné testy. Při nové baseline nejdřív
sestavit nový oficiální kontrolní build a aktualizovat tento pin. Source audit
používá `{baseline}`, takže kontroluje vlastní změny proti skutečně vybrané verzi.

```powershell
# Pouze validace a plán, žádné změny větví ani build:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance
# Izolovaný kandidát, testy; bez změny custom:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --mode STANDARD
# Výslovné lokální povýšení až po všech úspěšných gates:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --mode STANDARD --promote
python -m unittest discover -s distribution/tests -v
```

Integrátor vytváří nový detached worktree. Commity přenáší v deterministickém
pořadí, zachová původní autorství a zprávy a používá pevný committer čas/identitu.
Stejná baseline a fronta vytvářejí stejný integrační commit. Konflikt zastaví
postup; problémový worktree a log zůstanou k prohlédnutí. Neprovádí automatický
reset, clean či mazání uživatelových větví. Gates jsou pole argumentů bez shellu.

Při lokálním promotion uchová původní SHA pod `refs/archive/custom/<SHA>` a použije
compare-and-swap s očekávaným starým custom SHA. Změnu mezitím provedenou uživatelem
nepřepíše. Pokud je custom v některém worktree checkoutnutý, promotion odmítne.
Povýšení na GitHub není implementováno a vyžaduje samostatné schválení.

Nezávislý PR vzniká z feature patche vůči upstream masteru, nikdy z custom.
Při změně základny vytvořit novou `upstream-pr/<id>` větev a původní publikovanou
feature historii nepřepisovat. Skutečná závislost musí být nejprve začleněna
upstream nebo předložena jako viditelně navazující PR; nelze poctivě slíbit,
že patch závislý na nezahrnutém API bude samostatně sestavitelný.

Při novém stabilním vydání nejdřív read-only načíst konkrétní oficiální tag,
ověřit release i peeled SHA a samostatně sestavit neupravený nový baseline.
Teprve po kontrole vytvořit nové větve `feature/<id>-u<verze>` z nového tagu,
znovu aplikovat jednotlivé patche a otestovat je. Publikované staré feature větve
se nepřepisují. Stabilní ID patche zůstává, mění se source_branch, base/tip a
commit piny po nové kontrole. Při závislostech se aktualizuje nejdřív jejich základ.
Merge baseline do staré feature větve by porušil požadovanou lineární frontu.

Aktualizovanou registry integrovat v novém worktree. Konflikt nebo test fail
ponechá původní custom i artefakty; úspěšný kandidát umožní lokální promotion.
`upstream-baseline` posunout pouze na schválený stabilní tag a s kontrolou
fast-forward. Pokud nový tag nenavazuje na předchozí baseline, zastavit a
prozkoumat změnu historie. Změny vzdálených větví a nové Releases jsou oddělený,
ručně schvalovaný krok. Žádný skript zde tento krok neprovádí.

## Verze, aktualizace a identita vlastního produktu

Oficiální tagy se nepřejmenovávají a nepoužívají pro vlastní commity. Vlastní
Release: `kibkib-v0.90.0-r1`, později `kibkib-v0.90.0-r2` atd.; revision
se váže na hash registry, integrační SHA a build manifest. Maven/OSGi číslování
upstreamu není nutné plošně měnit kvůli názvu vlastního distribučního souboru.

Oficiální 0.90.0 již podporuje JVM vlastnost
`-Dname.abuchen.portfolio.in-app-update=disable` v `UpdateHelper`. Custom ji má
v `PortfolioPerformanceCustom.ini` **za `-vmargs`** a build ji kontroluje.
`portfolio-product/custom-distribution.json` eviduje vlastní instalační adresář,
HKCU uninstall klíč, launcher, ZIP root a pracovní workspace. To jsou distribuční metadata,
nikoli změna XML/protobuf uživatelských souborů. Uživatel musí otevření a uložení
portfolia provádět vědomě; instalační infrastruktura soubory dat nemigruje.

Referenční sestavení zůstává oficiální a distribuční vrstva se na ně
neaplikuje. Neupravený baseline installer by při spuštění sdílel identitu
oficiálního PP: sestavit a ověřit artefakt, **neinstalovat jej přes existující PP**.
Automatickou aktualizaci vlastní aplikace zatím nahrazuje ruční instalace
schváleného dalšího vlastního balíčku; nepoužívat oficiální update feed.
Custom používá `%LOCALAPPDATA%/Programs/PortfolioPerformanceCustom`, vlastní
uninstall klíč a Start menu. Workspace je `%LOCALAPPDATA%/PortfolioPerformanceCustom/workspace`.
Installer odmítá oficiální či cizí neprázdný adresář a změny za běhu Custom.
Souborové/protokolové asociace, PATH ani automatické spouštění neregistruje.
Globální nastavení a OAuth úložiště zůstávají v odděleném workspace. Výchozí
klientské settings jsou také oddělené; při výslovném zapnutí ukládání settings
vedle stejného portfolia by oba programy používaly stejný kompatibilní soubor.
Oficiální workspace se automaticky nekopíruje. REST/MCP je ve výchozím stavu
vypnuté; při ručním zapnutí v obou aplikacích zvolit různé porty.

## Režimy QUICK, STANDARD a FULL

Veřejné README generuje `distribution/render_docs.py` z patches.yml a šablony
v distribuční větvi. Technické plány patchů jsou pouze anglické `.md` soubory
v distribution/patches; metadata `documentation` obsahují účel, přínos,
první vydání a doloženého autora. Před každým vydáním aktualizovat CHANGELOG.md;
generátor odmítne chybějící záznam aktuální verze. Integrátor po aplikaci
přesných pinů přidává deterministický dokumentační commit, ještě před gates.

Pro změny pouze v dokumentaci použít stávající integrátor s
`--execute --promote --documentation-only`. Odchylka od dosavadního custom smí
obsahovat jen schválené dokumentační cesty; jinak se operace zastaví. Proběhne
source audit, ale žádný PP build, GUI ani Sandbox. Výsledek je výslovně označen
DOCUMENTATION_ONLY a ukazatele poslední úspěšné kvalifikace zůstávají zachované.
Původní custom zůstane v archive ref a vydané tagy i artefakty se nemění.
Dokumentační údržba není nové vydání aplikace ani automatické povolení k push.

Běžný vývoj začíná režimem QUICK. Integrátor použije QUICK bez explicitního
manifestu a režimu. Při explicitním `--manifest` použije jeho zaznamenaný
režim, pokud ho nepřepíše `--mode`. Archivované manifesty zůstávají zachované.

- QUICK spouští jen vybrané regresní třídy. Každá zadaná třída musí skutečně
  spustit test. Výsledek `development-passed` nepovyšuje custom ani nemění
  ukazatele kvalifikovaných běhů. Volitelný `--windows-zip` použije existující
  Tycho materializaci a zabalí jen Windows x64 produkt s předponou
  `development-`. Bez Sandboxu, instalátoru a Linux archivu.
- STANDARD ověří úplnou Maven sadu integrované verze a sestaví Windows x64
  ZIP. Používejte po spojení více patchů nebo při významnějších změnách.
- FULL pokrývá Windows ZIP a EXE, Linux GTK x64 TAR.GZ, izolovanou Windows
  kvalifikaci a stávající publikační kontroly. Úplné testy lze převzít pouze
  při ověřené shodě vstupů a artefaktů. Rozsah linuxových testů evidujte zvlášť.

Na samostatné feature větvi použijte `build.py --source <worktree>`. Stejné
testovací volby lze použít v izolované QUICK integraci:

```powershell
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --mode QUICK `
  --test name.abuchen.portfolio.ui.views.dashboard.WidgetResetLabelTest
```

`--test <plně kvalifikovaná třída>` a volitelný `--module <Maven artifact ID>`
lze opakovat. Pokud vybíráte moduly, zahrňte závislosti daného testovacího
reaktoru. Pro společnou kvalifikaci použijte `--execute --mode STANDARD`,
pro plnou `--execute --mode FULL`. QUICK nemůže být podkladem pro publikaci
ani převzetí testů. Podrobné logy a výsledky jsou v adresářích běhů.
Integrátor vypisuje krátký souhrn, s `--json` celý záznam.

## Izolovaná FULL kvalifikace a opakování neúspěšné brány

Gates: source audit → plný Maven build/testy + ZIP/installer → Windows Sandbox.
`build.py` pro Custom nepřesouvá poslední úspěšný výsledek; udělá to integrátor
až po všech gates. Vyžaduje dostupný Windows Sandbox a interaktivní desktop.
Nový guest má vypnutou síť a clipboard, vstupy pouze pro čtení a oddělený výstup.
Existující Sandbox se použije jen při výslovném zadání vlastního testovacího ID
v `PP_TEST_SANDBOX_ID`; jinak se cizí běžící instance odmítne.

Gate po spuštění obou aplikací zapíše `runtime.json` a čeká na GUI ověření:
název/verze v Welcome a About, nepřítomnost oficiálního updateru, otevření veřejné
testovací kopie portfolia a souběžný běh. Teprve po skutečném ověření zapsat
`ui-proof.json` do vypsaného evidence adresáře se správným candidate SHA a
`status: passed`; záznam doplnit konkrétními pozorováními. Poté automatický test
ověří odinstalace, zachování druhé instalace/workspace a spuštění přenosného ZIPu.
Bez GUI potvrzení gate skončí timeoutem a custom se neposune.

Po chybě kvalifikačního harnessu lze opakovat gates s
`--execute --reuse-build-result <cesta-k-úspěšnému-result.json>`.
Převzetí Maven fáze vyžaduje shodný commit/tree, registry, toolchain lock, build
runner a všechny kontrolní součty hotových artefaktů. Ostatní gates běží znovu.
Změna zdrojů či neúspěšné testy vyžadují nové plné sestavení. Staré logy a
artefakty zůstanou zachovány a nové ověření má vlastní integrační adresář.

Pokud skončí až následné balení (např. nedostatkem místa), lze zavolat stejný
`build.py` s `--resume-maven <původní-result.json>` a původním `--source`.
Musí souhlasit Git commit/tree, registry, toolchain, původní runner snapshot,
plný úspěšný Maven log a všechny aktuální test reporty. Neúspěšné testy nelze
převzít. Před balením se každý soubor rozbaleného Windows produktu porovná s ZIPem.
Vznikne nový výsledek s odkazem na převzatou Maven fázi; původní záznam se nemění.
Plný šestiplatformový build požaduje alespoň 8 GiB volného místa, samostatné
dokončení balení 1 GiB a Sandbox 2 GiB. Pro více souběžně uchovávaných pracovních
výstupů rezervovat více místa; hotové balíčky jsou oddělené od generovaných target.

## Budoucí Actions – zatím neaktivní

Návrh odděluje: (1) read-only zjištění stabilního vydání a návrh změny baseline,
(2) schválený integrační kandidát a plné testy, (3) Windows packaging a kontrolu
runtime/update ochrany, (4) ručně schválené publikování pod novým tagem.
PR/Release token či změny upstream workflow vyžadují zvláštní oprávnění až při
aktivaci; v této etapě není token vyžádán ani nastavován. Žádná periodická práce
se nespouští. Dlouhodobě ponechat poslední funkční verzi a nepřepisovat její assets.

Inspirace byla jednotlivě prověřena: brnhffmnn automatický merge verzí a navazující
CLI build; ndeber oddělení baseline/feature/integration a ruční řešení konfliktů;
dgehriger Windows NSIS, runtime a vypnuté in-app updates. Jeho vynechání testů
v release jobu se nepřebírá. Žádný cizí fork nebyl hromadně sloučen do vašeho.
