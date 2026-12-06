# Last purchase columns

## Overview

**Type:** New feature

Optional columns show when you last bought a security, its gross execution price and the percentage change from that price.

## Problem in original Portfolio Performance

Comparing the latest buy with the current quote previously meant looking up the transaction separately.

## What this patch changes

The columns bring the last recorded buy into the securities views you already use. The execution price excludes taxes and fees.

## How to use

Open the column menu in **Statement of Assets**, **Performance → Securities** or **All Securities**. Enable the columns under **Last Purchase**.

## Practical example

If your last buy was at €40 and the applicable quote is €44, the change column shows 10%. In Performance, the period end determines the cutoff for finding the buy and quote.

## Limitations and important notes

The change measures quote movement from the last buy, not cost basis or total return. Sales, transfers and deliveries do not count as buys. A missing purchase or quote can leave values blank. The columns are unavailable in Securities Accounts.

## Version history

First included and last updated in [r5](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r5).

## Screenshots

![Statement of Assets highlighting Last Purchase Date, Last Purchase Price and Change Since Last Purchase](../screenshots/last-purchase-columns.png)

*The three columns show the latest recorded buy and subsequent quote movement. Rows without an applicable buy have blank cells.*

## Technical details

Introduced in **kibkib-v0.90.0-r5**. Author: **kibkib, with AI assistance**.
Source: `PP-last-purchase-columns-024294dd4-optimized.patch`; exact input
checksum and independent feature commit are pinned in `patches.yml`.
No original upstream PR URL was supplied and no upstream PR was created.
The patch applies cleanly to PP 0.90.0. Upstream's message formatter reordered
the new keys in the three properties files to satisfy canonical ordering;
no production behavior, translation text or optimization was changed.

## Scope and implementation

Three optional columns show last purchase date, gross execution price per
share excluding taxes/fees, and quote change relative to that price in the
security's currency. They share a **Last Purchase** submenu (Czech:
**Poslední nákup**) and are hidden initially. They are registered in Statement
of Assets, Performance → Securities and All Securities/the shared securities
list. No columns are added to the Securities Accounts report.

`LastPurchaseSnapshot` selects only actual `BUY` transactions at or before
the valuation date. Sales, transfers and inbound deliveries do not become
purchases. Statement of Assets uses its valuation date; Performance uses the
selected period end and can find a purchase before the period start; the
securities list uses the whole client and today's valuation date.

Selected portfolios are retained. The helper unwraps their read-only wrappers
because a portfolio-only filter can convert buys into deliveries. Original
transaction shares retain actual execution prices under weighted ownership.
It does not search portfolios outside the selection for a transferred
security's earlier purchase. Gross prices use PP's existing currency
conversion, including the recorded forex gross-value unit where available.
Core financial calculations and XML/settings serialization are unchanged.

## Performance and invalidation

The purchase map is lazy: constructing a snapshot or registering hidden
columns does not scan transactions. First lookup scans selected portfolios
once, O(T), storing the latest buy per security, O(S) memory. Prices are
computed lazily per security and cached, including missing results. Repeated
cell rendering and sorting reuse these caches. Date lookups alone do not
convert prices. Rebuilding the view model discards caches; the securities
list also invalidates them on input/label refresh and valuation-date change.
These optimizations from the supplied patch are preserved.

## Automated and manual verification

The four supplied `StatementOfAssetsLastPurchaseTest` cases cover multiple
purchases, sales/deliveries, cutoff dates, portfolio-only selection, gross
prices excluding fees, purchases before the reporting period, missing quotes,
lazy lookup and positive/negative price-cache results.

Six additional `LastPurchaseEdgeCasesTest` cases cover recorded foreign
currency execution rates, transfers between portfolios, PP's real 2:1 split
adjustment, weighted portfolio selection and intraday ordering, invalid
shares/currency/quotes, and 1,000 securities with 30,000 transactions. The
large-history regression checks zero scans during hidden-column registration
and exactly one scan while querying all securities repeatedly, without a
machine-dependent timing threshold. Existing functional regressions remain
part of the full STANDARD Maven suite.

Manually use a portfolio copy: enable the Last Purchase submenu's three
columns in each intended view, compare with transaction history, change
portfolio and reporting period, and check a security without a buy or quote.
Verify a split-adjusted and foreign-currency security, then hide the columns
and compare responsiveness on a larger file. Securities Accounts must not
offer the new submenu. STANDARD does not include interactive GUI validation.

## Limitations

This is quote movement from the most recent recorded buy, not cost basis,
total return, FX return in the portfolio currency or realized profit. A
fully sold historical buy can still be the last buy. Receiving a transfer
does not import the sender's purchase history. Equal transaction timestamps
keep the first encountered buy. Splits rely on PP's stored transaction/quote
adjustments; the helper does not apply split events a second time. Quotes
follow PP's existing quote selection rules. Missing/nonpositive quotes or
an unavailable/invalid purchase produce blank change values; valid forex
data is still required for price conversion. Cache refresh follows the
existing model/label refresh lifecycle. New labels are EN/CS/DE; other
languages use English fallback. No new data format is introduced.

## Upstream 0.91.0

Resolve only the Czech resource conflict by key. Keep 421761769e column lifecycle changes and retain last purchase date, receipt price and percentage columns across the three Custom hosts.
