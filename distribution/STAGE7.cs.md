# PP – sedmá etapa (STANDARD)

R6 přidává nezávislý patch money-display-precision nad PP 0.90.0. V globálním
nastavení Formátování lze zvolit 0, 1 nebo 2 desetinná místa peněžních hodnot;
výchozí jsou 2. Všechny čtyři předchozí patche zůstaly zachované a integrace
proběhla bez konfliktů. Uživatel ručně potvrdil správnou funkčnost r5.

## Změny a odchylky

- Dodaný patch vyžadoval úpravu kontextu dvou souborů pro 0.90.0 a kanonické
  seřazení EN/CS properties. Preference se načítá v Preference2EnvAddon;
  PortfolioPart pouze obnovuje pohled. Funguje tak i start bez otevřeného souboru.
- Kontrola odhalila použití zaokrouhleného formátovače ve vstupu očekávaného
  zůstatku a v devíti vstupních místech FIRE widgetu. Zde se používá pevný
  AmountFullPrecision. Zachována je i přesnost validačních/importních hlášení
  a Money/MutableMoney textových diagnostik. Běžné transakční konvertory a
  inline editace používají původní pevný pattern a nadále zachovávají centy.
- Podle výslovného upřesnění uživatele odpovídají také exporty transakcí do CSV
  zobrazovaným hodnotám. CSV/VINIS exportéry zůstaly zdrojově beze změny a
  používají nový globální zobrazovací formát. Zaokrouhlené CSV neobsahuje
  desetinná místa, která z jeho textu byla vynechána; portfolio je zachovává.
- Akcie, procenta, měnové a burzovní kurzy včetně sloupců Poslední nákup mají
  původní přesnost. Finanční model, snapshot výpočty a zápis XML/settings se
  nezměnily. Jde pouze o preference, formátování a ochranu vstupních polí.

Feature commit: `437fc4656c208d175cf8c2a3158cf357d88e4fc9`.
[Anglická dokumentace](patches/money-display-precision.md) popisuje implementaci,
regrese a omezení. patches.yml obsahuje přesné piny a původ dodaného souboru;
README byl automaticky přegenerován pro pět patchů, CHANGELOG obsahuje r6.

## Ověření

- **15 nových cílených regresí prošlo** samostatně i v plné sadě: zaokrouhlování
  včetně záporných hodnot a nul, měny, české oddělovače, součty až po přesném
  sečtení, diskrétní režim, ostatní typy čísel, transakční konvertory a inline
  editace, opakovaný commit FIRE vstupu, preference/start/refresh a skutečné
  CSV exporty tabulky i transakcí. Příprava testů opravila mutabilitu seznamu
  pro CSV export a simulaci perzistence v Tycho bez instance location.
- Úplné `clean verify -Ppackage-distro --offline`: **BUILD SUCCESS**, 05:48 min.
  **5 641 případů, 0 failures/errors, 1 původní upstream skip**. Core 4 898,
  REST 354, UI 387, build tools 2. Bez skipTests/local-dev.
- Všech 31 dřívějších funkčních regresí včetně devíti prvního patche zůstalo
  obsahově shodných a prošlo. Zdrojový model/snapshot/ClientInput i pomocné
  třídy Poslední nákup se proti r5 nezměnily. Změny core bytecode jsou omezené
  na formátovače a odpovídající diagnostická volání.
- JRE Zulu 21.0.5+11-LTS: **323 souborů shodných s r5**. Všech 12 předchozích
  funkčních artefaktů ověřeno SHA-256; staré tagy, master, upstream-baseline
  i čtyři feature větve jsou zachované. Bez změn na GitHubu.
- STANDARD neprováděl Sandbox, interaktivní GUI, instalátor ani samostatnou
  kompilaci upstream masteru. Preference byla ověřena přes standardní PP store
  a Eclipse export/import na disk; skutečný restart aplikace je ruční krok.

Custom: `297f8d030def9ffafb4a7f699a3eb1727e9c4bcf`. Lokální anotovaný tag: `kibkib-v0.90.0-r6`
(object `7ded0f3108ee191abeac5698071e48bf1b8d4857`). Qualification controller: `4838a7aee4f899bb5a0ec5552fd9bd5fc3ce3797`.

ZIP: [PortfolioPerformanceCustom-kibkib-v0.90.0-r6-win32-x86_64.zip](C:/Codex/PortfolioPerformance/build-results/297f8d030def-5ff01b6413f94ed986518bf0eda757c3/PortfolioPerformanceCustom-kibkib-v0.90.0-r6-win32-x86_64.zip).
SHA-256: `bb71be2bc166efc40d42268a6135a9b6b808e72b993f7b825b8b4ed55f1bd237` (116073173 bytů).
Výsledky: `C:/Codex/PortfolioPerformance/build-results/297f8d030def-5ff01b6413f94ed986518bf0eda757c3/result.json`.
Integrace: `C:/Codex/PortfolioPerformance/integrations/ce98bfe8e6ef4a0f8016b4ffba0d8857/integration.json`.

## Omezení a ruční ověření

Explicitní zkrácené/rozšířené formáty PP mají vlastní pravidla. Součet
zobrazených zaokrouhlených řádků se může lišit od zaokrouhleného přesného
součtu. Malá záporná hodnota může zobrazit zápornou nulu. EN/CS mají nové
popisky, ostatní jazyky používají anglický fallback. Interaktivní vzhled a
skutečný restart nebyly v režimu STANDARD ověřeny.

1. Zavřít starší Custom, rozbalit ZIP do nového adresáře, ověřit r6 v About
   a otevřít pouze testovací kopii portfolia se stávajícím Custom workspace.
2. V Nastavení → Formátování přepnout 0/1/2 míst; ověřit kladné/záporné peníze,
   součty a různé měny ve Výkazu majetku, Výkonu a Obchodech. Akcie, procenta,
   kurzy a Poslední nákup musí zůstat stejné; ověřit i změnu období a filtrů.
3. Exportovat report i transakce do CSV a porovnat zobrazené hodnoty. Otevřít
   editaci transakce, očekávaného zůstatku a FIRE částky: vstupy musí ukazovat
   centy i při nastavení 0. Transakční editaci ukončit bez uložení změn.
4. Restartovat aplikaci se stejným workspace: nastavení přesnosti, nedávné
   soubory a ostatní nastavení musí zůstat zachované.
