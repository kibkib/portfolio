# PP – STAGE17: ruční sestavování na GitHub Actions

## Návrh

Upstream `.github/workflows/main.yml` sestavuje PP přes Maven na Ubuntu při
událostech push na master a pull request. Custom používá samostatné ruční
workflow, jehož autoritativní kopie je ve větvi `feature/custom-distribution`.
Integrátor ji přebírá do `custom`, společně s anglickým návodem a skriptem
pro Linux smoke test. Adaptér a seznam ověřených zdrojů jsou ve
`feature/distribution-infrastructure`. Workflow připíná commit adaptéru.

Windows job zkontroluje SHA commitu, Git strom a objekt anotovaného tagu.
Použije existující `bootstrap_tools.py`, `build.py`, Maven/Tycho a kontrolu
českých překladů v režimech STANDARD a FULL. V režimu FULL vzniknou všechny
tři balíčky jedním během Maven. Výběr platformy určí nahranou podmnožinu.
Obsah zahrnuje přibalené JRE, SHA256SUMS.txt a záznam testů a sestavení.
Při volbě Linux nebo all ověří Ubuntu kontrolní součet a zkusí spustit
hotový GTK produkt pod Xvfb. Kontroluje přibalenou Javu, titulek s označením
revize a vznik zámku očekávaného workspace. Ubuntu znovu nekompiluje PP.

## První ruční spuštění po schválení

Na GitHubu otevřít **Actions → Custom distribution build → Run workflow**.
Vybrat větev `custom`, zadat `kibkib-v0.90.0-r11` nebo
`19cd60df3b3216b5cb02332ef4b958068c0610db`, platformu **all** a **FULL**.
QUICK a STANDARD vyžadují platformu **windows**. QUICK spustí zvolené
regrese a volitelně připraví vývojový ZIP, STANDARD spustí úplnou Maven sadu
a připraví ZIP. Zpočátku seznam schválených vstupů obsahuje právě r11.

## Prostředky a omezení

- Standardní hostované runnery jsou ve veřejném repozitáři bez poplatku za
  výpočet. GitHub uvádí 4 vCPU, 16 GB RAM, 14 GB SSD a nejvýše šest hodin na
  job. Workflow omezuje Windows na 90 minut a Ubuntu na 12 minut. Artifacts
  mají dobu uložení sedm dní, diagnostika a smoke evidence tři dny.
  [Runnery](https://docs.github.com/en/actions/reference/runners/github-hosted-runners)
  · [Limity](https://docs.github.com/en/actions/reference/limits).
- Lokální r11 má celkem přibližně 348 MB v balíčcích a 1,28 GB Maven cache.
  GitHub Free uvádí 500 MB úložiště artefaktů sdíleného s Packages a 10 GB
  cache na repozitář. Při více uchovávaných bězích se spotřeba sčítá.
  Skutečný tarif a účetní spotřeba vlastníka nebyly ověřeny.
  [Účtování](https://docs.github.com/en/billing/concepts/product-billing/github-actions).
- Cache obsahuje jen Maven závislosti a archivy připnutých nástrojů.
  Klíč zahrnuje zdroj, režim, platformu runneru a hash toolchainu. Archiv
  každého nástroje se kontroluje i při zásahu cache. Lokální a hostované
  balíčky se mohou lišit kvůli revizím obrazů runnerů, online Maven/p2
  závislostem a metadatům archivu.
- Upstream sestavuje na Linuxu, ale náš stávající runner používá Windows JDK
  a NSIS. Nativní kompilace distribučního produktu na Linuxu zůstává
  neověřená. Hosted FULL není kvalifikací pro vydání. Windows Sandbox,
  souběžné používání a kontrola instalace a odinstalace zůstávají v lokálním
  postupu. Existující ochrana publikace Release zůstává aktivní a před
  budoucím vydáním vyžaduje kontrolu stavu workflow.

## Lokální kontroly

Prošly actionlint 1.7.12, syntaktická kontrola Bash a ověření skutečného
zdroje r11 přes tag i přesné SHA. Všech 26 cílených testů prošlo. Pokrývají výběr režimu a
artefaktů, ochranu proti změně tagu, přesný Git blob workflow a zákaz
použití hosted výsledků jako kvalifikace pro Release. Maven, Windows
Sandbox ani Linux runtime v této etapě lokálně nespuštěny.

## Publikační plán

Lokální `distribution-work/stage17-publication-plan.json` uvádí přesné SHA
tří aktualizovaných větví, všechny očekávané
chráněné reference a stávající Release r11. Po schválení se vypne
zděděné upstream workflow `.github/workflows/main.yml` (ID 440794260),
které bylo zjištěno jako aktivní. Poté se po kontrole stavu atomicky
zveřejní obě autoritativní větve a generovaná `custom` s explicitním
lease jen pro `custom`. První ruční běh bude výhradně z přesného tagu
r11. Master, upstream-baseline, historické tagy a Release r11 se nemění.
