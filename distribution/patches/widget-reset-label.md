# Reset dashboard widget label

Introduced in Custom r8. The tooltip and disabled-state follow-up is included
in Custom r9. Both revisions are based on PP 0.90.0.
Branch: `feature/widget-reset-label`. Author: kibkib, with AI assistance.
No upstream pull request has been submitted for this implementation.

## Behavior and implementation

Add **Reset label** / **Obnovit původní popisek** directly after the existing
Edit label action in `LabelConfig.menuAboutToShow`. The action is always offered,
including for widgets loaded from old XML whose stored label uses an earlier
translation. Merely opening the menu does not change anything.

`WidgetDelegate.getDefaultLabel()` returns the current localized WidgetFactory
type label and, when selected, the current primary data-series label.
`RatioWidget` overrides this side-effect-free method to append the secondary
series as well. A missing primary series falls back to the type name; a missing
secondary series contributes no suffix. Neither method edits the widget, calls
configuration-edit hooks, updates controls/caches nor touches the client.

The reset action uses this same method for the tooltip, exact String equality
comparison and the explicit reset. It is always present, but `setEnabled(false)`
grays it out when the stored label is exactly equal to the computed default.
No trimming, case folding or markup normalization affects that comparison.
Opening the menu recomputes the preview and enabled state without modifying data.
Selecting an enabled action recomputes the default, sets the existing label,
refreshes through `delegate.update()` and persists through `Client.touch()`.
Existing `onWidgetConfigEdited` implementations and the Edit label action remain
unchanged. No configuration keys, migrations or model changes are involved.

The original implementation added LabelConfig, Messages and English/Czech menu
entries. Its follow-up changes LabelConfig and adds two pure default-label
methods in WidgetDelegate/RatioWidget, plus regression tests. Financial
calculations, configuration-change behavior and XML formats remain unchanged.

## Standard tooltip support

Use only JFace `IAction.setToolTipText` and `setEnabled`. The pinned JFace
`3.39.100.v20260422-1115` ActionContributionItem forwards these properties to
SWT MenuItem. SWT `3.134.0.v20260625-0614` contains a Windows menu tooltip
implementation and GTK3 support. Inspection of that exact GTK binary shows
`MenuItem.setToolTipText` immediately returning under GTK4: **GTK4 tooltips are
not supported by this pinned SWT version**. Do not introduce a custom workaround.
Linux native execution is not available here; this is API/implementation review,
not an interactive Linux test.

The Windows automated test materializes the JFace context menu and checks the
native item's tooltip and disabled state. It does not assert that a hover popup
was visibly rendered. Desktop/theme behavior, especially tooltip display over
disabled items, remains controlled by SWT and the platform.

SWT treats ampersands as mnemonic markers, so the action doubles them in the
tooltip only; the restored label remains byte-for-byte unchanged. No prefix or
truncation is added. SWT documents platform-specific tooltip hints and a menubar
restriction; this action belongs to a widget context menu, not a top-level menubar.

References: [SWT MenuItem API](https://help.eclipse.org/latest/topic/org.eclipse.platform.doc.isv/reference/api/org/eclipse/swt/widgets/MenuItem.html),
[Windows implementation](https://github.com/eclipse-platform/eclipse.platform.swt/blob/master/bundles/org.eclipse.swt/Eclipse%20SWT/win32/org/eclipse/swt/widgets/MenuItem.java),
[GTK implementation](https://github.com/eclipse-platform/eclipse.platform.swt/blob/master/bundles/org.eclipse.swt/Eclipse%20SWT/gtk/org/eclipse/swt/widgets/MenuItem.java).
Local bytecode inspection records pin the actual bundled version, rather than
assuming current upstream behavior applies to an older binary.

The existing column-name reset in ShowHideColumnHelper inspired the explicit
menu action. [Upstream PR #6425](https://github.com/portfolio-performance/portfolio/pull/6425)
was reviewed as context only; none of its DEFAULT_LABEL state, automatic label
updates or migrations is adopted.

## Scope and limits

- This is a manual reset, not automatic translation maintenance. Another language
  or translation update requires another explicit reset where desired.
- The type default is the application's currently loaded localization. Series
  suffixes use the current configured series, including user-defined names.
- Generic heading/description widgets reset to their type default. An old
  template's custom heading cannot be reconstructed without additional stored
  metadata, which this patch deliberately does not introduce.
- XML and settings formats, financial values and configuration maps are unchanged.
  The existing storage persists the reset text; no default-label marker is saved.
- The action remains visible but disabled when the current label exactly
  matches the default. An explicit enabled reset refreshes and touches the client.
- Only English and Czech gain the menu key; other locales use PP's English
  resource fallback until translated upstream.

## Regressions

`WidgetResetLabelTest` checks the adjacent, always-enabled menu entry on an old
label with no metadata; no automatic changes on menu creation; immediate update
of a real SWT heading and one client touch; selected-series composition and
unchanged configuration; both series of a real RatioWidget delegate; the null
series fallback; and persistence through existing ClientFactory XML round trips.
It also verifies the exact English and Czech menu texts.

Four additional tests cover side-effect-free repeated preview (including no
touch, configuration change or update), a disabled but retained native SWT menu
item with its exact tooltip, exact equality versus whitespace/case changes and
state reevaluation, and literal ampersands in series names. The original seven
tests remain, with tooltip assertions added for type and ratio defaults.

## Integration and verification

Custom r9 runs all 11 widget regressions in the full Maven suite and produces a
Windows x64 portable ZIP in STANDARD mode. Interactive hover behavior and
native Linux execution are outside this qualification.

The registry lists both source commits under the same patch ID:

- Original r8 implementation: `7e6bc22bc0b26a071d7f77d01f485d88bdf4eadc`.
- r9 tooltip and disabled-state follow-up: `a6a98d294ea5dc2821372febbef47cec2f3f0ae6`.
