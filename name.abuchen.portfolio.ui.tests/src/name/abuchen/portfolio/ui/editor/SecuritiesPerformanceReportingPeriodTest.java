package name.abuchen.portfolio.ui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.e4.ui.services.IStylingEngine;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import name.abuchen.portfolio.junit.PortfolioBuilder;
import name.abuchen.portfolio.junit.SecurityBuilder;
import name.abuchen.portfolio.model.Adaptor;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.CurrencyUnit;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.snapshot.security.BaseSecurityPerformanceRecord;
import name.abuchen.portfolio.snapshot.security.CalculationLineItem;
import name.abuchen.portfolio.ui.selection.SecuritySelection;
import name.abuchen.portfolio.ui.util.ClientFilterDropDown;
import name.abuchen.portfolio.ui.util.DropDown;
import name.abuchen.portfolio.ui.util.ReportingPeriodDropDown;
import name.abuchen.portfolio.ui.util.viewers.ShowHideColumnHelper;
import name.abuchen.portfolio.ui.views.SecuritiesPerformanceView;
import name.abuchen.portfolio.ui.views.panes.CalculationLineItemPane;
import name.abuchen.portfolio.ui.views.panes.InformationPanePage;

/** Exercises real JFace selection preservation and the existing performance model. */
@SuppressWarnings("nls")
public class SecuritiesPerformanceReportingPeriodTest
{
    private final Client client = new Client();
    private final PreferenceStore preferences = new PreferenceStore();
    private Shell shell;
    private TestView view;
    private InformationPane pane;
    private TableViewer records;
    private ReportingPeriodDropDown periods;
    private Security alpha;
    private Security beta;
    private Security closed;
    private Object lineItemInput;
    private final OtherPage other = new OtherPage();

    private class TransactionPage extends CalculationLineItemPane
    {
        @Override
        public Control createViewControl(Composite parent)
        {
            // Keep the production setInput/adaptation, replace only its table sink.
            TableViewer sink = mock(TableViewer.class);
            doAnswer(invocation -> {
                lineItemInput = invocation.getArgument(0);
                return null;
            }).when(sink).setInput(any());
            try
            {
                field(CalculationLineItemPane.class, this, "transactions", sink);
            }
            catch (ReflectiveOperationException e)
            {
                throw new IllegalStateException(e);
            }
            return new Composite(parent, SWT.NONE);
        }

        @Override
        public void addButtons(ToolBarManager toolbar)
        {
            // Column/export actions are unrelated to input replacement.
        }
    }

    private static class OtherPage implements InformationPanePage
    {
        private Object input;
        private int updates;

        @Override
        public String getLabel()
        {
            return "Other page";
        }

        @Override
        public Control createViewControl(Composite parent)
        {
            return new Composite(parent, SWT.NONE);
        }

        @Override
        public void setInput(Object value)
        {
            input = value;
            updates++;
        }

        @Override
        public void onRecalculationNeeded()
        {
        }
    }

    private class TestView extends SecuritiesPerformanceView
    {
        @Override
        public Client getClient()
        {
            return client;
        }

        @Override
        public IPreferenceStore getPreferenceStore()
        {
            return preferences;
        }

        @Override
        public void setToContext(String key, Object value)
        {
            // No E4 application container is needed for this view fixture.
        }

        @Override
        protected String getTitle()
        {
            return "Securities performance";
        }

        @Override
        protected void addPanePages(List<InformationPanePage> pages)
        {
            pages.add(new TransactionPage());
            pages.add(other);
        }
    }

