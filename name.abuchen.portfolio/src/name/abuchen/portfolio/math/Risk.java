package name.abuchen.portfolio.math;

import java.time.LocalDate;
import java.util.Objects;
import java.util.function.IntPredicate;

import name.abuchen.portfolio.util.Interval;

/**
 * The Risk class encapsulates financial risk metrics including drawdown and
 * volatility.
 * <p>
 * The Drawdown class calculates the maximum drawdown, the duration of the
 * drawdown, and the recovery time for a given series of asset values over time.
 * <p>
 * The Volatility class calculates standard deviation and semi-deviation of
 * asset returns, which are key measures of an asset's risk and return profile.
 */

public final class Risk
{

    /**
     * The Drawdown class calculates the drawdown metrics for a series of asset
     * values.
     * <p>
     * Drawdown represents the decline from a historical peak in some variable
     * (typically the value of an investment), and is usually quoted as a
     * percentage. This class provides methods to get the maximum drawdown, the
     * interval of the maximum drawdown, the maximum drawdown duration, and the
     * longest recovery time.
     */
    public static class Drawdown
    {
        private double maxDD;
        private Interval maxDDDuration;
        private Interval intervalMaxDD;
        private Interval recoveryTime;
        private Interval maxDeclineDuration;
        private boolean maxDeclineOngoing;
        private boolean maxDrawdownOngoing;
        private boolean recoveryOngoing;
        private double[] drawdownDataSerie;

        public Drawdown(double[] values, LocalDate[] dates, int startAt)
        {
            if (values.length != dates.length)
                throw new IllegalArgumentException("Values and dates mismatch: " + values.length + " != " + dates.length); //$NON-NLS-1$ //$NON-NLS-2$

            if (startAt >= values.length)
                throw new IllegalArgumentException("Unable to start at " + startAt + ": Values only contains "  + values.length + " elements"); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$

            double peak = values[startAt] + 1;
            double bottom = values[startAt] + 1;
            LocalDate lastPeakDate = dates[startAt];
            LocalDate lastBottomDate = dates[startAt];

            maxDD = 0;
            intervalMaxDD = Interval.of(lastPeakDate, lastPeakDate);
            maxDDDuration = Interval.of(lastPeakDate, lastPeakDate);
            maxDeclineDuration = maxDDDuration;
            recoveryTime = Interval.of(lastBottomDate, lastPeakDate);
            Interval currentDrawdownDuration = null;
            Interval currentRecoveryTime = null;
            double recoveryBottom = 0;
            drawdownDataSerie = new double[values.length];

            for (int ii = startAt; ii < values.length; ii++)
            {
                double value = values[ii] + 1;
                currentDrawdownDuration = Interval.of(lastPeakDate, dates[ii]);

                boolean newPeak = value > peak;
                if (newPeak)
                {
                    recordDecline(lastPeakDate, lastBottomDate, false);
                    peak = value;
                    lastPeakDate = dates[ii];
                    drawdownDataSerie[ii] = 0;

                    lastBottomDate = dates[ii];
                    bottom = value;
                }
                else
                {
                    double drawdown = (peak - value) / peak;
                    drawdownDataSerie[ii] = -drawdown;
                    if (drawdown > maxDD)
                    {
                        maxDD = drawdown;
                        intervalMaxDD = Interval.of(lastPeakDate, dates[ii]);
                    }

                    if (value < bottom)
                    {
                        bottom = value;
                        lastBottomDate = dates[ii];
                        currentRecoveryTime = Interval.of(lastBottomDate, dates[ii]);
                    }
                }

                // A recovery belongs to a negative drawdown episode. The
                // first return to zero completes it; later zero days are not
                // recovery time, even when the previous high is only matched.
                double drawdown = drawdownDataSerie[ii];
                if (drawdown < 0)
                {
                    if (drawdown < recoveryBottom)
                    {
                        recoveryBottom = drawdown;
                        currentRecoveryTime = Interval.of(dates[ii], dates[ii]);
                    }
                    else
                    {
                        currentRecoveryTime = Interval.of(currentRecoveryTime.getStart(), dates[ii]);
                    }
                }
                else if (drawdown == 0)
                {
                    if (currentRecoveryTime != null)
                    {
                        var completedRecovery = Interval.of(currentRecoveryTime.getStart(), dates[ii]);
                        if (completedRecovery.isLongerThan(recoveryTime))
                            recoveryTime = completedRecovery;
                    }
                    currentRecoveryTime = null;
                    recoveryBottom = 0;
                }

                if (currentDrawdownDuration != null && currentDrawdownDuration.isLongerThan(maxDDDuration))
                {
                    maxDDDuration = currentDrawdownDuration;
                    maxDrawdownOngoing = !newPeak && bottom < peak;
                }
            }

            recordDecline(lastPeakDate, lastBottomDate, true);
            if (currentRecoveryTime != null && currentRecoveryTime.isLongerThan(recoveryTime))
            {
                recoveryTime = currentRecoveryTime;
                recoveryOngoing = true;
            }
        }

