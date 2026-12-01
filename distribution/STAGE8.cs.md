# PP – osmá etapa (STANDARD)

R7 aktualizuje češtinu z nejnovějšího dodaného POEditor exportu. Uživatel potvrdil
použití tohoto souboru; živé stažení vyžaduje API token a ID projektu, které zde
nejsou nastavené. Neproběhlo stažení ani ověření aktuálnosti přímo na POEditoru.

Zdroj: `Portfolio_Performance_Czech_po_update.json`.
SHA-256: `6867df83d10dae24aba16ab9d8f47ddea421fd13469f77b23634ab676a9659a9`.

## Rozsah a kontroly

- 2 684 jedinečných dvojic context + term ve všech **19** oficiálních kontextech.
  **759 změněných**, **1 925 shodných**, **0 přeskočených**,
  **0 nekompatibilních**. Seznam nekompatibilních překladů je prázdný.
  Všechny položky patří ke klíčům anglického základu PP 0.90.0.
- Použito mapování a výjimky translation-config.xml z 0.90.0, standardní
  technické escapování apostrofů podle oficiálního portfolio-releng a jeho
  ResourceBundle Editor formátování převzaté v build-tools PP. Texty nebyly
  jazykově upravovány ani ořezávány. Releng prověřen na commitu
  bfcb4d3a557a4f907dbab0785c602d36661bf94d; jeho plný downloader by měnil
  všechny jazyky, proto se neprováděl přímo nad zdrojovým stromem.
- Nativní Java Properties kontroluje duplicity a přesný round-trip diakritiky,
  mezer, víceřádkových textů, tabulátorů a apostrofů. Kontrola parametrů zahrnuje
  Formatter a MessageFormat/ChoiceFormat, včetně českých množných tvarů.
  Všech 93 menu položek zachovává počty značek klávesových zkratek; osm rozdílů
  ampersandů mimo menu jsou textové spojky/popisky. Opakovaná analýza po importu
  vrací **2 684 shodných položek a žádné změny**.
- Pět předchozích funkčních patchů a všech **10 vlastních českých klíčů**
  zůstalo zachovaných. Nezměnil se produkční Java kód, jiné jazyky ani formát dat.
- Předběžná integrace odhalila dva sousední konfliktní úseky v ui/messages_cs:
  GroupLabelLastPurchase vedle GroupLabelPerformance a LabelValuationAtStart/End
  vedle LabelValueInboundDelivery. Ručně zkontrolované řešení zachovává vlastní
  klíče a přebírá nové texty. Je připnuté vstupními/výstupním blob SHA i commitem
  v patches.yml; integrátor přijme pouze tyto přesné konflikty. Jiný konflikt
  zůstává zastavující chybou. Nezávislá feature větev obsahuje pouze české soubory.

Feature commit: `158428b3a03a9b477ba33628d1cfc46620cb1589`.
Řešení integrace: `9878903610b47a52978f6af47cf9522a27d3c30b`.
[Anglická dokumentace a opakovatelný postup](patches/czech-translation-update.md).
README byl přegenerován z registru; CHANGELOG a AGENTS zaznamenávají r7 a použití
aktuálního POEditor exportu pro budoucí aktualizace. Existující vydání se obnovují
z původních pinů a hashů, nikoliv z novějšího exportu.

## Změněné překladové soubory (17)

- `name.abuchen.portfolio.bootstrap/OSGI-INF/l10n/bundle_cs.properties`
- `name.abuchen.portfolio.bootstrap/src/name/abuchen/portfolio/bootstrap/messages_cs.properties`
- `name.abuchen.portfolio.rest/src/name/abuchen/portfolio/rest/messages_cs.properties`
- `name.abuchen.portfolio.ui/OSGI-INF/l10n/bundle_cs.properties`
- `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/messages_cs.properties`
- `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/parts/samplemessages_cs.properties`
- `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/views/labels_cs.properties`
- `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/views/settings/labels_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/messages_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/model/labels_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/kommer_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/regions-msci_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/regions_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/security-type_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/online/impl/exchange-labels_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/snapshot/labels_cs.properties`
- `name.abuchen.portfolio/src/name/abuchen/portfolio/util/holiday-names_cs.properties`

## Testy a sestavení

- **12 cílených regresí prošlo** (8 import/parser/formátování, 4 ochrana přesných
  konfliktů). Samostatná kontrola výsledné integrace prošla pro všech 19 kontextů,
  759 změn a zachování všech 10 vlastních klíčů.
- Úplné `clean verify -Ppackage-distro --offline`: **BUILD SUCCESS**, 05:19 min.
  **5 641 případů, 0 failures/errors, 1 původní upstream skip**; všechny dosavadní
  funkční regrese zachované. Bez vynechání Maven testů nebo režimu local-dev.
- Přenosný Windows x64 ZIP včetně původního JRE Zulu 21.0.5+11-LTS (323 souborů
  shodných s r6). R6 ověřena kontrolním součtem, všech 13 starších artefaktů
  ponecháno. Staré tagy, master, upstream-baseline i pět feature větví beze změny.
- Bez Sandboxu, interaktivního GUI, instalátoru a změn na GitHubu.

Custom: `9dfa4a960be824e22515365af31ece1b9e9cd701`. Lokální anotovaný tag: `kibkib-v0.90.0-r7`.
Qualification controller: `0fae7e51f5d6ab247d34567649175f29f5b14466`.

ZIP: [PortfolioPerformanceCustom-kibkib-v0.90.0-r7-win32-x86_64.zip](C:/Codex/PortfolioPerformance/build-results/9dfa4a960be8-0d8ba2fb0f2e48ec91a854fdc6de5652/PortfolioPerformanceCustom-kibkib-v0.90.0-r7-win32-x86_64.zip).
SHA-256: `f5f967aa89b8e223f13f754a1881ddab174f177fc377c1ddd2b6bdca1d7220e9` (116073882 bytů).
Výsledky: `C:/Codex/PortfolioPerformance/build-results/9dfa4a960be8-0d8ba2fb0f2e48ec91a854fdc6de5652/result.json`.
Integrace: `C:/Codex/PortfolioPerformance/integrations/0b5248064ded46fea211a77981bd8433/integration.json`.

Ruční ověření: rozbalit do nového adresáře, ověřit r7 v About a otevřít pouze
testovací kopii portfolia. V češtině projít menu, nastavení, přehledy, víceřádkové
nápovědy a parametrizované zprávy. Ověřit původní názvy našich vlastních sloupců,
Podklady výpočtu a ocenění a funkčnost všech pěti patchů. Vzhled ani skutečné
klávesové zkratky nebyly v režimu STANDARD interaktivně ověřovány.
