package name.abuchen.portfolio.ui.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import org.apache.commons.csv.CSVFormat;
import org.eclipse.core.runtime.Platform;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import name.abuchen.portfolio.datatransfer.csv.exporter.CSVExporter;
import name.abuchen.portfolio.model.AccountTransaction;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.money.DiscreetMode;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.PortfolioPlugin;
import name.abuchen.portfolio.ui.UIConstants;
import name.abuchen.portfolio.ui.addons.Preference2EnvAddon;
import name.abuchen.portfolio.ui.editor.PortfolioPart;
import name.abuchen.portfolio.ui.preferences.FormattingPreferencePage;
import name.abuchen.portfolio.ui.preferences.PreferencesInitializer;
import name.abuchen.portfolio.ui.preferences.ScopedPreferenceStore;
import name.abuchen.portfolio.ui.util.swt.ColoredLabel;
import name.abuchen.portfolio.ui.util.viewers.ValueEditingSupport;
import name.abuchen.portfolio.ui.views.dashboard.DashboardData;
import name.abuchen.portfolio.ui.views.dashboard.FIREWidget;
import name.abuchen.portfolio.util.FormatHelper;
import name.abuchen.portfolio.util.TextUtil;

@SuppressWarnings("nls")
public class MoneyDisplayPrecisionIntegrationTest
{
    private Locale locale;
    private boolean discreet;

    @Before
    public void setup()
    {
        locale = Locale.getDefault();
        discreet = DiscreetMode.isActive();
        Locale.setDefault(Locale.US);
        DiscreetMode.setActive(false);
        FormatHelper.setSmallMoneyDisplayPrecision(false, FormatHelper.DEFAULT_SMALL_MONEY_THRESHOLD);
    }

    @After
    public void reset()
    {
        FormatHelper.setMoneyDisplayPrecision(2);
        FormatHelper.setSmallMoneyDisplayPrecision(false, FormatHelper.DEFAULT_SMALL_MONEY_THRESHOLD);
        DiscreetMode.setActive(discreet);
        Locale.setDefault(locale);
    }

    @Test
    public void transactionConvertersRoundTripEveryCentAtEveryDisplayPrecision()
    {
        for (int digits = 0; digits <= 2; digits++)
        {
            FormatHelper.setMoneyDisplayPrecision(digits);
            var toText = new CurrencyToStringConverter(Values.Amount);
            var toModel = new StringToCurrencyConverter(Values.Amount, true);
            for (long amount : new long[] { 123456, -123456, 1, -1, 0 })
            {
                var input = toText.convert(amount);
                assertEquals(Values.AmountFullPrecision.format(amount), input);
                assertEquals(Long.valueOf(amount), toModel.convert(input));
            }
        }
    }

    @Test
    public void inlineEditingKeepsHiddenCents() throws Exception
    {
        var transaction = new AccountTransaction();
        transaction.setAmount(123456);
        var editor = new ValueEditingSupport(AccountTransaction.class, "amount", Values.Amount);
        for (int digits = 0; digits <= 2; digits++)
        {
            FormatHelper.setMoneyDisplayPrecision(digits);
            assertEquals("1,234.56", editor.getValue(transaction));
            editor.setValue(transaction, editor.getValue(transaction));
            assertEquals(123456L, transaction.getAmount());
        }
    }

    @Test
    public void startupPreferenceAndEditorRefreshHaveSeparateResponsibilities()
    {
        var addon = new Preference2EnvAddon();
        class RefreshPart extends PortfolioPart
        {
            private int refreshes;

            @Override
            public void onRecalculationNeeded()
            {
                refreshes++;
            }
        }
        var part = new RefreshPart();
        addon.setMoneyPrecision(0);
        part.setMoneyPrecision(0);
        assertEquals("1,235", Values.Amount.format(123456L));
        assertEquals(1, part.refreshes);
        addon.setMoneyPrecision(1);
        part.setMoneyPrecision(1);
        assertEquals("1,234.6", Values.Amount.format(123456L));
        assertEquals(2, part.refreshes);

        addon.setSmallMoneyPrecision(true, 50);
        part.setSmallMoneyPrecision(true, 50);
        assertEquals("0.35", Values.Amount.format(35L));
        assertEquals(3, part.refreshes);
        addon.setSmallMoneyPrecision(false, 50);
        part.setSmallMoneyPrecision(false, 50);
        assertEquals("0.4", Values.Amount.format(35L));
        assertEquals(4, part.refreshes);
    }

