# PP – devátá etapa: balíčky a GitHub Releases

Připravené jsou Windows x86_64 ZIP, Windows x86_64 EXE a Linux GTK x86_64 TAR.GZ,
všechny s vlastním JRE Zulu 21.0.5. **Zachováno r7**: zdrojový commit aplikace
`9dfa4a960be824e22515365af31ece1b9e9cd701` i tag r7 (object `8e3ceb75ba9cbaf2d6819fa31f32a1bd56b37b93`) jsou beze změny.
R8 nebylo potřeba. Linuxová produktová konfigurace již obsahovala správný
launcher, JRE, release property, vypnutý updater a oddělený workspace
`~/.PortfolioPerformanceCustom/workspace`.

## Provedené změny

- Rozšířen existující build.py, nikoliv nahrazen Maven/Tycho. Přepínač
  --linux-archive vybírá již sestavený linuxový produkt. --resume-maven přebírá
  původní úspěšné testy pouze při shodě commitu/tree, manifestu, toolchainu,
  runneru, testových reportů a zachovaných produktů. Režimy STANDARD/FULL trvají.
- Původní Tycho TAR vytvořený na Windows měl launcher a Java soubory 0644.
  Nový balicí krok opravuje pouze metadata: 0755 pro adresáře a ELF/shebang,
  0644 pro ostatní soubory, normalizované timestamp/uid/gid/gzip. Obsahy všech
  souborů zůstaly shodné. Ověřeno 1 884 položek a **68 spustitelných souborů**,
  ELF64 AMD64 obou launcherů, správný SWT GTK a konfigurace. Čtyři společné
  aplikační JARy mají stejné SHA-256 ve Windows i Linuxu; sada patchů je stejná.
- releases.py připraví tři balíčky, SHA256SUMS.txt, anglické notes z CHANGELOG.md
  kvalifikovaného commitu a konkrétní publication-plan.json. Zápis na GitHub
  vyžaduje samostatné schválení SHA-256 tohoto plánu a --execute.
- README v custom má odkaz na poslední GitHub Release a linuxový ověřovací
  postup. Je to dokumentační údržba nad r7, custom `de78421919077c6b37783b1e6b5670232e673d1e`;
  integrátor ověřil application_equivalent_to r7. Balíčky se nadále vydávají
  výhradně z původního kvalifikovaného commitu, nikoliv z tohoto jiného stromu.
- Provozní postup: [RELEASES.cs.md](RELEASES.cs.md). Pravidla jsou v AGENTS.md.
  Původní artefakty, úspěšné build pointers, funkční commity a tagy se neměnily.
  Nebyl aktivován updater, Actions, PR ani publikace.

## Ověření a omezení

- Původní úplný Maven běh STAGE8: **5 641 případů, 0 chyb, 1 upstream skip**.
  Byl ověřen a převzat bez opakované kompilace. Osm nových cílených regresí
  balení/publikování prošlo: deterministické metadata, zachování obsahů,
  spustitelnost, nebezpečné cesty/odkazy, zákaz přepisování, notes, explicitní
  custom lease, změněné assets/plán a zákaz publikace změněného draftu.
- Windows Sandbox: **39 kontrol prošlo** včetně instalace, běhu, odinstalace,
  ochrany oficiální instalace, oddělených nastavení a spuštění z ZIPu. Skutečné
  GUI pozorování potvrdilo titulek, Welcome a About r7, runtime 21.0.5, chybějící
  oficiální update akci a otevření veřejné kopie client69.xml. Původní uživatelská
  portfolia nebyla otevřena. Tyto GUI kontroly se ve druhém běhu převzaly pouze
  pro shodný commit a přesně stejný EXE/ZIP; nebyly vydávány za nové pozorování.
- První Sandbox běh skončil na dlouhodobém porovnání XML UserChoice: počáteční
  systémový záznam v průběhu GUI/kontrolních operací zmizel. Přesné hranice
  instalace i odinstalace Custom byly shodné. Test byl zpřesněn tak, že v celém
  běhu připouští pouze odstranění počátečního UserChoice, nikdy jeho nahrazení
  ani změnu ostatních nastavení. Přesné párové kontroly zůstaly. Původní neúspěšný
  záznam je zachovaný; druhý běh prošel bez zaznamenaného driftu.
