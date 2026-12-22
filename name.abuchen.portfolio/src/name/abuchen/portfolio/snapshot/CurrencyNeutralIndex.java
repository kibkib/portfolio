package name.abuchen.portfolio.snapshot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.AccountTransferEntry;
import name.abuchen.portfolio.model.BuySellEntry;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.snapshot.filter.NativeCurrencyPerformance;
import name.abuchen.portfolio.util.Dates;
import name.abuchen.portfolio.util.Interval;

/** Reuses the index's daily return formula with closing rates and reconciled flows. */
public final class CurrencyNeutralIndex
{
    private CurrencyNeutralIndex()
    {
    }

    @FunctionalInterface
    private interface FlowAdjustment
    {
        void apply(LocalDate date, long amount, boolean inbound);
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
        index.calculate(new ArrayList<>(), current -> reconcile(current.getClient(), interval, fixed, historical,
                        (date, amount, inbound) -> {
                            int day = Dates.daysBetween(interval.getStart(), date);
                            var flows = inbound ? current.inboundTransferals : current.outboundTransferals;
                            flows[day] += amount;
                        }));
        return index;
    }

    public static double calculateIrr(PerformanceIndex standard)
    {
        var interval = standard.getReportInterval().capEnd(LocalDate.now());
        if (interval.getDays() <= 0)
            return 0d;
        if (standard instanceof SecurityIndex benchmark)
            return benchmark.getCurrencyNeutralIrr();

        var client = standard.getClient();
        var historical = standard.getCurrencyConverter();
        // Keep the conversion basis independent of the displayed report currency.
        var accountCurrencies = client.getAccounts().stream().map(Account::getCurrencyCode);
        var securityCurrencies = client.getPortfolios().stream().flatMap(portfolio -> portfolio.getTransactions().stream())
                        .filter(transaction -> !transaction.getDateTime().toLocalDate().isAfter(interval.getEnd()))
                        .map(PortfolioTransaction::getSecurity).map(Security::getCurrencyCode);
        String referenceCurrency = Stream.concat(accountCurrencies, securityCurrencies).filter(Objects::nonNull)
                        .min(String::compareTo).orElse(CurrencyUnit.EUR);
        var fixed = new ClosingConverter(historical.with(referenceCurrency), interval.getEnd());
        var adjustments = new HashMap<LocalDate, Long>();
        reconcile(client, interval, fixed, historical,
                        (date, amount, inbound) -> adjustments.merge(date, inbound ? -amount : amount, Long::sum));
        adjustments.values().removeIf(amount -> amount == 0);

        return ClientIRRYield.create(client, ClientSnapshot.create(client, fixed, interval.getStart()),
                        ClientSnapshot.create(client, fixed, interval.getEnd()), adjustments).getIrr();
    }

    private static void reconcile(Client client, Interval interval, CurrencyConverter fixed, CurrencyConverter historical,
                    FlowAdjustment adjustment)
    {
        var accountTransactions = new HashSet<AccountTransaction>();
        client.getAccounts().forEach(account -> account.getTransactions().stream()
                        .filter(t -> interval.contains(t.getDateTime())).forEach(accountTransactions::add));

        for (var account : accountTransactions)
        {
            var date = account.getDateTime().toLocalDate();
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
                    adjustment.apply(date, paid - received, false);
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
                adjustment.apply(date, direction * (normalized - actual), false);
            }
        }

        for (var portfolio : client.getPortfolios())
        {
            for (var transaction : portfolio.getTransactions())
            {
                var date = transaction.getDateTime().toLocalDate();
                if (!interval.contains(date))
                    continue;
                var nativeConverter = historical.with(transaction.getSecurity().getCurrencyCode());
                switch (transaction.getType())
                {
                    case DELIVERY_INBOUND, DELIVERY_OUTBOUND:
                        var normalized = NativeCurrencyPerformance.nativeTrade(transaction, nativeConverter);
                        long difference = fixed.convert(date, normalized.getMonetaryAmount()).getAmount()
                                        - fixed.convert(date, transaction.getMonetaryAmount()).getAmount();
                        adjustment.apply(date, difference, transaction.getType().isPurchase());
                        break;
                    case BUY, SELL:
                        if (transaction.getCrossEntry() instanceof BuySellEntry entry
                                        && accountTransactions.contains(entry.getAccountTransaction()))
                        {
                            long principal = fixed.convert(date, NativeCurrencyPerformance.nativeGross(transaction,
                                            nativeConverter)).getAmount();
                            long settled = fixed.convert(date, transaction.getGrossValue()).getAmount();
                            adjustment.apply(date, transaction.getType().isPurchase() ? settled - principal
                                            : principal - settled, false);
                        }
                        break;
                    default:
                        break;
                }
            }
        }
    }
}
