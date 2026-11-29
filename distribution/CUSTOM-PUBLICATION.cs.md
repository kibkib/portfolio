# Bezpečné zveřejňování generované větve custom – návrh

Tento dokument nic nepublikuje. Není součástí automatických gates ani Actions.
Vyžaduje samostatné schválení konkrétního publikačního plánu.

Větve feature/* obsahují původní nezávislé patche. custom je výsledek
deterministické integrace přesných pinů a může při přestavění změnit historii.
Každé kvalifikované vydání má neměnný anotovaný tag, manifest a kontrolní součty
artefaktů. Publikované tagy se nikdy neposouvají ani nemažou. Historie custom
nenahrazuje archiv vydání.

Před schválením publikace:

1. Všechny gates prošly; kandidát, tree, registry a artefakty odpovídají.
2. Znovu se provede audit veškerého nově publikovaného obsahu a ls-remote.
3. Předchozí vzdálený custom SHA musí být dosažitelný z ověřeného neměnného
   vzdáleného release tagu. Nové release tagy musí odpovídat schválenému plánu.
4. Plán obsahuje přesné staré SHA custom, nové SHA a objekty všech nových tagů.
5. Dry-run a skutečný push použijí totožné explicitní refspecy a explicitní lease.

Pouze pro tuto generovanou větev dává smysl řízené
`--force-with-lease=refs/heads/custom:<schválené-předchozí-SHA>`.
Nepoužívat prosté --force, +refspec, lease odvozené z tracking větve ani
automatické opakování s čerstvým SHA po zamítnutí. Zamítnutí znamená zastavení
a nové posouzení změny vzdáleného stavu. Žádná jiná větev se tímto způsobem
nepřepisuje.

Při podpoře serverem se nové tagy a custom zveřejní jedním atomickým push.
Příklad tvaru příkazu, NE příkaz ke spuštění v této etapě:

```text
git push --dry-run --atomic --force-with-lease=refs/heads/custom:<old-sha> origin <new-sha>:refs/heads/custom <tag-object>:refs/tags/<new-release>
```

Po schválení a úspěšném dry-run by následoval přesně tentýž příkaz bez
--dry-run a kontrola všech vzdálených SHA. Při nepodporovaném atomic se zastaví;
případný postup nejdříve tagy, poté custom vyžaduje nové výslovné schválení.
Rollback pouze přes další explicitní lease na kvalifikovaný commit dostupný
z vydaného neměnného tagu. Tagy ani instalační balíčky se nepřepisují.

Budoucí pravidla GitHub mají zakázat force/delete na master a vydaných tazích;
výjimka pro custom má být omezena na konkrétní schválený publikační subjekt.
Nyní se pravidla repozitáře ani oprávnění nemění. Aktuální stav origin/custom
je zaznamenán v lokálním stage4-before.json a v závěrečné kontrole STAGE4.

Podklady: [Git push – explicitní lease a atomic](https://git-scm.com/docs/git-push),
[GitHub rulesets](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-rulesets/available-rules-for-rulesets).
