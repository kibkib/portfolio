# Funkční patch calculation-items-labels

Vstup: uživatelem předaný `pp-calculation-items.patch`; přesný SHA-256 a piny
commitu jsou v `patches.yml`. Samostatná feature větev vychází z čistého
PP 0.90.0 a neobsahuje první patch ani distribuční úpravy.

Produkční změna je omezena na CalculationLineItemPane, UI Messages a anglický
a český UI bundle. CalculationLineItem.java zůstává beze změny: existující
typy ValuationAtStart/ValuationAtEnd se rozlišují pouze v UI label provideru.
Původní SecurityTabTransactions i core LabelQuotation zůstávají zachované.
Jediným produkčním uživatelem CalculationLineItemPane je SecuritiesPerformanceView;
ostatní panely transakcí nadále používají původní klíč.

Šest testů CalculationItemsLabelTest ověřuje skutečný produkční label provider,
odlišení ocenění, původní hodnoty/datum/pořadí/identity objektů, popisky běžných
transakcí a dividend, původní názvy ostatních panelů, přesné EN/CS překlady a
použitelný anglický fallback ostatních podporovaných jazyků.

GUI: Výkon → Cenné papíry, vybrat Alpha na syntetických datech, otevřít
Podklady výpočtu / Calculation Items, změnit 2023 → 2024 bez změny výběru.
Zkontrolovat Počáteční ocenění / Initial Valuation a Konečné ocenění /
Final Valuation, transakci z března 2024 a zachování finančních součtů.
V Přehledu aktiv musí původní Transakce / Transactions zůstat zachované.
Opakovat EN a CS. Prvních devět period-refresh testů musí projít nezměněných.

CONTRIBUTING.md upstreamu doporučuje POEditor a překlady všech jazyků.
Build sám úplnost těchto klíčů nevyžaduje; ostatní jazyky používají stávající
fallback. Před samostatným upstream PR je nutné doplnit překlady dle oficiálního
postupu nebo dohodnout rozsah s maintainery. Nové překlady nejsou generovány
ani odesílány externí službě. Výsledky a přesné SHA: STAGE4.cs.md.
