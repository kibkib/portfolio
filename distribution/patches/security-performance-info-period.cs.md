# Připravený funkční patch: security-performance-info-period

Stav: předaný patch zkontrolován a evidován v `patches.yml` pro lokální r2.
Větev `feature/security-performance-info-period` začíná na čisté baseline 0.90.0;
neobsahuje branding ani infrastrukturu. Jediný funkční commit zahrnuje původní
implementaci a devět regresních testů. Vstupní patch SHA-256:
`0eb0cd944ffffeb580ec1524ac3e8dba92f156eb790ff9049b77197eb33884e8`.
Změněn byl pouze jeden prázdný kontextový řádek potřebný k aplikaci patche.

Ověřit Výkon → Cenné papíry: vybrat cenný papír a spodní informační panel,
změnit vykazované období bez změny výběru. Panel musí přepočítat údaje pro nové
období. Porovnat s přepnutím na jiný papír a zpět. Opakovat pro přednastavené
i vlastní období, prázdný výběr, více výběrů a období bez transakcí.

`SecuritiesPerformanceReportingPeriodTest` používá skutečné SWT/JFace zachování
výběru a původní výkonnostní model, nahrazuje jen výstupní tabulku spodního
panelu. Devět případů pokrývá zachovaný, změněný a zmizelý cenný papír, prázdný
a vícenásobný výběr, součtový řádek, línou aktualizaci jiného panelu, nepřítomný
panel a zachování výběru při model update. Původní kód: 2 failures, 0 errors;
patch: 9 úspěšných případů v čistém cíleném Maven běhu. Plné testy všech modulů
spouští stávající integrátor při kvalifikaci r2.

Nezávislá lokální větev `upstream-pr/security-performance-info-period` pro
budoucí upstream PR vznikla z aktuálního upstream masteru, nikoli z custom.
Žádný PR se zatím nevytváří ani nepublikuje. Výsledky master kompatibility,
plného buildu a skutečného GUI porovnání r1/r2 budou v `STAGE3.cs.md`.
