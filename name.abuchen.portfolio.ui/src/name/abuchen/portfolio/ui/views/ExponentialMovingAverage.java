package name.abuchen.portfolio.ui.views;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

import com.google.common.primitives.Doubles;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartInterval;

public class ExponentialMovingAverage
{
    private int rangeEMA;
    private double smoothingFactor;
    private final List<SecurityPrice> prices;
    private final ToDoubleFunction<SecurityPrice> quote;
    private ChartInterval interval;
    private ChartLineSeriesAxes result;

    public ExponentialMovingAverage(int rangeEMA, Security security, ChartInterval interval)
    {
        this(rangeEMA, security == null ? List.of() : security.getPricesIncludingLatest(), interval, null);
    }

    ExponentialMovingAverage(int rangeEMA, List<SecurityPrice> prices, ChartInterval interval, ToDoubleFunction<SecurityPrice> quote)
    {
        this.rangeEMA = rangeEMA;
        this.smoothingFactor = 2.0 / (this.rangeEMA + 1);
        this.prices = prices;
        this.quote = quote;
        this.interval = Objects.requireNonNull(interval);

        this.result = new ChartLineSeriesAxes();

        calculateEMA();
    }

    /**
     * Returns the calculated Exponential Moving Average
     *
     * @return The ChartLineSeriesAxes contains the X and Y Axes of the
     *         generated EMA
     */
    public ChartLineSeriesAxes getEMA()
    {
        return this.result;
    }

    private double quoteValue(SecurityPrice price)
    {
        return quote == null ? price.getValue() / Values.Quote.divider() : quote.applyAsDouble(price);
    }

    /**
     * Calculates the Exponential Moving Average for the given range of days
     * from the given startDate
     * <p/>
     * Compared to the Simple Moving Average, the Exponential Moving Average
     * puts more emphasis on recent values and discounts older values faster.
     * <p/>
     * To calculate the EMA we also only need the previous EMA and a smoothing
     * factor which id derived from the number of days in the range.
     * 
     * <pre>
     *      smoothingFactor = 2 / ( range + 1 )
     *      EMA = ( value(t) * smoothingFactor ) + ( EMA(t-1) * ( 1 - smoothingFactor ) )
     * </pre>
     * 
     * Where range is the number of days to average and value(t) is the current
     * value, for example, the daily closing price
     * <p/>
     * The method returns an object containing the X and Y Axes of the generated
     * EMA
     */
    private void calculateEMA()
    {
        if (prices == null)
            return;

        int index = Collections.binarySearch(prices, new SecurityPrice(interval.getStart(), 0),
                        new SecurityPrice.ByDate());

        if (index < 0)
            index = -index - 1;

        if (index >= prices.size())
            return;

        List<LocalDate> datesEMA = new ArrayList<>();
        List<Double> valuesEMA = new ArrayList<>();

        // see the running EMA with the first value
        double ema = quoteValue(prices.get(index));

        for (int i = 0; i < prices.size(); i++) // NOSONAR
        {
            LocalDate date = prices.get(i).getDate();
            if (date.isAfter(interval.getEnd()))
                break;

            ema = (quoteValue(prices.get(i)) * smoothingFactor) + (ema * (1 - smoothingFactor));

            if (date.isBefore(interval.getStart()))
                continue;

            valuesEMA.add(ema);
            datesEMA.add(date);
        }

        result.setDates(datesEMA.toArray(new LocalDate[0]));
        result.setValues(Doubles.toArray(valuesEMA));
    }
}
