# Security performance: refresh details when the reporting period changes

Introduced in **kibkib-v0.90.0-r2**. The user-supplied implementation is tracked
in `patches.yml`. Its independent `feature/security-performance-info-period`
branch starts at the clean PP 0.90.0 baseline and contains no branding or
infrastructure. One functional commit includes the implementation and nine
regression tests. Input patch SHA-256:
`0eb0cd944ffffeb580ec1524ac3e8dba92f156eb790ff9049b77197eb33884e8`.
Only one blank context line was adjusted to apply the supplied patch.

## Implementation and benefit

The lower information pane in Performance → Securities now refreshes after a
reporting-period change even when JFace retains the same selected security
and emits no selection-change event. The active calculation pane receives
current input; lazily created or hidden pages also retain the current input.
Financial calculations and portfolio serialization are unchanged.

## Verification

Select a security and a lower information panel, change the reporting period
without changing the selection, and check that the details reflect the new
period. Compare with selecting another security and switching back. Repeat
with predefined and custom periods, no selection, multiple selection, and
periods without transactions.

`SecuritiesPerformanceReportingPeriodTest` uses real SWT/JFace selection
retention and the original performance model, replacing only the lower-pane
output table. Nine cases cover retained, changed and disappearing securities,
empty and multiple selections, the totals row, lazy updates of another pane,
an absent pane, and selection retention during a model update. The original
code produced two failures and no errors; the patched clean targeted build
passed all nine tests. They also pass in the complete r2, r3 and r4 suites.
The existing integrator runs the full module tests for release qualification.

An independent `upstream-pr/security-performance-info-period` branch was
prepared from upstream master rather than from `custom`. It has not been
submitted as a PR. Master compatibility, full-build results and the actual
r1/r2 GUI comparison are recorded in the infrastructure branch's
`distribution/STAGE3.cs.md` (internal Czech report).

## Provenance and limitations

Supplied by kibkib as `pp-refresh-transactions-on-reporting-period.patch`.
Author: kibkib, with AI assistance (confirmed by the user). No original PR
URL was provided and no upstream PR has been submitted. SWT regressions require a graphical
session (for example Xvfb on Linux). GUI qualification and STANDARD automated
qualification are different scopes; see the release changelog.
