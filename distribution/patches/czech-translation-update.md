# Czech translation update

## Overview

**Type:** Localization

The Czech interface includes 759 updated translations from the POEditor contributors.

## Problem in original Portfolio Performance

The Czech text shipped with PP 0.90.0 predates the supplied export and contains older wording in menus, reports and other parts of the app.

## What this patch changes

Custom applies the updated Czech wording to existing keys while keeping the Czech labels added by its own patches.

## How to use

Select Czech under **Preferences → Language** and restart the application.

## Practical example

Open a sample portfolio in Czech and compare the wording in the reports, menus and example files you use regularly.

## Limitations and important notes

The update is for the Czech interface of PP 0.90.0. Other languages, stored portfolio data and calculations are unaffected.

## Version history

First included and last updated in [r7](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r7).

## Screenshots

A Czech interface capture is planned in the [screenshot guide](../screenshots/README.md).

## Technical details

Introduced in **kibkib-v0.90.0-r7**, based on official PP 0.90.0.
Source: **Portfolio_Performance_Czech_po_update.json** (2,684 entries,
19 contexts); SHA-256:
`6867df83d10dae24aba16ab9d8f47ddea421fd13469f77b23634ab676a9659a9`.
Translations originate in POEditor and were supplied by kibkib. Individual
translator identities are not included in this export. No upstream PR submitted.

## Source policy and official workflow

Always obtain the latest POEditor export for a new update and record its filename,
retrieval/provenance information and SHA-256. Rebuilding an existing version uses
its immutable export hash and Git pins. Do not silently substitute a newer export
while rebuilding an old release. This stage uses the latest supplied export;
the user explicitly confirmed it because no POEditor API access is configured.
It does not claim that a live download or an online freshness check occurred.

