# PP – druhá etapa vlastní distribuce, 29. 11. 2026

Portfolio Performance Custom vychází z oficiálního PP **0.90.0**. Distribuční
úpravy jsou samostatně evidované; žádný finanční funkční patch nebyl přidán.
Všechny změny zůstávají lokální. Push, publikace Release ani aktivace Actions
neproběhly. Podklady první etapy jsou v [STAGE1.cs.md](STAGE1.cs.md).

## Přesné vstupy a architektura

Oficiální základ je commit `789cbb149c2d891d9c353dbac467a15f91e5890b`, tag
`0.90.0`, anotovaný tag objekt `ef4288ed32d78a65df18764015fd7aa03ae90b3f`.
Integrovaný vlastní commit je `adc0e076c94b0bef7547b03486a3f1596cf0f669`,
Git tree `eafab5d425e0f28cb90f5d48427d7f8177694055`.
Vlastní release označení je **kibkib-v0.90.0-r1**.

Zůstala zachována struktura z první etapy: referenční checkout `portfolio`,
řídicí worktree `distribution-work/controller`, centrální [patches.yml](../patches.yml),
[integrate.py](integrate.py) a [build.py](build.py). Distribuční zdroje jsou ve
větvi `feature/custom-distribution`. Integrátor aplikuje funkční patche před
samostatným polem `distribution_patches`. Funkční patch nesmí záviset na brandingu.
Samostatný upstream PR se připravuje z jeho feature větve, nikdy z `custom`.

Distribuční větev obsahuje tři kontrolované commity:

| Commit | Obsah |
|---|---|
| `a90905d2c3ddc5c1a346d4c4ce3e813aa78ac3c6` | Jméno, launcher, workspace, Welcome/About a vlastní installer |
| `175bf3290a42a57657f1c78988b4bb73d77b5cda` | ZIP root `portfolio-custom` a odpovídající úklid launcheru |
| `dcd7607163d0f73d5ac8db2f33cdb46076e4ee87` | Nový instalační adresář a ochrana před změnami běžící aplikace |

Maven/OSGi ID a upstream verze bundle zůstaly kompatibilní. Vlastní verze se
zobrazuje v hlavním okně, Welcome a About pomocí distribuční JVM vlastnosti
`name.kibkib.portfolio.release`. Helper bez této vlastnosti zachovává původní
označení. Přibyl jeden odpovídající UI unit test. Modely, importéry, výpočty ani
serializace uživatelských dat se neměnily.

## Oddělení instalací

| Oblast | Oficiální PP | Portfolio Performance Custom |
|---|---|---|
| Launcher | `PortfolioPerformance.exe` | `PortfolioPerformanceCustom.exe` |
| Výchozí adresář pod `%LOCALAPPDATA%/Programs` | `PortfolioPerformance` | `PortfolioPerformanceCustom` |
| HKCU uninstall klíč pod `Software/Microsoft/Windows/CurrentVersion/Uninstall` | `Portfolio Performance` | `Portfolio Performance Custom` |
| Start menu | `Portfolio Performance` | `Portfolio Performance Custom`, vlastní aplikace i uninstaller |
| Workspace pod `%LOCALAPPDATA%` | `PortfolioPerformance/workspace` | `PortfolioPerformanceCustom/workspace` |
| Automatický oficiální updater | Původní chování | Vypnutý JVM vlastností za `-vmargs` |
| Viditelná verze | `0.90.0` | `kibkib-v0.90.0-r1 (PP 0.90.0)` |

Custom installer je per-user, bez elevace, používá vlastní 64bit HKCU klíč,
vlastní zástupce a marker vlastnictví `pp-custom-install.ini`. Odmítá oficiální
adresář, cizí neprázdný adresář, neplatný marker a update/odinstalaci za běhu
vlastního launcheru. Odinstalace odstraňuje vlastní program, registraci a
zástupce; workspace a uživatelská data ponechává.

