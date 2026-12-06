# Calculation Items labels and separate start/end valuations

## Overview

**Type:** Enhancement

The security performance report uses clearer names for the values that contribute to its calculations.

## Problem in original Portfolio Performance

The lower **Transactions** tab also included valuation rows, and both ends of the period could be labeled **Quote**.

## What this patch changes

**Calculation Items** replaces the tab name. **Initial Valuation** and **Final Valuation** distinguish the two ends of the reporting period.

## How to use

In **Performance → Securities**, select a security and open **Calculation Items** below the performance table.

## Practical example

When comparing one year’s results with the next, use the two valuation rows to identify the opening and closing values for the selected year.

## Limitations and important notes

The labels do not change the calculation. Other reports keep their original Transactions labels. The new labels are translated into Czech and otherwise fall back to English.

## Version history

First included and last updated in [r3](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r3).

## Screenshots

![Performance report with Calculation Items and Final Valuation highlighted](../screenshots/calculation-items.png)

*For the selected security, the Calculation Items tab shows the Final Valuation separately from the buy.*

## Technical details

Introduced in **kibkib-v0.90.0-r3**. The supplied `pp-calculation-items.patch`
is pinned, including its SHA-256, in `patches.yml`. Its independent feature
branch starts at clean PP 0.90.0 and includes neither the first functional
patch nor distribution changes.

## Implementation and benefit

Production changes affect only `CalculationLineItemPane`, UI `Messages`, and
the English and Czech UI bundles. The pane is named **Calculation Items**
(Czech: **Podklady výpočtu**). Existing `ValuationAtStart` and `ValuationAtEnd`
types receive separate UI labels: **Initial Valuation** / **Počáteční ocenění**
and **Final Valuation** / **Konečné ocenění**.

`CalculationLineItem.java` is unchanged. The legacy `SecurityTabTransactions`
and core `LabelQuotation` keys remain intact. The only production consumer
of `CalculationLineItemPane` is `SecuritiesPerformanceView`; other transaction
panes keep the original label. Financial values, ordering and the data model
are unchanged. Display-based table exports can show the new UI labels too.

## Verification

Six `CalculationItemsLabelTest` cases exercise the actual production label
provider, distinguish valuations, preserve original values, dates, ordering
and object identities, retain ordinary transaction and dividend labels and
other panes' names, verify exact English/Czech strings, and check usable
English fallback for the other supported languages.

GUI scenario: in Performance → Securities select Alpha in the synthetic data,
open Calculation Items, then change 2023 → 2024 without selecting again.
Check both valuation labels, the March 2024 transaction, and unchanged
financial totals. Statement of Assets must still show Transactions (Czech:
Transakce). Repeat in English and Czech. All nine period-refresh regressions
must continue to pass unchanged.

## Provenance and limitations

Author: kibkib, with AI assistance (confirmed by the user). No original PR URL was provided.
No upstream PR has been submitted. Exact commits and qualification results
are recorded in the infrastructure branch's `distribution/STAGE4.cs.md`.

Upstream `CONTRIBUTING.md` describes POEditor and instructs code contributors
to translate new labels into all languages. The build does not enforce
completeness of these keys; the other 17 languages use English fallback.
Before a separate upstream PR, complete translations using the official
process or agree the scope with maintainers. No translations were generated
or sent to an external service for this patch.

## Upstream 0.91.0

Keep the new upstream Czech resource values and merge the Custom valuation label keys by key. ca88b8da1c retains upstream end-date clamping, while the Calculation Items labels still come from the Custom patch.
