# PP – šestá etapa (STANDARD)

R5 přidává samostatný patch last-purchase-columns: datum posledního skutečného
BUY, kurz bez daní/poplatků v měně cenného papíru a procentní změnu kurzu.
Tři výchozím stavem skryté sloupce sdílejí podmenu Poslední nákup ve Výkazu
majetku, Výkon → Cenné papíry a Všech cenných papírech. Účty cenných papírů
se nemění. Všechny tři předchozí patche i jejich testy zůstaly zachované.
Uživatel již ručně ověřil r4 a potvrdil správnou funkci patche Obchody.

Finální dodaný patch se aplikoval na 0.90.0 přímo. Oficiální formátovač PP
srovnal nové klíče ve třech properties souborech, protože původní pořadí
neprošlo kanonickou kontrolou. Texty, produkční logika, optimalizace a čtyři
dodané testy zůstaly stejné; přidáno bylo šest dalších regresí.
Integrace s předchozími patchi proběhla bez konfliktů.
Feature commit: `1605909f55de14d27523c5b7d607410fe37e7f8b`.
Dokumentace: [last-purchase-columns.md](patches/last-purchase-columns.md).
README byl automaticky přegenerován ze čtyř aktivních patchů v patches.yml;
CHANGELOG r5 a sjednocená anglická dokumentace jsou součástí kandidáta.

## Ověření a výsledek

- Čtyři dodané a šest doplněných cílených testů prošlo samostatně i v plné sadě.
  Kontrolují více nákupů, čas v jednom dni, prodeje/dodávky, skutečné převody,
  datum ocenění a nákup před vykazovaným obdobím, měnu a zaznamenaný FX kurz,
  vyloučení poplatků, vážený portfoliový filtr, skutečný split 2:1, chybějící
  či neplatný nákup/kurz a cache. První běh doplněných testů odhalil pouze
  chyby testovacích dat (referenční účty a použití Client API); byly opraveny.
- Test 1 000 cenných papírů / 30 000 transakcí: žádný průchod při vytvoření
  snapshotu a registraci skrytých sloupců, jediný průchod historie při opakovaném
  dotazování všech papírů. Dodaný test navíc ověřuje odloženou konverzi,
  cache cen i záporných výsledků a obnovení cache při novém snapshotu.
  Čas velkého testu v plné sadě: 0.248 s (orientační; bez časového limitu).
- Úplný clean verify -Ppackage-distro --offline: **BUILD SUCCESS**, 06:24 min.
  **5 626 případů, 0 failures/errors, 1 původní upstream skip**.
  Core 4 890, REST 354, UI 380, build tools 2. Bez skipTests/local-dev.
- Core Git tree, 964 core .class souborů a zápis settings jsou stejné jako v r4.
  Přibalený JRE Zulu 21.0.5+11-LTS: 323 identických souborů.
  Všech 11 předchozích funkčních artefaktů i starší tagy jsou zachované.
- Žádný Sandbox, interaktivní GUI, instalátor ani samostatný upstream master.
  Žádné změny na GitHubu. Kvalifikační režim zůstává STANDARD.

Kandidát/custom: `1f31a3772245226b3f93573864ec52e9981072f3`.
Lokální anotovaný tag: `kibkib-v0.90.0-r5` (object `167db72fe3efe8b15517590a8395fccf1719c3f7`).
Qualification controller: `1cbfcc1aa3d2fb5f9ddd92edb368cdc969852d54`.

ZIP: [PortfolioPerformanceCustom-kibkib-v0.90.0-r5-win32-x86_64.zip](C:/Codex/PortfolioPerformance/build-results/1f31a3772245-328fd138e87d4a77845a5b5df5fc6fbb/PortfolioPerformanceCustom-kibkib-v0.90.0-r5-win32-x86_64.zip).
SHA-256: `abf5f8f6e7760ece1e337d2bb570cee60f57370441c106185f1cc951748d91c1` (116070852 bytů).
Výsledky/logy: `C:/Codex/PortfolioPerformance/build-results/1f31a3772245-328fd138e87d4a77845a5b5df5fc6fbb`.
Integrační záznam: `C:/Codex/PortfolioPerformance/integrations/63466b85e0aa4fdfa0c8ae9c341d6233/integration.json`.

## Omezení a ruční ověření

Jde o změnu kurzu od posledního BUY, nikoli výnos, nákladovou bázi ani zisk.
Převod do vybraného portfolia nepřebírá historii nákupů odesílatele. Nákup
může předcházet vykazovanému období nebo již být prodaný. Shodné timestampy
ponechají první nalezený nákup. Splity vycházejí z úprav transakcí/kurzů v PP;
neudělají se znovu jen podle události splitu. Platí původní pravidla výběru
kurzu PP a dostupnost FX dat. EN/CS/DE mají nové popisky, ostatní jazyky fallback.
Interaktivní vzhled a chování nebyly v režimu STANDARD ověřeny.

1. Zavřít starší Custom, rozbalit ZIP do nového adresáře, spustit aplikaci,
   ověřit r5 v About a otevřít pouze testovací kopii portfolia.
2. Ve všech třech požadovaných přehledech zapnout sloupce z Poslední nákup;
   v Účtech cenných papírů ověřit jejich nepřítomnost.
3. Porovnat poslední BUY s více nákupy, pozdějším prodejem/dodávkou/převodem;
   změnit portfoliový filtr a vykazované období/datum ocenění.
4. Ověřit měnu, kurz bez poplatků, split-adjustovaná data a prázdnou změnu
   při chybějícím kurzu nebo nákupu. Po změně dat provést běžný refresh.
5. Ve větším portfoliu porovnat odezvu s vypnutými a zapnutými sloupci.
