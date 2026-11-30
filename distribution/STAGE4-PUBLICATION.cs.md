# PP – zveřejnění výsledků čtvrté etapy

Datum: 30. 11. 2026. Výsledek: **všech devět schválených referencí bylo
zveřejněno jedním úspěšným atomickým pushem a jejich vzdálená SHA ověřena**.
Cíl: https://github.com/kibkib/portfolio.git (origin). Žádný push do upstreamu.

## Schválení a vstupy

Uživatel výslovně schválil sedm větví a dva nové tagy, včetně přepsání pouze
generované custom pomocí explicitního force-with-lease. Očekávaný starý custom:
`adc0e076c94b0bef7547b03486a3f1596cf0f669`; nový kvalifikovaný custom:
`1145dddde2cbe80d7527b96be440fd6a261cf3f0`. Očekávané SHA se neměnilo.

Piny byly načteny ze stage4-completion.json, ověřeny proti lokálním objektům
i peeled commitům anotovaných tagů a proti úspěšné kvalifikaci STAGE4.
Znovu byly ověřeny SHA-256 obou r3 instalačních artefaktů. Publikace kód
neměnila; kvalifikační testy nebyly znovu sestavovány (5 610 případů,
0 failures/errors, 1 upstream skip; 39 izolovaných instalačních/runtime kontrol).

## Kontroly a přesný postup

1. Ověřeno push URL origin a přesná shoda všech devíti lokálních refs s piny.
2. Celý ls-remote snapshot odpovídal stavu z kvalifikace. custom měl přesně
   schválené staré SHA a toto SHA bylo zachováno v neměnném vzdáleném tagu r1.
3. Aktualizace obou existujících feature větví byly ověřeny jako fast-forward.
   Oba publikované tagy dosud na originu neexistovaly.
4. Stávající audit.py prověřil všech **23 nově dosažitelných commitů**, každý
   jako zdrojový snapshot i diff vůči rodiči. Bez nálezů cache, instalačních
   balíčků, tokenů, soukromých klíčů či uživatelských portfolií. Žádné změny
   .github/workflows nebyly součástí nových commitů.
5. Prošel dry-run s --atomic, explicitními SHA refspecy a lease pouze pro custom.
6. Před skutečným pushem byly znovu ověřeny lokální refs a celý vzdálený snapshot.
   Proveden přesně stejný příkaz bez --dry-run. Server atomic podpořil;
   nebyl použit žádný neatomický fallback.
7. Následný ls-remote potvrdil všech devět objektů, peeled commity obou tagů,
   zachování všech ostatních refs a nepřítomnost dalších neplánovaných refs.

Příkazy byly spuštěny z C:/Codex/PortfolioPerformance/portfolio. Vypnutí
push.followTags zajišťuje, že se přenášejí pouze výslovně uvedené refs.

### Dry-run – návratový kód 0

```text
git -c push.followTags=false push --atomic --dry-run --force-with-lease=refs/heads/custom:adc0e076c94b0bef7547b03486a3f1596cf0f669 origin c258de1e6ea91054d775d4132db7c4dc5ce97955:refs/heads/feature/distribution-infrastructure 1511c93f1e75211d39c137a47b18f8189696fbc6:refs/heads/feature/custom-distribution f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b:refs/heads/feature/security-performance-info-period fee71a8f1e62aacfcfa6e07e17976ecb15343044:refs/heads/feature/calculation-items-labels 1145dddde2cbe80d7527b96be440fd6a261cf3f0:refs/heads/custom be972184887f29e44e2bc9b5a6c035b697498ece:refs/tags/kibkib-v0.90.0-r2 bc1bb2c3f37c276ce6ba1b37e1739f5f9d3428d2:refs/tags/kibkib-v0.90.0-r3 d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0:refs/heads/upstream-pr/security-performance-info-period 5f569801431146616ab04fa0ae5c7a71e8e45354:refs/heads/upstream-pr/calculation-items-labels
```

### Skutečný atomický push – návratový kód 0

```text
git -c push.followTags=false push --atomic --force-with-lease=refs/heads/custom:adc0e076c94b0bef7547b03486a3f1596cf0f669 origin c258de1e6ea91054d775d4132db7c4dc5ce97955:refs/heads/feature/distribution-infrastructure 1511c93f1e75211d39c137a47b18f8189696fbc6:refs/heads/feature/custom-distribution f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b:refs/heads/feature/security-performance-info-period fee71a8f1e62aacfcfa6e07e17976ecb15343044:refs/heads/feature/calculation-items-labels 1145dddde2cbe80d7527b96be440fd6a261cf3f0:refs/heads/custom be972184887f29e44e2bc9b5a6c035b697498ece:refs/tags/kibkib-v0.90.0-r2 bc1bb2c3f37c276ce6ba1b37e1739f5f9d3428d2:refs/tags/kibkib-v0.90.0-r3 d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0:refs/heads/upstream-pr/security-performance-info-period 5f569801431146616ab04fa0ae5c7a71e8e45354:refs/heads/upstream-pr/calculation-items-labels
```