Installer nevytváří souborové ani protokolové asociace, nemění PATH, autostart,
HKLM ani oprávnění oficiální instalace. Oficiální workspace se nekopíruje.
Eclipse preferences, seznam nedávných souborů i OAuth secure/token storage
jsou navázány na vlastní workspace. REST/MCP server je výchozím nastavením
vypnutý; při vědomém zapnutí v obou aplikacích je nutné zvolit různé porty.

XML i settings zůstávají kompatibilní. Výchozí settings jsou oddělené workspace;
při výslovném zapnutí ukládání settings vedle **stejného** portfolia by obě
aplikace používaly tentýž kompatibilní doprovodný soubor. To není migrace ani
automatické převzetí oficiálních nastavení. ZIP je přenosný programový balíček,
nikoli režim ukládání celého uživatelského profilu vedle EXE.

Oficiální updater je vypnutý podporovanou upstream vlastností
`-Dname.abuchen.portfolio.in-app-update=disable`. Vlastní updater je v metadatech
vyhrazený jako `reserved-not-configured`; žádný vlastní feed ještě není aktivní.
Novou vlastní verzi lze zatím nainstalovat ručně po zavření aplikace.

## Sestavení a automatické testy

Použity stejné přenosné nástroje a Maven/Tycho postup první etapy: Temurin JDK
21.0.13.1+2, Maven 3.9.16, NSIS 3.13, `clean verify -Ppackage-distro --offline`
přes `portfolio-app/pom.xml`, oddělená uzamčená Maven/p2 cache. Žádný `local-dev`,
`skipTests` ani vypínání Checkstyle/coverage/překladových kontrol. Všech 17
reactor modulů uspělo, Maven čas **06:52 min**.

| Modul | Případy | Failures | Errors | Skip |
|---|---:|---:|---:|---:|
| Core | 4 890 | 0 | 0 | 1 |
| REST | 354 | 0 | 0 | 0 |
| UI | 347 | 0 | 0 | 0 |
| Build tools | 2 | 0 | 0 | 0 |
| **Celkem** | **5 593** | **0** | **0** | **1** |

Provedeno 5 592 úspěšných případů; jediný skip je původní upstream
`CalculationLineItemComparatorTest.testComparisonMethodViolatesContract`.
Navíc prošlo **21 infrastrukturních regresních testů**: deterministická fronta,
závislosti/cykly, konflikt, neúspěšná brána, ochrana custom, změněný source,
oddělení distribuce, audit a odmítnutí neplatného převzetí build/test evidence.

Hotové artefakty jsou v:
`C:/Codex/PortfolioPerformance/build-results/adc0e076c94b-f619de6771744bc981133404453e9a0f`.

| Soubor | Bytů | SHA-256 |
|---|---:|---|
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r1-win32-x86_64.zip` | 116 058 299 | `3c1325c556803d5631d3bbb4630ea9d7045581c588d7a02ff310cfe0359f7532` |
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r1-setup.exe` | 115 112 120 | `2754123408b6c02efae77fd0dc0b8c41b5d24300cd55d62ce51c78010b3f01b5` |

`result.json` obsahuje zdrojové SHA/tree, příkaz, nástroje, testy a kontrolní
součty. Registry SHA-256 je
`772c669631267bf84ff048d09da37736f325a0f01b815d7fbbed6cd17f310b24`,
toolchain lock SHA-256
`5f8e40820fe28991982c8777aeffb5253fc3469d0f8df6579ce5633a66056cd2`.

Plný Maven běh je doložen původním výsledkem
`build-results/adc0e076c94b-29758b635afc424eaa26a20b45e777d1`.
Po úspěšném Maven nastal nedostatek místa až při balení instalátoru. Dokončení
balení použilo `--resume-maven` se striktní kontrolou původního commit/tree,
manifestů, runneru, logu a všech XML reportů. Každý rozbalený soubor produktu
byl před balením porovnán s Maven ZIPem. Testy se při tomto dokončení znovu
nespouštěly; vazba je výslovně zaznamenána jako `maven_reused_from`.
Opravy následného Sandbox harnessu byly ověřovány nad stejnými hotovými
balíčky pomocí `--reuse-build-result`, který kontroluje také jejich SHA-256.

