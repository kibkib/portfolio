# PP – pátá etapa (STANDARD)

Třetí samostatný patch `trades-shared-period` vychází z dodaného souboru.
Větev feature/trades-shared-period: `33b48b0d2c4d0502180f04f2684707f613794c76`.
Adaptace na PP 0.90.0 opravila prázdné kontextové řádky; filtrování bylo
beze změny logiky vytaženo pro regresní testy. Oba předchozí patche zůstávají
zachované včetně původních devíti a šesti testů. Integrace neměla konflikty.

Obchody používají společné vykazované období sekce Výkon a filtrují již
kompletně vypočtené obchody podle data zahájení. Portfoliový filtr se dál
aplikuje při sběru obchodů, filtry otevřených/uzavřených a zisku/ztráty zůstávají.
Součty vycházejí z vybraných obchodů, v režimu měny cenného papíru odděleně
podle měn. TradeTotals pouze sdílí stávající výpočet přes nový konstruktor.
Trade, TradeCategory, TradeCollector, datový model a XML/settings zápis se nemění.

## Výsledek

Stávající infrastruktura nově rozlišuje STANDARD a FULL. STANDARD provádí
audit, celý Maven build/testy a ZIP; FULL zůstává původní plnou kvalifikací.
Instalátor a Sandbox jsou ve STANDARD explicitně zakázané. Infrastrukturní
ověření: původních 21 testů a všech pět nových testů režimů prošlo.

Šest cílených TradesReportingPeriodTest regresí prošlo samostatně i v úplné
sadě. Pokrývají hranice období a datum zahájení místo konce, kombinace filtrů,
drill-down, součty po filtru, měny, identitu obchodů a prázdné období.
První cílený běh vyžadoval doplnit chybějící hodnotu do testovacího mocku;
produkční výpočet nebyl kvůli tomu měněn.

Úplný `clean verify -Ppackage-distro --offline`: **BUILD SUCCESS**, 05:48 min.
**5 616 případů, 0 failures/errors, 1 původní upstream skip**.
Core 4 890, REST 354, UI 370 a build tools 2. Žádné skipTests ani local-dev
v release buildu. Interaktivní GUI, Sandbox, instalace, odinstalace,
NSIS instalátor ani samostatný upstream master nebyly spuštěny/sestaveny.

Kandidát/custom: `e037626a60ed360b3f2c2b6b23e046b24fff22e9`.
Qualification controller: `c9cce593298cb854a5aca09a529a0e9f303a4da9`.
Lokální anotovaný tag `kibkib-v0.90.0-r4`: `9221d3d14165f7bd90da5162972b3818d3e8d0bc`.
Manifest: patches.yml, pořadí funkčních patchů 10 → 20 → 30, bez nových závislostí.

ZIP s nezměněným runtime Zulu 21.0.5+11-LTS:

[PortfolioPerformanceCustom-kibkib-v0.90.0-r4-win32-x86_64.zip](C:/Codex/PortfolioPerformance/build-results/e037626a60ed-47f51ebfc468457dbb774607d35ce51b/PortfolioPerformanceCustom-kibkib-v0.90.0-r4-win32-x86_64.zip)

SHA-256: `498c22ea42bb35841ada87ea8cdb3b170bea75313357866fcb66128ca509e389` (116061744 bytů).
Logy/test reports: `C:/Codex/PortfolioPerformance/build-results/e037626a60ed-47f51ebfc468457dbb774607d35ce51b`.
Integrační záznam: `C:/Codex/PortfolioPerformance/integrations/ef631e31ac0b438f92bf3f6b7f209f80/integration.json`.
Všech deset předchozích funkčních artefaktů a všechny předchozí tagy zůstaly
zachované a byly ověřeny. JRE porovnání: 323 identických souborů.
Poslední úspěšné ukazatele se změnily až po všech STANDARD gates; r3 je dále
v neměnném tagu i refs/archive/custom. Žádné změny na GitHubu nebyly provedeny.

## Rizika a ruční ověření

STANDARD neobsahuje GUI/instalační kvalifikaci. Seskupený obchod patří do
období podle svého prvního zahájení, ne podle jednotlivých nákupů. Pro analýzu
nákupů v období použít jednotlivé FIFO loty a základní měnu. Otevřené obchody
se neoceňují automaticky k historickému konci období. Dashboard drill-down
zachovává explicitně vybraný soubor obchodů a period filtr obchází.
Nový tooltip má EN/CS, ostatní jazyky anglický fallback.

1. Rozbalit ZIP do nového adresáře; otevřít pouze testovací kopii portfolia.
2. Ve Výkonu zvolit období, přejít na Obchody a ověřit stejné období.
3. Ověřit obchod zahájený uvnitř a ukončený mimo období a opačný případ;
   zahrnut má být pouze první. Změnit období a ověřit obnovu tabulky.
4. Zopakovat s konkrétním portfoliem a filtry otevřených/uzavřených obchodů.
5. Porovnat součty s vybranými řádky, zapnout/vypnout horní a spodní součet;
   v režimu měny cenného papíru ověřit oddělené měny a prázdné období.