Git označil aktualizaci custom jako „forced update“, protože r3 přestavuje
integrační historii. Tato operace byla chráněna výše uvedeným explicitním
lease a zahrnuta do atomické transakce. Prosté --force ani +refspec použity nebyly.

## Ověřené vzdálené reference

| Reference | Objekt SHA | Commit SHA |
|---|---|---|
| refs/heads/feature/distribution-infrastructure | `c258de1e6ea91054d775d4132db7c4dc5ce97955` | `c258de1e6ea91054d775d4132db7c4dc5ce97955` |
| refs/heads/feature/custom-distribution | `1511c93f1e75211d39c137a47b18f8189696fbc6` | `1511c93f1e75211d39c137a47b18f8189696fbc6` |
| refs/heads/feature/security-performance-info-period | `f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b` | `f3833f15447dd0b8ad5434a1c3c48efafa8aaf8b` |
| refs/heads/feature/calculation-items-labels | `fee71a8f1e62aacfcfa6e07e17976ecb15343044` | `fee71a8f1e62aacfcfa6e07e17976ecb15343044` |
| refs/heads/custom | `1145dddde2cbe80d7527b96be440fd6a261cf3f0` | `1145dddde2cbe80d7527b96be440fd6a261cf3f0` |
| refs/tags/kibkib-v0.90.0-r2 | `be972184887f29e44e2bc9b5a6c035b697498ece` | `d146caaeca56f0ab16d1d377a4b0221fd400ee2c` |
| refs/tags/kibkib-v0.90.0-r3 | `bc1bb2c3f37c276ce6ba1b37e1739f5f9d3428d2` | `1145dddde2cbe80d7527b96be440fd6a261cf3f0` |
| refs/heads/upstream-pr/security-performance-info-period | `d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0` | `d3584f9aacb13c6a6e50357c0d4f9f1fcddf45f0` |
| refs/heads/upstream-pr/calculation-items-labels | `5f569801431146616ab04fa0ae5c7a71e8e45354` | `5f569801431146616ab04fa0ae5c7a71e8e45354` |

Zachované chráněné reference:

| Reference | Nezměněné SHA |
|---|---|
| refs/heads/master | `024294dd4a7f58aa6b9417126a3f56cb1cc622ab` |
| refs/heads/upstream-baseline | `789cbb149c2d891d9c353dbac467a15f91e5890b` |
| refs/tags/kibkib-v0.90.0-r1 | `dabae800fcffeddc103ce8b3b23c71daf9ca902d` |
| refs/tags/kibkib-v0.90.0-r1^{} | `adc0e076c94b0bef7547b03486a3f1596cf0f669` |

## Lokální důkazy a omezení

C:/Codex/PortfolioPerformance/distribution-work/stage4-publication/ obsahuje
plan.json (piny, původní snapshot a přesný argv), audit.json, dry-run.json,
dry-run.log, push.log a result.json (ověřený nový snapshot). Tyto pracovní
záznamy nejsou commitovány do zdrojového repozitáře.

Nevznikly PR, GitHub Releases ani uploady instalačních balíčků. Nebyly zapnuty
Actions, vlastní updater ani měněna GitHub pravidla nebo oprávnění. Nebyl
použit push --all, --mirror, obyčejný force ani přepsán existující tag.

Tato zpráva a povýšení CUSTOM-PUBLICATION.cs.md na ručně schvalovaný standard
vznikly až po publikaci. Zůstávají v samostatném lokálním dokumentačním commitu;
schválená publikovaná infrastrukturní větev končí přesně na
`c258de1e6ea91054d775d4132db7c4dc5ce97955`. Nový dokumentační commit se bez
dalšího schválení nepublikuje. Historické kvalifikační záznamy se nepřepisují.

## Standard pro další verze

Používat existující CUSTOM-PUBLICATION.cs.md a integrační infrastrukturu.
Každá další publikace vyžaduje nové ruční schválení konkrétních refs a SHA,
nový neměnný plán, úplný audit, kontrolu aktuálního originu, dry-run a ověření
po push. Explicitní lease je povolen jen pro custom s konkrétním schváleným
starým SHA. Změna vzdáleného stavu znamená zastavení, nikoli přepsání lease.
Vydané tagy a artefakty zůstávají neměnné; publikování není automatizované.
