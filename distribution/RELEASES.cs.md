# Ručně schvalované GitHub Releases

Tento postup rozšiřuje stávající build.py, integrátor a publikační standard
CUSTOM-PUBLICATION.cs.md. Nevytváří další build systém ani kvalifikační režim.
Veřejné vydání vyžaduje FULL včetně instalačních a runtime kontrol.
Vývojový QUICK ani společný STANDARD samy o sobě publikaci nekvalifikují.
Rozsah skutečných kontrol se vždy eviduje po platformách. Linux se statickou
kontrolou nesmí být označen jako runtime ani plně kvalifikovaný.

## Příprava balíčků bez nového Maven běhu

Existující Tycho package-distro již na Windows vytvoří také Linux GTK x86_64
s odpovídajícím Zulu JRE. Windows EXE sestaví stávající NSIS. Z ověřeného
zdrojového stromu a zachovaných produktů lze použít:

```powershell
python distribution/build.py --home <workspace> --source <qualified-worktree> `
  --distribution-manifest <original-patches.yml> --offline --mode FULL `
  --resume-maven <qualified-result.json> --installer --linux-archive `
  --defer-success --result-pointer <new-pointer.json>
```

Build runner kontroluje přesný commit/tree, manifest, toolchain, původní runner,
úplné úspěšné testy bez skipTests/local-dev, SHA-256 obou produktových archivů
a shodu rozbaleného Windows produktu s ověřeným ZIPem. Nový výstup má vlastní
UUID. Pro starší záznam bez ověřeného Linux hashe použijte čerstvý FULL běh.
Při chybějících či změněných podkladech je nutný nový standardní Maven běh.
Převzaté testy se nevydávají za nově provedené.

Windows materializace nezachová Unix execute bity v původním Tycho TARu.
linux_archive.py ověří ELF64 AMD64 launcher i JRE, Linux SWT, defaultní workspace,
release a zakázaný updater. V novém archivu nastaví 0755 pro adresáře, ELF a
shebang soubory a 0644 pro ostatní soubory; normalizuje metadata. Všechny obsahy
musí zůstat byteově stejné. Kontroluje cesty, odkazy, duplicity a spustitelnost.
To nevyžaduje změnu produktových zdrojů ani nový release tag. Pokud Linux
naopak vyžaduje změnu zdrojového produktu/launcheru, vzniká nové vydání.

Linux skutečně spustit v izolovaném desktopovém prostředí; postup je v anglickém
LINUX-VALIDATION.md distribuční větve a pomocném linux-smoke.sh infrastruktury.
Není-li prostředí dostupné, zapsat omezení do evidence, notes a plánu. Žádné
Flatpak/AppImage/DEB/RPM, instalace systémového Linuxu ani vlastní updater.

## Konkrétní publikační plán

releases.py prepare přijímá kvalifikovaný výsledek tří balíčků a samostatný
qualification JSON s přesným source_commit a windows/linux status/summary.
Vytvoří nové lokální vydávací adresáře obsahující tři binární balíčky,
SHA256SUMS.txt, anglické RELEASE-NOTES.md a publication-plan.json. Notes vycházejí
z CHANGELOG.md přímo kvalifikovaného commitu; doplňují skutečné testy a omezení.
Pouze nejnovější kvalifikovaný tag dostává Release a assets. Starší nepublikované
tagy lze zveřejnit pro historii, ale bez dodatečných GitHub Releases/assets.

```powershell
python distribution/releases.py prepare --repo <repo> `
  --build-result <three-package-result.json> --qualification <qualification.json> `
  --output <new-release-directory>
```

Příprava používá read-only GitHub/Git dotazy a audity. Zahrne všechny nepublikované
feature/*, upstream-pr/* a integration-resolution/* refs, změněnou infrastrukturu,
distribuční větev, custom a nové release tagy. Existující stejné refs se nevkládají
do push refspeců. Master a upstream-baseline jsou chráněné; tag se nikdy nepřepíše.
Řešení českého konfliktu musí mít zachovanou/publikovanou vlastní referenci,
protože jeho commit je přesně připnutý v patches.yml.

README v custom může následovat za neměnným tagem dokumentačním commitem, který
odkazuje na releases/latest. Žádný balíček se nesmí začít vydávat z tohoto jiného
commitu: binární zdroj zůstává přesně tagovaný kvalifikovaný commit.

## Schválení a zveřejnění

Uživatel schvaluje SHA-256 konkrétního plánu, jeho přesné refs a případný custom
lease i čtyři assets nejnovější verze. Pouhé vytvoření plánu není schválení.
Dry-run lze provést před schválením; --approval-sha256 zde slouží kontrole integrity.
Přepínač --execute se použije pouze po výslovném schválení uživatele.

```powershell
python distribution/releases.py publish --repo <repo> --plan <publication-plan.json> `
  --approval-sha256 <plan-sha256>
# Následující příkaz až po schválení stejného plánu:
python distribution/releases.py publish --repo <repo> --plan <publication-plan.json> `
  --approval-sha256 <approved-plan-sha256> --execute
```

Před zápisem se znovu ověří origin URL, lokální/vzdálené SHA, audity, assets,
notes, kvalifikace, stav Releases a workflow. Následuje atomický explicitní
dry-run a push. Výhradně custom smí použít force-with-lease s konkrétním původním
SHA. Pokud se stav liší, zastavit a neaktualizovat očekávaný SHA automaticky.
Workflow se neaktivují, master se neposouvá, pull requesty se nevytvářejí.

Po ověření vzdálených refs se vytvoří draft s --verify-tag, nahrají assets bez
clobber, zpětně stáhnou a ověří SHA-256. Teprve poté se draft zveřejní jako
latest. Git push a HTTP publikace nejsou jediná transakce: při selhání se ponechá
evidence a případný draft, nic se automaticky nemaže či nepřepisuje. Obnova nebo
dokončení částečné publikace vyžaduje nový konkrétní plán a schválení.

Podklady: [gh release create](https://cli.github.com/manual/gh_release_create),
[gh release upload](https://cli.github.com/manual/gh_release_upload),
[gh release download](https://cli.github.com/manual/gh_release_download).
