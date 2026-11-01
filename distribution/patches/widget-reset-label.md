# Reset dashboard widget label

## Overview

**Type:** New feature

Dashboard widgets can restore the default title for their type, language and configured data series.

## Problem in original Portfolio Performance

After editing a title, there was no command to restore its default. Recreating it manually could miss the current translation or the names of selected data series.

## What this patch changes

The first gray menu entry and the existing widget tooltip show the default. **Reset label** applies it immediately and stays visible but disabled when the title already matches exactly.

## How to use

Open a dashboard widget’s menu and choose **Reset label** next to **Edit label**. In Czech, choose **Obnovit původní popisek**.

## Practical example

After giving a ratio widget a personal title, inspect the default in its menu. Reset it to restore the localized title with both selected series, when available.

## Limitations and important notes

Existing widgets keep their stored titles until explicitly edited or reset. If a widget is using its default title, changing a selected series updates that title. A custom title survives a series change and copying.

## Version history

- [r8](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r8) added Reset label.
- [r9](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r9) disabled the action on an exact match and previewed the default on the menu action.
- [r10](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r10) moved the preview to the existing widget tooltip and menu heading.
- [r11](https://github.com/kibkib/portfolio/tree/kibkib-v0.90.0-r11) aligned new widget titles with the reset default and preserved custom titles on series changes.

## Screenshots

![Dashboard menu highlighting the default Maximum Drawdown title with the Entire portfolio data series and the Reset label action](../screenshots/widget-reset-label.png)

*The first gray menu entry previews the default title, including the data series. Choose Reset label to use that title.*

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

`WidgetDelegate.getDefaultLabel()` returns the localized type label and the
selected primary data series when available. `RatioWidget` also includes its
secondary series. A missing primary series falls back to the type name. A
missing secondary series adds no suffix. Computation reads the current
configuration without changing the model, configuration, cache or client.

`WidgetFactory.constructNewWidget`, called by the dashboard's Add Widget
action, sets the label after the delegate resolves its configured series and
before the first control is rendered. In r10 the factory stored only the
type name, which differed from the reset value for types with selected data
series, including All-Time High. Ordinary delegate construction still reads
the stored label on load, drag-and-drop copy and template creation.

On a series change, the label follows the new default only when it exactly
matched the previous computed default. Any other stored label, including an
old type-only label or customized title, stays as entered. Either series in
a ratio can trigger this behavior. The comparison uses the stored text and
requires no extra state or migration.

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
63 widget types and checks the initial disabled state. Additional tests
change both ratio series and copy widgets with either a default or a custom
title through the existing copy and delegate construction path.

The standalone feature keeps its original commits for reproducing historical
revisions. Use the existing integrator and update the logical patch's pin
only when preparing the next distribution revision.

Source tip: cbbde06d705f6d87000b700aebdb2ed5d9094b34. All 16 widget regressions passed.
Full standalone Maven suite: 5,608 cases, 0 failures, 0 errors, 1 upstream skip.

### Provenance

Author: kibkib, with AI assistance. No upstream PR has been submitted for this patch.
