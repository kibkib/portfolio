# Select a data series for all dashboard widgets

Open **Performance** and use **Select data series for all widgets** in the menu of the active dashboard tab. Choose a series from the same list used by the column-level action.

The selection is saved in each supported widget. Its reporting period, position and other settings are retained. The other dashboards keep their own selections. Individual widget and column actions can still change their data series. Widgets skipped by the column action are also skipped by the dashboard action.

## Screenshots

![Dashboard tab menu with Select data series for all widgets highlighted](../screenshots/dashboard-widget-data-series.png)

*Open the dashboard tab menu to apply one data series to the supported widgets on the current dashboard.*

## Verification

- Duplicate a dashboard with several columns. Include widgets with a standard data-series selector, a widget without one, and widgets with different reporting periods and titles.
- Apply a series on the duplicate. Confirm the supported widgets in every column use it, the remaining settings are intact, and the original dashboard keeps its series.
- Change one widget and then one column individually. Verify the other widgets retain their series.
- Save the portfolio, reopen it after restarting PP and check the recorded settings on both tabs.
- Cancel the selection dialog and verify the current series are retained.

The focused SWT regression exercises the shared application path across two columns, supported and unsupported widget configurations, the period setting, independent widget configurations and an individual override.
