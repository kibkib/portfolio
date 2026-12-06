# Reset dashboard widget label

## Overview

**Type:** New feature

Dashboard widgets can restore their localized default titles. Period-dependent
widgets include the selected period only when it differs from the dashboard
period. **Asset Chart** and **Performance Chart** show the localized name and
applicable period, while omitting data series and filters from their titles.

## Problem in original Portfolio Performance

After editing a title, there was no command to restore its default. Recreating it manually could miss the current translation or the names of selected data series.

## What this patch changes

The first gray menu entry and the existing widget tooltip show the default. **Reset label** applies it immediately and stays visible but disabled when the title already matches exactly.

## How to use

Open a dashboard widget’s menu and choose **Reset label** next to **Edit label**. In Czech, choose **Obnovit původní popisek**.

## Practical example

After giving a ratio widget a personal title, inspect the default in its menu. Reset it to restore the localized title with both selected series, when available.

From r15, a Monthly Fees widget can show
**Monthly Fees, ETF + Account, 2026** when it filters that portfolio and
account and has its own period for 2026, provided the dashboard uses another
period. A widget that follows the dashboard, or uses the same period, shows
the title without the year. The same period rule applies across widget types
that depend on a reporting period, including Portfolio Fee Rate and Portfolio
Tax Rate.

An **Asset Chart** showing a filtered portfolio and **Performance Chart**
showing several series keep their titles when those selections change. For
example, an Asset Chart set to 2026 on a dashboard set to 2025 shows
**Statement of Assets - Chart, 2026** in English and **Přehled majetku – graf, 2026** in Czech.
It shows just the widget name when both use 2026 or when the widget inherits
the dashboard period. The legend identifies the plotted series.

## Limitations and important notes

When a chart widget opens, an exact match for an older default in its current
configuration and language is updated to the current default title. The
portfolio stores the title as text, so a custom title identical to the previous
default also qualifies. Titles that differ, including older titles in a different
language, stay as saved until edited or reset. When a widget opens, an exact
match for a previous generated default is normalized to the current default.
This also removes a now-redundant period suffix when its period matches the
dashboard. On local or dashboard period changes, titles follow the new default
only when they exactly matched the previous default. A title with any other
text remains as saved until reset.

## Version history

- **r15** builds the default title from the localized widget name,
  active data selection and any independent reporting period. Asset Chart and
  Performance Chart show the localized name and any period that differs from
  the dashboard period.
- [r8](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r8) added Reset label.
- [r9](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r9) disabled the action on an exact match and previewed the default on the menu action.
- [r10](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r10) moved the preview to the existing widget tooltip and menu heading.
- [r11](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r11) aligned new widget titles with the reset default and preserved custom titles on series changes.

## Screenshots

![Dashboard menu highlighting the default Max Drawdown Duration title, Brokerage Account, three-year period, and Reset label](../screenshots/widget-reset-label-updated.png)

*The first gray entry previews the default title, including the selected account and reporting period for this widget. Choose **Reset label** to restore it.*

## Technical details

The reset action first appeared in Custom r8. Custom r9 added the exact-match
disabled state. Custom r10 moved the default label into the widget's existing
configuration views. Custom r11 fixes initialization of newly added widgets and preserves custom labels on series changes.

## Behavior

- The existing **Label** / **Označení** line of the widget's multiline tooltip
  displays its localized default. The other configuration lines retain their
  order and formatting.
- The first existing disabled entry in the context menu displays the same
  default. The menu retains its existing label formatting, truncation,
  configuration entries and separators.
- **Edit label** continues to edit the current label. **Reset label** /
  **Obnovit původní popisek** remains visible and is disabled on exact equality
  with the current stored label. It has no tooltip of its own.
- An explicit reset writes the computed default using the existing label
  property, refreshes the widget and calls `Client.touch()`.
- A widget added from the dashboard menu starts with the computed default,
  so Reset label is already disabled when the menu first opens.

## Implementation and scope

`WidgetDelegate.getDefaultLabel()` combines the localized name, the widget
configurations' data series labels, and its own reporting period. The
configurations expose indicator series, portfolio filters, multiple selected
series, configured chart series and exchange rate pairs. Series labels are
joined with ` / `, preserving the existing ratio format. Missing parts
are omitted. The period comes from the explicit widget setting only when it differs from
the dashboard period. It uses the short
`ReportingPeriod.toString()` label without adding computed dates. Computing
the default does not change chart appearance, widget or client state.

`WidgetFactory.constructNewWidget`, called by the dashboard's Add Widget
action, sets the label after the delegate resolves its configured series and
before the first control is rendered. The shared default-label implementation
compares the widget period with the dashboard period for all widget types.
Asset Chart and Performance Chart retain their concise titles by omitting
selected series and filters. When a dashboard period changes, persisted
widgets with explicit periods update their stored label if it still exactly
matches the default computed with the previous period. A widget with a custom
label remains unchanged.
`LabelConfig` uses that method for the existing tooltip line, the first gray
menu entry, the comparison and reset. The display paths retain their existing
markup handling, while the comparison and reset use the raw default string.
The column-name reset in `ShowHideColumnHelper` provides the precedent for
keeping presentation and the stored name separate.

The default comes from the current localization. Generic heading and
description widgets restore their type default. Custom text from an old
template requires stored metadata to reconstruct. XML and settings continue
using the existing widget label field. The widget title and its edit dialog
display the stored label.

## Regression coverage

`WidgetResetLabelTest` verifies every factory widget type, selected primary and
secondary series, missing series, literal ampersands in tooltip text, native
menu order and enabled state, XML persistence, and unchanged widget/client
state when displaying a preview. The exact-match check distinguishes case
and whitespace. English and Czech menu labels are covered. The new-widget
test enters through the same factory method as the Add Widget action for all
64 widget types and checks the initial disabled state. Additional tests
change both ratio series and copy widgets with either a default or a custom
title through the existing copy and delegate construction path.
The updated regressions cover all 64 factory widget types, including 46 that
use a reporting-period configuration and 18 that do not. They exercise local
and global period changes, equal and differing periods, reopening previously
generated titles, preservation of edited labels, and reset behavior. Dedicated
title-control tests cover Portfolio Fee Rate and Portfolio Tax Rate. Existing
English and Czech localization strings and the established title format are
retained. Chart tests cover
both widget types, recognizing previously generated titles, preserving edited
titles, changing chart configurations through the menu, and resetting to the
localized title. The tests cover inherited periods, explicit periods matching
the dashboard, changes that make the periods match or differ, and preservation
of custom titles.

The development tip `a4828cea2c2003ad74fb91a32239ba65bb020b75` passed all
21 QUICK widget regressions in English and again in Czech. This covers the
standalone feature branch.

The r11 tip `cbbde06d705f6d87000b700aebdb2ed5d9094b34` passed all 16 widget
regressions. Its full standalone Maven suite recorded 5,608 cases,
0 failures, 0 errors and 1 upstream skip.

### Provenance

Author: kibkib, with AI assistance. No upstream PR has been submitted for this patch.

All 23 widget regressions passed within the 5,693-test r15 release Maven suite.
