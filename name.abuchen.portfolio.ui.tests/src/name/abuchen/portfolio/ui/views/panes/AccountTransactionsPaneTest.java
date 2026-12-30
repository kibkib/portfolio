package name.abuchen.portfolio.ui.views.panes;

import static name.abuchen.portfolio.ui.views.panes.AccountTransactionsPane.BY_BALANCE_ORDER;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import org.junit.Test;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.AccountTransaction.Type;
import name.abuchen.portfolio.money.Money;

@SuppressWarnings("nls")
public class AccountTransactionsPaneTest
{
    private static final LocalDate DATE = LocalDate.of(2025, 6, 30);

    @Test
    public void untimedDepositAndSaleFundPurchasesInBothDisplayOrders()
    {
        var deposit = transaction(Type.DEPOSIT, 100, LocalTime.MIDNIGHT);
        var sale = transaction(Type.SELL, 70, LocalTime.MIDNIGHT);
        var buy = transaction(Type.BUY, 130, LocalTime.MIDNIGHT);
        var fee = transaction(Type.FEES, 5, LocalTime.MIDNIGHT);
        var account = account(buy, deposit, fee, sale);

        var ascending = account.getTransactions().stream().sorted(BY_BALANCE_ORDER).toList();
        var byId = Comparator.comparing(AccountTransaction::getUUID);
        assertEquals(List.of(deposit, sale).stream().sorted(byId).toList(), ascending.subList(0, 2));
        assertEquals(List.of(buy, fee).stream().sorted(byId).toList(), ascending.subList(2, 4));
        assertEquals(ascending.reversed(),
                        account.getTransactions().stream().sorted(BY_BALANCE_ORDER.reversed()).toList());

        var balances = AccountTransactionsPane.calculateBalances(account);
        assertTrue(balances.values().stream().noneMatch(Money::isNegative));
        assertEquals(Money.of("EUR", 35), balances.get(ascending.getLast()));
        assertEquals(List.of(buy, deposit, fee, sale), account.getTransactions());
    }

    @Test
    public void differentTimesAreChronologicalAndEqualTimesApplyCreditsFirst()
    {
        var earlyBuy = transaction(Type.BUY, 60, LocalTime.of(9, 0));
        var sale = transaction(Type.SELL, 100, LocalTime.of(10, 0));
        var laterBuy = transaction(Type.BUY, 20, LocalTime.of(10, 0));
        var account = account(laterBuy, sale, earlyBuy);

        assertEquals(List.of(earlyBuy, sale, laterBuy), account.getTransactions().stream().sorted(BY_BALANCE_ORDER).toList());
        var balances = AccountTransactionsPane.calculateBalances(account);
        assertEquals(Money.of("EUR", -60), balances.get(earlyBuy));
        assertEquals(Money.of("EUR", 40), balances.get(sale));
        assertEquals(Money.of("EUR", 20), balances.get(laterBuy));
    }

    @Test
    public void untimedFlowsBracketTimedTransactionsAndInsufficientFundsStayNegative()
    {
        var untimedWithdrawal = transaction(Type.REMOVAL, 40, LocalTime.MIDNIGHT);
        var timedTransfer = transaction(Type.TRANSFER_IN, 15, LocalTime.of(10, 0));
        var untimedDividend = transaction(Type.DIVIDENDS, 10, LocalTime.MIDNIGHT);
        var account = account(untimedWithdrawal, timedTransfer, untimedDividend);

        assertEquals(List.of(untimedDividend, timedTransfer, untimedWithdrawal),
                        account.getTransactions().stream().sorted(BY_BALANCE_ORDER).toList());
        assertEquals(Money.of("EUR", -15), AccountTransactionsPane.calculateBalances(account).get(untimedWithdrawal));
    }

    private static AccountTransaction transaction(Type type, long amount, LocalTime time)
    {
        return new AccountTransaction(DATE.atTime(time), "EUR", amount, null, type);
    }

    private static Account account(AccountTransaction... transactions)
    {
        var account = new Account("Cash");
        account.setCurrencyCode("EUR");
        for (var transaction : transactions)
            account.addTransaction(transaction);
        return account;
    }
}
