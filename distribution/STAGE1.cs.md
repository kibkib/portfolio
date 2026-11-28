# PP – předání první etapy, 28. 11. 2026

Základní infrastruktura je připravena lokálně. Neupravené oficiální PP 0.90.0
bylo sestaveno včetně Windows x64 ZIPu s Java runtime a NSIS instalátoru.
Funkční patche nejsou vybrány ani implementovány. Na GitHub nebylo nic zapsáno.

## Repozitář a přesný základ

Původní kořen workspace obsahoval předchozí analýzu `report.md` a výzkumný bare
cache, ale nebyl pracovním Git repozitářem. Proto vznikl samostatný clone
`C:/Codex/PortfolioPerformance/portfolio`, bez přepisování analýzy.

- origin: `https://github.com/kibkib/portfolio.git`
- upstream: `https://github.com/portfolio-performance/portfolio.git`
- upstream push URL: `no-push://upstream`
- lokální master/origin master při zahájení: `024294dd4a7f58aa6b9417126a3f56cb1cc622ab`
- schválený základ této etapy: oficiální stabilní **0.90.0**, vydáno 1. 11. 2026
- anotovaný tag objekt: `ef4288ed32d78a65df18764015fd7aa03ae90b3f`
- peeled commit: `789cbb149c2d891d9c353dbac467a15f91e5890b`
- zdrojový Git tree: `400d6cbe86d5e31a62ae0ecb04da76e8cab18b8c`

