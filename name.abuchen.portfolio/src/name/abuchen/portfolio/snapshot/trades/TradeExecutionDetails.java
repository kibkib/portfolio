package name.abuchen.portfolio.snapshot.trades;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;

/** Gross prices, fees and effective currency rates for the actual transactions of a trade. */
public record TradeExecutionDetails(Side purchases, Side sales)
{
    public record Side(Quote price, Money fees, BigDecimal exchangeRate)
    {
        private static final Side EMPTY = new Side(null, null, null);
    }

    private static class SideTotals
    {
        private long shares;
        private long grossInSecurityCurrency;
        private long grossInReportCurrency;
        private long fees;

        void add(PortfolioTransaction transaction, CurrencyConverter securityConverter,
                        CurrencyConverter reportConverter)
        {
            shares += transaction.getShares();
            grossInSecurityCurrency += transaction.getGrossValue(securityConverter).getAmount();
            grossInReportCurrency += transaction.getGrossValue(reportConverter).getAmount();
            fees += transaction.getUnitSum(Unit.Type.FEE, securityConverter).getAmount();
        }

        Side toDetails(String securityCurrency)
        {
            if (shares == 0)
                return Side.EMPTY;

            BigDecimal gross = BigDecimal.valueOf(grossInSecurityCurrency);
            long price = gross.movePointRight(Values.Quote.precisionDeltaToMoney() + Values.Share.precision())
                            .divide(BigDecimal.valueOf(shares), 0, RoundingMode.HALF_EVEN).longValue();
            BigDecimal exchangeRate = gross.signum() == 0 ? null
                            : BigDecimal.valueOf(grossInReportCurrency).divide(gross, MathContext.DECIMAL128);
            return new Side(Quote.of(securityCurrency, price), Money.of(securityCurrency, fees), exchangeRate);
        }
    }

    public static TradeExecutionDetails calculate(Trade trade, CurrencyConverter reportConverter)
    {
        String securityCurrency = trade.getSecurity().getCurrencyCode();
        if (securityCurrency == null)
            return new TradeExecutionDetails(Side.EMPTY, Side.EMPTY);

        var securityConverter = reportConverter.with(securityCurrency);
        var purchases = new SideTotals();
        var sales = new SideTotals();
        for (var pair : trade.getTransactions())
        {
            var transaction = pair.getTransaction();
            if (transaction.getShares() == 0)
                continue;

            SideTotals side = transaction.getType().isPurchase() ? purchases : sales;
            side.add(transaction, securityConverter, reportConverter);
        }

        return new TradeExecutionDetails(purchases.toDetails(securityCurrency), sales.toDetails(securityCurrency));
    }
}