    @Test
    public void standardPreferencesPersistZeroAndOneAndDefaultToTwo() throws Exception
    {
        new PreferencesInitializer().initializeDefaultPreferences();
        var key = UIConstants.Preferences.FORMAT_MONEY_DIGITS;
        var enabled = UIConstants.Preferences.FORMAT_SMALL_MONEY_ENABLED;
        var threshold = UIConstants.Preferences.FORMAT_SMALL_MONEY_THRESHOLD;
        var defaults = PortfolioPlugin.getDefault().getPreferenceStore();
        assertEquals(2, defaults.getDefaultInt(key));
        assertFalse(defaults.getDefaultBoolean(enabled));
        assertEquals(10_000L, defaults.getDefaultLong(threshold));
        var qualifier = "money-display-test-" + UUID.randomUUID();
        var backing = Files.createTempFile("money-display-preferences-", ".epf");
        try
        {
            for (int digits = 0; digits <= 2; digits++)
            {
                var store = new ScopedPreferenceStore(InstanceScope.INSTANCE, qualifier);
                store.setDefault(key, 2);
                store.setValue(key, digits);
                store.setDefault(enabled, false);
                store.setDefault(threshold, 10_000L);
                store.setValue(enabled, digits != 2);
                store.setValue(threshold, digits != 2 ? 1250L : 10_000L);
                store.save();
                var node = InstanceScope.INSTANCE.getNode(qualifier);
                assertEquals(digits, node.getInt(key, 2));
                // The Tycho test runtime has no instance location. Exercise Eclipse's
                // preference disk serialization, then discard and reload the node.
                try (var output = Files.newOutputStream(backing))
                {
                    Platform.getPreferencesService().exportPreferences(node, output, null);
                }
                if (digits != 2)
                    assertTrue(Files.readString(backing).contains(key + "=" + digits));
                node.removeNode();
                if (digits != 2)
                {
                    try (var input = Files.newInputStream(backing))
                    {
                        Platform.getPreferencesService().importPreferences(input);
                    }
                }
                FormatHelper.setMoneyDisplayPrecision(2);
                var reopened = new ScopedPreferenceStore(InstanceScope.INSTANCE, qualifier);
                reopened.setDefault(key, 2);
                reopened.setDefault(enabled, false);
                reopened.setDefault(threshold, 10_000L);
                assertEquals(digits != 2, reopened.getBoolean(enabled));
                assertEquals(digits != 2 ? 1250L : 10_000L, reopened.getLong(threshold));
                var addon = new Preference2EnvAddon();
                addon.setMoneyPrecision(reopened.getInt(key));
                addon.setSmallMoneyPrecision(reopened.getBoolean(enabled), reopened.getLong(threshold));
                assertEquals(String.format("%,." + digits + "f", 1234.56), Values.Amount.format(123456L));
                assertEquals("0.35", Values.Amount.format(35L));
            }
        }
        finally
        {
            InstanceScope.INSTANCE.getNode(qualifier).removeNode();
            org.eclipse.core.runtime.preferences.DefaultScope.INSTANCE.getNode(qualifier).removeNode();
            Files.delete(backing);
        }
    }

