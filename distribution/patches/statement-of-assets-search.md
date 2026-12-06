# Search in Statement of Assets

The toolbar search field uses the same appearance, literal case-insensitive
matching and live updates as the securities list. Securities can be found by
name, ticker, ISIN, WKN and note. Cash accounts support name and note searches.
Clear the field to restore the full current report.

The search operates through a table viewer filter. The original model and its
children, portfolio filter, reporting periods, valuations, weights and performance
remain the source of all existing figures. The current grouping is retained, with
the categories of matching positions and the enabled total rows visible.
Matching positions are temporarily revealed in collapsed groups. Clearing the
query restores the saved expansion state.

## Screenshots

![Statement of Assets search field highlighting a query for iShares positions within asset categories](../screenshots/statement-of-assets-search.png)

*The live search reveals matching securities within the retained asset categories. The existing group and report totals remain visible.*

## Regression plan

- Search by each supported security property, an account name, literal
  punctuation, mixed case, leading or trailing whitespace and a missing value.
- Verify grouped and ungrouped reports, split allocations, and the intersection
  with an existing portfolio filter. Clear the query to restore the full
  already-filtered model.
- Verify that the complete model, group children, monetary performance and
  valuations are identical before and after searching.
- Run the existing Custom grouping-level, percentage-total and currency-column
  regressions on the integrated source.
- Manually type and clear a query in a collapsed category, then confirm the
  original category state, active sorting and reporting-period values.
