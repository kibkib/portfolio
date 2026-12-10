# Manual GitHub Actions builds

The **Custom distribution build** workflow runs from the fork's default
`custom` branch. In **Actions → Custom distribution build → Run workflow**,
choose branch `custom` and enter a reviewed Git tag or its full commit SHA.
The first trial uses `kibkib-v0.90.0-r11`, platform **all**, mode **FULL**.

| Mode | Platform | Result |
|---|---|---|
| QUICK | windows | Selected regression tests. Optionally a development Windows ZIP. Supply fully qualified test classes separated by whitespace or accept the default widget regression class. |
| STANDARD | windows | Full Maven tests, Czech translation check and Windows x64 ZIP. |
| FULL | windows, linux or all | One Windows Maven/Tycho build and the Czech translation check. Select the Windows ZIP and EXE, the Linux GTK x64 tar.gz, or all three. Selecting Linux also runs the Ubuntu smoke test. |

The controller checks the source commit, Git tree and annotated tag against a
reviewed list. The workflow pins its controller, external Actions and portable
toolchain. The existing `build.py` and Tycho produce the packages with the
bundled JRE. Windows runs once even when both platforms are selected. Ubuntu
runs the downloaded Linux product under Xvfb after checking the archive digest.
It checks bundled Java, the visible Custom release title and the default
workspace lock.

Download packages, `SHA256SUMS.txt`, and the build and test records from the
Actions run. A tests-only QUICK run includes an empty package checksum list.
The main artifact is retained for seven days and diagnostics for three.
The workflow has read-only repository permissions and leaves Releases, tags
and branches unchanged.

An Actions run provides build evidence. Public release qualification still
requires the existing local procedure, including the isolated Windows checks.
The Ubuntu smoke test checks startup in a virtual display. It does not cover
installers, portfolio editing or side-by-side operation. The Windows NSIS
installer is unsigned. Runner images and online Maven/p2 resolution may differ
from local runs, so matching source and toolchain pins alone do not guarantee
byte-identical packages. Hosted results record the runner image and artifact
hashes. The dependency cache is isolated by source, runner, mode and toolchain.
