# Remember the selected investment instrument

**Type:** Enhancement

Select an investment instrument in a report and switch to another report.
Where the instrument is available, the destination selects and reveals its
row or highlights it in the chart. Tables that support multiple selected
rows restore all visible matches. The selection is remembered independently
for each open portfolio file during the session. Main tables, including All
Transactions, restore the remembered selection. The Transactions and Trades
detail tabs show the instrument's rows without selecting them automatically.
You can still select individual rows in either detail tab.

If a filter hides the instrument, clear or change the filter to restore
the selection when its rows become visible. Reports that only show
aggregates carry the remembered selection forward.

## Regression plan

Select an instrument in Statement of Assets, then open Trades, Transactions
and Securities Performance. Verify selection in the destination and in
collapsed taxonomies. Apply and remove filters that hide the instrument.
Check that a later user selection replaces the remembered instrument and
that opening a different portfolio file does not share the selection.
In Statement of Assets and Trades, select an instrument that has multiple
transactions and trades. Open each detail tab and check that its rows are
visible and unselected. Select a detail row manually. Open All Transactions
and verify that it restores the instrument's visible rows. Check the chart
legend and both holdings chart renderers.
