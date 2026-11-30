# trades-shared-period

Samostatný patch nad baseline 0.90.0. Dodaná implementace byla přizpůsobena
pouze prázdným kontextovým řádkům; proud filtrování byl beze změny logiky
vytažen do package-private metody pro cílené automatické regrese.

ReportingPeriodDropDown používá stávající PortfolioPart.getSelectedPeriod,
tedy stejné období jako ostatní reporty sekce Výkon. Nejprve se shromáždí
kompletní obchody filtrovaného portfolia, teprve poté se vybírají podle
Trade.getStart(). FIFO/MA párování a transakční historie nejsou kráceny.
Stávající open/closed, zisk/ztráta a textové filtry zůstávají zachované.
Dashboard drill-down ponechává explicitně vybrané obchody bez dalšího period filtru.

Součty se vytvářejí až z filtrovaných obchodů; bez taxonomie odděleně podle
měny vstupní hodnoty. TradeTotals pouze zpřístupňuje stávající výpočet přes
nový konstruktor. Tabulka skrývá procentní součet při nulovém základu.
Datový model, XML/settings serializace ani vzorce Trade/TradeCategory se nemění.

Šest TradesReportingPeriodTest případů: hranice intervalu (start,end], start
versus end, otevřené/uzavřené a ziskové/ztrátové, bypass drill-down, součty
vybraného období, zachování identity řádků, oddělení měn, prázdný výběr a
skrývání součtových řádků. Kompletní Maven sada navíc zachovává existující
testy párování obchodů a obou předchozích funkčních patchů.

Riziko interpretace: seskupené obchody se zahrnou podle prvního zahájení,
nikoli podle každého nákupního lotu ani data uzavření. Pro analýzu nákupů
ve zvoleném období používat jednotlivé FIFO loty a základní měnu portfolia.
Nejde o ocenění otevřených obchodů k historickému konci období. Nový tooltip
je EN/CS, ostatní jazyky mají standardní anglický fallback.