    @Before
    public void setUp() throws Exception
    {
        shell = new Shell(Display.getDefault());
        client.setBaseCurrency(CurrencyUnit.EUR);
        alpha = new SecurityBuilder().addPrice("2022-12-31", 100_000_000L).addTo(client);
        beta = new SecurityBuilder().addPrice("2022-12-31", 200_000_000L).addTo(client);
        closed = new SecurityBuilder().addPrice("2022-12-31", 100_000_000L).addTo(client);
        new PortfolioBuilder()
                        .inbound_delivery(alpha, "2023-02-01", 1_000_000L, 10_000L)
                        .inbound_delivery(alpha, "2024-03-01", 1_000_000L, 12_000L)
                        .inbound_delivery(beta, "2023-04-01", 1_000_000L, 20_000L)
                        .inbound_delivery(beta, "2024-05-01", 1_000_000L, 22_000L)
                        .inbound_delivery(closed, "2023-02-01", 1_000_000L, 10_000L)
                        .outbound_delivery(closed, "2023-06-01", 1_000_000L, 11_000L, 0, 0).addTo(client);

        view = new TestView();
        pane = new InformationPane();
        field(InformationPane.class, pane, "stylingEngine", mock(IStylingEngine.class));
        pane.createViewControl(shell);
        pane.setView(view);
        field(AbstractFinanceView.class, view, "pane", pane);
        field(AbstractFinanceView.class, view, "title", new Label(shell, SWT.NONE));
        records = new TableViewer(shell, SWT.MULTI);
        records.setContentProvider(ArrayContentProvider.getInstance());
        records.addSelectionChangedListener(event -> {
            var selection = event.getStructuredSelection();
            view.setInformationPaneInput(selection.size() == 1 ? selection.getFirstElement()
                            : SecuritySelection.from(client, selection));
        });
        periods = mock(ReportingPeriodDropDown.class);
        ClientFilterDropDown filter = mock(ClientFilterDropDown.class);
        when(filter.getSelectedFilter()).thenReturn(ClientFilter.NO_FILTER);
        field(SecuritiesPerformanceView.class, view, "records", records);
        field(SecuritiesPerformanceView.class, view, "dropDown", periods);
        field(SecuritiesPerformanceView.class, view, "clientFilter", filter);
        field(SecuritiesPerformanceView.class, view, "recordColumns", mock(ShowHideColumnHelper.class));
        field(SecuritiesPerformanceView.class, view, "factory", mock(ExchangeRateProviderFactory.class));
        year(2023);
    }

    @After
    public void tearDown()
    {
        if (shell != null)
            shell.dispose();
    }

    @Test
    public void unchangedSecurityRefreshesTransactionsWithoutSelectionEvent() throws Exception
    {
        select(alpha);
        Object oldRow = records.getStructuredSelection().getFirstElement();
        Object oldLines = lineItemInput;
        AtomicInteger events = new AtomicInteger();
        records.addSelectionChangedListener(event -> events.incrementAndGet());

        year(2024);

        Object newRow = records.getStructuredSelection().getFirstElement();
        assertEquals(oldRow, newRow);
        assertNotSame(oldRow, newRow);
        assertEquals(0, events.get());
        assertSame(newRow, input());
        assertNotSame(oldLines, lineItemInput);
        assertSame(Adaptor.adapt(BaseSecurityPerformanceRecord.class, newRow).getLineItems(), lineItemInput);
        assertTrue(transactionDates().contains(LocalDate.parse("2024-03-01")));
        assertFalse(transactionDates().contains(LocalDate.parse("2023-02-01")));
    }

    @Test
    public void changingSecurityUsesTheNewSelection() throws Exception
    {
        select(alpha);
        year(2024);
        select(beta);
        assertSame(beta, Adaptor.adapt(BaseSecurityPerformanceRecord.class, input()).getSecurity());
        assertTrue(transactionDates().contains(LocalDate.parse("2024-05-01")));
        assertFalse(transactionDates().contains(LocalDate.parse("2024-03-01")));
    }

    @Test
    public void disappearingSecurityClearsTransactions() throws Exception
    {
        select(closed);
        assertTrue(lineItemInput instanceof List<?>);
        year(2024);
        assertTrue(records.getStructuredSelection().isEmpty());
        assertNull(lineItemInput);
        assertTrue(input() instanceof SecuritySelection);
    }

