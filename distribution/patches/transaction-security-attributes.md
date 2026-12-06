# Security attribute columns in Transactions and Trades

**Type:** Enhancement

In **All Transactions** and in the **Transactions** tab for an investment
instrument, open the column menu and select a column under **Attributes**.
In **Trades**, the same columns appear in the **Security → Attributes** submenu.
The tables use the same formatting and sorting as the security attribute
columns in **Statement of Assets**. The cells show the attributes of the
instrument and can be edited in the instrument's attributes. Transactions
without an instrument and summary rows show empty cells in these columns.
Each table restores column visibility through its existing settings.

## Regression plan

- In **All Transactions**, add a text attribute, verify it on purchases, sales,
  and dividends, and confirm the column is empty for deposits and withdrawals.
- Select an instrument in **Statement of Assets** and in **Securities**, open
  the **Transactions** tab, and verify the attribute column is available.
- In **Trades**, show an attribute under **Security → Attributes**, sort a grouped view by
  it, and verify the attribute appears on trades and stays empty on group and
  total rows.
- Switch views and reopen the portfolio to confirm column visibility is restored.
