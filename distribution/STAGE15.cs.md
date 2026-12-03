# PP – STAGE15: finální kvalifikace r11

`kibkib-v0.90.0-r11` obsahuje všech sedm schválených patchů na commitu `19cd60df3b3216b5cb02332ef4b958068c0610db`.
Widget patch končí commitem `cbbde06d705f6d87000b700aebdb2ed5d9094b34`. README, CHANGELOG a
anglická dokumentace jsou aktualizované. Uživatel potvrdil funkčnost opravy
v QUICK buildu `8f495b36177f`; jde o samostatně evidovaný test.

- **Maven:** 5 657 případů, z toho všech 16 widgetových regresí. 0 selhání,
  0 chyb, 1 původní přeskočený test. Úplná sada byla spuštěna pro zdroje r11.
- **Windows:** všech 39 izolovaných kontrol prošlo. Instalátor je nepodepsaný.
- **Linux:** statická kontrola archivu, oprávnění, launcheru, JRE, workspace
  a čtyř shodných aplikačních JARů prošla. Nativní běh r11 nebyl ověřen.
  Potvrzený start na Ubuntu se týká pouze r9.
- **Integrace:** audit bez nálezu, původní řešení českého překryvu. Zachováno
  19 kontextů, 759 importovaných změn a 11 vlastních českých klíčů.

[Balíčky a podklady](C:/Codex/PortfolioPerformance/build-results/releases/kibkib-v0.90.0-r11-stage15) obsahují Windows ZIP, EXE, Linux TAR.GZ,
SHA256SUMS.txt a anglické poznámky. Původní tagy a artefakty jsou zachovány.
[Kvalifikační záznam](C:/Codex/PortfolioPerformance/distribution-work/stage15-qualification.json).

[Nový publikační plán](C:/Codex/PortfolioPerformance/build-results/releases/kibkib-v0.90.0-r11-stage15/publication-plan.json) nahrazuje odvolaný
STAGE12. Připravuje nezveřejněné refs a Release pouze pro r11. Po ověření
vydání přepne výchozí větev z master na custom. Push použije explicitní refspecy,
atomický režim a lease jen pro custom. Master a upstream-baseline jsou chráněné.
Příprava probíhá bez vzdálených zápisů. SHA-256 a stav dry-runu jsou v
[záznamu dokončení](C:/Codex/PortfolioPerformance/distribution-work/stage15-completion.json).
