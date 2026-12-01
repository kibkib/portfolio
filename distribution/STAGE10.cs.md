# PP – STAGE10: obnovení popisku widgetu

## Integrace

- Lokální r8 (`kibkib-v0.90.0-r8`), PP 0.90.0. Použit beze změn nezávislý commit
  `7e6bc22bc0b26a071d7f77d01f485d88bdf4eadc` ve větvi
  `feature/widget-reset-label`; dodaný patch je bajtově shodný s jeho format-patch.
  SHA-256 patche: `8e6a0fa517c67f55e16cbdb1c5c0f3cf019489998d570da3de501d1839ae9ce7`.
- Všech šest předchozích položek registru včetně pinů a českých překladů zachováno.
  Nový patch má pořadí 70, bez závislosti na distribučních úpravách.
  S importem češtiny se slučuje čistě, nový konflikt nevznikl. Původní přesně
  připnuté řešení konfliktu importu češtiny zůstává jediným použitým řešením.
- Prověřeny oba implementované hooky onWidgetConfigEdited: WidgetDelegate
  sestavuje název s primární řadou, RatioWidget s oběma řadami. Nemění konfiguraci
  ani finanční výpočty. Explicitní akce obnoví aktuální lokalizovaný popisek,
  zavolá update a uloží změnu standardním setLabel/Client.touch. Prázdná primární
  řada bezpečně použije název typu. XML, settings ani datový model se nemění.
- Žádná další část PR #6425, migrace, automatické přejmenování ani nový klíč
  konfigurace. Anglický dodaný dokument zachován, aktualizován stav integrace;
  README vygenerován z patches.yml, CHANGELOG obsahuje r8.
- Kontrola českého importu rozšířena na vlastní klíče všech aktivních patchů,
  včetně těch následujících po importu; bez změny překladů nebo feature commitů.

## Testy a artefakt

- Sedm dodaných WidgetResetLabelTest regresí samostatně: 7/7, bez chyb a skipů.
  Všech sedm prošlo znovu v integrovaném úplném sestavení.
- Úplné Maven `clean verify -Ppackage-distro --offline`: **BUILD SUCCESS**,
  **5 648 případů, 0 failures, 0 errors, 1 původní upstream skip**.
  Zachovány regrese všech předchozích patchů, včetně devíti prvního patche.
- Infrastruktura: 9 testů balíčků/publikování, 2 dokumentace, 5 režimů a 4 ochrany
  konfliktů prošly. Audit zdrojů bez nálezu. Ověření češtiny prošlo: 19 kontextů,
  759 původních změn a všech 11 vlastních českých klíčů včetně MenuResetLabel.
- STANDARD, jediný vybraný distribuční artefakt je Windows x64 ZIP. Bez EXE,
  dodatečného Linux balení, Sandboxu nebo interaktivního GUI. Maven/Tycho používá
  stávající produktový reactor; neaktivoval se přepínač linux-archive ani NSIS.
- Přibalený JRE Zulu 21.0.5+11 zachován: všech 323 runtime souborů shodných s r7.
  Dosavadní tagy a artefakty zachovány; r7 ZIP i balíčky STAGE9 ověřeny SHA-256.

Kvalifikovaný commit/custom: `a49d9fb7e9b7c75067b4528dccae48cb37390514`.
Controller sestavení: `ba836ff282b40e6b93ab945095664fa03ab95b45`.
ZIP: [PortfolioPerformanceCustom-kibkib-v0.90.0-r8-win32-x86_64.zip](C:/Codex/PortfolioPerformance/build-results/a49d9fb7e9b7-4231ba18a70e446e95a432a0ef7f1bfa/PortfolioPerformanceCustom-kibkib-v0.90.0-r8-win32-x86_64.zip).
SHA-256: `c390e4f4bcf87bfdda8fe54fb4047f76958bf95b86d7a84aee6c96b8f0c220c1` (116073993 bytů).
Sestavení: `C:/Codex/PortfolioPerformance/build-results/a49d9fb7e9b7-4231ba18a70e446e95a432a0ef7f1bfa/result.json`.
Integrace: `C:/Codex/PortfolioPerformance/integrations/2658f975a3e549fb9e13c7a3c8fddd1d/integration.json`.
[Podrobný popis patche](patches/widget-reset-label.md).

## Omezení a ruční ověření

Původní vlastní nadpis šablony nelze rekonstruovat bez dodatečných metadat;
nadpisový/popisový widget se obnoví na lokalizovaný výchozí název typu. Obnovení
je pouze ruční; další změna jazyka vyžaduje nové použití akce. Ostatní jazyky
používají anglický fallback menu. Interaktivní vzhled nebyl v této etapě ověřen.

Rozbalit ZIP do nového adresáře, ověřit r8 v About a pracovat jen s testovací kopií
portfolia. U starého přejmenovaného widgetu zvolit Obnovit původní popisek; ověřit
okamžitou změnu, běžný widget s řadou i poměrový widget s oběma řadami a nadpis.
Uložit, restartovat, ověřit zachování popisku. Vyzkoušet češtinu i angličtinu,
původní Upravit popisek a dosavadní funkce patchů.

## Publikování

Žádné změny na GitHubu, Actions ani updateru. Původní plán r7 zůstává historicky
beze změny, ale je **odvolán** souborem publication-plan.json.revoked.json vedle
plánu v build-results/releases/kibkib-v0.90.0-r7-stage9/. Existující publisher nově
odmítá takto odvolaný plán ještě před síťovým přístupem; ověřeno regresí i přímo
nad tímto plánem. Po ručním potvrzení r8 připravit ostatní balíčky a nový přesný
schvalovaný plán pomocí infrastruktury STAGE9. Žádný nový publikační plán nevznikl.
