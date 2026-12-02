# Portfolio Performance Custom

A personal distribution maintained in [kibkib/portfolio](https://github.com/kibkib/portfolio),
based on the official [Portfolio Performance](https://github.com/portfolio-performance/portfolio)
project. It keeps independent patches that can be reviewed and submitted upstream separately.

Current source release: **{{release}}**, based on official **PP {{upstream}}**.
[Download the latest release](https://github.com/kibkib/portfolio/releases/latest).
Supported release packages are Windows x86_64 ZIP/EXE and Linux GTK x86_64 tar.gz,
each with its own Java runtime. Read the release notes for actual platform
qualification and limitations; [Linux first-run checks](distribution/LINUX-VALIDATION.md)
remain required until a native desktop run is recorded.
See [CHANGELOG](CHANGELOG.md) for release history and qualification scope.
{{qualification}} See the release notes for additional package checks and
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
{{patch_table}}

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