## Obnovitelnost, kontrola infrastruktury a ochrana dat

`patches.yml` připíná oficiální tag/commit, přesné distribuční commity,
závislosti/pořadí a konkrétní oficiální kontrolní installer z první etapy.
Integrace probíhá v novém detached worktree, bez merge celých cizích forků.
Konflikt nebo neúspěšná brána zastaví postup. Lokální `custom` se posouvá pouze
po všech gates pomocí compare-and-swap, předchozí SHA se archivuje pod
`refs/archive/custom/<SHA>`. Checkoutnutou custom větev integrátor nepřepíše.

Buildy i kvalifikace mají nové výstupní adresáře. Custom `build.py` sám neposune
`latest-success.json`; až integrátor po úspěšném auditu, buildu a Sandboxu.
Neúspěšné pokusy zůstaly zaznamenány a nepromovaly se. Oba referenční buildy
první etapy a jejich čtyři hotové balíčky byly zachovány, součty znovu ověřeny.

Archiv Maven/p2 cache byl skutečně obnoven do prázdného testovacího adresáře
a ověřeno **všech 8 743 souborů**. Originální archiv i cache zůstaly zachovány.
Archiv SHA-256: `34ab000e5f43a562b031545de66f06c1e195690ca2e399fee005328e47d92545`.
Po úspěšném ověření byla odstraněna jen tato dočasná obnovená kopie a generované
target adresáře dvou neúspěšných dřívějších kandidátů, aby bylo místo na balení.
Výsledky, logy, úspěšné balíčky a původní referenční checkout byly zachovány.

`.gitignore` v řídicí i distribuční větvi pokrývá cache, nástroje, výsledky,
instalační balíčky, integrace, privátní adresáře, `.env`, `.aws`, `.ssh`,
`.codex`, portfolia/settings a klíčové soubory. [audit.py](audit.py) navíc
kontroluje skutečně sledované cesty a nové payloady oproti baseline, známé
formáty tokenů/klíčů, soukromá portfolia i změny workflow. Nevypisuje hodnoty
tajemství. Původní veřejné upstream testovací fixtures se nemažou.
Nové vlastní větve byly tímto auditem zkontrolovány. Žádný token nebyl vyžádán
ani přidán. Všechny instalační a GUI testy proběhly pouze v izolovaném guestu.

Ověřena je opakovatelnost ze stejných commitů, nástrojů a archivovaných
závislostí. Bitově shodný celý Eclipse ZIP/NSIS se neslibuje: p2 profily a část
metadat nesou časy/cesty. Obnova cache pod jinou absolutní cestou a čistý
GitHub runner dosud nejsou kvalifikované.

## Java runtime a kompatibilita

Přibalený runtime je původní **Zulu 21.0.5+11-LTS, Windows AMD64**. Skutečné
spuštění `java.exe -version`, PE kontrola a GUI About tuto verzi potvrdily.
Porovnání obou ZIPů potvrdilo **323 identických runtime souborů**, **964
identických core `.class` souborů** a identickou třídu `ClientInput.class`
zajišťující settings. Celý core Git tree je v baseline i custom
`5b409583d04fc06292780bdd95b3c986741c0f6c`.
Výsledek porovnání: `distribution-work/stage2-payload-compatibility.json`.

