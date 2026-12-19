package name.abuchen.portfolio.snapshot.filter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.PortfolioTransferEntry;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.Transaction;
import name.abuchen.portfolio.model.Transaction.Unit;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.MoneyCollectors;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceRecord;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceSnapshot;
import name.abuchen.portfolio.util.Interval;

/** Provides standard performance calculations with security-currency inputs. */
public final class NativeCurrencyPerformance
{
    private NativeCurrencyPerformance()
    {
    }

    public static LazySecurityPerformanceRecord calculate(Client client, Security security, CurrencyConverter converter,
                    Interval interval)
    {
        var nativeConverter = converter.with(security.getCurrencyCode());
        var projected = new ReadOnlyClient(client);
        projected.internalAddSecurity(security);
        Map<Account, ReadOnlyAccount> accounts = new HashMap<>();
        Map<Portfolio, ReadOnlyPortfolio> portfolios = new HashMap<>();

        Function<Account, ReadOnlyAccount> account = source -> accounts.computeIfAbsent(source, a -> {
            var copy = new ReadOnlyAccount(a);
            copy.setCurrencyCode(nativeConverter.getTermCurrency());
            projected.internalAddAccount(copy);
            return copy;
        });
        Function<Portfolio, ReadOnlyPortfolio> portfolio = source -> portfolios.computeIfAbsent(source, p -> {
            var copy = new ReadOnlyPortfolio(p);
            copy.setReferenceAccount(account.apply(p.getReferenceAccount()));
            projected.internalAddPortfolio(copy);
            return copy;
        });

        for (var pair : security.getTransactions(client))
        {
            if (pair.getTransaction() instanceof PortfolioTransaction t)
            {
                if (t.getType() == PortfolioTransaction.Type.TRANSFER_IN)
                {
                    var transfer = (PortfolioTransferEntry) t.getCrossEntry();
                    ClientFilterHelper.recreateTransfer(transfer, portfolio.apply(transfer.getSourcePortfolio()),
                                    portfolio.apply(transfer.getTargetPortfolio()));
                }
                else if (t.getType() != PortfolioTransaction.Type.TRANSFER_OUT)
                {
                    portfolio.apply((Portfolio) pair.getOwner()).internalAddTransaction(nativeTrade(t, nativeConverter));
                }
            }
            else if (pair.getTransaction() instanceof AccountTransaction t)
            {
                var copy = new AccountTransaction(t.getDateTime(), nativeConverter.getTermCurrency(),
                                nativeIncome(t, nativeConverter).getAmount(), security, t.getType());
                copyUnits(t, copy, nativeConverter);
                account.apply((Account) pair.getOwner()).internalAddTransaction(copy);
            }
        }

        return LazySecurityPerformanceSnapshot.create(projected, nativeConverter, interval).getRecord(security)
                        .orElse(null);
    }

    public static PortfolioTransaction nativeTrade(PortfolioTransaction transaction, CurrencyConverter converter)
    {
        var gross = nativeGross(transaction, converter);
        var fees = nativeUnits(transaction, Unit.Type.FEE, converter);
        var taxes = nativeUnits(transaction, Unit.Type.TAX, converter);
        var net = transaction.getType().isPurchase() ? gross.add(fees).add(taxes) : gross.subtract(fees).subtract(taxes);
        var copy = new PortfolioTransaction();
        copy.setDateTime(transaction.getDateTime());
        copy.setCurrencyCode(converter.getTermCurrency());
        copy.setSecurity(transaction.getSecurity());
        copy.setType(transaction.getType());
        copy.setShares(transaction.getShares());
        copy.setAmount(net.getAmount());
        copyUnits(transaction, copy, converter);
        return copy;
    }

    public static Money nativeGross(Transaction transaction, CurrencyConverter converter)
    {
        if (transaction.getCurrencyCode().equals(converter.getTermCurrency()))
            return transaction.getGrossValue();

        var stored = transaction.getUnit(Unit.Type.GROSS_VALUE).map(Unit::getForex);
        return converter.convert(transaction.getDateTime(), stored.orElseGet(transaction::getGrossValue));
    }

    private static Money nativeIncome(AccountTransaction transaction, CurrencyConverter converter)
    {
        if (transaction.getType() != AccountTransaction.Type.DIVIDENDS)
            return converter.convert(transaction.getDateTime(), transaction.getMonetaryAmount());
        return nativeGross(transaction, converter).subtract(nativeUnits(transaction, Unit.Type.FEE, converter))
                        .subtract(nativeUnits(transaction, Unit.Type.TAX, converter));
    }

    private static Money nativeUnits(Transaction source, Unit.Type type, CurrencyConverter converter)
    {
        return source.getUnits().filter(unit -> unit.getType() == type)
                        .map(unit -> converter.getTermCurrency().equals(unit.getAmount().getCurrencyCode())
                                        || unit.getForex() == null ? unit.getAmount() : unit.getForex())
                        .map(amount -> converter.convert(source.getDateTime(), amount))
                        .collect(MoneyCollectors.sum(converter.getTermCurrency()));
    }

    private static void copyUnits(Transaction source, Transaction target, CurrencyConverter converter)
    {
        for (var type : new Unit.Type[] { Unit.Type.FEE, Unit.Type.TAX })
        {
            var amount = nativeUnits(source, type, converter);
            if (!amount.isZero())
                target.addUnit(new Unit(type, amount));
        }
    }
}