Reviewed official [portfolio-releng](https://github.com/portfolio-performance/portfolio-releng/tree/bfcb4d3a557a4f907dbab0785c602d36661bf94d)
at `bfcb4d3a557a4f907dbab0785c602d36661bf94d`, specifically
`TermData`, `DownloadTranslationsTask`, `POEditorAPI` and `Translations`.
The official downloader exports translated JSON using the project ID, API token
and language code. It processes English and all configured languages, trims
definitions and normalizes apostrophes. Do not run that full write workflow
directly against this Czech-only stable branch.

The offline adapter uses the stable version's `translation-config.xml` for
context-to-bundle mapping and exclusions, and PP's own `PropertiesParser` and
`PropertiesGenerator` for canonical output. It applies the official
`fixApostrophes` technical normalization for MessageFormat strings: single and
already doubled apostrophes become doubled exactly once when the string contains
an opening brace. This preserves literal displayed apostrophes while permitting
parameter substitution. No translation wording or whitespace is edited.

## Scope and compatibility

- The independent feature changes **17 Czech properties files only**. All 2,684
  context + term pairs exist in the baseline English bundles. **759** differ from
  baseline Czech, **1,925** are identical, **0** are skipped and **0** incompatible.
- Match `(context, term)` rather than term alone. Ignore terms absent from the
  baseline or excluded by official configuration. Preserve existing translations
  omitted from a later export and all keys added by Custom functional patches.
- Reject duplicate identities, empty/fuzzy/plural export items and unknown
  contexts. Validate runtime Java Properties values, including Unicode, spaces,
  backslashes, line breaks, tabs and apostrophes, after canonical generation.
  Reject duplicate active resource keys.
- Check Formatter argument indices/conversions and MessageFormat syntax and
  active argument/type sets. Czech ChoiceFormat may repeat an argument in extra
  plural branches. Two reviewed numeric-count labels may introduce ChoiceFormat
  around an argument that is plain in English; their PP call sites pass counts.
  Preserve tab-separated accelerators. All 93 menu entries retain mnemonic
  marker counts. Eight non-menu ampersand differences were reviewed as literal
  conjunctions/labels, not lost keyboard accelerators.
- Source Java, all other languages, financial calculations and stored data formats
  are unchanged. Existing Custom labels and all five functional patches remain.

| Context | Czech bundle | Changed | Identical |
|---|---|---:|---:|
| core.messages | `name.abuchen.portfolio/src/name/abuchen/portfolio/messages_cs.properties` | 145 | 223 |
| core.holiday-names | `name.abuchen.portfolio/src/name/abuchen/portfolio/util/holiday-names_cs.properties` | 39 | 49 |
| core.labels | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/labels_cs.properties` | 7 | 15 |
| core.exchanges | `name.abuchen.portfolio/src/name/abuchen/portfolio/online/impl/exchange-labels_cs.properties` | 14 | 69 |
| core.hicp | `name.abuchen.portfolio/src/name/abuchen/portfolio/online/impl/eurostathicp-labels_cs.properties` | 0 | 36 |
| core.aggregation | `name.abuchen.portfolio/src/name/abuchen/portfolio/snapshot/labels_cs.properties` | 1 | 11 |
| rest.messages | `name.abuchen.portfolio.rest/src/name/abuchen/portfolio/rest/messages_cs.properties` | 2 | 6 |
| ui.messages | `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/messages_cs.properties` | 500 | 1038 |
| ui.sample-files | `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/parts/samplemessages_cs.properties` | 3 | 18 |
| ui.attributes | `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/views/settings/labels_cs.properties` | 1 | 11 |
| ui.charts | `name.abuchen.portfolio.ui/src/name/abuchen/portfolio/ui/views/labels_cs.properties` | 1 | 4 |
| ui.bundle | `name.abuchen.portfolio.ui/OSGI-INF/l10n/bundle_cs.properties` | 1 | 1 |
| ui.bootstrap | `name.abuchen.portfolio.bootstrap/src/name/abuchen/portfolio/bootstrap/messages_cs.properties` | 2 | 9 |
| ui.menu | `name.abuchen.portfolio.bootstrap/OSGI-INF/l10n/bundle_cs.properties` | 21 | 72 |
| taxonomy.security-type | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/security-type_cs.properties` | 2 | 7 |
| taxonomy.kommer | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/kommer_cs.properties` | 7 | 6 |
| taxonomy.asset-classes | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/assetclasses_cs.properties` | 0 | 7 |
| taxonomy.regions | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/regions_cs.properties` | 9 | 245 |
| taxonomy.regions-msci | `name.abuchen.portfolio/src/name/abuchen/portfolio/model/taxonomy_templates/regions-msci_cs.properties` | 4 | 98 |

## Reviewed integration conflicts

There are two adjacent-edit conflicts in `ui.messages`: Custom adds
`GroupLabelLastPurchase` next to the newly translated `GroupLabelPerformance`,
and `LabelValuationAtStart`/`LabelValuationAtEnd` next to the newly translated
`LabelValueInboundDelivery`. The resolved resource retains all ten Custom keys
and their exact r6 values and uses all accepted POEditor translations.

The independent feature commit remains based on stable 0.90.0. A separate local
`integration-resolution/czech-translation-update` commit holds the reviewed
combined resource, without becoming part of the feature's upstream PR.
`patches.yml` pins the source commit, all three conflict input blobs, the
resolution commit and the output blob. The existing integrator consumes these
pins only after an exact match; unknown paths or changed inputs stop integration
before any resolution is applied. No broad ours/theirs strategy or force push.
Disabling a preceding patch may require a new explicit conflict review.

## Repeatable next update

1. Download a fresh Czech translated JSON export from POEditor. If authorized API
   access is available, use the official export workflow (`language=cs`,
   `type=json`, `filters=translated`) to capture the JSON first. Keep tokens out
   of Git and logs; the stock CLI expects token/project ID arguments, so use an
   isolated local environment. A manual fresh JSON export is also supported.
2. Keep the export outside the source repository. Use a clean feature worktree
   based on the chosen stable PP release. Run the existing controller command:

   ```powershell
   python distribution/poeditor_update.py --repo <feature-worktree> `
     --export <fresh-export.json> --base-ref 0.90.0 `
     --jdk <jdk21> --build-tools <portfolio-build-tools.jar> `
     --output <new-analysis-directory>
   ```

   Output directories must be new. Review `report.json`, especially skipped,
   incompatible and accelerator entries. Repeat with a new output directory and
   `--write` to import accepted entries. Incompatible values remain untouched.
3. Use PP's build-tools JAR from the same pinned baseline/build toolchain. Repeat
   analysis after writing: every accepted export entry must now be identical.
   Run `distribution/tests/test_poeditor_update.py` with `JAVA_HOME` and
   `PP_TRANSLATION_BUILD_TOOLS` set. Its Java fixtures exercise native parsers.
4. Commit Czech resources independently. Update the source hash, counts, feature
   SHA, changelog and English patch documentation in the infrastructure layers.
   Review any conflict anew and pin its exact input/output objects; never reuse
   a previous resolution against changed inputs. Retain the resolution ref for
   future explicitly approved publication together with its referenced objects.
5. Run the existing integrator in STANDARD mode. The full Maven suite runs before
   a separate Czech verification gate checks all 19 resulting bundles against
   the original independent source and preceding Custom patch keys. Promotion
   occurs only after every gate succeeds. README is generated from patches.yml.

## Verification and limits

Eight importer/native-format regressions and four conflict guard regressions
pass. Re-import analysis gives 2,684 identical entries and no changes. Full Maven
tests, canonical resource checks and Windows x64 portable packaging are required
for r7; no Sandbox, interactive GUI or installer qualification is performed.
Manually check menus, accented/multiline text, representative parameterized
messages and the existing Custom labels using a test portfolio copy.

## Upstream 0.91.0

The [upstream Czech translation update](https://github.com/portfolio-performance/portfolio/commit/efe07605d9) contains 755 matching changes. The four other keys describe Yahoo exchanges removed in 0.91.0. Custom-specific translations remain with their functional patches.
