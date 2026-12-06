package name.abuchen.portfolio.ui.views;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.CostMethod;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.ExchangeRateTimeSeries;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.money.impl.ChainedExchangeRateTimeSeries;
import name.abuchen.portfolio.money.impl.ExchangeRateTimeSeriesImpl;
import name.abuchen.portfolio.money.impl.InverseExchangeRateTimeSeries;
import name.abuchen.portfolio.snapshot.filter.ClientSecurityFilter;
import name.abuchen.portfolio.snapshot.filter.PortfolioClientFilter;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.chart.TimelineSeriesModel.TooltipDetail;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ChartInterval;
import name.abuchen.portfolio.ui.views.SecuritiesChart.ConvertedQuoteSeries;
import name.abuchen.portfolio.ui.views.securitychart.ChartCurrencyConverter;
import name.abuchen.portfolio.ui.views.securitychart.ChartCurrencyConverter.MissingRate;

@SuppressWarnings("nls")
public class SecurityChartCurrencyTest
{
    private static final LocalDate DATE = LocalDate.of(2024, 1, 5);
    private static final double EPSILON = 1e-12;

    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void storesOneCurrencyPerFileIndependentlyOfReportCurrency() throws IOException
    {
        Client client = new Client();
        assertNull(SecuritiesChart.getPreferredCurrency(client));
        assertTrue(SecuritiesChart.savePreferredCurrency(client, "USD"));
        assertFalse(SecuritiesChart.savePreferredCurrency(client, "USD"));
        client.setBaseCurrency("CZK");

        var file = temp.newFile("chart-currency.xml");
        ClientFactory.save(client, file);
        var reopened = ClientFactory.load(file, null, new NullProgressMonitor());
        assertEquals("USD", SecuritiesChart.getPreferredCurrency(reopened));
        assertEquals("CZK", reopened.getBaseCurrency());
        assertNull(SecuritiesChart.getPreferredCurrency(new Client()));
        assertTrue(SecuritiesChart.savePreferredCurrency(reopened, null));
        assertNull(SecuritiesChart.getPreferredCurrency(reopened));
    }

    @Test
    public void originalQuoteDetailsUseStoredPrecisionAndThePointIndex()
    {
        var dates = new LocalDate[] { DATE, DATE.plusDays(2), DATE.plusDays(3) };
        long first = Values.Quote.factorize(0.01234567);
        long second = Values.Quote.factorize(123.45678901);
        var original = new long[] { first, second, 8_765_432_100_123_456_789L };
        var series = new ConvertedQuoteSeries(dates, new double[] { 0.01, 111.0, 8e10 }, original, "USD", null,
                        "EUR");

        assertEquals(List.of(new TooltipDetail(Messages.SecuritiesChart_QuoteInOriginalCurrency,
                        Values.Quote.format("USD", first))), series.getTooltipDetails(0));
        assertEquals(List.of(new TooltipDetail(Messages.SecuritiesChart_QuoteInOriginalCurrency,
                        Values.Quote.format("USD", second))), series.getTooltipDetails(1));
        String exactAmount = new DecimalFormat(Values.Quote.pattern()).format(new BigDecimal("87654321001.23456789"));
        assertEquals(List.of(new TooltipDetail(Messages.SecuritiesChart_QuoteInOriginalCurrency,
                        "USD " + exactAmount)), series.getTooltipDetails(2));
        assertTrue(SecuritiesChart.showsOriginalQuote("USD", "EUR"));
        assertFalse(SecuritiesChart.showsOriginalQuote("EUR", "EUR"));
        assertFalse(SecuritiesChart.showsOriginalQuote("USD", null));
        assertFalse(SecuritiesChart.showsOriginalQuote(null, "EUR"));
    }

    @Test
    public void comparisonGroupsConvertedAndOriginalQuotesUnderThePercentage()
    {
        var date = DATE.plusDays(2);
        var dates = new LocalDate[] { DATE, date };
        var source = new long[] { Values.Quote.factorize(100), Values.Quote.factorize(110) };
        var series = new ConvertedQuoteSeries(dates, new double[] { 0, (88.0 / 90) - 1 },
                        source, "USD", new double[] { 90, 88 }, "EUR");
        var details = series.getTooltipDetails(1);

        assertEquals(2, details.size());
        assertEquals(new TooltipDetail(Messages.ColumnQuote, MessageFormat.format(Messages.TooltipQuoteAtDate,
                        Values.Quote.format(Values.Quote.factorize(88)) + " EUR", Values.Date.format(date))),
                        details.get(0));
        assertEquals(new TooltipDetail(Messages.SecuritiesChart_QuoteInOriginalCurrency,
                        Values.Quote.format("USD", source[1])), details.get(1));
    }

