package name.abuchen.portfolio.ui.util.viewers;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.apache.commons.csv.CSVFormat;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.junit.TestCurrencyConverter;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.model.Transaction;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.money.impl.EmptyExchangeRateTimeSeries;
import name.abuchen.portfolio.money.impl.SecurityBasedExchangeRateProvider;
import name.abuchen.portfolio.ui.util.TableViewerCSVExporter;
import name.abuchen.portfolio.util.TextUtil;

@SuppressWarnings("nls")
public class TransactionValueCurrencyColumnTest
{
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void historicalRatesAndCurrencyChangeAreReflectedInDisplayedValue()
    {
        Client client = new Client();
        client.setBaseCurrency("USD");
        var column = new TransactionValueCurrencyColumn(client, new TestCurrencyConverter("EUR"),
                        "transaction-value-currency", "Amount", (converter, e) -> TransactionValueCurrencyColumn
                                        .convert(converter, (Transaction) e, Transaction::getMonetaryAmount));
        var labels = (ColumnLabelProvider) column.getLabelProvider().get();
        var first = new AccountTransaction(LocalDateTime.parse("2015-01-02T12:00"), "EUR", 10000, null,
                        AccountTransaction.Type.DEPOSIT);
        var second = new AccountTransaction(LocalDateTime.parse("2015-01-09T12:00"), "EUR", 10000, null,
                        AccountTransaction.Type.DEPOSIT);

        assertThat(column.isVisible(), is(false));
        assertThat(column.getLabel(), is("Amount (USD)"));
        assertThat(labels.getText(first), is(Values.Money.format(Money.of("USD", 12043), "USD")));
        assertThat(labels.getText(second), is(Values.Money.format(Money.of("USD", 11813), "USD")));
        assertThat(labels.getText(null), nullValue());
        column.getSorter().wrap(comparator -> {
            assertThat(Integer.signum(comparator.compare(first, second)), is(1));
            assertThat(Integer.signum(comparator.compare(second, first)), is(-1));
            return comparator;
        });

        client.setBaseCurrency("EUR");
        assertThat(column.getLabel(), is("Amount (EUR)"));
        assertThat(labels.getText(first), is(Values.Money.format(first.getMonetaryAmount(), "EUR")));
        assertThat(first.getMonetaryAmount(), is(Money.of("EUR", 10000)));
        assertThat(second.getMonetaryAmount(), is(Money.of("EUR", 10000)));
    }

    @Test
    public void standardCsvExporterIncludesConvertedColumn() throws IOException
    {
        var client = new Client();
        client.setBaseCurrency("USD");
        var column = new TransactionValueCurrencyColumn(client, new TestCurrencyConverter("USD"),
                        "transaction-value-currency", "Amount", (converter, e) -> TransactionValueCurrencyColumn
                                        .convert(converter, (Transaction) e, Transaction::getMonetaryAmount));
        var transaction = new AccountTransaction(LocalDateTime.parse("2015-01-02T12:00"), "EUR", 10000, null,
                        AccountTransaction.Type.DEPOSIT);
        var labels = (ColumnLabelProvider) column.getLabelProvider().get();

        TableViewer viewer = mock(TableViewer.class);
        Table table = mock(Table.class);
        TableColumn tableColumn = mock(TableColumn.class);
        TableItem item = mock(TableItem.class);
        when(viewer.getTable()).thenReturn(table);
        when(viewer.getLabelProvider(0)).thenReturn(labels);
        when(table.getColumnCount()).thenReturn(1);
        when(table.getColumns()).thenReturn(new TableColumn[] { tableColumn });
        when(table.getColumn(0)).thenReturn(tableColumn);
        when(tableColumn.getText()).thenReturn(column.getLabel());
        when(table.getItems()).thenReturn(new TableItem[] { item });
        when(item.getText(0)).thenReturn(labels.getText(transaction));

        var exporter = new TableViewerCSVExporter(viewer)
        {
            @Override
            public void writeToFile(File file) throws IOException
            {
                super.writeToFile(file);
            }
        };
        File file = temporaryFolder.newFile();
        exporter.writeToFile(file);
        try (var parser = CSVFormat.DEFAULT.builder().setDelimiter(TextUtil.getListSeparatorChar()).get()
                        .parse(Files.newBufferedReader(file.toPath())))
        {
            var records = parser.getRecords();
            assertThat(records.size(), is(2));
            assertThat(records.get(0).get(0), is("Amount (USD)"));
            assertThat(records.get(1).get(0),
                            is(TextUtil.sanitizeFormattedNumber(Values.Money.format(Money.of("USD", 12043), "USD"))));
        }
    }

