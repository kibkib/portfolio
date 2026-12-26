package name.abuchen.portfolio.snapshot.trades;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.number.IsCloseTo.closeTo;
import static org.junit.Assert.assertNotEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.Test;

import name.abuchen.portfolio.junit.AccountBuilder;
import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.math.IRR;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class TradeSecurityCurrencyTest
{
    private static final String EUR = "EUR";
    private static final String USD = "USD";
    private static final String CZK = "CZK";
    private static final double TOLERANCE = 1e-10;

    @Test
    public void preservesAllocatedPurchasesPartialSalesAndOpenValuationInEveryReportCurrency() throws Exception
    {
        var client = new Client();
        var security = new SecurityBuilder(EUR).addPrice("2015-01-09", Values.Quote.factorize(155)).addTo(client);
        var account = new AccountBuilder().deposit_("2015-01-01", 100000).addTo(client);
        new PortfolioBuilder(account).buy(security, "2015-01-02", Values.Share.factorize(1), 10150, 100, 50)
                        .buy(security, "2015-01-05", Values.Share.factorize(2), 25200, 200, 0)
                        .sell(security, "2015-01-09", Values.Share.factorize(2), 30000, 200, 400).addTo(client);
        addExchangeRates(client, EUR, USD, 1.2, 1.3, 1.1);
        addExchangeRates(client, EUR, CZK, 24, 23, 26);

        var expectedIrr = IRR.calculate(List.of(LocalDate.parse("2015-01-02"), LocalDate.parse("2015-01-05"),
                        LocalDate.parse("2015-01-09")), List.of(-101.5, -126.0, 300.0));
        for (String currency : List.of(CZK, EUR, USD))
        {
            client.setBaseCurrency(currency);
            var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), currency);
            var collector = new TradeCollector(client, converter);
            var trades = collector.collect(security);
            assertThat(trades.size(), is(2));
            var closedTrade = trades.stream().filter(Trade::isClosed).findFirst().orElseThrow();
            var openTrade = trades.stream().filter(trade -> !trade.isClosed()).findFirst().orElseThrow();
            var closed = closedTrade.inSecurityCurrency().orElseThrow();
            var open = openTrade.inSecurityCurrency().orElseThrow();

            assertThat(closed.getEntryValue(), is(Money.of(EUR, 22750)));
            assertThat(closed.getExitValue(), is(Money.of(EUR, 30000)));
            assertThat(closed.getReturn(), closeTo(30000d / 22750 - 1, TOLERANCE));
            assertThat(closed.getIRR(), closeTo(expectedIrr, TOLERANCE));
            assertThat(open.getEntryValue(), is(Money.of(EUR, 12600)));
            assertThat(open.getExitValue(), is(Money.of(EUR, 15500)));
            assertThat(open.getReturn(), closeTo(15500d / 12600 - 1, TOLERANCE));
            var expectedOpenIrr = IRR.calculate(List.of(LocalDate.parse("2015-01-05"), LocalDate.now()), List.of(-126.0, 155.0));
            assertThat(open.getIRR(), closeTo(expectedOpenIrr, TOLERANCE));

            var totals = new TradeTotals(new TradesGroupedByTaxonomy(null, trades, converter))
                            .inSecurityCurrency().orElseThrow();
            var expectedTotalIrr = IRR.calculate(List.of(LocalDate.parse("2015-01-02"), LocalDate.parse("2015-01-05"),
                            LocalDate.parse("2015-01-09"), LocalDate.now()), List.of(-101.5, -252.0, 300.0, 155.0));
            assertThat(totals.getTotalEntryValue(), is(Money.of(EUR, 35350)));
            assertThat(totals.getAverageReturn(), closeTo(10150d / 35350, TOLERANCE));
            assertThat(totals.getAverageIRR(), closeTo(expectedTotalIrr, TOLERANCE));
            assertThat(closedTrade.getEntryValue().getCurrencyCode(), is(currency));
            if (!EUR.equals(currency))
                assertNotEquals(closedTrade.getEntryValue().getAmount(), closed.getEntryValue().getAmount());
        }
    }

    @Test
    public void preservesSettlementRatesInNativeCashFlowsAndWeightedAggregates() throws Exception
    {
        var client = new Client();
        var usdSecurity = new SecurityBuilder(USD).addPrice("2015-01-09", Values.Quote.factorize(120)).addTo(client);
        var eurSecurity = new SecurityBuilder(EUR).addPrice("2015-01-09", Values.Quote.factorize(86)).addTo(client);
        var account = new AccountBuilder().deposit_("2015-01-01", 100000).addTo(client);
        var portfolio = new PortfolioBuilder(account)
                        .buy(usdSecurity, "2015-01-02", Values.Share.factorize(1), 8200, 100, 100)
                        .sell(usdSecurity, "2015-01-09", Values.Share.factorize(1), 9400, 100, 100)
                        .buy(eurSecurity, "2015-01-02", Values.Share.factorize(1), 8000)
                        .sell(eurSecurity, "2015-01-09", Values.Share.factorize(1), 8600).addTo(client);
        addExchangeRates(client, EUR, USD, 1.2, 1.3, 1.1);
        addExchangeRates(client, EUR, CZK, 24, 23, 26);
        portfolio.getTransactions().stream().filter(t -> t.getSecurity() == usdSecurity).forEach(t -> {
            boolean buy = t.getType() == PortfolioTransaction.Type.BUY;
            t.addUnit(new Unit(Unit.Type.GROSS_VALUE, Money.of(EUR, buy ? 8000 : 9600),
                            Money.of(USD, buy ? 10000 : 12000), new BigDecimal("0.8")));
        });

        var converter = new CurrencyConverterImpl(new ExchangeRateProviderFactory(client), EUR);
        var collector = new TradeCollector(client, converter);
        var trade = collector.collect(usdSecurity).get(0);
        var nativeTrade = trade.inSecurityCurrency().orElseThrow();
        assertThat(nativeTrade.getEntryValue(), is(Money.of(USD, 10250)));
        assertThat(nativeTrade.getExitValue(), is(Money.of(USD, 11750)));

        var category = new TradeCategory(new Classification(null, "test", "Industry"), converter);
        category.addTrade(trade, 0.5);
        var weighted = category.inSecurityCurrency().orElseThrow();
        assertThat(weighted.getTotalEntryValue(), is(Money.of(USD, 5125)));
        assertThat(weighted.getTotalExitValue(), is(Money.of(USD, 5875)));
        assertThat(weighted.getAverageReturn(), closeTo(nativeTrade.getReturn(), TOLERANCE));
        assertThat(weighted.getAverageIRR(), closeTo(nativeTrade.getIRR(), TOLERANCE));

        var otherTrade = collector.collect(eurSecurity).get(0);
        var totals = new TradeTotals(new TradesGroupedByTaxonomy(null, List.of(trade), converter));
        assertThat(totals.inSecurityCurrency().orElseThrow().getAverageIRR(), closeTo(nativeTrade.getIRR(), TOLERANCE));
        var mixedTotals = new TradeTotals(new TradesGroupedByTaxonomy(null, List.of(trade, otherTrade), converter));
        assertThat(mixedTotals.inSecurityCurrency().isEmpty(), is(true));

        category.addTrade(otherTrade, 1.0);
        assertThat(category.inSecurityCurrency().isEmpty(), is(true));
        assertThat(category.getTotalEntryValue().getCurrencyCode(), is(EUR));

        // The entire USD trade is translated at the final USD/EUR rate of 1/1.1.
        var buyDate = LocalDate.parse("2015-01-02");
        var sellDate = LocalDate.parse("2015-01-09");
        var expectedMixedIrr = IRR.calculate(List.of(buyDate, sellDate), List.of(-173.18, 192.82));
        var expectedWeightedIrr = IRR.calculate(List.of(buyDate, sellDate), List.of(-126.59, 139.41));
        var mixedCategory = category.withoutFxEffect().orElseThrow();
        assertThat(mixedCategory.getAverageReturn(), closeTo(1282d / 12659, TOLERANCE));
        assertThat(mixedCategory.getAverageIRR(), closeTo(expectedWeightedIrr, TOLERANCE));

        for (String reportCurrency : List.of(CZK, EUR, USD))
        {
            client.setBaseCurrency(reportCurrency);
            var reportConverter = converter.with(reportCurrency);
            var reportCollector = new TradeCollector(client, reportConverter);
            var rows = List.of(reportCollector.collect(usdSecurity).get(0), reportCollector.collect(eurSecurity).get(0));
            var reportTotals = new TradeTotals(new TradesGroupedByTaxonomy(null, rows, reportConverter));
            assertThat(reportTotals.inSecurityCurrency().isEmpty(), is(true));
            var fxNeutral = reportTotals.withoutFxEffect().orElseThrow();
            assertThat(fxNeutral.getAverageReturn(), closeTo(1964d / 17318, TOLERANCE));
            assertThat(fxNeutral.getAverageIRR(), closeTo(expectedMixedIrr, TOLERANCE));
        }
    }

    private static void addExchangeRates(Client client, String source, String target, double... rates)
    {
        var security = new Security(source + "/" + target, source);
        security.setTargetCurrencyCode(target);
        var dates = List.of(LocalDate.parse("2015-01-02"), LocalDate.parse("2015-01-05"), LocalDate.parse("2015-01-09"));
        for (int i = 0; i < rates.length; i++)
            security.addPrice(new SecurityPrice(dates.get(i), Values.Quote.factorize(rates[i])));
        client.addSecurity(security);
    }
}
