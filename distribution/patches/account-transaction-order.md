# Cash account transaction order

**Type:** Bug fix

In **Cash Accounts → Transactions**, the date column and running balance use
the same ordering. Credits precede debits at equal timestamps. Untimed
credits come before timed transactions and untimed debits come after them.
Explicit times retain their chronological order. Within a group, the
transaction ID breaks ties. Descending order reverses all comparisons.

The account pane calculates balances over the full transaction list before
any table filter. Daily closing balances, stored timestamps and performance
calculations retain their existing behavior.

## Regression plan

Check deposits and sales that fund same-day purchases, multiple inflows and
outflows, equal times, different times, mixed timed and untimed entries,
ascending and descending order and genuine negative balances.