Aktualizace byla jen prověřena, nikoli provedena. Oficiální projekt
[bundled-jre, připnutý zdroj](https://github.com/portfolio-performance/bundled-jre/blob/deb87c6d3547d9d06b718eb1e6b4a47fb7973602/bundles/pom.xml)
již konfiguruje Java 25.0.4; to je samostatná major změna. Pro setrvání na Java 21
byla v [oficiálních Azul metadatech](https://api.azul.com/metadata/v1/zulu/packages/?java_version=21&os=windows&arch=x86_64&archive_type=zip&java_package_type=jre&release_status=ga&availability_types=CA&latest=true)
ověřena dostupnost ne-FX JRE `zulu21.54.201-ca-jre21.0.13.1-win_x64.zip`.
Budoucí update vyžaduje samostatné schválení, připnuté hashe/licence a správné
OSGi feature/p2 balení včetně `setJvm`, následované plnými testy a kvalifikací.
Pouhé vyměnění adresáře JRE by obcházelo produktová metadata. Runtime binární
update se v této etapě nestáhl ani neaplikoval.

## První funkční patch a další upstream vydání

`security-performance-info-period` je v registru `enabled: false`,
`status: awaiting-input`, `commits: []`, `tip: null`. Rezervovaná větev
`feature/security-performance-info-period` ukazuje na čistou baseline.
[Testovací plán](patches/security-performance-info-period.cs.md) popisuje
ověření spodního panelu ve Výkon → Cenné papíry při změně vykazovaného období,
včetně výběru cenného papíru, prázdného výběru a nezměněných výpočtů/dat.
Žádná implementace této opravy nevznikla. Po předání patche se doplní jeho
samostatné commity, regresní testy, kontrola a přesné piny; teprve pak se zapne.

Při novém stabilním upstreamu:

1. Read-only načíst a ověřit přesný stabilní tag/peeled SHA, sestavit a kvalifikovat neupravenou novou referenci.
2. Připnout její `official_control`, vytvořit nové lineární feature větve z nové baseline a přenést každý patch samostatně v pořadí závislostí. Publikovanou historii nepřepisovat.
3. Samostatně aktualizovat distribuční větev, release označení a kontrolované piny v registru; zkontrolovat upstream změny updateru, produktu, runtime a installeru.
4. Integrovat do nového worktree, spustit všechny gates. Konflikt či test fail ponechá poslední funkční custom/balíčky.
5. Až po schválení baseline a úspěchu posunout lokální baseline/custom a vytvořit nový neměnný vlastní tag. Vzdálené změny zůstávají samostatně schvalovaným krokem.

## Připravené zveřejnění a známé meze

`master` a `origin/master` zůstaly `024294dd4a7f58aa6b9417126a3f56cb1cc622ab`.
Read-only kontrola vzdáleného forku nalezla jen tuto master větev. Žádný push
ani vzdálená změna se neprovedly. Upstream push URL zůstává `no-push://upstream`.
Navržené Actions jsou pouze `.yml.in` mimo `.github/workflows`; nebyly aktivovány.
Přesný finální seznam referencí a výsledek kvalifikace jsou níže.

Známé meze: balíčky jsou nepodepsané; vlastní updater není aktivní. Ověřen je
Windows x64 v Windows Sandbox (kernel 26100), ne GUI Linux/macOS. Runtime je
úmyslně původní 21.0.5 a jeho modernizace čeká na zvláštní schválení. Velmi
hluboké cesty mohou narazit na limity nativního JVM; balíček rozbalovat do
rozumně krátké cesty. Build používá dočasný vlastní `subst`, po použití odstraněný.

Při přípravě se opravilo normalizování dosud neexistující instalační cesty
([NSIS dokumentace](https://nsis.sourceforge.io/Reference/GetFullPathName)),
startovací závod mezi log konzolí a skutečným hlavním oknem a čekání na
interaktivní logon Sandboxu. Prostorové guards nyní vyžadují 8 GiB pro plný
build, 1 GiB pro dokončení balení a 2 GiB pro Sandbox. Kvalifikační snímky
registru rozlišují skutečné autostart položky od prázdného klíče inicializovaného
Windows. Neúspěšné protokoly zůstaly dostupné jako diagnostika.

Doporučený další krok je předání prvního funkčního patche, jeho samostatná
revize a regresní test, následované integrací stejným postupem. Zveřejnění
konkrétních připravených refs a pozdější aktivace Actions vyžadují samostatné
schválení. Používat explicitní refspecy, nikdy `--all`, `--mirror` nebo
automatický force-push. Když přestavění patch fronty vytvoří non-fast-forward
custom, běžný vzdálený push musí zastavit; zveřejnit nový neměnný verzační
tag/větev nebo vyžádat výslovně schválenou změnu ref.

## Dokončená izolovaná kvalifikace

**Všechny tři gates prošly, lokální custom byl úspěšně povýšen.**
Integrační záznam:
`C:/Codex/PortfolioPerformance/integrations/899110a0461d49bea928fc6e14b39afd/integration.json`.
Použitý controller commit: `9008fbcaf6b798fd0399856b9ec1071bac347878`;
následující dokumentační commit nemění kvalifikovaný kód ani balíčky.
Maven gate výslovně převzal výše uvedený úspěšný plný build; audit a izolované
instalační/runtime testy proběhly znovu.

Čistý Windows Sandbox měl vypnutou síť a clipboard, vstupy pouze pro čtení
a oddělené mapování evidence. Žádná hostitelská instalace ani původní uživatelská
portfolia se netestovala. Referenční oficiální installer byl připnutý SHA-256
z první etapy. Finální guest `51f5ba88-a48d-4382-82f3-dd2c31619a80` splnil
**39 kontrol**:

- Instalace obou verzí do samostatných adresářů, vlastní HKCU verze a zástupce, zachování oficiální registrace.
- Odmítnutí instalace Custom do oficiálního adresáře a zachování hashe původního launcheru.
- Souběžný běh, skutečné JVM vlastnosti získané `jcmd`, vlastní release/updater/workspace a původní updater/workspace reference.
- Odmítnutí odinstalace běžícího Custom, zachování jeho souborů a registrace.
- Odinstalace oficiální verze při zachování Custom, následná opětovná instalace oficiální verze.
- Odinstalace Custom po zavření aplikace: odstraněn launcher, klíč i vlastní zástupce; zachován workspace, testovací kopie a oficiální instalace.
- Shoda snímků asociací `.xml`, `.portfolio`, `.settings`, XML/portfolio UserChoice, autostart položek a uživatelského prostředí/PATH před a po vlastních operacích.
- Nezměněný vstupní veřejný fixture a skutečné spuštění launcheru rozbaleného ZIPu z `C:/Portable/portfolio-custom`, kontrola vlastního release a čisté ukončení.

Snímky registru i úplné kontroly jsou v
`distribution-work/stage2-sandbox/output/30418956a9d14bcdb977a66ce492395a`;
kopie finálního verdiktu je také u balíčků v `sandbox-validation.json`.
Minimální guest neměl načitatelný PowerShell Archive modul; rozbalování bylo
opraveno na standardní .NET `ZipFile.ExtractToDirectory` a tento finální běh
úspěšně dokončil i ZIP test. Prázdný Windows Run klíč není považován za novou
autostart položku; skutečné hodnoty se dál porovnávají přísně.

Skutečné GUI ověření přes Computer Use proběhlo nad **týmiž checksummovanými
balíčky** v předchozích čistých guestech. Potvrdilo vlastní titulek/Welcome/About,
Zulu 21.0.5+11-LTS a chybějící akci oficiální aktualizace v Help. Oficiální
0.90.0 akci Check for Updates nadále má. Do obou aplikací se přes jejich file
dialog otevřely oddělené kopie veřejného `client69.xml`, obě zobrazily majetek
EUR 10.07. Info nabídka přihlášení poskytovatele kurzů byla odmítnuta, žádné
přihlášení neproběhlo. Po zavření kopií měl každý Welcome pouze svůj nedávný
soubor. Byly viditelné oba současně běžící programy.

Původní GUI záznam:
`distribution-work/stage2-sandbox/output/9ff29ec1ddbb4e4aa5c90d18d2b0f6c3/ui-proof.json`.
Branding/About/updater byl znovu vizuálně potvrzen i v guestu následujícího běhu
`2c30f8a6b4814b20b37c0683fd8a2b42`. Finální automatický běh po opravě čistě
testovacího rozbalování zachoval tuto GUI evidenci s SHA-256/proveniencí,
shodným candidate SHA a shodnými hashi obou balíčků i veřejného fixture;
nevydává ji za další ručně opakované otevření portfolia ve finálním guestu.
Všechny instalační, odinstalační a portable kontroly ve finálním guestu byly nové.

Lokální anotovaný tag **kibkib-v0.90.0-r1** byl vytvořen až po úspěšné
kvalifikaci, ukazuje na `adc0e076c94b0bef7547b03486a3f1596cf0f669`.
Tag objekt: `dabae800fcffeddc103ce8b3b23c71daf9ca902d`. Jeho zpráva obsahuje
piny vstupů, kvalifikace a artefaktů. Tag není kryptograficky podepsán ani
zveřejněn. Původní custom SHA je zachován pod
`refs/archive/custom/789cbb149c2d891d9c353dbac467a15f91e5890b`.
`integrations/latest-success.json` i `build-results/latest-success.json` nyní
odkazují na tento kvalifikovaný výsledek. Čtyři balíčky první etapy byly znovu
ověřeny beze změny a všech 8 743 souborů aktivní cache stále odpovídá původnímu locku.
Všech 11 pracovních stromů bylo zkontrolováno a zůstalo čistých.

## Konkrétní plán zveřejnění – dosud neprovedený

| Ref ve forku | Připravený commit |
|---|---|
| `upstream-baseline` | `789cbb149c2d891d9c353dbac467a15f91e5890b` |
| `feature/distribution-infrastructure` | kvalifikovaný kód `9008fbcaf6b798fd0399856b9ec1071bac347878` a navazující finální dokumentační commit |
| `feature/custom-distribution` | `dcd7607163d0f73d5ac8db2f33cdb46076e4ee87` |
| `custom` | `adc0e076c94b0bef7547b03486a3f1596cf0f669` |
| `refs/tags/kibkib-v0.90.0-r1` | anotovaný objekt `dabae800fcffeddc103ce8b3b23c71daf9ca902d`, peeled commit `adc0e076c94b0bef7547b03486a3f1596cf0f669` |

Přesný tip infrastrukturní větve včetně této zprávy je po jejím commitu uložen
ve strojovém plánu `C:/Codex/PortfolioPerformance/distribution-work/stage2-publication-plan.json`.
Zpráva nemůže obsahovat SHA vlastního dokumentačního commitu. Plán uvádí všech
pět explicitních refs a jejich úplné SHA. Master se neposouvá. Rezervovaná
prázdná funkční větev zůstává zatím lokální; `upstream-pr/*` a `experimental/*`
zůstávají pravidly pro budoucí práci, nevytvářejí se prázdné zástupné PR.

Pro obnovu vlastních lokálních commitů je připraven přírůstkový Git bundle
`C:/Codex/PortfolioPerformance/distribution-work/stage2-recovery/custom-local-branches.bundle`.
Vyžaduje oficiální baseline commit 0.90.0, který uvádí `git bundle verify`;
nenahrazuje úplný upstream clone ani Maven/p2 cache. Obsah a integrita bundle
byly ověřeny příkazem Git. Přiložený manifest obsahuje SHA-256 a piny refs.
Ve stejné složce jsou Git archivy vlastních zdrojů a řídicích souborů
kvalifikovaného controlleru (`distribution`, `patches.yml`, `.gitignore`).
Tyto zálohy a výstupy jsou mimo sledovaný Git obsah; původní cache archiv a
toolchain archivy z první etapy je nutné uchovat spolu s nimi.
