package name.abuchen.portfolio.ui.views.panes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.ResourceBundle;

import org.eclipse.e4.core.contexts.ContextInjectionFactory;
import org.eclipse.e4.core.contexts.EclipseContextFactory;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import name.abuchen.portfolio.junit.TestUtilities;
import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.snapshot.SecurityPosition;
import name.abuchen.portfolio.snapshot.security.CalculationLineItem;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.viewers.Column;
import name.abuchen.portfolio.ui.util.viewers.ShowHideColumnHelper;

/** Checks the production label provider without creating native UI widgets. */
@SuppressWarnings("nls")
public class CalculationItemsLabelTest
{
    private ColumnLabelProvider provider;
    private IEclipseContext context;

    @Before
    public void setUp() throws Exception
    {
        context = EclipseContextFactory.create();
        context.set(Client.class, new Client());
        context.set(ExchangeRateProviderFactory.class, mock(ExchangeRateProviderFactory.class));
        context.set(IPreferenceStore.class, mock(IPreferenceStore.class));
        var pane = ContextInjectionFactory.make(CalculationLineItemPane.class, context);
        var columns = mock(ShowHideColumnHelper.class);
        Method method = CalculationLineItemPane.class.getDeclaredMethod("createTransactionColumns",
                        ShowHideColumnHelper.class);
        method.setAccessible(true);
        method.invoke(pane, columns);
        var captured = ArgumentCaptor.forClass(Column.class);
        verify(columns, atLeastOnce()).addColumn(captured.capture());
        var type = captured.getAllValues().get(1);
        provider = (ColumnLabelProvider) type.getLabelProvider().get();
    }

    @After
    public void tearDown()
    {
        if (context != null)
            context.dispose();
    }

    @Test
    public void calculationPaneHasItsOwnLabel()
    {
        assertEquals(Messages.SecurityTabCalculationItems, new CalculationLineItemPane().getLabel());
        assertFalse(Messages.SecurityTabTransactions.equals(new CalculationLineItemPane().getLabel()));
    }

    @Test
    public void valuationsAreDistinguishedOnlyInThisLabelProvider()
    {
        var portfolio = new Portfolio();
        var position = mock(SecurityPosition.class);
        when(position.calculateValue()).thenReturn(Money.of("EUR", 12345));
        var date = LocalDateTime.parse("2024-01-01T00:00");
        var start = CalculationLineItem.atStart(portfolio, position, date);
        var end = CalculationLineItem.atEnd(portfolio, position, date.plusYears(1));
        var originalValue = start.getValue();

        assertEquals(Messages.LabelValuationAtStart, provider.getText(start));
        assertEquals(Messages.LabelValuationAtEnd, provider.getText(end));
        assertFalse(provider.getText(start).equals(provider.getText(end)));
        assertEquals(name.abuchen.portfolio.Messages.LabelQuotation, start.getLabel());
        assertEquals(name.abuchen.portfolio.Messages.LabelQuotation, end.getLabel());
        assertEquals(originalValue, start.getValue());
        assertEquals(originalValue, end.getValue());
        assertEquals(date, start.getDateTime());
        assertEquals(date.plusYears(1), end.getDateTime());
        assertEquals(0L, start.getOrderingHint());
        assertEquals(Long.MAX_VALUE, end.getOrderingHint());
        assertSame(portfolio, start.getOwner());
        assertSame(position, end.getSecurityPosition().orElseThrow());
    }

    @Test
    public void realTransactionLabelsAndIdentityArePreserved()
    {
        var transaction = new PortfolioTransaction();
        transaction.setType(PortfolioTransaction.Type.DELIVERY_INBOUND);
        transaction.setCurrencyCode("EUR");
        transaction.setAmount(12345);
        var item = CalculationLineItem.of(new Portfolio(), transaction);
        assertEquals(item.getLabel(), provider.getText(item));
        assertSame(transaction, item.getTransaction().orElseThrow());
        assertEquals(12345L, transaction.getAmount());

        var dividend = new AccountTransaction();
        dividend.setType(AccountTransaction.Type.DIVIDENDS);
        var dividendItem = CalculationLineItem.of(new Account(), dividend);
        assertEquals(dividendItem.getLabel(), provider.getText(dividendItem));
        assertSame(dividend, dividendItem.getTransaction().orElseThrow());
    }

    @Test
    public void ordinaryTransactionPanesKeepTheirOriginalLabel()
    {
        assertEquals(Messages.SecurityTabTransactions, mock(AccountTransactionsPane.class, CALLS_REAL_METHODS).getLabel());
        assertEquals(Messages.SecurityTabTransactions, mock(TransactionsPane.class, CALLS_REAL_METHODS).getLabel());
    }

    @Test
    public void englishAndCzechStringsAreExplicitAndKeepTheLegacyKey()
    {
        var english = bundle(Locale.ENGLISH);
        var czech = bundle(Locale.forLanguageTag("cs"));
        assertEquals("Calculation Items", english.getString("SecurityTabCalculationItems"));
        assertEquals("Initial Valuation", english.getString("LabelValuationAtStart"));
        assertEquals("Final Valuation", english.getString("LabelValuationAtEnd"));
        assertEquals("Podklady výpočtu", czech.getString("SecurityTabCalculationItems"));
        assertEquals("Počáteční ocenění", czech.getString("LabelValuationAtStart"));
        assertEquals("Konečné ocenění", czech.getString("LabelValuationAtEnd"));
        assertEquals("Transactions", english.getString("SecurityTabTransactions"));
        assertEquals("Transakce", czech.getString("SecurityTabTransactions"));
    }

    @Test
    public void otherSupportedLanguagesHaveUsableEnglishFallbacks()
    {
        var english = bundle(Locale.ROOT);
        for (Object[] language : TestUtilities.availableLanguages())
        {
            String code = (String) language[0];
            if ("cs".equals(code))
                continue;
            var localized = bundle(Locale.forLanguageTag(code.replace('_', '-')));
            for (String key : new String[] { "SecurityTabCalculationItems", "LabelValuationAtStart",
                            "LabelValuationAtEnd" })
                assertEquals(code + ": " + key, english.getString(key), localized.getString(key));
        }
    }

    private static ResourceBundle bundle(Locale locale)
    {
        return ResourceBundle.getBundle("name.abuchen.portfolio.ui.messages", locale,
                        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }
}
