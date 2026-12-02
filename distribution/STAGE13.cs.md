# PP – STAGE13: sjednocený popisek widgetu

Lokální `kibkib-v0.90.0-r10` obsahuje jedinou logickou položku `widget-reset-label`.
Registr zahrnuje tři navazující commity feature větve, zakončené commitem
`2da52c454fb6235789622272f155aff2475067c1`. Výchozí lokalizovaný název se zobrazuje v existujícím
řádku Označení v tooltipu a v první šedé položce menu. Reset je při přesné
shodě neaktivní. Uložený název se změní až po úpravě nebo obnovení.
README generuje jeden řádek pro celý patch. Anglická dokumentace a CHANGELOG
popisují výsledné chování.

Všech šest ostatních patchů a jejich piny jsou zachované. Integrátor použil
pouze již schválené řešení překryvu českého importu. Kontrola češtiny potvrdila
19 kontextů, 759 importovaných změn a 11 vlastních klíčů.

## STANDARD

- Úplné Maven sestavení a testy prošly. **5 654 případů**, 0 selhání,
  0 chyb a 1 původní přeskočený test. Součástí je všech **13 widgetových
  regresí**, bez přeskočení.
- Jediným výstupem je přenosný Windows x64 ZIP. Tycho vytvořilo interní
  pracovní archivy v target. Sandbox, EXE ani dodatečné Linux balení neproběhly.
- Historické tagy jsou zachované. Kontrolní součty ZIPů r8 a r9 a balíčků
  STAGE12 souhlasí. Publikační plán STAGE12 zůstává odvolaný. Nový plán
  ani změny na GitHubu nevznikly.

Commit custom: `f3a64759fd0ba64c519160925635f11ba6853389`.

[Windows x64 ZIP](C:/Codex/PortfolioPerformance/build-results/f3a64759fd0b-1d7f08050fad4e498bd97a69e49538f4/PortfolioPerformanceCustom-kibkib-v0.90.0-r10-win32-x86_64.zip) · [Výsledek sestavení](C:/Codex/PortfolioPerformance/build-results/f3a64759fd0b-1d7f08050fad4e498bd97a69e49538f4/result.json)

SHA-256: `0aa0b264e564f780672e2de64921e2faf482978b7ba805199113a718eb6618f2`.

Ruční ověření: přejmenujte widget v kopii portfolia, zkontrolujte výchozí
název v tooltipu i v první šedé položce menu a zvolte obnovení. Po znovuotevření
menu musí položka zůstat viditelná a zašedlá. U poměrového widgetu ověřte
obě datové řady a zachování ostatních údajů tooltipu.

## Linux

Uživatel potvrdil spuštění r9 na Ubuntu x64. Statická kontrola doložila
oddělené launchery, výchozí workspace, zámky a aplikační předvolby. Konfigurace
r10 obsahuje stejné cesty `@user.home/.PortfolioPerformanceCustom/workspace`
pro Custom a `@user.home/.PortfolioPerformance/workspace` pro originál.
Distribuční soubory se změnily pouze v identitě vydání. Souběžný běh na Ubuntu
ani nativní spuštění r10 nejsou ověřené.
[Kvalifikační dodatek k r9](C:/Codex/PortfolioPerformance/distribution-work/stage12-linux-addendum.json).
