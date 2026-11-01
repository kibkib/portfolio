# Security performance: refresh details when the reporting period changes

## Overview

**Type:** Bug fix

The details under **Performance → Securities** follow the same reporting period as the selected security’s performance figures.

## Problem in original Portfolio Performance

Changing the period could leave the lower panel showing the previous period until you selected the security again.

## What this patch changes

The panel refreshes even if you keep the same security selected. This keeps the figures and their supporting details in sync.

## How to use

Select a security, open a lower panel such as **Calculation Items**, and choose another reporting period without changing the selection.

## Practical example

Switch from 2023 to 2024 while a security is selected. You can compare the selected security’s new performance figures with the inputs for 2024 immediately.

## Limitations and important notes

The fix affects what the report displays. Calculations and portfolio files are unchanged.

## Version history

First included and last updated in [r2](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r2).

## Screenshots

![Security Performance report with a ten-year period and the selected security’s Calculation Items open](../screenshots/calculation-items.png)

*Change the period at the top right while keeping the security selected. The lower Calculation Items panel refreshes for the new period.*

## Technical details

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
