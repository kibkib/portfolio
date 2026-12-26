package name.abuchen.portfolio.ui.views.dataseries;

import java.time.LocalDate;

import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.CurrencyNeutralIndex;
import name.abuchen.portfolio.snapshot.PerformanceIndex;

/** Period-scoped results shared by the currency performance indicators and charts. */
public final class CurrencyPerformanceSeries
{
    public enum Metric
    {
        TTWROR, POINTS_EFFECT, ABSOLUTE, ABSOLUTE_EFFECT;

        public boolean isPercentage()
        {
            return this == TTWROR || this == POINTS_EFFECT;
        }
    }

    public record Series(LocalDate[] dates, double[] values)
    {
    }

    private final PerformanceIndex standard;
    private PerformanceIndex neutral;
    private Double neutralIrr;
    private long[] actualAmounts;
    private long[] neutralAmounts;

    CurrencyPerformanceSeries(PerformanceIndex standard)
    {
        this.standard = standard;
    }

    public static boolean supports(DataSeries series)
    {
        return switch (series.getType())
        {
            case CLIENT, CLIENT_PRETAX, SECURITY, PORTFOLIO, PORTFOLIO_PRETAX, PORTFOLIO_PLUS_ACCOUNT,
                            PORTFOLIO_PLUS_ACCOUNT_PRETAX, ACCOUNT, ACCOUNT_PRETAX, CLASSIFICATION, CLIENT_FILTER,
                            CLIENT_FILTER_PRETAX -> true;
            default -> false;
        };
    }

    private PerformanceIndex neutral()
    {
        if (neutral == null)
            neutral = CurrencyNeutralIndex.calculateIndex(standard);
        return neutral;
    }

    public synchronized double percentage(Metric metric)
    {
        double value = neutral().getFinalAccumulatedPercentage();
        return metric == Metric.POINTS_EFFECT ? standard.getFinalAccumulatedPercentage() - value : value;
    }

    public synchronized double irr()
    {
        if (neutralIrr == null)
            neutralIrr = CurrencyNeutralIndex.calculateIrr(standard);
        return neutralIrr;
    }

    public synchronized Money amount(Metric metric)
    {
        prepareAmounts();
        return Money.of(standard.getCurrency(), amountAt(metric, neutralAmounts.length - 1));
    }

    public synchronized Series series(Metric metric)
    {
        double[] values;
        if (metric.isPercentage())
        {
            values = neutral().getAccumulatedPercentage().clone();
            if (metric == Metric.POINTS_EFFECT)
            {
                var actual = standard.getAccumulatedPercentage();
                for (int day = 0; day < values.length; day++)
                    values[day] = actual[day] - values[day];
            }
        }
        else
        {
            prepareAmounts();
            values = new double[neutralAmounts.length];
            for (int day = 0; day < values.length; day++)
                values[day] = amountAt(metric, day) / Values.Amount.divider();
        }
        return new Series(standard.getDates(), values);
    }

    private void prepareAmounts()
    {
        if (neutralAmounts == null)
        {
            actualAmounts = standard.calculateDelta();
            neutralAmounts = neutral().calculateDelta();
        }
    }

    private long amountAt(Metric metric, int day)
    {
        return metric == Metric.ABSOLUTE_EFFECT ? actualAmounts[day] - neutralAmounts[day] : neutralAmounts[day];
    }
}