Tag a commit byly ověřeny fetch z oficiálního upstreamu a proti stabilnímu
GitHub Release; ověření není tvrzením o kryptografickém podpisu tagu.
[Oficiální Release](https://github.com/portfolio-performance/portfolio/releases/tag/0.90.0).
Master je proti stabilnímu základu o 103 commitů napřed, proto nebyl použit jako
referenční distribuční základ.

Lokální `upstream-baseline` a `custom` ukazují na uvedený stabilní commit.
Referenční checkout zůstává detached na tagu. Infrastruktura je na samostatné
větvi `feature/distribution-infrastructure`, checkoutnuté v
`C:/Codex/PortfolioPerformance/distribution-work/controller`.
Podrobná pravidla větví `feature/*`, `upstream-pr/*`, `experimental/*`, master,
baseline a custom obsahuje [provozní návod](README.cs.md).

## Sestavení a testy

Použity byly přenosné nástroje bez systémové instalace: Temurin JDK
21.0.13.1+2, Maven 3.9.16, NSIS 3.13 a AccessControl plugin. Jejich přesné URL
a SHA-256 jsou v [toolchains.lock.json](toolchains.lock.json). Maven navíc
ověřen proti oficiálnímu SHA-512; NSIS SHA-256 byl zaznamenán po stažení přes
oficiální HTTPS download a připnut pro další použití.

Oficiální build používá Maven/Tycho 5.0.4, Eclipse RCP/OSGi a Java 21.
Byl spuštěn plný `clean verify -Ppackage-distro` přes `portfolio-app/pom.xml`,
bez `local-dev`, `skipTests` či vypínání kontrol. Zachováno všech šest oficiálních
cílů. Kontroly Checkstyle, překladů a coverage jsou součástí tohoto profilu.
Podpisy vydavatele a platformní signing nejsou k dispozici; build je nevyžaduje.

| Testovací modul | Případy | Failures | Errors | Přeskočeno |
|---|---:|---:|---:|---:|
| core `name.abuchen.portfolio.tests` | 4 890 | 0 | 0 | 1 |
| REST | 354 | 0 | 0 | 0 |
| UI | 346 | 0 | 0 | 0 |
| build tools | 2 | 0 | 0 | 0 |
| **Celkem** | **5 592** | **0** | **0** | **1** |

Tedy 5 591 provedených úspěšných případů. Jediný skip je již v upstreamu:
`CalculationLineItemComparatorTest.testComparisonMethodViolatesContract`,
anotovaný kvůli dříve vrácené sorting heuristic. Nebyl přidán tímto řešením.

První online build skončil `BUILD SUCCESS`, všech 17 reactor modulů SUCCESS,
Maven čas **16:54 min**. Log, příkaz, test reporty, kopie zdrojů a artefakty jsou v:
`C:/Codex/PortfolioPerformance/build-results/upstream-0.90.0-20261128T192219Z`.

| Referenční artefakt | Bytů | SHA-256 |
|---|---:|---|
| `PortfolioPerformance-distro-0.90.0-win32.win32.x86_64.zip` | 116 019 336 | `6515622fa245807eba514893712e7fe37b56fd471b55520cf2e2beb94d948ae1` |
| `PortfolioPerformance-0.90.0-setup.exe` | 115 091 893 | `bfcd8d2e7e0797752b0a7d6a57f2859d83d6b62803f7723d138c83c36deb0f96` |

ZIP obsahuje `name.abuchen.zulu.jre.win32.x86_64_21.0.5/jre`.
PE kontrola potvrdila AMD64 (`0x8664`) a přibalené `java.exe -version` úspěšně
vrátilo Zulu 21.0.5+11-LTS, 64-Bit Server VM. Toto je runtime oficiálního
produktu, odlišný od JDK používaného při sestavení. Jeho modernizace nebyla
součástí neupraveného referenčního buildu.

Instalátor byl sestaven oficiálním `installer.nsi` s portable NSIS a pluginem.
Pro zkrácení cest vzniklo dočasné volné mapování `subst`, po kompilaci odstraněné.
Sandbox první pokus o mapování nedovolil; kompilace uspěla v povoleném nativním
běhu. Instalátor není podepsán a **nebyl spuštěn**. Zachovává oficiální instalační
identitu, proto není určen k instalaci přes existující oficiální PP.
Uživatelská portfolia nebyla otevřena, migrována ani změněna. GUI smoke test
samotné aplikace ani instalace/uninstalace nebyly provedeny.

## Opakovatelnost a ochrana funkčního výsledku

Po online buildu vznikl obsahový SHA-256 lock 8 743 souborů Maven/p2 cache:
`C:/Codex/PortfolioPerformance/build-cache/baseline-0.90.0.lock.json`.
Cache je oddělena od uživatelské `.m2`. Druhý běh používá `--offline`, nejdřív
ověřuje tento lock a nastavuje timestamp i Tycho qualifier podle commit time.
Jeho finální výsledek je doplněn v níže uvedeném ověření.

Každý build ukládá výsledky do nového adresáře; obsahuje zdrojový commit/tree,
příkaz, testy, toolchain a registry lock, kontrolní součty artefaktů a logy.
`latest-success.json` se aktualizuje až po úspěšných testech a kontrole runtime.
Předchozí artefakty se nepřepisují. Uzamčenou cache je nutné uchovat; hash seznam
nenahrazuje chybějící závislosti. Neprohlašujeme bitovou identitu ZIPů/instalátorů.

Po buildu se ověřuje původní HEAD a obsahový Git diff. Tycho consumer POMy a
protoc změny konců řádků jsou očekávané generované projevy, nikoli funkční úpravy.

## Evidence patchů a integrátor

[patches.yml](../patches.yml) je centrální registry s prázdným `patches`.
Používá JSON podmnožinu YAML 1.2 a standardní parser bez další závislosti.
Každý budoucí patch má vlastní feature větev, ID, stav kontroly, úplné SHA piny,
base, seznam commitů, explicitní závislosti/konflikty a pořadí.

[Integrátor](integrate.py) má výchozí režim pouze plán. Při `--execute` vytvoří
nový detached worktree, topologicky seřadí patche a přenese jejich commity.
Nelineární historii, posunuté piny, cykly, chybějící závislosti, konflikt nebo
neúspěšný test odmítne. Povýšení `--promote` mění pouze lokální custom po úspěchu,
pomocí compare-and-swap; starý SHA archivuje. Nevytváří žádný vzdálený push.

**15 infrastrukturních testů prošlo.** Pokrývají stejné integrační SHA pro stejnou
frontu, odebrání patche, závislosti/cykly, konflikty, gate fail, ochranu custom,
změnu source HEAD/obsahu a porušenou dependency cache. Jsou to syntetické Git
fixtures; žádný funkční patch PP nebyl tímto testováním zaveden.
Log: `C:/Codex/PortfolioPerformance/distribution-work/infrastructure-tests-final.log`.

Nezávislé PR se připravují z jednotlivých patchů na `upstream-pr/*` vůči upstream
masteru, nikoli z custom. Skutečně závislé patche vyžadují nejprve základní PR
nebo transparentní navazující PR. Aktualizace feature větví se řeší novými
větvemi a novými piny, nikoli automatickým force-push publikované historie.

## Vlastní verze, updater a budoucí Actions

Vlastní release tagy mají návrh `kibkib-v0.90.0-r1`; upstream tagy zůstávají
původní. Vlastní verze se váže na integrační SHA, registry a build manifest.
Před první vlastní distribucí je nutná oddělená produktová/instalační identita,
pracovní workspace a vypnutí oficiálního updateru. Upstream už podporuje
`-Dname.abuchen.portfolio.in-app-update=disable` za `-vmargs` v INI.
Build jiného než baseline kanálu tuto ochranu v ZIPu vyžaduje; vlastní instalátor
do zavedení samostatné identity výslovně odmítá. Zatím nebyl použit žádný overlay.

Návrhy [upstream scan](actions/upstream-scan.yml.in) a
[candidate verification](actions/verify-candidate.yml.in) jsou mimo
`.github/workflows`, mají pouze read oprávnění a nejsou aktivní. Před aktivací
vyžadují doplnění a připnutí actions SHA. Budoucí kroky: návrh nové stabilní
baseline, ručně schválená integrace, plné testy, packaging a oddělené schválené
publikování nových immutable assets. Automatický force-push není součástí návrhu.

## Prověřené inspirace a zjištěné meze

Předchozí `report.md` byl použit jako podklad a vybrané zdroje byly znovu načteny
do `distribution-work/inspiration-current`:

- [brnhffmnn sync](https://github.com/brnhffmnn/portfolio-performance/blob/3e3e29a958a2fb4289e1a8c1a33787afd5e95dd9/.github/scripts/sync_upstream.py): inspirace detekcí upstream verzí a build řetězcem. Jeho automatický merge/push/tagging se zde neaktivuje.
- [ndeber maintenance](https://github.com/ndeber/portfolio/blob/64ec972b7ce03dcb9e3cd89c482eca2793e4db46/docs/fork/MAINTENANCE.md): oddělení upstream-baseline, jednotlivých feature větví a integrace; nepřebíráme modelové/persistenční změny.
- [dgehriger release](https://github.com/dgehriger/portfolio/blob/c3ca68f08a81701d961c690c0cda2aa51c9b2903/.github/workflows/fork-release.yml): Windows NSIS, AccessControl, runtime a update ochrana. Jeho `skipTests` se nepřebírá.

Plný upstream build vypisuje varování Babel o nesplněných volitelných jazykových
závislostech, p2 varování o SHA-1/chybějících digestech a v prvním běhu i XML
parser zprávy `Premature end of file`. Maven přesto dokončil všechny moduly
úspěšně; zprávy jsou uchovány v logu a nebyly řešeny vypnutím testů či kontrol.
Bundled JRE 21.0.5 je starší než build JDK; před veřejnou vlastní distribucí
doporučuji samostatně prověřit jeho aktualizaci jako distribuční změnu.

## Doporučený další postup

1. Prohlédnout lokální infrastrukturní větev a až po schválení ji zveřejnit ve forku.
2. V další etapě vytvořit izolovaná distribuční metadata: vlastní názvy, instalační klíče/adresáře, workspace a vypnutý updater; neměnit uživatelský datový formát.
3. Vybrat jeden malý nezávislý patch z analýzy, připravit vlastní testy a feature větev, zapsat přesné piny do registry a ověřit integraci.
4. Teprve po úspěchu doplnit a schválit Actions a vlastní podepisování/publikování. Poslední funkční artefakty ponechat dostupné.

## Finální ověření opakovaného buildu

Druhý plný Maven běh skončil **BUILD SUCCESS za 06:42 min**, bez přístupu k novým
závislostem v Maven offline režimu. Opět 5 592 případů, nula failures/errors,
jeden již existující upstream skip. Následná kompilace instalátoru vrátila 0,
kontrola AMD64 a spuštění přibalené Javy opět uspěly.

Výsledky:
`C:/Codex/PortfolioPerformance/build-results/789cbb149c2d-0ef84a33ae6843098732ba011c9aa282`.
Obsahují `maven.log`, `installer.log`, `result.json`, `test-reports.zip`, registry,
toolchain/cache lock i přesnou kopii použitého build runneru.

| Opakovaný artefakt | Bytů | SHA-256 |
|---|---:|---|
| `PortfolioPerformance-distro-0.90.0-win32.win32.x86_64.zip` | 116 018 027 | `d6ea8bc0dbdab6d3ce0c908f1c383c0028b35914452def6cf8035a1fefd8c3ca` |
| `PortfolioPerformance-0.90.0-setup.exe` | 115 091 036 | `916f70181450790d6b94267fe96fb5d80a4258b2732f06c5ee0bfc20985e4781` |

SHA-256 cache po druhém buildu znovu ověřen: **všech 8 743 souborů beze změny**.
Pro budoucí obnovu byla navíc archivována všechna uzamčená data do
`C:/Codex/PortfolioPerformance/build-cache/baseline-0.90.0-m2.tar`
(1 293 455 360 bytů; SHA-256
`34ab000e5f43a562b031545de66f06c1e195690ca2e399fee005328e47d92545`).
Obnovovat do prázdného `HOME/build-cache` a před během ověřit původní lock;
nepřepisovat jinou používanou cache. Zdrojový archiv je v prvním build adresáři,
portable tool archivy zůstávají v `HOME/toolchains`.

Oba běhy použily stejný source commit/tree, nástroje a závislosti, ale výsledné
binární soubory **nejsou bitově shodné**. První bootstrap běh nepřipínal výstupní
timestamp; porovnání navíc ukázalo časované p2 profily a rozdíly v generovaných
konfiguracích/metadatech a JAR archivech. Samotný fixní timestamp tedy není důkaz
bitové reprodukovatelnosti celého Eclipse produktu. Podrobný seznam rozdílů a
strojový souhrn jsou v `C:/Codex/PortfolioPerformance/build-results/stage1-summary.json`.
Ověřena je opakovatelnost sestavení ze stejných vstupů, nikoli byte-for-byte shoda.
Ověření platí pro tento Windows workspace; přenos cache pod jinou absolutní
cestu a sestavení na čistém GitHub runneru zůstávají pro další etapu.

Po ověření prázdného normalizovaného diff byly obnoveny pouze konce řádků
generovaných proto Java souborů. Referenční pracovní strom je opět čistý;
žádný obsahový patch aplikace nevznikl. `master`, `custom` i `upstream-baseline`
zůstaly na svých původně zaznamenaných SHA. `latest-success.json` ukazuje na
druhý úspěšný build a artefakty prvního zůstaly zachovány.