        private void recordDecline(LocalDate peak, LocalDate bottom, boolean ongoing)
        {
            Interval decline = Interval.of(peak, bottom);
            if (decline.isLongerThan(maxDeclineDuration))
            {
                maxDeclineDuration = decline;
                maxDeclineOngoing = ongoing;
            }
        }

        public Interval getMaxDeclineDuration()
        {
            return maxDeclineDuration;
        }

        public boolean isMaxDeclineOngoing()
        {
            return maxDeclineOngoing;
        }

        public boolean isMaxDrawdownOngoing()
        {
            return maxDrawdownOngoing;
        }

        public boolean isRecoveryOngoing()
        {
            return recoveryOngoing;
        }

        public Interval getLongestRecoveryTime()
        {
            return recoveryTime;
        }

        public double getMaxDrawdown()
        {
            return maxDD;
        }

        public Interval getIntervalOfMaxDrawdown()
        {
            return intervalMaxDD;
        }

        public Interval getMaxDrawdownDuration()
        {
            return maxDDDuration;
        }

        public double[] getMaxDrawdownSerie()
        {
            return drawdownDataSerie;
        }
    }

    public static class Volatility
    {
        private static final int TRADING_DAYS_PER_YEAR = 252;

        private final double stdDeviation;
        private final double semiDeviation;
        private final double annualizedStdDeviation;
        private final int count;

        public Volatility(double[] returns, IntPredicate filter)
        {
            Objects.requireNonNull(returns);

            double tempStandard = 0;
            double tempSemi = 0;
            int count = 0;

            double averageLogReturn = logAverage(returns, filter);

            for (int ii = 0; ii < returns.length; ii++)
            {
                if (!filter.test(ii))
                    continue;

                double logReturn = Math.log(1 + returns[ii]);
                double add = Math.pow(logReturn - averageLogReturn, 2);

                tempStandard += add;
                count++;

                if (logReturn < averageLogReturn)
                    tempSemi += add;
            }

            this.count = count;

            if (count <= 1)
            {
                stdDeviation = 0d;
                semiDeviation = 0d;
                annualizedStdDeviation = 0d;
            }
            else
            {
                stdDeviation = Math.sqrt(tempStandard / (count - 1) * count);
                semiDeviation = Math.sqrt(tempSemi / (count - 1) * count);
                annualizedStdDeviation = Math.sqrt(tempStandard / (count - 1) * TRADING_DAYS_PER_YEAR);
            }
        }

        private double logAverage(double[] returns, IntPredicate filter)
        {
            double sum = 0;
            int count = 0;

            for (int ii = 0; ii < returns.length; ii++)
            {
                if (!filter.test(ii))
                    continue;

                sum += Math.log(1 + returns[ii]);
                count++;
            }

            return count == 0 ? 0 : sum / count;
        }

        /**
         * How many returns the filter accepted. With fewer than two, both
         * deviations are 0 - not a measured absence of risk, but nothing to
         * measure a spread from.
         */
        public int getCount()
        {
            return count;
        }

        public double getStandardDeviation()
        {
            return stdDeviation;
        }

        /**
         * Returns the annualized standard deviation: the standard deviation of
         * the daily returns scaled to one year by the square root of the number
         * of trading days per year (252). In contrast to
         * {@link #getStandardDeviation()}, which scales to the length of the
         * reporting period, this value is independent of the period and
         * therefore comparable across periods and with externally quoted
         * (annualized) volatility figures.
         */
        public double getAnnualizedStandardDeviation()
        {
            return annualizedStdDeviation;
        }

        public double getSemiDeviation()
        {
            return semiDeviation;
        }

        public double getExpectedSemiDeviation()
        {
            return stdDeviation / Math.sqrt(2);
        }

        public String getNormalizedSemiDeviationComparison()
        {
            double expectedSemiDeviation = getExpectedSemiDeviation();
            if (expectedSemiDeviation > semiDeviation)
                return ">"; //$NON-NLS-1$
            else if (expectedSemiDeviation < semiDeviation)
                return "<"; //$NON-NLS-1$
            return "="; //$NON-NLS-1$
        }
    }

    private Risk()
    {
    }
}