    @Test
    public void thresholdFieldRequiresAPositiveLocalizedAmountOnlyWhenEnabled()
    {
        Locale.setDefault(Locale.forLanguageTag("cs-CZ"));
        var store = new PreferenceStore();
        store.setDefault(UIConstants.Preferences.FORMAT_MONEY_DIGITS, 2);
        store.setDefault(UIConstants.Preferences.FORMAT_SMALL_MONEY_THRESHOLD, 10_000L);

        var shell = new Shell(Display.getDefault());
        try
        {
            class FormattingPage extends FormattingPreferencePage
            {
                FormattingPage()
                {
                    super(Optional.empty());
                }

                Composite fields()
                {
                    return getFieldEditorParent();
                }

                void restoreDefaults()
                {
                    performDefaults();
                }
            }

            var page = new FormattingPage();
            page.setPreferenceStore(store);
            page.createControl(shell);
            var fields = Arrays.asList(page.fields().getChildren());
            var toggle = fields.stream().filter(Button.class::isInstance).map(Button.class::cast)
                            .filter(b -> b.getText().equals(Messages.PrefLabelSmallMoneyEnabled)).findFirst().orElseThrow();
            var label = fields.stream().filter(Label.class::isInstance).map(Label.class::cast)
                            .filter(l -> l.getText().equals(Messages.PrefLabelSmallMoneyThreshold)).findFirst().orElseThrow();
            var threshold = (Text) fields.get(fields.indexOf(label) + 1);

            assertFalse(toggle.getSelection());
            assertFalse(threshold.getEnabled());
            assertEquals("100", threshold.getText());
            toggle.setSelection(true);
            toggle.notifyListeners(SWT.Selection, new Event());
            assertTrue(threshold.getEnabled());

            for (String invalid : List.of("", "0", "-1", "abc", "0,001", "12,50 abc"))
            {
                threshold.setText(invalid);
                assertFalse(invalid, page.isValid());
            }

            threshold.setText("12,50");
            assertTrue(page.isValid());
            assertTrue(page.performOk());
            assertEquals(1250L, store.getLong(UIConstants.Preferences.FORMAT_SMALL_MONEY_THRESHOLD));

            threshold.setText("invalid");
            toggle.setSelection(false);
            toggle.notifyListeners(SWT.Selection, new Event());
            assertTrue(page.isValid());
            assertFalse(threshold.getEnabled());
            assertTrue(page.performOk());
            assertEquals(1250L, store.getLong(UIConstants.Preferences.FORMAT_SMALL_MONEY_THRESHOLD));

            page.restoreDefaults();
            assertFalse(threshold.getEnabled());
            assertEquals("100", threshold.getText());
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void fireMoneyInputRetainsCentsAfterCommitAndRepeatedCommit() throws Exception
    {
        var shell = new Shell(Display.getDefault());
        try
        {
            var client = new Client();
            var data = new DashboardData(client, new PreferenceStore(), null, new ExchangeRateProviderFactory(client),
                            null);
            var widget = new FIREWidget(new Dashboard.Widget(), data);
            var input = new Text(shell, SWT.NONE);
            var label = new ColoredLabel(shell, SWT.NONE);
            Method commit = FIREWidget.class.getDeclaredMethod("commitMoneyField", Text.class, ColoredLabel.class,
                            Money.class, Consumer.class, String.class);
            commit.setAccessible(true);
            for (int digits = 0; digits <= 2; digits++)
            {
                FormatHelper.setMoneyDisplayPrecision(digits);
                var accepted = new AtomicReference<Money>();
                Consumer<Money> setter = accepted::set;
                input.setText("1234.56");
                commit.invoke(widget, input, label, null, setter, "0");
                assertEquals(123456L, accepted.get().getAmount());
                assertEquals("1,234.56", input.getText());
                commit.invoke(widget, input, label, accepted.get(), setter, "0");
                assertEquals(123456L, accepted.get().getAmount());
            }
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void transactionCsvMatchesDisplayWithoutChangingTransactions() throws Exception
    {
        var file = Files.createTempFile("money-display-transactions-", ".csv");
        var transaction = new AccountTransaction();
        transaction.setType(AccountTransaction.Type.DEPOSIT);
        transaction.setDateTime(LocalDateTime.of(2020, 1, 2, 0, 0));
        transaction.setCurrencyCode("EUR");
        transaction.setAmount(123456);
        try
        {
            for (int digits = 0; digits <= 2; digits++)
            {
                FormatHelper.setMoneyDisplayPrecision(digits);
                new CSVExporter().exportTransactions(file.toFile(), new ArrayList<>(List.of(transaction)));
                try (var parser = CSVFormat.DEFAULT.builder().setDelimiter(TextUtil.getListSeparatorChar()).get()
                                .parse(Files.newBufferedReader(file)))
                {
                    assertEquals(Values.Amount.format(123456L), parser.getRecords().get(1).get(2));
                }
                assertEquals(123456L, transaction.getAmount());
            }
        }
        finally
        {
            Files.delete(file);
        }
    }

    @Test
    public void tableReportCsvUsesDisplayedNegativeAndTotalValues() throws Exception
    {
        var shell = new Shell(Display.getDefault());
        var file = Files.createTempFile("money-display-report-", ".csv");
        try
        {
            var viewer = new TableViewer(shell, SWT.NONE);
            viewer.setContentProvider(ArrayContentProvider.getInstance());
            var column = new TableViewerColumn(viewer, SWT.NONE);
            column.getColumn().setText("Amount");
            column.setLabelProvider(new ColumnLabelProvider()
            {
                @Override
                public String getText(Object element)
                {
                    return Values.Money.format((Money) element, "EUR");
                }
            });
            var amounts = List.of(Money.of("EUR", -125), Money.of("EUR", 149), Money.of("EUR", 298));
            viewer.setInput(amounts);
            for (int digits = 0; digits <= 2; digits++)
            {
                FormatHelper.setMoneyDisplayPrecision(digits);
                viewer.refresh();
                new TableViewerCSVExporter(viewer).writeToFile(file.toFile());
                try (var parser = CSVFormat.DEFAULT.builder().setDelimiter(TextUtil.getListSeparatorChar()).get()
                                .parse(Files.newBufferedReader(file)))
                {
                    var rows = parser.getRecords();
                    for (int index = 0; index < amounts.size(); index++)
                        assertEquals(TextUtil.sanitizeFormattedNumber(viewer.getTable().getItem(index).getText()),
                                        rows.get(index + 1).get(0));
                }
            }
        }
        finally
        {
            shell.dispose();
            Files.delete(file);
        }
    }
}
