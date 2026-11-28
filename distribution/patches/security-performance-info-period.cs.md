# Připravený funkční patch: security-performance-info-period

Stav: čeká na samostatně předaný patch. Implementace nebyla vytvořena.
Větev `feature/security-performance-info-period` začíná na čisté baseline 0.90.0;
neobsahuje branding ani infrastrukturu. Po obdržení patche evidovat úplné
base/tip/commit SHA v `patches.yml`, provést review a teprve potom zapnout enabled.

Ověřit Výkon → Cenné papíry: vybrat cenný papír a spodní informační panel,
změnit vykazované období bez změny výběru. Panel musí přepočítat údaje pro nové
období. Porovnat s přepnutím na jiný papír a zpět. Opakovat pro přednastavené
i vlastní období, prázdný výběr, více výběrů a období bez transakcí.

Po obdržení kódu doplnit cílený regresní test skutečné příčiny chyby. Spustit
plné automatické testy samostatné feature větve a potom stávající integrační
gates s distribuční vrstvou. Nezávislý upstream PR vznikne z
`upstream-pr/security-performance-info-period`, nikoli z custom.
