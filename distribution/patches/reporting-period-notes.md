# Reporting period notes

**Type:** Enhancement

An optional, single-line note helps identify a saved reporting period. Add it
when creating the period. To change it later, open **Manage…** in the reporting
period menu, right-click the period, and choose **Edit note…**. Clear the field
to remove the note, then confirm both dialogs. You can also remove or reorder
periods in the management dialog. Cancelling it discards all pending edits.

Menus display the translated period name followed by an en dash and the note.
Long labels are abbreviated in tight layouts. The reporting-period toolbar,
management list and applicable report headers provide the full text in tooltips.
Dashboard widget titles continue to use their existing reporting-period rules.
The widget's reporting-period menu and tooltip show notes separately.

## Storage and compatibility

Notes are stored in the portfolio's existing generic configuration mechanism,
in a separate `pp-custom.reporting-period-notes` set keyed by the unchanged
reporting-period code. Only the presentation layer reads the note. Widget and
column references, equality, date ranges and calculations still use the period
definition. An ordinary load/save in PP 0.90.0 preserves unknown generic
configuration sets. The official application displays its standard period
names. If a period is removed in official PP, its note metadata can remain
until the period list is next confirmed in PP Custom.

## Upstream and verification

- [Upstream request for custom names and grouping](https://github.com/portfolio-performance/portfolio/issues/4488)
- [Forum discussion on naming reporting periods](https://forum.portfolio-performance.info/t/berichtszeitraum-umbenennen-und-manuell-sortieren/26053)
- [Upstream management-menu issue](https://github.com/portfolio-performance/portfolio/issues/5734)

No upstream pull request implementing notes was found. This patch keeps the
standard name and adds an optional note to distinguish periods.

The targeted tests cover note formatting and changes, management draft
isolation, XML and binary round trips, reordered periods, existing files,
and stable codes, date calculations and widget references. Manual verification
should cover the context-menu target, both levels of Cancel, the live labels,
and reopening a saved demo portfolio.

## Screenshots

![Reporting period dialog with the optional Note field highlighted](../screenshots/interval-note-new.png)

*Enter an optional note below the date settings when creating a period.*

<br>

![Saved reporting period with a note and Edit note highlighted in its context menu](../screenshots/interval-note-edit.png)

*In the reporting-period manager, right-click an entry to edit its note or remove the period.*
