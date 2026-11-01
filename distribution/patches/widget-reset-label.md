# Reset dashboard widget label

Introduced in **kibkib-v0.90.0-r8**, based on official PP 0.90.0.
Branch: `feature/widget-reset-label`. Author: kibkib, with AI assistance.
No upstream pull request has been submitted for this implementation.

## Behavior and implementation

Add **Reset label** / **Obnovit původní popisek** directly after the existing
Edit label action in `LabelConfig.menuAboutToShow`. The action is always offered,
including for widgets loaded from old XML whose stored label uses an earlier
translation. Merely opening the menu does not change anything.

On explicit selection, use the current `WidgetFactory` type label. If the delegate
has a selected primary `DataSeriesConfig`, reuse its existing
`onWidgetConfigEdited(DataSeriesConfig.class)` label-composition hook. The normal
delegate appends the current series label; `RatioWidget` already composes both
the primary and secondary series. An absent/null primary series uses the type
label. Refresh through `delegate.update()` and persist through the existing
`Dashboard.Widget.label` and `Client.touch()` mechanism, just as Edit label does.
No new configuration keys or model changes are involved.

The production change is confined to ten added lines in LabelConfig, one Messages
field and one translation entry in each of the English and Czech resources.
The existing Edit label block, validators and label-editing behavior are unchanged.
No creation, rendering or configuration-change behavior is modified globally.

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
- The action is available even when the current label is already the default.
  Like an accepted Edit label action, it refreshes and touches the client.
- Only English and Czech gain the menu key; other locales use PP's English
  resource fallback until translated upstream.

## Regressions

`WidgetResetLabelTest` checks the adjacent, always-enabled menu entry on an old
label with no metadata; no automatic changes on menu creation; immediate update
of a real SWT heading and one client touch; selected-series composition and
unchanged configuration; both series of a real RatioWidget delegate; the null
series fallback; and persistence through existing ClientFactory XML round trips.
It also verifies the exact English and Czech menu texts.

Run the UI test class against the baseline using Maven/Tycho, selecting only the
UI test reactor and its dependencies with `--also-make`, without product/feature
modules or the package-distro profile. No distribution ZIP, installer, Sandbox
or custom integration is required for this standalone patch preparation.

Verified source commit: `7e6bc22bc0b26a071d7f77d01f485d88bdf4eadc`.

Verification: seven targeted regressions passed with no failures, errors or skips;
PP canonical message checks passed. Standalone preparation built no distribution packages. Custom r8 integration
uses STANDARD: full Maven tests and a Windows x64 portable ZIP. No interactive
GUI, Sandbox, installer or Linux qualification is claimed.
