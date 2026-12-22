package name.abuchen.portfolio.snapshot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.AccountTransferEntry;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.snapshot.filter.NativeCurrencyPerformance;
import name.abuchen.portfolio.util.Dates;

/** Reuses the index's daily return formula with closing rates and reconciled flows. */
public final class CurrencyNeutralIndex
{
    private CurrencyNeutralIndex()
    {
    }

    private static final class ClosingConverter implements CurrencyConverter
    {
        private final CurrencyConverter delegate;
        private final LocalDate end;
        private final Map<String, ExchangeRate> rates = new HashMap<>();

        private ClosingConverter(CurrencyConverter delegate, LocalDate end)
        {
            this.delegate = delegate;
            this.end = end;
        }

        @Override
        public String getTermCurrency()
        {
            return delegate.getTermCurrency();
        }

        @Override
        public ExchangeRate getRate(LocalDate date, String currencyCode)
        {
            return rates.computeIfAbsent(currencyCode, currency -> delegate.getRate(end, currency));
        }

        @Override
        public CurrencyConverter with(String currencyCode)
        {
            return getTermCurrency().equals(currencyCode) ? this : new ClosingConverter(delegate.with(currencyCode), end);
        }
    }

    public static double calculate(PerformanceIndex standard)
    {
        return calculateIndex(standard).getFinalAccumulatedPercentage();
    }

    public static PerformanceIndex calculateIndex(PerformanceIndex standard)
    {
        var historical = standard.getCurrencyConverter();
        var interval = standard.getReportInterval().capEnd(LocalDate.now());
        var fixed = new ClosingConverter(historical, interval.getEnd());
        var index = new ClientIndex(standard.getClient(), fixed, interval);
        index.calculate(new ArrayList<>(), current -> reconcile(current, historical));
        return index;
    }

    private static void reconcile(ClientIndex index, CurrencyConverter historical)
    {
        var interval = index.getReportInterval();
        var fixed = index.getCurrencyConverter();
        var accountTransactions = new HashSet<AccountTransaction>();
        index.getClient().getAccounts().forEach(account -> account.getTransactions().stream()
                        .filter(t -> interval.contains(t.getDateTime())).forEach(accountTransactions::add));

        for (var account : accountTransactions)
        {
            var date = account.getDateTime().toLocalDate();
            int day = Dates.daysBetween(interval.getStart(), date);
            if (account.getType() == AccountTransaction.Type.TRANSFER_IN
                            && account.getCrossEntry() instanceof AccountTransferEntry transfer
                            && accountTransactions.contains(transfer.getSourceTransaction()))
            {
                var source = transfer.getSourceTransaction();
                if (!source.getCurrencyCode().equals(account.getCurrencyCode()))
                {
                    // Reconcile principal only; charges remain in the net account movements.
                    long paid = fixed.convert(date, source.getGrossValue()).getAmount();
                    long received = fixed.convert(date, account.getGrossValue()).getAmount();
                    index.outboundTransferals[day] += paid - received;
                }
            }
            else if (account.getSecurity() != null)
            {
                int direction = switch (account.getType())
                {
                    case DIVIDENDS, TAX_REFUND, FEES_REFUND -> 1;
                    case TAXES, FEES -> -1;
                    default -> 0;
                };
                if (direction == 0)
                    continue;
                var nativeConverter = historical.with(account.getSecurity().getCurrencyCode());
                long actual = fixed.convert(date, account.getMonetaryAmount()).getAmount();
                long normalized = fixed.convert(date, NativeCurrencyPerformance.nativeIncome(account, nativeConverter))
                                .getAmount();
                index.outboundTransferals[day] += direction * (normalized - actual);
            }
        }

        for (var portfolio : index.getClient().getPortfolios())
        {
            for (var transaction : portfolio.getTransactions())
            {
                var date = transaction.getDateTime().toLocalDate();
                if (!interval.contains(date))
                    continue;
                var nativeConverter = historical.with(transaction.getSecurity().getCurrencyCode());
                int day = Dates.daysBetween(interval.getStart(), date);
                switch (transaction.getType())
                {
                    case DELIVERY_INBOUND, DELIVERY_OUTBOUND:
                        var normalized = NativeCurrencyPerformance.nativeTrade(transaction, nativeConverter);
                        long adjustment = fixed.convert(date, normalized.getMonetaryAmount()).getAmount()
                                        - fixed.convert(date, transaction.getMonetaryAmount()).getAmount();
                        if (transaction.getType().isPurchase())
                            index.inboundTransferals[day] += adjustment;
                        else
                            index.outboundTransferals[day] += adjustment;
                        break;
                    case BUY, SELL:
                        if (transaction.getCrossEntry() instanceof BuySellEntry entry
                                        && accountTransactions.contains(entry.getAccountTransaction()))
                        {
                            long principal = fixed.convert(date, NativeCurrencyPerformance.nativeGross(transaction,
                                            nativeConverter)).getAmount();
                            long settled = fixed.convert(date, transaction.getGrossValue()).getAmount();
                            index.outboundTransferals[day] += transaction.getType().isPurchase() ? settled - principal
                                            : principal - settled;
                        }
                        break;
                    default:
                        break;
                }
            }
        }
    }
}
