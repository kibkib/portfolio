package name.abuchen.portfolio.ui.util.viewers;

import java.util.function.BiFunction;
import java.util.function.Function;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.swt.SWT;

import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Transaction;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.editor.AbstractFinanceView;

/** Optional presentation of transaction amounts in the client's base currency. */
public final class TransactionValueCurrencyColumn extends Column
{
    private final Client client;
    private final String label;
    private CurrencyConverter converter;

    public TransactionValueCurrencyColumn(Client client, CurrencyConverter converter, String id, String label,
                    BiFunction<CurrencyConverter, Object, Money> value)
    {
        super(id, label, SWT.RIGHT, 100);
        this.client = client;
        this.label = label;
        this.converter = converter;
        setVisible(false);

        Function<Object, Money> converted = element -> {
            this.converter = this.converter.with(client.getBaseCurrency());
            return value.apply(this.converter, element);
        };
        setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                Money money = converted.apply(element);
                return money != null ? Values.Money.format(money, client.getBaseCurrency()) : null;
            }
        });
        setSorter(ColumnViewerSorter.create(element -> converted.apply(element)));
    }

    @Override
    String getLabel()
    {
        return label + " (" + client.getBaseCurrency() + ")"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    @Override
    String getMenuLabel()
    {
        return getLabel();
    }

    public static void add(ShowHideColumnHelper support, AbstractFinanceView view, Function<Object, Transaction> transaction,
                    Function<Transaction, Money> amount)
    {
        add(support, view.getClient(), view.getFromContext(ExchangeRateProviderFactory.class), transaction, amount);
    }

    public static void add(ShowHideColumnHelper support, Client client, ExchangeRateProviderFactory factory,
                    Function<Object, Transaction> transaction, Function<Transaction, Money> amount)
    {
        add(support, client, factory, "transaction-value-currency", Messages.ColumnAmount, //$NON-NLS-1$
                        (converter, element) -> convert(converter, transaction.apply(element), amount));
    }

    public static void add(ShowHideColumnHelper support, Client client, ExchangeRateProviderFactory factory,
                    String id, String label, BiFunction<CurrencyConverter, Object, Money> value)
    {
        var column = new TransactionValueCurrencyColumn(client, new CurrencyConverterImpl(factory, client.getBaseCurrency()),
                        id, label, value);
        support.addColumn(column);
        support.refreshOnBaseCurrencyChange(client, column);
    }

    static Money convert(CurrencyConverter converter, Transaction transaction, Function<Transaction, Money> amount)
    {
        return transaction != null ? converter.convert(transaction.getDateTime(), amount.apply(transaction)) : null;
    }

    public static Money signedAccountAmount(Transaction transaction)
    {
        AccountTransaction accountTransaction = (AccountTransaction) transaction;
        return Money.of(transaction.getCurrencyCode(), accountTransaction.getType().isDebit()
                        ? -transaction.getAmount() : transaction.getAmount());
    }
}