    @Test
    public void usesUserSeriesAndEachQuoteDateWithoutRounding()
    {
        Client client = new Client();
        Security rate = exchangeRate(client, "USD", "EUR");
        rate.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(0.90)));
        rate.addPrice(new SecurityPrice(DATE.plusDays(3), Values.Quote.factorize(0.80)));

        var factory = new ExchangeRateProviderFactory(client);
        var chart = new ChartCurrencyConverter(factory, "EUR");
        var report = new CurrencyConverterImpl(factory, "EUR");
        long lowPrice = Values.Quote.factorize(0.01234567);
        assertEquals(0.011111103, chart.convertQuote(DATE, "USD", lowPrice), EPSILON);
        assertEquals(90, chart.convertQuote(DATE, "USD", Values.Quote.factorize(100)), EPSILON);
        assertEquals(88, chart.convertQuote(DATE.plusDays(3), "USD", Values.Quote.factorize(110)), EPSILON);
        assertEquals(-0.0222222222222222, SecuritiesChart.relativeChange(88, 90), EPSILON);
        Security pounds = exchangeRate(client, "GBP", "EUR");
        pounds.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(1.20)));
        pounds.addPrice(new SecurityPrice(DATE.plusDays(3), Values.Quote.factorize(1.00)));
        assertEquals(0, SecuritiesChart.relativeChange(
                        chart.convertQuote(DATE.plusDays(3), "GBP", Values.Quote.factorize(60)),
                        chart.convertQuote(DATE, "GBP", Values.Quote.factorize(50))), EPSILON);
        assertEquals(report.getRate(DATE, "USD"), chart.getRate(DATE, "USD"));
        assertEquals(0.90, chart.getRate(DATE.plusDays(2), "USD").getValue().doubleValue(), EPSILON);
        assertEquals(0.90, chart.getRate(DATE.minusDays(1), "USD").getValue().doubleValue(), EPSILON);
        assertEquals(0.01234567, chart.convertQuote(DATE, "EUR", lowPrice), EPSILON);

        rate.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(0.95)));
        assertEquals(95, new ChartCurrencyConverter(factory, "EUR")
                        .convertQuote(DATE, "USD", Values.Quote.factorize(100)), EPSILON);
    }

    @Test
    public void distinguishesMissingEmptyAndRealRateOfOne()
    {
        Client client = new Client();
        var factory = new ExchangeRateProviderFactory(client);
        assertThrows(MissingRate.class, () -> new ChartCurrencyConverter(factory, "EUR").getRate(DATE, "SAR"));

        Security rate = exchangeRate(client, "SAR", "EUR");
        assertThrows(MissingRate.class, () -> new ChartCurrencyConverter(factory, "EUR").getRate(DATE, "SAR"));
        rate.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(1)));
        assertEquals(1, new ChartCurrencyConverter(factory, "EUR").getRate(DATE, "SAR").getValue().doubleValue(),
                        EPSILON);
    }

    @Test
    public void checksBothLegsOfAChainAndRejectsAnInvalidInverse()
    {
        Client client = new Client();
        Security first = exchangeRate(client, "SAR", "USD");
        first.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(0.5)));
        Security second = exchangeRate(client, "USD", "CZK");

        var factory = new ExchangeRateProviderFactory(client);
        assertThrows(MissingRate.class, () -> new ChartCurrencyConverter(factory, "CZK").getRate(DATE, "SAR"));
        second.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(25)));
        var chart = new ChartCurrencyConverter(factory, "CZK");
        assertEquals(1250, chart.convertQuote(DATE, "SAR", Values.Quote.factorize(100)), EPSILON);

        var zero = new ExchangeRateTimeSeriesImpl(null, "EUR", "SAR");
        zero.addRate(new ExchangeRate(DATE, BigDecimal.ZERO));
        var inverse = new InverseExchangeRateTimeSeries(zero);
        assertThrows(MissingRate.class, () -> converterFor(inverse).getRate(DATE, "SAR"));

        var valid = new ExchangeRateTimeSeriesImpl(null, "EUR", "SAR");
        valid.addRate(new ExchangeRate(DATE, new BigDecimal("1.25")));
        var validInverse = new InverseExchangeRateTimeSeries(valid);
        assertEquals(80, converterFor(validInverse).convertQuote(DATE, "SAR", Values.Quote.factorize(100)), EPSILON);
    }

    @Test
    public void cachesDateSpecificSuccessAndFailureDuringOneRender()
    {
        var calls = new ArrayList<LocalDate>();
        var sparse = new ExchangeRateTimeSeriesImpl(null, "USD", "EUR")
        {
            @Override
            public Optional<ExchangeRate> lookupRate(LocalDate date)
            {
                calls.add(date);
                return date.equals(DATE) ? Optional.of(new ExchangeRate(date, new BigDecimal("0.90")))
                                : Optional.empty();
            }
        };
        var chart = converterFor(sparse);
        var nextDay = DATE.plusDays(1);
        assertEquals(90, chart.convertQuote(DATE, "USD", Values.Quote.factorize(100)), EPSILON);
        assertEquals(81, chart.convertQuote(DATE, "USD", Values.Quote.factorize(90)), EPSILON);
        assertThrows(MissingRate.class, () -> chart.getRate(nextDay, "USD"));
        assertThrows(MissingRate.class, () -> chart.getRate(nextDay, "USD"));
        assertEquals(List.of(DATE, nextDay), calls);

        var fixed = new ExchangeRateTimeSeriesImpl(null, "SAR", "USD");
        fixed.addRate(new ExchangeRate(DATE, BigDecimal.ONE));
        var chained = converterFor(new ChainedExchangeRateTimeSeries(fixed, sparse));
        assertEquals(0.90, chained.getRate(DATE, "SAR").getValue().doubleValue(), EPSILON);
        assertThrows(MissingRate.class, () -> chained.getRate(nextDay, "SAR"));

        fixed.addRate(new ExchangeRate(nextDay, BigDecimal.ONE.negate()));
        var negative = new ExchangeRateTimeSeriesImpl(null, "USD", "EUR");
        negative.addRate(new ExchangeRate(nextDay, BigDecimal.ONE.negate()));
        var invalidChain = converterFor(new ChainedExchangeRateTimeSeries(fixed, negative));
        assertThrows(MissingRate.class, () -> invalidChain.getRate(nextDay, "SAR"));
    }

    @Test
    public void allIndicatorsUseConvertedPricesAndTheirHistory()
    {
        List<SecurityPrice> nativePrices = new ArrayList<>();
        List<SecurityPrice> targetPrices = new ArrayList<>();
        for (int i = 0; i < 80; i++)
        {
            LocalDate date = DATE.plusDays(i);
            nativePrices.add(new SecurityPrice(date, Values.Quote.factorize(100)));
            targetPrices.add(new SecurityPrice(date, Values.Quote.factorize(90 + i % 7)));
        }
        ToDoubleFunction<SecurityPrice> value = price -> 90 + (price.getDate().toEpochDay() - DATE.toEpochDay()) % 7;
        var interval = new ChartInterval(DATE.plusDays(28), DATE.plusDays(79));

        var sma = new SimpleMovingAverage(5, nativePrices, interval, value).getSMA();
        assertSameSeries(new SimpleMovingAverage(5, targetPrices, interval, null).getSMA(), sma);
        assertEquals(93.6, sma.getValues()[0], EPSILON);
        assertSameSeries(new ExponentialMovingAverage(5, targetPrices, interval, null).getEMA(),
                        new ExponentialMovingAverage(5, nativePrices, interval, value).getEMA());

        var expectedBands = new BollingerBands(20, 2, targetPrices, interval, null);
        var bands = new BollingerBands(20, 2, nativePrices, interval, value);
        assertSameSeries(expectedBands.getLowerBand(), bands.getLowerBand());
        assertSameSeries(expectedBands.getMiddleBand(), bands.getMiddleBand());
        assertSameSeries(expectedBands.getUpperBand(), bands.getUpperBand());

        var expectedMacd = new MovingAverageConvergenceDivergence(targetPrices, interval, null);
        var macd = new MovingAverageConvergenceDivergence(nativePrices, interval, value);
        assertSameSeries(expectedMacd.getMacdLine().orElseThrow(), macd.getMacdLine().orElseThrow());
        assertSameSeries(expectedMacd.getSignalLine().orElseThrow(), macd.getSignalLine().orElseThrow());
    }

    @Test
    public void transactionCostAndDividendUseRecordedAmountsWhereApplicable()
    {
        Client client = new Client();
        Security exchange = exchangeRate(client, "USD", "EUR");
        exchange.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(0.80)));
        Security security = new Security();
        security.setCurrencyCode("USD");
        security.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(100)));
        client.addSecurity(security);
        Account account = new Account();
        account.setCurrencyCode("EUR");
        client.addAccount(account);
        Portfolio portfolio = new Portfolio();
        portfolio.setReferenceAccount(account);
        client.addPortfolio(portfolio);

        var first = transaction(security, DATE, 900, PortfolioTransaction.Type.DELIVERY_INBOUND);
        first.addUnit(new Unit(Unit.Type.GROSS_VALUE, first.getMonetaryAmount(), money("USD", 1000),
                        new BigDecimal("0.90")));
        portfolio.addTransaction(first);
        portfolio.addTransaction(transaction(security, DATE.plusDays(1), 1000, PortfolioTransaction.Type.DELIVERY_INBOUND));
        portfolio.addTransaction(transaction(security, DATE.plusDays(2), 1100, PortfolioTransaction.Type.DELIVERY_OUTBOUND));

        var factory = new ExchangeRateProviderFactory(client);
        var euros = new ChartCurrencyConverter(factory, "EUR");
        var dollars = new ChartCurrencyConverter(factory, "USD");
        assertEquals(Values.Quote.factorize(90), first.getGrossPricePerShare(euros).getAmount());
        assertEquals(Values.Quote.factorize(100), first.getGrossPricePerShare(dollars).getAmount());

        Portfolio excluded = new Portfolio();
        excluded.setReferenceAccount(account);
        excluded.addTransaction(transaction(security, DATE, 700, PortfolioTransaction.Type.DELIVERY_INBOUND));
        client.addPortfolio(excluded);

        var filteredAccounts = new PortfolioClientFilter(portfolio, account).filter(client);
        var securityFilter = new ClientSecurityFilter(security);
        var filtered = securityFilter.filter(filteredAccounts);
        var end = DATE.plusDays(3);
        assertEquals(100, SecuritiesChart.getPurchasePrice(filtered, euros, end, security, CostMethod.FIFO)
                        .orElseThrow(), EPSILON);
        assertEquals(95, SecuritiesChart.getPurchasePrice(filtered, euros, end, security, CostMethod.MOVING_AVERAGE)
                        .orElseThrow(), EPSILON);
        assertEquals(85, SecuritiesChart.getPurchasePrice(securityFilter.filter(client), euros, end, security,
                        CostMethod.FIFO).orElseThrow(), EPSILON);
        assertThrows(MissingRate.class, () -> SecuritiesChart.getPurchasePrice(filtered,
                        new ChartCurrencyConverter(factory, "SAR"), end, security, CostMethod.FIFO));
        assertThrows(MissingRate.class, () -> SecuritiesChart.getPurchasePrice(filtered,
                        new ChartCurrencyConverter(factory, "SAR"), end, security, CostMethod.MOVING_AVERAGE));
        assertThrows(MissingRate.class, () -> first.getGrossPricePerShare(new ChartCurrencyConverter(factory, "SAR")));

        var dividend = new AccountTransaction();
        dividend.setType(AccountTransaction.Type.DIVIDENDS);
        dividend.setDateTime(DATE.atStartOfDay());
        dividend.setSecurity(security);
        dividend.setMonetaryAmount(money("EUR", 9));
        dividend.addUnit(new Unit(Unit.Type.GROSS_VALUE, money("EUR", 9), money("USD", 10), new BigDecimal("0.90")));
        assertEquals(money("EUR", 9), SecuritiesChart.getDividendGrossValue(dividend, euros));
        assertEquals(money("USD", 10), SecuritiesChart.getDividendGrossValue(dividend, dollars));
        assertThrows(MissingRate.class,
                        () -> SecuritiesChart.getDividendGrossValue(dividend, new ChartCurrencyConverter(factory, "SAR")));

        long limit = Values.Quote.factorize(115);
        assertEquals(92, euros.convertQuote(DATE, "USD", limit), EPSILON);
        assertEquals(Values.Quote.factorize(100), security.getPrices().getFirst().getValue());
    }

    private static Security exchangeRate(Client client, String source, String target)
    {
        Security security = new Security();
        security.setCurrencyCode(source);
        security.setTargetCurrencyCode(target);
        client.addSecurity(security);
        return security;
    }

    private static ChartCurrencyConverter converterFor(ExchangeRateTimeSeries series)
    {
        return new ChartCurrencyConverter(new ExchangeRateProviderFactory(new Client())
        {
            @Override
            public ExchangeRateTimeSeries getTimeSeries(String source, String target)
            {
                return series;
            }
        }, series.getTermCurrency());
    }

    private static PortfolioTransaction transaction(Security security, LocalDate date, long amount,
                    PortfolioTransaction.Type type)
    {
        return new PortfolioTransaction(date.atStartOfDay(), "EUR", money("EUR", amount).getAmount(), security,
                        Values.Share.factorize(10), type, 0, 0);
    }

    private static Money money(String currency, long amount)
    {
        return Money.of(currency, Values.Money.factorize(amount));
    }

    private static void assertSameSeries(ChartLineSeriesAxes expected, ChartLineSeriesAxes actual)
    {
        assertArrayEquals(expected.getDates(), actual.getDates());
        assertArrayEquals(expected.getValues(), actual.getValues(), EPSILON);
    }
}
