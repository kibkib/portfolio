# PP – STAGE11: dokončení obnovení popisku widgetu

Vydání `kibkib-v0.90.0-r9` integruje oba commity pod jedním ID `widget-reset-label`.
Navazující commit `a6a98d294ea5dc2821372febbef47cec2f3f0ae6` přidává
tooltip s aktuálním lokalizovaným popiskem a nakonfigurovanými datovými řadami.
Při přesné shodě zůstává akce v menu zašedlá. Výpočet popisku nemění stav
widgetu. Používají se standardní API SWT/JFace. Přibalené SWT volání pro
tooltip na GTK4 ignoruje. Nativní Linux ani zobrazení tooltipu při najetí
kurzorem nebyly v této etapě testovány.

Všech šest dalších položek registru bylo zachováno včetně jejich pinů.
Integrace využila pouze dříve schválené řešení konfliktu českého importu.
Kontrola češtiny potvrdila 19 kontextů, 759 importovaných změn a 11 vlastních
klíčů. README byl vygenerován z registru a CHANGELOG doplněn o r9.
Soubor widget-reset-label(1).md nebyl v dostupných přílohách ani v projektu.
Použil jsem anglickou dokumentaci z lokální větve docs/widget-reset-label
a doplnil stav r9.

## Výsledky STANDARD

- Úplné Maven sestavení a testy prošly. **5 652 případů**, 0 selhání,
  0 chyb, 1 původní přeskočený test. Všech **11 widgetových regresí** prošlo.
- Windows x64 ZIP obsahuje stejný přibalený JRE Zulu 21.0.5+11 jako r8.
  Všech 323 souborů runtime je shodných. Tagy zůstaly zachované a SHA-256
  kvalifikovaného ZIPu r8 stále souhlasí.
- Jediným výstupem r9 je Windows x64 ZIP. Výchozí Maven/Tycho reactor vytvořil
  také interní archivy v adresáři target. Samostatné balení EXE ani Linuxu
  se nespouštělo a na GitHub se nic nepublikovalo.

Commit custom: `9b8d6595fca97f656f4d41d7ff05acdad4e111db`. Lokální tag: `kibkib-v0.90.0-r9`.

[Windows x64 ZIP](C:/Codex/PortfolioPerformance/build-results/9b8d6595fca9-c3ae7f097b444aeaae6d7a5ceb23e8ad/PortfolioPerformanceCustom-kibkib-v0.90.0-r9-win32-x86_64.zip)

SHA-256: `8afa1c5feb557e51b88ed142f6df64302a33b6f30e48d0810f1a4235d565fec7`.

[Výsledek sestavení](C:/Codex/PortfolioPerformance/build-results/9b8d6595fca9-c3ae7f097b444aeaae6d7a5ceb23e8ad/result.json) ·
[Výsledek integrace](C:/Codex/PortfolioPerformance/integrations/cd225ddb32384fe3b41138b72addb560/integration.json)

Pro ruční ověření rozbalte ZIP do nového adresáře. U přejmenovaného widgetu
zkontrolujte tooltip a zvolte „Obnovit původní popisek“. Po znovuotevření menu
má položka zůstat viditelná a zašedlá. U poměrového widgetu zkontrolujte
oba názvy datových řad a po uložení a restartu ověřte, že popisek zůstal uložený.
