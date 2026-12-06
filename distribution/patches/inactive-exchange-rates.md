# Ignore inactive custom exchange rates

Only active securities configured as exchange-rate instruments supply custom rates. This also applies when Portfolio Performance inverts a rate or uses it as one leg of a conversion. If all custom sources for a route are inactive, the standard providers supply any available route.

Change the status in the security properties or select one or more securities and use the activation or deactivation command in the securities table. The conversion paths are invalidated immediately, and open views recalculate through the standard model update. The exchange-rate widget retains its configured currency pair if a particular source is unavailable. Saved widget settings and portfolio file formats are unchanged.

Only one custom exchange-rate instrument can be active for a currency pair. The two directions of a pair are treated alike. If another custom source is already active, the editor names it and keeps the dialog open. Mark the instrument inactive to save it. The same check applies when duplicating or activating instruments, including a selection containing two inactive sources for the same pair. The standard providers are outside this check.

If a portfolio already contains duplicate active sources, the application shows the conflict when opening it. Existing instruments keep their status until you choose which one to deactivate. The application also records conflicts found during conversion in the error log. Source weights and the standard routing algorithm apply to existing conflicts.

## Verification

- Compare conversions without a custom EUR/CHF instrument, with one active custom instrument, and after making it inactive. The built-in rate should be used when the custom rate is inactive.
- Create two custom instruments for the same pair with distinct quotes. Add or edit a second instrument for that pair with **Inactive** unchecked. Check that the warning names the active source and the editor stays open. Check **Inactive** and verify that saving now succeeds. Try activating the second source from the menu and the table checkbox. Deactivate the first source, then activate the second. With both inactive, select both and try to activate them together. Repeat with the pair in reverse order. Repeat conversions and verify the warning is not repeated.
- Compare direct, inverse and chained conversions before and after toggling an instrument that participates in a conversion path. Include a chain with a currency that has no built-in route.
- Toggle activity from the security properties and from the securities table, including a multi-selection. Check the currency converter, rate chart, a valuation report and the exchange-rate widget without reopening the file. Verify that changing the status of an ordinary security leaves conversion paths alone.

The automated tests cover standard-provider fallback, active source ordering, conflict warning deduplication, cached paths, addition and removal of instruments, ordinary securities, and updating the exchange-rate widget after an activity change.
