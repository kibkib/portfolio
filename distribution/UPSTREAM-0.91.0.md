# Compatibility with upstream Portfolio Performance 0.91.0

The release is based on the [official 0.91.0 tag](https://github.com/portfolio-performance/portfolio/releases/tag/0.91.0)
at `d4981d7ede7466f6bf6384e4b857e1a8e6f7025b`. All packages are from the independently
reproduced integration commit `9bd49d5d99bdc46fb70fa0fe34f5e6cc9a7f3365`.
The registry lists 11 active functional patches. The Czech translation patch is
archived after upstream incorporated its usable translations. The decoded audit
covered 23 Czech bundles. It found 24 Custom keys, one intentional change to an
existing tooltip, zero removed upstream keys and zero duplicate keys. All 755
translations shared with the archived patch match upstream exactly.

## Portfolio files

Synthetic portfolios produced by Custom 0.90.0-r15 and the unpublished r16
candidate passed read, save and reopen checks in both directions. The tested
formats were XML and unencrypted binary under schema 70. Saved period notes,
custom widget titles and settings, classifications, report settings and the
chart currency were retained. The 0.91.0 reader rejects newer binary schemas.
Cross-version checks used synthetic data and did not cover encrypted portfolios.

## Patch review

| Patch | Review |
|---|---|
| `security-performance-info-period` | **Compatible.** 7f52452fb7 changes lazy information-page styling and 421761769e changes column layout. The selected period remains propagated to security information panes. Upstream valuations now clamp future endpoints independently. |
| `calculation-items-labels` | **Requires adaptation.** Keep the new upstream Czech resource values and merge the Custom valuation label keys by key. ca88b8da1c retains upstream end-date clamping, while the Calculation Items labels still come from the Custom patch. |
| `trades-shared-period` | **Compatible.** 421761769e changes the table layout. 71404a8f0d explicitly uses uncapped snapshots for closed trades, independently of the Custom shared-period filtering and grouped totals. |
| `last-purchase-columns` | **Requires adaptation.** Resolve only the Czech resource conflict by key. Keep 421761769e column lifecycle changes and retain last purchase date, receipt price and percentage columns across the three Custom hosts. |
| `money-display-precision` | **Compatible.** 02456c44c3 and fe2ac01eda change balance reconciliation input and recalculation. The Custom preference still changes monetary display precision without altering stored amounts or unrounded calculations. |
| `czech-translation-update` | **Already upstream.** efe07605d9 contains 755 of the 759 historical localized key values. 0.91.0 has no references to yahoo.ID, yahoo.ZH, yahoo.KR or yahoo.HN after Yahoo pruning. Keep the archived POEditor patch and the Custom-specific translations in the active feature patches. |
| `widget-reset-label` | **Compatible.** ea6efaf8eb changes scrollbar width and c593a6f09b fixes refresh after reporting-currency changes. Neither update provides label reset, Chart default-label rules, or preservation of edited labels on configuration changes. |
| `taxonomy-grouping-level` | **Compatible.** 421761769e changes table column widths. The Custom grouping-depth selector and per-taxonomy setting remain independent of it in Statement of Assets and Trades. |
| `statement-of-assets-percentage-totals` | **Compatible.** 421761769e fixes layout and does not add percentage aggregation. Keep the dependency on taxonomy-grouping-level and the existing weight and denominator behavior. |
| `security-chart-currency` | **Requires adaptation.** Keep the upstream first-quote reset and fallback from 443c646116. Port converted and original quote detail rows into the in-place tooltip update from e3e220feef, preserve Alt grouping, and keep transaction overlays on the Custom converter with missing-rate checks. Merge Czech chart resource keys without replacing upstream translations. |
| `latest-quote-line` | **Compatible.** Reapply both original commits on the adapted chart currency branch. Upstream tooltip and scale changes do not replace the dashed latest quote line or matching the final chart observation to the valuation quote. |
| `reporting-period-notes` | **Compatible.** 0.91.0 does not replace the portfolio-local note metadata or the Custom edit workflow. Keep upstream column insertion changes and the newer-binary guard from 843bb098c6. Both baselines use client schema 70. |
| `custom-identity` | **Requires adaptation.** d4981d7ede updates product XML to 0.91.0. Preserve that version and upstream build dependency changes while setting the Custom release identity and leaving the bundled Java 21.0.5 and disabled updater in place. |
