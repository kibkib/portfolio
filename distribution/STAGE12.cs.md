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
  Linux nebyl spuštěn. Pro ruční ověření použijte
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
