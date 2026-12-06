package name.abuchen.portfolio.ui.views.securitychart;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.ExchangeRateTimeSeries;
import name.abuchen.portfolio.money.MonetaryException;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.money.impl.EmptyExchangeRateTimeSeries;

/** A chart must distinguish a real rate of one from PP's valuation fallback. */
public final class ChartCurrencyConverter implements CurrencyConverter
{
    private record Lookup(String source, String target, LocalDate date)
    {
    }

    public static final class MissingRate extends MonetaryException
    {
        private static final long serialVersionUID = 1L;

        private final String source;
        private final String target;

        private MissingRate(String source, String target)
        {
            this.source = source;
            this.target = target;
        }

        public String getSource()
        {
            return source;
        }

        public String getTarget()
        {
            return target;
        }
    }

    private final ExchangeRateProviderFactory factory;
    private final String target;
    private final Map<Lookup, Optional<ExchangeRate>> rates;

    public ChartCurrencyConverter(ExchangeRateProviderFactory factory, String target)
    {
        this(factory, target, new HashMap<>());
    }

    private ChartCurrencyConverter(ExchangeRateProviderFactory factory, String target,
                    Map<Lookup, Optional<ExchangeRate>> rates)
    {
        this.factory = factory;
        this.target = target;
        this.rates = rates;
    }

    @Override
    public String getTermCurrency()
    {
        return target;
    }

    @Override
    public CurrencyConverter with(String currencyCode)
    {
        return target.equals(currencyCode) ? this : new ChartCurrencyConverter(factory, currencyCode, rates);
    }

    @Override
    public ExchangeRate getRate(LocalDate date, String source)
    {
        if (target.equals(source))
            return new ExchangeRate(date, BigDecimal.ONE);
        if (source == null)
            throw new MissingRate(null, target);

        return rates.computeIfAbsent(new Lookup(source, target, date),
                        key -> lookup(factory.getTimeSeries(key.source(), key.target()), key.date()))
                        .orElseThrow(() -> new MissingRate(source, target));
    }

    private static Optional<ExchangeRate> lookup(ExchangeRateTimeSeries series, LocalDate date)
    {
        if (series instanceof EmptyExchangeRateTimeSeries)
            return Optional.empty();

        try
        {
            // Validate each leg as well as the result. Two negative rates must
            // not look like a valid positive rate after chaining.
            for (var leg : series.getComposition())
            {
                if (lookup(leg, date).isEmpty())
                    return Optional.empty();
            }
            return series.lookupRate(date).filter(rate -> rate.getValue().signum() > 0);
        }
        catch (ArithmeticException e)
        {
            // An inverse rate can be undefined if the underlying quote is zero.
            return Optional.empty();
        }
    }

    public double convertQuote(LocalDate date, String source, long amount)
    {
        if (target.equals(source))
            return amount / Values.Quote.divider();

        double converted = BigDecimal.valueOf(amount, Values.Quote.precision())
                        .multiply(getRate(date, source).getValue()).doubleValue();
        if (!Double.isFinite(converted))
            throw new MissingRate(source, target);
        return converted;
    }
}
