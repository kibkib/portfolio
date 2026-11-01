# Portfolio Performance Custom

A personal distribution maintained in [kibkib/portfolio](https://github.com/kibkib/portfolio),
based on the official [Portfolio Performance](https://github.com/portfolio-performance/portfolio)
project. It keeps independent patches that can be reviewed and submitted upstream separately.

Current source release: **kibkib-v0.90.0-r10**, based on official **PP 0.90.0**.
[Download the latest release](https://github.com/kibkib/portfolio/releases/latest).
Supported release packages are Windows x86_64 ZIP/EXE and Linux GTK x86_64 tar.gz,
each with its own Java runtime. Read the release notes for actual platform
qualification and limitations; [Linux first-run checks](distribution/LINUX-VALIDATION.md)
remain required until a native desktop run is recorded.
See [CHANGELOG](CHANGELOG.md) for release history and qualification scope.
STANDARD covers full automated tests and a portable Windows x64 ZIP; interactive GUI and installer qualification are excluded. See the release notes for additional package checks and
platform limitations.
Documentation-only maintenance may follow an immutable release tag on this
branch. Existing archives and their original qualification manifests remain
unchanged; documentation maintenance does not claim a new application build.

## Active functional patches

This table is generated from this branch's [pinned registry](patches.yml).
Only enabled functional patches are listed. Distribution identity changes
are recorded separately in the registry and changelog.

| Patch | Purpose and practical benefit | First included | Provenance |
|---|---|---|---|
| [Security performance period refresh](distribution/patches/security-performance-info-period.md) | Keeps the lower calculation pane in sync when the reporting period changes without reselecting a security. | `kibkib-v0.90.0-r2` | kibkib, with AI assistance; No upstream PR submitted |
| [Calculation Items labels](distribution/patches/calculation-items-labels.md) | Clarifies calculation inputs and distinguishes initial and final valuations while preserving other transaction labels. | `kibkib-v0.90.0-r3` | kibkib, with AI assistance; No upstream PR submitted |
| [Trades shared period and totals](distribution/patches/trades-shared-period.md) | Filters trades by start date in the shared Performance period and totals the selected trades by currency. | `kibkib-v0.90.0-r4` | kibkib, with AI assistance; No upstream PR submitted |
| [Last purchase columns](distribution/patches/last-purchase-columns.md) | Shows the latest buy date, execution price and quote change in three security views, with lazy cached lookup. | `kibkib-v0.90.0-r5` | kibkib, with AI assistance; No upstream PR submitted |
| [Money display precision](distribution/patches/money-display-precision.md) | Choose 0, 1 or 2 monetary decimal places in reports and CSV without changing input, calculations or stored amounts. | `kibkib-v0.90.0-r6` | kibkib, with AI assistance; No upstream PR submitted |
| [Czech translation update](distribution/patches/czech-translation-update.md) | Refreshes 759 Czech translations across 19 PP contexts while retaining Custom labels and all existing functionality. | `kibkib-v0.90.0-r7` | POEditor Czech contributors (individual authors not included in the export); No upstream PR submitted |
| [Reset dashboard widget label](distribution/patches/widget-reset-label.md) | Shows the localized default and selected series in the widget tooltip and context menu, and restores it with one action. | `kibkib-v0.90.0-r8` | kibkib, with AI assistance; No upstream PR submitted |

## Separate distribution identity

The application is named **Portfolio Performance Custom**, with its own
launcher, installation directory, uninstall registration, shortcuts and
Eclipse workspace. Official and Custom installations can coexist. The
Custom release appears in the window title, Welcome and About, including
after upgrades that preserve an existing workspace. The official in-app
updater is disabled; no Custom updater is active. File associations are not
taken over automatically. Custom uses Portfolio Performance's existing XML and
settings formats. For r9, a user reported that opening and saving one XML file
created in official PP without making edits left that file byte for byte
identical. This observation covers that file and the official-to-Custom direction.

## Source, verification and documentation

- [CHANGELOG](CHANGELOG.md): functional patches, fixes and distribution changes.
- [Patch documentation](distribution/patches/): implementation, scenarios and limitations.
- [Registry](patches.yml): exact upstream and patch commits, order and dependencies.
- [Upstream README](README.upstream.md), [contribution guide](CONTRIBUTING.md),
  [official manual](https://help.portfolio-performance.info/en/).

README is generated during integration by `distribution/render_docs.py` using
`distribution/README.template.md` and `patches.yml`. To verify a checkout:

```text
python distribution/render_docs.py --check
```

Patch implementations stay on independent feature branches; public documentation
and branding belong to distribution/infrastructure changes. Manual publication
requires separate approval. See [the infrastructure branch](https://github.com/kibkib/portfolio/tree/feature/distribution-infrastructure/distribution)
for build procedures and internal Czech STAGE reports. Test experimental changes
on a copy of your portfolio before using them with your working data.

## Upstream and license

Portfolio Performance is developed by Andreas Buchen and the upstream contributors.
Visit the [official project](https://github.com/portfolio-performance/portfolio)
and [homepage](https://www.portfolio-performance.info/).
This distribution retains the [Eclipse Public License v1.0](LICENSE).
Bundled third-party components retain their own notices and licenses.
