# Vlastní distribuce PP – infrastruktura

Řídicí větev: `feature/distribution-infrastructure`. Původní aplikace, její výpočty,
importéry a uživatelský datový formát se v této etapě nemění. `patches.yml` má
prázdný seznam funkčních patchů. Soubory `actions/*.yml.in` jsou neaktivní návrhy,
nikoli nainstalovaná GitHub Actions workflow.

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

`origin` je `https://github.com/kibkib/portfolio.git`; `upstream` je originál PP.
Upstream push URL je lokálně `no-push://upstream`. Žádný zdejší skript nevolá
`git push`, GitHub write API, vytváření PR či zveřejnění Release. Lokální custom
promotion přes `update-ref` není vzdálený force-push.

V tomto workspace je nezměněný referenční checkout v `portfolio/`, řídicí worktree
v `distribution-work/controller/`. Sdílejí Git objektový sklad; jiné pracovní
stromy pro kandidáty se zakládají až při explicitním `--execute`.

## Nástroje a build

Z aktuálního adresáře controlleru, za HOME dosadit celý kořen workspace:

```powershell
python distribution/bootstrap_tools.py --home C:/Codex/PortfolioPerformance
python distribution/build.py --home C:/Codex/PortfolioPerformance --source C:/Codex/PortfolioPerformance/portfolio --installer
```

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
python distribution/build.py --home C:/Codex/PortfolioPerformance --source C:/Codex/PortfolioPerformance/portfolio --offline --cache-lock C:/Codex/PortfolioPerformance/build-cache/baseline-0.90.0.lock.json --installer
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

```powershell
# Pouze validace a plán, žádné změny větví ani build:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance
# Izolovaný kandidát, testy; bez změny custom:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute
# Výslovné lokální povýšení až po všech úspěšných gates:
python distribution/integrate.py --home C:/Codex/PortfolioPerformance --execute --promote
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

Oficiální tagy se nepřejmenovávají a nepoužívají pro vlastní commity. Budoucí
vlastní Release: `kibkib-v0.90.0-r1`, později `kibkib-v0.90.0-r2` atd.; revision
se váže na hash registry, integrační SHA a build manifest. Maven/OSGi číslování
upstreamu není nutné plošně měnit kvůli názvu vlastního distribučního souboru.

Oficiální 0.90.0 již podporuje JVM vlastnost
`-Dname.abuchen.portfolio.in-app-update=disable` v `UpdateHelper`. Pro budoucí
custom balíček ji přidat do `PortfolioPerformance.ini` **za `-vmargs`** a ve
výstupní kontrole ji vyžadovat. Přidat vlastní instalační adresář, HKCU uninstall
klíč, zástupce, název ZIP a pracovní workspace. To jsou distribuční metadata,
nikoli změna XML/protobuf uživatelských souborů. Uživatel musí otevření a uložení
portfolia provádět vědomě; instalační infrastruktura soubory dat nemigruje.

Referenční sestavení v této etapě zůstává oficiální a tento overlay se na ně
neaplikuje. Neupravený baseline installer by při spuštění sdílel identitu
oficiálního PP: sestavit a ověřit artefakt, **neinstalovat jej přes existující PP**.
Automatickou aktualizaci vlastní aplikace zatím nahrazuje ruční instalace
schváleného dalšího vlastního balíčku; nepoužívat oficiální update feed.
Dokud nebude samostatná instalační identita implementována a zkontrolována,
build skript odmítá `--installer` pro jiný než referenční baseline kanál.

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
