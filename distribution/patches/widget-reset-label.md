# Reset dashboard widget label

The reset action first appeared in Custom r8. Custom r9 added the exact-match
disabled state and a tooltip on the action. This follow-up on
`feature/widget-reset-label` shows the default in the widget's existing
configuration views. Custom r10 includes this implementation on PP 0.90.0.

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

## Implementation and scope

`WidgetDelegate.getDefaultLabel()` returns the localized type label and the
selected primary data series when available. `RatioWidget` also includes its
secondary series. A missing primary series falls back to the type name. A
missing secondary series adds no suffix. Computation reads the current
configuration without changing the model, configuration, cache or client.

`LabelConfig` uses that method for the existing tooltip line, the first gray
menu entry, the comparison and reset. The display paths retain their existing
markup handling, while the comparison and reset use the raw default string.
The column-name reset in `ShowHideColumnHelper` provides the precedent for
keeping presentation and the stored name separate.

The default comes from the current localization. Generic heading and
description widgets restore their type default. Custom text from an old
template requires stored metadata to reconstruct. XML and settings continue
using the existing widget label field. The widget title and its edit dialog
continue to display the stored label until a reset or edit.

## Regression coverage

`WidgetResetLabelTest` verifies every factory widget type, selected primary and
secondary series, missing series, literal ampersands in tooltip text, native
menu order and enabled state, XML persistence, and unchanged widget/client
state when displaying a preview. The exact-match check distinguishes case
and whitespace. English and Czech menu labels are covered.

The standalone feature keeps its original commits for reproducing historical
revisions. The current patch export is a single diff against PP 0.90.0. Use the
existing integrator and update the logical patch's pin only when preparing
the next distribution revision.

Author: kibkib, with AI assistance.

Source tip: `2da52c454fb6235789622272f155aff2475067c1`. Focused regressions: 13 passed. Full standalone
Maven suite: 5605 cases, 0 failures, 0 errors, 1 skipped.