- **Linux nebyl skutečně spuštěn.** WSL není nainstalovaný, Docker ani vhodné
  linuxové desktopové prostředí nejsou dostupné. Statická kontrola TARu není
  plná runtime kvalifikace. Tato skutečnost je v evidence, notes i plánu.
  Anglický postup v custom: distribution/LINUX-VALIDATION.md; pomocný skript
  infrastruktury: linux-smoke.sh. Bez Flatpak/AppImage/DEB/RPM.
- Windows EXE není podepsaný (Authenticode NotSigned). Java verze se neměnila.

## Připravené artefakty

| Soubor | Bytů | SHA-256 |
|---|---:|---|
| PortfolioPerformanceCustom-kibkib-v0.90.0-r7-linux-gtk-x86_64.tar.gz | 116831578 | `5706f255d3a2333392a5a3d7b014bee78a1a286635fb80ab164b6b2ab1ea33ba` |
| PortfolioPerformanceCustom-kibkib-v0.90.0-r7-win32-x86_64.zip | 116073882 | `f5f967aa89b8e223f13f754a1881ddab174f177fc377c1ddd2b6bdca1d7220e9` |
| PortfolioPerformanceCustom-kibkib-v0.90.0-r7-setup.exe | 115128030 | `2ac55b7e71f228707ea428d8569fce720ec0d95be1cf54c1f913528d0539b736` |

Výsledek balení: `C:\Codex\PortfolioPerformance\build-results\9dfa4a960be8-0c9aa743fca24c0595fef31962a9acee\result.json`.
Společná vydávací složka: `C:/Codex/PortfolioPerformance/build-results/releases/kibkib-v0.90.0-r7-stage9`.
Obsahuje balíčky, SHA256SUMS.txt, RELEASE-NOTES.md a publication-plan.json;
plán se generuje až po commitu tohoto reportu, aby pin infrastruktury nebyl
nepřesný. Jeho konečný SHA-256 a výsledek dry-runu jsou v lokálním
`C:/Codex/PortfolioPerformance/distribution-work/stage9-completion.json`.

## Plán společného zveřejnění – zatím neprovedeno

Read-only stav GitHubu: nejsou vytvořené Releases. Publikované jsou tagy r1–r3,
vzdálený custom je `1145dddde2cbe80d7527b96be440fd6a261cf3f0` (uchován tagem r3).
Plán aktualizuje/přidává **8 větví a 4 tagy**:

- feature/distribution-infrastructure, feature/custom-distribution;
- feature/trades-shared-period, feature/last-purchase-columns,
  feature/money-display-precision, feature/czech-translation-update;
- integration-resolution/czech-translation-update a generovaný custom;
- neměnné tagy kibkib-v0.90.0-r4 až kibkib-v0.90.0-r7.

Přesné původní a nové SHA, refspecy a assets jsou v publication-plan.json.
Master, upstream-baseline a existující shodné refs se neposouvají. Pouze custom
vyžaduje explicitní force-with-lease s výše uvedeným původním SHA. Při jiném
vzdáleném stavu zastavit, neaktualizovat očekávaný SHA automaticky.

Po schválení: znovu audit/přesné refs, atomický explicitní dry-run a push,
ověření vzdálených SHA, draft pouze **r7**, upload tří balíčků a SHA256SUMS.txt
bez clobber, zpětné stažení a kontrola hashů. Teprve poté zveřejnit draft jako
latest. R4–r6 dostanou pouze tagy, nikoliv GitHub Releases ani binární assets.
Při částečném selhání se nic automaticky nemaže ani nepřepisuje.

Doporučený další krok: projít plán a výslovně schválit publikaci, případně předtím
doplnit skutečnou linuxovou kvalifikaci z Ubuntu. Při doplnění nového ověření
se přegenerují notes/plán a schvaluje se nový přesný SHA-256.