    @Test
    public void usesStandardCustomSeriesAndMissingRateFallback()
    {
        Client client = new Client();
        Security rates = new Security("EUR/CZK", "EUR");
        rates.setTargetCurrencyCode("CZK");
        rates.addPrice(new SecurityPrice(LocalDate.of(2015, 1, 2), Values.Quote.factorize(27)));
        rates.addPrice(new SecurityPrice(LocalDate.of(2015, 1, 9), Values.Quote.factorize(28)));
        client.addSecurity(rates);
        var series = new SecurityBasedExchangeRateProvider().getAvailableTimeSeries(client).get(0);
        var factory = mock(ExchangeRateProviderFactory.class);
        when(factory.getTimeSeries("EUR", "CZK")).thenReturn(series);
        when(factory.getTimeSeries("USD", "CZK")).thenReturn(new EmptyExchangeRateTimeSeries("USD", "CZK"));
        var converter = new CurrencyConverterImpl(factory, "CZK");

        var first = new AccountTransaction(LocalDateTime.parse("2015-01-02T12:00"), "EUR", 10000, null,
                        AccountTransaction.Type.DEPOSIT);
        var second = new AccountTransaction(LocalDateTime.parse("2015-01-09T12:00"), "EUR", 10000, null,
                        AccountTransaction.Type.DEPOSIT);
        var missing = new AccountTransaction(LocalDateTime.parse("2015-01-09T12:00"), "USD", 10000, null,
                        AccountTransaction.Type.DEPOSIT);
        assertThat(TransactionValueCurrencyColumn.convert(converter, first, Transaction::getMonetaryAmount),
                        is(Money.of("CZK", 270000)));
        assertThat(TransactionValueCurrencyColumn.convert(converter, second, Transaction::getMonetaryAmount),
                        is(Money.of("CZK", 280000)));
        assertThat(TransactionValueCurrencyColumn.convert(converter, missing, Transaction::getMonetaryAmount),
                        is(Money.of("CZK", 10000)));
    }

    @Test
    public void preservesAccountDebitAndCurrencyIndependentConfiguration()
    {
        var client = new Client();
        client.setBaseCurrency("CHF");
        var converter = new TestCurrencyConverter("CHF");
        var debit = new AccountTransaction(LocalDate.of(2015, 1, 15).atStartOfDay(), "EUR", 10000, null,
                        AccountTransaction.Type.FEES);
        var column = new TransactionValueCurrencyColumn(client, converter, "transaction-value-currency", "Amount",
                        (c, e) -> TransactionValueCurrencyColumn.convert(c, (Transaction) e,
                                        TransactionValueCurrencyColumn::signedAccountAmount));
        var labels = (ColumnLabelProvider) column.getLabelProvider().get();
        assertThat(labels.getText(debit), is(Values.Money.format(Money.of("CHF", -10280), "CHF")));
        assertThat(debit.getAmount(), is(10000L));

        var configuration = new ColumnConfiguration();
        var item = new ColumnConfiguration.Item(column.getId());
        item.setWidth(125);
        item.setSortDirection(SWT.UP);
        configuration.addItem(item);
        client.setBaseCurrency("EUR");
        var restored = ColumnConfiguration.read(configuration.serialize()).getItems().findFirst().orElseThrow();
        assertThat(restored.getId(), is(column.getId()));
        assertThat(restored.getSortDirection(), is(SWT.UP));
        assertThat(restored.getWidth(), is(125));
        assertThat(restored.getOption(), nullValue());
    }
}
