# Měna grafu cenného papíru

[English documentation](security-chart-currency.md)

**Typ:** Rozšíření. Poprvé zařazeno do PP Custom 0.90.0-r14, rozšířeno pro 0.91.0-r3.

## Použití

1. Vyber cenný papír a otevři kartu **Graf**.
2. V nabídce **Nastavení grafu** vyber **Měna grafu**. Hlavní měna může být libovolná podporovaná měna nebo vlastní měna CP. Nastavení grafu je nezávislé na měně Přehledu majetku.
3. Při výběru jednoho CP otevři **Měna grafu → Doplňkové měny**. Zaškrtni jednu nebo více měn, případně **Měna investičního nástroje**. Nastavení se ukládá do aktuálního souboru portfolia.
4. Zruš zaškrtnutí doplňkových měn pro návrat k jedné cenové křivce. Při výběru více CP se používá stávající porovnání jejich procentuálních změn v hlavní měně.

## Zobrazení a výpočty

Doplňkové křivky jsou normovány na první zobrazený kurz hlavní křivky. Pro hlavní kurz `M(t0)` a kurz v doplňkové měně `A(t)` platí `M(t0) × A(t) / A(t0)`. Při změně zobrazovaného období se počáteční hodnota přepočítá. Osa Y zůstává v hlavní měně, jednotlivé křivky mají odlišné barvy a odpovídající označení v legendě. Duplicitně zvolená měna se vykreslí jednou.

Tooltip zobrazuje skutečný kurz CP v každé měně a procentuální změnu od prvního zobrazeného bodu. U hlavní převedené křivky je k dispozici také skutečný kurz v původní měně CP. Cenové křivky používají stávající měnový převodník PP včetně uživatelských kurzů, složených měnových párů a posledního dostupného kurzu. Pokud chybí platný kurz nebo je počáteční hodnota nevhodná pro normalizaci, příslušná doplňková křivka se vynechá a graf zobrazí důvod.

Klouzavé průměry, Bollingerova pásma, MACD, značky nákupů, prodejů a dividend, pořizovací ceny FIFO a MA, cenové limity a čára posledního kurzu se vztahují k hlavní křivce. Doplňkové měny zobrazují pouze cenové křivky. Graf nijak nemění uložené kurzy, transakce ani výpočty používané v ostatních reportech.

## Screenshoty

![Amazon v hlavní měně USD, doplňková křivka EUR a otevřená volba doplňkových měn](../screenshots/chart-additional-currencies.png)

*Hlavní graf zůstává v USD. Doplňková křivka EUR je normalizována na stejnou počáteční hodnotu. Čára pořizovací ceny patří hlavní měně.*

## Ověření

Rozšíření bylo ručně ověřeno a schváleno v kandidátu **0.91.0-r3-dev22**. Cílená QUICK kvalifikace prošla 44/44 testy. Testy pokrývají výběr a uložení měn, normalizaci, skutečné hodnoty v tooltipu, změnu hlavní měny a období, nedostupný měnový kurz, zachování doplňků hlavní křivky a standardní porovnání více CP.

Autorem specifikace je kibkib, implementace vznikla s asistencí Codexu. Rozšíření je součástí stávajícího patche `security-chart-currency`.
