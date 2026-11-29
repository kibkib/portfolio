# PP – třetí etapa: zveřejnění infrastruktury a první patch

Datum: 29. 11. 2026. Navazuje na [STAGE1.cs.md](STAGE1.cs.md),
[STAGE2.cs.md](STAGE2.cs.md) a původní `stage2-publication-plan.json`.
Správa patchů, `patches.yml`, integrátor, oddělená distribuce i build runner
zůstaly zachovány. Schválené zveřejnění se týkalo výhradně pěti původních refs;
další práce na patchi a r2 je lokální.

## Zveřejnění schválených pěti referencí

**Zveřejnění uspělo jedním atomickým pushem.** Nejdříve byly ověřeny úplné
lokální object/peeled SHA proti nezměněnému plánu, správná origin push URL,
aktuální vzdálené refs a bezpečnostní audit tipů i všech vlastních historických
commitů. Proběhl úspěšný `--atomic --dry-run --porcelain`. Skutečný push použil
stejných pět explicitních `SHA:refs/...` refspeců, bez force a s vypnutým
automatickým přidáváním tagů. Potom `ls-remote` ověřil všech pět object SHA,
peeled commit r1 i nezměněný master.

Fork: [kibkib/portfolio](https://github.com/kibkib/portfolio).

| Vzdálená reference | Přesný object SHA |
|---|---|
| `refs/heads/upstream-baseline` | `789cbb149c2d891d9c353dbac467a15f91e5890b` |
| `refs/heads/feature/distribution-infrastructure` | `8d0e8fde822902ed74a90191580276aa0e718af3` |
| `refs/heads/feature/custom-distribution` | `dcd7607163d0f73d5ac8db2f33cdb46076e4ee87` |
| `refs/heads/custom` | `adc0e076c94b0bef7547b03486a3f1596cf0f669` |
| `refs/tags/kibkib-v0.90.0-r1` | `dabae800fcffeddc103ce8b3b23c71daf9ca902d` |

R1 tag se dereferencuje na `adc0e076c94b0bef7547b03486a3f1596cf0f669`.
Vzdálený master před i po push:
`024294dd4a7f58aa6b9417126a3f56cb1cc622ab`. Nevznikl žádný PR, žádný GitHub
Release ani upload instalačních balíčků. Actions nebyly aktivovány ani měněny;
zděděné CI workflow má push trigger jen pro master, který se nepushoval.

Audit, přesný dry-run/push protokol a vzdálené snímky jsou v
`C:/Codex/PortfolioPerformance/distribution-work/stage3-publication`.
Původní publikační plán se nepřepisoval.

## První funkční patch

Vstupní soubor: `pp-refresh-transactions-on-reporting-period.patch`.
SHA-256: `0eb0cd944ffffeb580ec1524ac3e8dba92f156eb790ff9049b77197eb33884e8`.
Předaná implementace byla zachována. Pro aplikaci na 0.90.0 byl doplněn jen
jeden chybějící prázdný kontextový řádek; nebyla vytvořena náhradní oprava.

Samostatný funkční commit:
`f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b`, větev
`feature/security-performance-info-period`, základ
`789cbb149c2d891d9c353dbac467a15f91e5890b`. Obsahuje pouze dva produkční UI
soubory a jeden soubor regresních testů. Neobsahuje branding ani infrastrukturu.
Přesný tip/base/seznam commitů a hash vstupního patche jsou v [patches.yml](../patches.yml).

Příčina: nové řádky tabulky se podle `RowElement.equals` porovnávají pomocí
identity cenného papíru. JFace při zachování stejného výběru nevyšle selection
event, přestože řádek obsahuje nový výkonnostní record pro nové období.
Spodní panel proto držel starý vstup.

Oprava oddělila přepočet modelu do `updatePerformanceModel`. Při změně období
a zachované jediné security selection vymění `InformationPane.currentInput`
a obnoví viditelný `CalculationLineItemPane`. Ostatní panely se nepřekreslují
zbytečně a nový vstup dostanou při aktivaci. Změněný/zmizelý výběr dál obsluhují
původní selection listenery. `notifyModelUpdated` zachovává vlastní postup
obnovy výběru a používá oddělený přepočet modelu.

## Regresní testy a kontrola vedlejších dopadů

Nová třída `SecuritiesPerformanceReportingPeriodTest` používá skutečné SWT/JFace
zachování výběru, produkční přepočet výkonnostního modelu a skutečnou adaptaci
vstupu v transakčním panelu. Nahrazen je jen jeho výstupní table sink a E4 okolí.
Devět testů pokrývá:

- Stejný cenný papír, nový row/record, žádný selection event a nové transakce období.
- Změnu výběru na jiný papír bez zobrazení transakcí původního papíru.
- Zmizelý uzavřený papír: vyprázdnění selection a transakčního panelu.
- Prázdný a vícenásobný výběr i součtový řádek.
- Jiný aktivní panel bez resetu a předání aktuálního vstupu při jeho pozdější aktivaci.
- Nepřítomný informační panel a zachování výběru při model update.

Původní implementace se stejnými testy: **9 případů, 2 failures, 0 errors**.
Selhaly přesně případy starého vstupu při zachované selection a při jiném
aktivním panelu. Opravená implementace v čistém cíleném Maven běhu:
**9 případů, 0 failures/errors/skip**, celý cílený reactor `BUILD SUCCESS`.
Použit `local-dev` pouze pro tento cílený red/green experiment; plná kvalifikace
r2 používá standardní distribuční profil se všemi kontrolami a bez filtru testů.
Protokoly jsou v `distribution-work/stage3-tests/red` a `green-final`.

První inkrementální green pokus převzal původní bytecode kvůli zachovaným
timestampům obnovených zdrojů. Byl nahrazen čistou kompilací. Další cílený
reactor skončil až na nesouvisejícím modulu build-tools, protože neobsahoval
vybraný UI test; doplněno standardní `surefire.failIfNoSpecifiedTests=false`.
Tyto diagnostické pokusy nejsou vydávány za úspěšnou finální kvalifikaci.

Finanční výpočty, model a persistenci patch vůbec nemění. Ověření Git stromů
a výsledků plného sestavení je doplněno níže. XML i settings mají původní
kompatibilní formát PP 0.90.0. Runtime se v této etapě nemění.

## Aktuální upstream master a nezávislost PR

Read-only fetch ověřil aktuální oficiální master
`024294dd4a7f58aa6b9417126a3f56cb1cc622ab`. Lokální větev
`upstream-pr/security-performance-info-period` z něj vznikla a přijala funkční
commit bez konfliktu jako `d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0`.
Dotčené upstream rozdíly představují lazy styling panelu a bezpečnější layout
tabulky; oprava je zachovala. Tato větev nemá branding ani distribuční commity.

Pokus o offline master build narazil na novější nepřítomné závislosti masteru
(např. Maven Enforcer 3.7.0). Následující kontrola používá samostatnou
`build-cache/upstream-master-m2`, aby nepozměnila uzamčenou cache 0.90.0.
Tento čistý cílený build aktuálního masteru skončil **BUILD SUCCESS za 04:33 min**,
všech 16 zahrnutých reactor modulů uspělo, stejných **9 regresních případů
prošlo bez failure/error/skip**. Jde o kompilaci a cílené testy na Windows,
nikoli plnou testovací sadu masteru nebo kvalifikaci jeho distribuce.
PR ani tato větev se nepublikují.

## GUI porovnání r1/r2

Ve Windows Sandboxu bez sítě a clipboardu vzniklo syntetické portfolio
`period-refresh.xml`: Stage3 Alpha a Beta mají odlišné transakce v letech 2023
a 2024, Stage3 Closed byl v roce 2023 uzavřen. Ceny jsou manuální. Do obou verzí
se otevřely oddělené kopie stejných dat; žádné původní uživatelské portfolio
se nepoužilo. Hash vstupního XML:
`281e508de412dd5d0b68e7ff88c8a473034ccbeff42fc85c27b88bec1a036e00`.
R1 běží z původního zachovaného ZIPu s vlastním testovacím workspace
`C:/R1Workspace`, mimo instalaci a workspace kvalifikovaného r2.

**R1: chyba skutečně reprodukována.** V roce 2023 byl vybrán Stage3 Alpha
a spodní Transactions ukazovaly `SYNTHETIC stage3 2023-02-01`. Po změně
na 2024 zůstal Alpha vybrán, horní tabulka správně zobrazila 2 kusy / EUR 200,
ale dole zůstaly staré dva řádky a transakce z roku 2023. Přepnutí na Beta
a zpět na Alpha obnovilo správné tři řádky a `SYNTHETIC stage3 2024-03-01`.
Doklad skutečných pozorování:
`distribution-work/stage2-sandbox/output/stage3-r1-review/ui-proof.json`.

Výsledek plné kvalifikace a skutečné GUI kontroly r2, hashe artefaktů a přesné
lokální release reference jsou doplněny v závěrečné části této zprávy.

**R2: oprava skutečně ověřena.** Při stejném přechodu 2023 → 2024 a zachovaném
výběru Alpha se ihned objevily správné tři řádky a transakce
`SYNTHETIC stage3 2024-03-01`, bez opětovného výběru. Přepnutí na Beta správně
zobrazilo `SYNTHETIC stage3 2024-05-01`. Po výběru Stage3 Closed v roce 2023
a změně na 2024 tento papír zmizel, výběr se vyprázdnil a spodní tabulka byla
prázdná. Horní finanční hodnoty odpovídaly r1: v roce 2024 market value EUR 600,
purchase value EUR 640, absolute performance EUR -40.

Welcome, titulek i About zobrazily r2, About potvrdil Zulu 21.0.5+11-LTS,
v Help nebyla akce oficiální aktualizace. Obě syntetické kopie byly přes GUI
uloženy. Finanční projekce všech tří cenných papírů, cen a šesti transakcí
zůstala shodná s původním vstupem. Obě verze při uložení stejně převedly starší
vstupní XML 69 na původní `Client.CURRENT_VERSION = 70` PP 0.90.0; nejde
o vlastní změnu formátu. Inicializační kontrola očekávající zachování čísla 69
proto byla opravena až po nezávislém ověření stejného chování r1. Settings
zobrazení se mohou běžným používáním lišit. Původní read-only fixture zůstal
beze změny. R2 kopie byla po uložení čistě zavřena; Welcome evidoval pouze
`r2-copy.xml`. Výsledky jsou v GUI evidence adresáři v `ui-proof.json`,
`roundtrip.json` a uložených výhradně syntetických kontrolních XML.

## Finální kvalifikace r2

**Všechny gates uspěly a r2 je hotové lokálně.** Plný Maven build všech
17 modulů skončil BUILD SUCCESS za **09:03 min**, se standardním
`clean verify -Ppackage-distro --offline`, bez local-dev, skipTests nebo
filtrování testů. Checkstyle, coverage a překladové kontroly zůstaly zapnuté.

| Testovací modul | Případy | Failures | Errors | Skip |
|---|---:|---:|---:|---:|
| Core | 4 890 | 0 | 0 | 1 |
| REST | 354 | 0 | 0 | 0 |
| UI | 356 | 0 | 0 | 0 |
| Build tools | 2 | 0 | 0 | 0 |
| **Celkem** | **5 602** | **0** | **0** | **1** |

Jediný skip je původní CalculationLineItemComparatorTest. Nových devět
regresních testů prošlo i v této úplné sadě. Původních 21 infrastrukturních
regresních testů z druhé etapy zůstává platných pro nezměněný integrační kód;
kvůli změně manifestu a dokumentace nebyly znovu spouštěny.

Integrační commit: `d146caaeca56f0ab16d1d377a4b0221fd400ee2c`.
Tree: `f72745bb0b3bc42f509ef8ab6f20c4ae45da26a8`.
Qualification controller: `ba5997ea0a8c256bcc204a5c19cd3b44596281a2`.
Integrační záznam: `C:/Codex/PortfolioPerformance/integrations/f700eba1d48b4bc88230e937702ac588/integration.json`.
Build/test logy a balíčky: `C:/Codex/PortfolioPerformance/build-results/d146caaeca56-c91138288f584c94aa6bebcb6adc1c31`.

| Windows x64 artefakt s JRE | Bytů | SHA-256 |
|---|---:|---|
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r2-win32-x86_64.zip` | 116 058 493 | `5cc4a5c3e2f988ea8495f800de2811326e5479ad1583ed9336af61ac43d961da` |
| `PortfolioPerformanceCustom-kibkib-v0.90.0-r2-setup.exe` | 115 112 557 | `3d730ca449928d041c09317cc144416233ed391ba5dacbc9e65aa4c0ecf43802` |

Lokální anotovaný tag **kibkib-v0.90.0-r2**, object `be972184887f29e44e2bc9b5a6c035b697498ece`,
ukazuje na uvedený integrační commit. Tag r1 zůstal beze změny. Předchozí
custom r1 je navíc zachován pod `refs/archive/custom/adc0e076c94b0bef7547b03486a3f1596cf0f669`.
Ukazatele latest-success se přesunuly až po všech úspěšných gates.

Finální Sandbox splnil všech **39 instalačních/runtime/odinstalačních
kontrol** včetně přenosného ZIPu. Doklad: `C:/Codex/PortfolioPerformance/distribution-work/stage2-sandbox/output/727f8a2a368841998e53453a1b3a7a54`.
Nová GUI evidence obsahuje skutečné srovnání r1/r2 na stejném syntetickém
XML, zachovaný i změněný výběr a zmizení uzavřeného papíru.

Porovnání r1/r2 potvrdilo 323 beze změny přibalených JRE souborů,
964 identických core .class souborů a identický ClientInput.class pro settings.
Core Git tree zůstává `5b409583d04fc06292780bdd95b3c986741c0f6c`.
Všech šest hotových artefaktů první a druhé etapy bylo znovu ověřeno
původními SHA-256; nebyly přepsány. Strojové důkazy jsou v
`distribution-work/stage3-invariants.json` a `stage3-completion.json`.

## Připravené lokální reference a další postup

| Lokální ref | Commit |
|---|---|
| feature/security-performance-info-period | `f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b` |
| upstream-pr/security-performance-info-period | `d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0` |
| feature/custom-distribution | `998d3fcd3803c3ceeec1ab6fd648275cc468e7e1` |
| custom / kibkib-v0.90.0-r2 | `d146caaeca56f0ab16d1d377a4b0221fd400ee2c` |

Finální dokumentační commit infrastrukturní větve je zapsán po uložení této
zprávy ve `distribution-work/stage3-completion.json`; kvalifikovaný kód je
výše připnut samostatně. Nový patch, upstream-pr větev, r2 tag, distribuční
commit ani novější infrastrukturní commity **nebyly zveřejněny**.
Závěrečný ls-remote znovu potvrdil původních pět schválených SHA.

Balíčky zůstávají nepodepsané a vlastní updater není aktivní. Ověření platí
pro Windows x64; skutečné SWT regresní testy vyžadují grafickou relaci,
takže před budoucím Linux CI/PR je třeba ověřit běh s Xvfb.
Přibalený runtime 21.0.5 byl úmyslně zachován.

Další krok: zkontrolovat lokální diff a výsledky r2, pak samostatně schválit
zveřejnění vybraných nových refs a případně nezávislý upstream PR.
Vzdálený custom stále ukazuje na r1. Přestavěná lokální patch fronta r2
není jeho fast-forward; případné zveřejnění r2 proto řešit neměnným
verzačním tagem/větví, bez automatického force-push custom.
GitHub Actions ani publikace instalačních assets se touto etapou neaktivují.
