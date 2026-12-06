# Taxonomy grouping level

**Enhancement** for the main Statement of Assets and Performance → Trades.

1. Open the gear menu in either report and select a taxonomy.
2. Open **Grouping level** below the taxonomy list. Choose **Level 1**, a deeper numbered level, or **Deepest available level**.
3. Switch between taxonomies or reports to use the level saved for each. The initial setting is **Level 1**.

The first level starts immediately below the taxonomy root. For example, with **Stocks → Europe → Technology**, Level 2 shows the Technology assignment in Europe. An assignment placed directly in Stocks stays in Stocks. At the deepest available level, the assignment under Technology appears in Technology. This setting also follows newly added levels.

If you preferred the previous detailed Trades grouping, choose **Deepest available level**. A trade assigned to more than one category contributes its assigned fraction to each displayed group. When several fractions reach the same group, they appear as one weighted row. The total still uses the original filtered list of trades. Displayed group subtotals can differ slightly from the report total because each group is rounded individually.

The reports retain their existing account and date filters. Statement of Assets uses its snapshot date and the periods selected for its performance columns. In Custom, the shared period in Trades still selects already matched trades by their start date. CSV uses the report's current rows and group labels.

## Screenshots

![Grouping level submenu in Statement of Assets with Level 1 and Deepest available level](../screenshots/taxonomy-grouping-level-menu.png)

*The gear menu lists the levels available for the selected Asset Classes taxonomy.*

![Trades showing groups from level 2 of the Asset Allocation taxonomy](../screenshots/taxonomy-grouping-level-trades.png)

*With Level 2 selected, the Asset Allocation taxonomy groups trades under categories such as USA / North America and Western Europe.*

## Verification

The regression tests cover uneven branches, direct assignments to parent categories, identical names across branches, partial assignments and unassigned balances, report totals, purchase values, capital gains, IRR and TTWROR. They also cover independent preferences and large taxonomy traversal.

## Provenance

Implemented for Portfolio Performance Custom following the behavior discussed in [upstream issue #5546](https://github.com/portfolio-performance/portfolio/issues/5546). The upstream issue provides context. This patch is a separate implementation by Codex from kibkib’s approved design.
