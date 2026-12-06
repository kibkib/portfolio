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

public class SimpleMovingAverage
{
    private int rangeSMA;
    private final List<SecurityPrice> prices;
    private final ToDoubleFunction<SecurityPrice> quote;
    private ChartInterval interval;
    private ChartLineSeriesAxes result;

    public SimpleMovingAverage(int rangeSMA, Security security, ChartInterval interval)
    {
        this(rangeSMA, security == null ? List.of() : security.getPricesIncludingLatest(), interval, null);
    }

    SimpleMovingAverage(int rangeSMA, List<SecurityPrice> prices, ChartInterval interval, ToDoubleFunction<SecurityPrice> quote)
    {
        this.rangeSMA = rangeSMA;
        this.prices = prices;
        this.quote = quote;
        this.interval = Objects.requireNonNull(interval);

        this.result = new ChartLineSeriesAxes();

        calculateSMAInternal();
    }

    /**
     * Returns the calculated Simple Moving Average
     * 
     * @return The ChartLineSeriesAxes contains the X and Y Axes of the
     *         generated SMA
     */
    public ChartLineSeriesAxes getSMA()
    {
        return this.result;
    }

    /**
     * Calculates the Simple Moving Average for the given range of days from the
     * given startDate on The method returns an object containing the X and Y
     * Axes of the generated SMA
     */
    private void calculateSMAInternal()
    {
        if (prices == null || prices.size() < rangeSMA)
            return;

        int index = Collections.binarySearch(prices, new SecurityPrice(interval.getStart(), 0),
                        new SecurityPrice.ByDate());

        if (index < 0)
            index = -index - 1; // if price for start date not found, start with
                                // next date after the start date

        if (index >= prices.size())
            return; // if all price dates smaller than start date, don't
                    // calculate anything

        List<LocalDate> datesSMA = new ArrayList<>();
        List<Double> valuesSMA = new ArrayList<>();

        for (; index < prices.size(); index++) // NOSONAR
        {
            if (index < rangeSMA - 1)
                continue;

            LocalDate date = prices.get(index).getDate();
            if (date.isAfter(interval.getEnd()))
                break;

            List<SecurityPrice> filteredPrices = prices.subList(index - rangeSMA + 1, index + 1);
            double sma = quote == null ? calculateSma(filteredPrices)
                            : filteredPrices.stream().mapToDouble(quote).average().orElseThrow();

            valuesSMA.add(sma);
            datesSMA.add(date);
        }

        result.setDates(datesSMA.toArray(new LocalDate[0]));
        result.setValues(Doubles.toArray(valuesSMA));
    }

    public static Double calculateSma(List<SecurityPrice> prices)
    {
        long sum = prices.stream().mapToLong(SecurityPrice::getValue).sum();
        return sum / Values.Quote.divider() / prices.size();
    }

}
