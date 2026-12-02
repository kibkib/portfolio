# PP – STAGE12: příprava veřejného vydání r9

Tři balíčky vycházejí ze zdrojového commitu `9b8d6595fca97f656f4d41d7ff05acdad4e111db`
a existujícího tagu `kibkib-v0.90.0-r9`. FULL balení ověřilo shodu zdrojů,
manifestu, nástrojů a výstupů, takže převzalo všech 5 652 Maven případů ze STAGE11
včetně 11 widgetových regresí. ZIP zůstal bajtově shodný. Windows ZIP, nepodepsaný
EXE a Linux GTK x64 TAR.GZ obsahují odpovídající Zulu 21.0.5. Větev custom
posunul dokumentační režim na `2b1bd54cde21709fd5e2304626d1a14cc92d947b`; mění pouze dokumentaci a její piny.

- Windows Sandbox: 39 kontrol instalace, běhu, souběhu a odinstalace prošlo.
  GUI ověřeno na stejných binárkách. V prvním běhu obnovená testovací kopie
  vyvolala dialog poskytovatele kurzů a zabránila ukončení přenosné aplikace
  v limitu. Čisté opakování prošlo, s převzetím již ověřených GUI pozorování.
- Linux: statické kontroly archivu, spustitelných atributů, ELF64, GTK,
  JRE a konfigurace prošly. Čtyři aplikační JARy mají stejné hashe jako ve Windows.
  Původní kvalifikace zahrnovala statickou kontrolu. Uživatel později potvrdil
  spuštění na Ubuntu, viz dodatek níže. Pro ruční ověření použijte
  [návod pro Ubuntu](C:/Codex/PortfolioPerformance/integrations/ec132ebc299a4573b3a5f6237f14bdaf/source/distribution/LINUX-VALIDATION.md).
- Uživatel potvrdil funkčnost r9. Jeden XML soubor vytvořený v originálním PP
  zůstal podle uživatele shodný po otevření a uložení v Custom r9 bez úprav.
  Záznam se vztahuje pouze na ověřený soubor a směr původní PP → Custom.

[Balíčky a podklady](C:/Codex/PortfolioPerformance/build-results/releases/kibkib-v0.90.0-r9-stage12) obsahují všechny tři balíčky,
SHA256SUMS.txt a anglické RELEASE-NOTES.md. Veřejný README se generuje
z patches.yml a odkazuje na poslední vydání, dokumentaci každého patche,
CHANGELOG, originální projekt i licenci.

[Publikační plán](C:/Codex/PortfolioPerformance/build-results/releases/kibkib-v0.90.0-r9-stage12/publication-plan.json) připravuje nezveřejněné
feature větve, nezbytnou větev řešení konfliktu, infrastrukturu, custom a tagy r4–r9.
Pouze r9 dostane GitHub Release. Historické tagy a artefakty jsou zachovány.
Master a upstream-baseline jsou chráněné. Po schválení následuje atomický
push explicitních refspeců s lease pouze pro custom, ověření referencí,
ověření nahraných balíčků, zveřejnění r9 a změna výchozí větve z master na custom.
GitHub nastavení větve je samostatný krok po ověření vydání. Při změně očekávaného
stavu musí postup zastavit. Příprava zahrnuje pouze čtení a git push --dry-run.

SHA-256 plánu a výsledek dry-runu jsou v
[kvalifikačním záznamu](C:/Codex/PortfolioPerformance/distribution-work/stage12-completion.json).

## Dodatek: Ubuntu a souběh s originálním PP

Uživatel potvrdil úspěšné spuštění Custom PP r9 pro Linux x64 na Ubuntu.
Přesná verze Ubuntu, typ desktopové relace a hash archivu použitého k tomuto
spuštění nebyly uvedeny. Potvrzení nedokládá současný běh obou aplikací,
odmítnutí druhého procesu nad stejným workspace ani oddělené ukládání nastavení
za běhu.

Statická kontrola připraveného archivu r9 a konfigurace originálního PP 0.90.0:

- **Workspace a expanze.** Originál používá `@user.home/.PortfolioPerformance/workspace`,
  Custom `@user.home/.PortfolioPerformanceCustom/workspace`. Přibalený Equinox
  nahrazuje `@user.home` hodnotou JVM `user.home` a vytvoří absolutní cestu.
  Obě výchozí cesty proto vedou do různých adresářů téhož uživatele.
- **Zamykání a nastavení.** E4 volá `Location.lock()` před otevřením
  pracovního prostoru. Equinox používá `.metadata/.lock` relativně k danému
  workspace. PP ukládá aplikační předvolby přes `InstanceScope` a stav aplikace
  do metadata složky dané instance. Také úložiště přihlašovacích tokenů PP
  používá cestu `platform:/meta/name.abuchen.portfolio/secure_storage` uvnitř
  workspace. Zámky ani nastavení se při výchozích cestách nesdílejí.
- **Spouštění a systém.** Custom se rozbaluje do `portfolio-custom` a spouští
  vlastním launcherem `PortfolioPerformanceCustom` s vlastním INI, konfigurací
  a JRE. Originál má launcher `PortfolioPerformance`. I při umístění do
  adresáře pouze pro čtení odlišuje fallback Equinoxu konfigurační adresář
  hashem instalační cesty. TAR neobsahuje systémový instalátor, soubory
  `.desktop`, jednotky služeb ani registraci MIME. Pouhé rozbalení a spuštění
  tedy nemění systémové asociace originálu. Updater v Custom je vypnutý.

Výchozí konfigurace podporuje souběh z oddělených instalačních adresářů.
Pro ruční ověření na Ubuntu spusťte oba launchery pod stejným účtem bez
`-data`, v každém otevřete jinou testovací kopii a ověřte, že změna předvolby
v jedné instanci zůstane po restartu jen v ní. Zkuste i druhé spuštění téže
verze, které má nad obsazeným workspace ohlásit zámek. Ručně zadaná shodná
cesta ke workspace by oddělení zrušila. Pokud je v obou instancích povoleno
volitelné REST API, použijte různé porty. Ve výchozím stavu je API vypnuté.

Dodatek nemění historickou kvalifikaci připnutou hashem v odvolaném
publikačním plánu. Žádné změny aplikace nebyly potřeba.
[Strojový dodatek](C:/Codex/PortfolioPerformance/distribution-work/stage12-linux-addendum.json)