    @Test
    public void emptySelectionStaysEmpty() throws Exception
    {
        year(2024);
        assertTrue(records.getStructuredSelection().isEmpty());
        assertNull(lineItemInput);
    }

    @Test
    public void multipleSelectionDoesNotBecomeOneStaleRecord() throws Exception
    {
        records.setSelection(new StructuredSelection(List.of(row(alpha), row(beta))));
        year(2024);
        assertEquals(2, records.getStructuredSelection().size());
        assertTrue(input() instanceof SecuritySelection);
        assertNull(lineItemInput);
    }

    @Test
    public void aggregateSelectionHasNoTransactionRecord() throws Exception
    {
        Object aggregate = ((List<?>) records.getInput()).stream()
                        .filter(value -> Adaptor.adapt(BaseSecurityPerformanceRecord.class, value) == null)
                        .findFirst().orElseThrow();
        records.setSelection(new StructuredSelection(aggregate));
        year(2024);
        assertEquals(1, records.getStructuredSelection().size());
        assertNull(lineItemInput);
    }

    @Test
    public void otherVisiblePageIsNotResetButReceivesLatestInputWhenSelected() throws Exception
    {
        select(alpha);
        page(1);
        int previousUpdates = other.updates;
        year(2024);
        assertEquals(previousUpdates, other.updates);
        assertSame(records.getStructuredSelection().getFirstElement(), input());
        page(0);
        assertTrue(transactionDates().contains(LocalDate.parse("2024-03-01")));
        page(1);
        assertSame(input(), other.input);
        assertEquals(previousUpdates + 1, other.updates);
    }

    @Test
    public void absentInformationPaneDoesNotPreventPeriodChange() throws Exception
    {
        select(alpha);
        field(AbstractFinanceView.class, view, "pane", null);
        year(2024);
        assertSame(alpha, Adaptor.adapt(BaseSecurityPerformanceRecord.class,
                        records.getStructuredSelection().getFirstElement()).getSecurity());
    }

    @Test
    public void modelUpdateStillRestoresSecuritySelection() throws Exception
    {
        select(beta);
        view.notifyModelUpdated();
        assertEquals(1, records.getStructuredSelection().size());
        assertSame(beta, Adaptor.adapt(BaseSecurityPerformanceRecord.class,
                        records.getStructuredSelection().getFirstElement()).getSecurity());
    }

    private void year(int value)
    {
        when(periods.getSelectedPeriod()).thenReturn(new ReportingPeriod.YearX(value));
        view.reportingPeriodUpdated();
    }

    private Object row(Security security)
    {
        return ((List<?>) records.getInput()).stream().filter(value -> {
            var record = Adaptor.adapt(BaseSecurityPerformanceRecord.class, value);
            return record != null && record.getSecurity() == security;
        }).findFirst().orElseThrow();
    }

    private void select(Security security)
    {
        records.setSelection(new StructuredSelection(row(security)));
    }

    private Object input() throws ReflectiveOperationException
    {
        Field field = InformationPane.class.getDeclaredField("currentInput");
        field.setAccessible(true);
        return field.get(pane);
    }

    private List<LocalDate> transactionDates()
    {
        return ((List<?>) lineItemInput).stream().map(CalculationLineItem.class::cast)
                        .filter(item -> item.getTransaction().isPresent())
                        .map(item -> item.getDateTime().toLocalDate()).toList();
    }

    private void page(int index) throws ReflectiveOperationException
    {
        Field field = InformationPane.class.getDeclaredField("toolBarPaneSelection");
        field.setAccessible(true);
        DropDown dropdown = (DropDown) ((ToolBarManager) field.get(pane)).getItems()[index];
        Method method = InformationPane.class.getDeclaredMethod("selectPage", InformationPanePage.class, DropDown.class);
        method.setAccessible(true);
        method.invoke(pane, index == 0 ? pane.lookup(CalculationLineItemPane.class).orElseThrow() : other, dropdown);
    }

    private static void field(Class<?> type, Object target, String name, Object value) throws ReflectiveOperationException
    {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
