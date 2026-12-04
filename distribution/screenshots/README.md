# Screenshot guide

The gallery is awaiting screenshots of the application. The filenames below
are suggestions for future captures.

| View | Suggested filename | What the image should show |
|---|---|---|
| Performance → Securities | `security-performance-calculation-items.png` | The period selector and the Calculation Items tab showing Initial Valuation and Final Valuation for the selected security. A second capture with a different period can show that the panel refreshes while the selection stays the same. |
| Performance → Trades | `trades-period-and-currency-totals.png` | The reporting period, trade start dates and separate currency totals in the ungrouped view. |
| Statement of Assets | `statement-of-assets-last-purchase.png` | The three optional Last Purchase columns for a few sample securities. |
| Preferences → Formatting | `money-display-precision.png` | The monetary display precision setting. A report showing the chosen precision can accompany it. |
| Czech interface | `czech-portfolio-reports.png` | Representative Czech report or menu labels in a sample portfolio. |
| Dashboard | `dashboard-widget-reset-label.png` | A widget with a custom title and its menu showing the default title and Reset label. |

Use the Securities, Trades and dashboard captures as candidates for the main
README. Place additional captures on the relevant patch pages.

1. Capture the running app with a sample portfolio. Put supplied captures in
   the local workspace's `screenshots/` directory for review.
2. Before adding an image to Git, inspect the entire image at full size for
   account names, holdings, balances, paths and other personal information.
   Use a new capture with synthetic data if any private information appears.
3. Use a short English filename with lowercase letters and hyphens. Prefer PNG
   or lossless WebP. Crop unused space and verify that labels remain readable.
4. Put the reviewed image in this directory on the distribution branch. Add it
   to the README template or the corresponding patch document with a relative
   Markdown image link, descriptive English alt text and a short caption.
   Add links only after the referenced file is in place.
5. Regenerate and verify the README with the documentation-only integration
   workflow. Keep screenshots outside the patch table.
