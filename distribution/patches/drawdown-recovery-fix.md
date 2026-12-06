# Drawdown recovery calculation fix

**Bug fix** · First included and last updated in Custom 0.91.0-r2.

Portfolio Performance 0.91.0 can report a recovery from a previous trough
when the final day of the reporting period sets a new, lower trough.
The fix keeps an earlier completed recovery when it is still the longest
and starts the latest recovery at the actual trough.

## Reproduce the original result

Use the following cumulative TTWROR series with one observation per day.

| Date | Cumulative TTWROR |
|---|---:|
| 2026-01-01 | 0% |
| 2026-01-02 | −10% |
| 2026-01-03 | +20% |
| 2026-01-04 | +10% |
| 2026-01-05 | +15% |
| 2026-01-06 | 0% |

With the period ending on January 6, upstream `Risk.Drawdown` reports
January 4–6 (two days) as the longest recovery. The recovery from the
January 6 trough has elapsed for zero days. The longest recovery is the
completed January 2–3 interval (one day).

## Cause and fix

`Risk.java` calculates `currentRecoveryTime` from `lastBottomDate` at the
start of each iteration. A strictly lower value then updates
`lastBottomDate`. On the final iteration, the end-of-period comparison
could still use the interval from the preceding trough. The patch
recalculates the open interval immediately after the lower trough is
recorded. The comparison for a new high still uses the previous trough
to measure the recovery that just completed. An equal trough retains its
original date.

The corrected interval is used in the original **Max Drawdown Duration**
widget's longest-recovery tooltip, the optional recovery duration in
**Drawdown overview**, and the dark green segment, its boundaries, and the recovery tooltip in
**Drawdown chart highlights**. The longest drawdown duration, maximum
drawdown percentage and drawdown series are unchanged.

## Verification and retirement

`DrawdownRecoveryTest` covers the reproduction, a new trough before the
end, equal troughs, completed and open recoveries, a continuously falling
series, preservation of a prior longer recovery and unchanged drawdown
results. The patch applies directly to the official 0.91.0 tag.

Disable this patch once a supported upstream release contains an equivalent
correction and passes the reproduction and recovery regressions. Confirm
that both Custom widgets use the corrected upstream interval before
retiring the patch from the registry.

Requested by kibkib and implemented with Codex. The defect originates in
Portfolio Performance 0.91.0. No upstream issue or pull request has been
submitted.
