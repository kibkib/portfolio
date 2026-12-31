package name.abuchen.portfolio.ui.util.viewers;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.List;

import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ITreeContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.snapshot.trades.Trade;
import name.abuchen.portfolio.ui.selection.SecuritySelectionViewers;
import name.abuchen.portfolio.ui.selection.SelectionService;

@SuppressWarnings("nls")
public class SecuritySelectionViewersTest
{
    @Test
    public void restoresAllVisibleRowsAfterSwitchingReportsAndRemovingAFilter()
    {
        var client = new Client();
        var service = new SelectionService();
        var instrument = new Security("Selected", "EUR");
        var other = new Security("Other", "EUR");
        var display = Display.getDefault();
        var shell = new Shell(display);
        shell.setLocation(-2000, -2000);
        shell.setVisible(true);
        try
        {
            var securities = SecuritySelectionViewers.createTable(shell, SWT.MULTI, client, service);
            securities.setContentProvider(ArrayContentProvider.getInstance());
            securities.setInput(List.of(instrument, other));
            securities.setSelection(new StructuredSelection(instrument));
            securities.getTable().notifyListeners(SWT.Selection, new Event());
            securities.getTable().dispose();

            var tradeA = new Trade(instrument, new Portfolio(), 1);
            var tradeB = new Trade(instrument, new Portfolio(), 1);
            var otherTrade = new Trade(other, new Portfolio(), 1);
            var trades = SecuritySelectionViewers.createTable(shell, SWT.MULTI | SWT.VIRTUAL, client, service);
            trades.setContentProvider(ArrayContentProvider.getInstance());
            trades.setInput(List.of(tradeA, otherTrade, tradeB));
            drain(display);
            assertThat(trades.getStructuredSelection().toList(), is(List.of(tradeA, tradeB)));

            var filter = new ViewerFilter()
            {
                @Override
                public boolean select(Viewer viewer, Object parentElement, Object element)
                {
                    return element == otherTrade;
                }
            };
            trades.addFilter(filter);
            drain(display);
            assertThat(trades.getSelection().isEmpty(), is(true));

            trades.removeFilter(filter);
            drain(display);
            assertThat(trades.getStructuredSelection().toList(), is(List.of(tradeA, tradeB)));

            var unrelated = SecuritySelectionViewers.createTable(shell, SWT.MULTI, new Client(), service);
            unrelated.setContentProvider(ArrayContentProvider.getInstance());
            unrelated.setInput(List.of(instrument));
            drain(display);
            assertThat(unrelated.getSelection().isEmpty(), is(true));

            trades.setSelection(new StructuredSelection(otherTrade));
            trades.getTable().notifyListeners(SWT.Selection, new Event());
            trades.setInput(List.of(tradeA, tradeB));
            drain(display);
            assertThat(trades.getSelection().isEmpty(), is(true));
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void detailTablesLeaveRowsUnselectedWhileReportRestoresSelection()
    {
        var client = new Client();
        var service = new SelectionService();
        var instrument = new Security("Selected", "EUR");
        var firstTrade = new Trade(instrument, new Portfolio(), 1);
        var secondTrade = new Trade(instrument, new Portfolio(), 1);
        var rows = List.of(firstTrade, secondTrade);
        service.rememberSelection(client, instrument);

        var display = Display.getDefault();
        var shell = new Shell(display);
        shell.setLocation(-2000, -2000);
        shell.setVisible(true);
        try
        {
            for (int style : new int[] { SWT.MULTI, SWT.MULTI | SWT.VIRTUAL })
            {
                var detail = SecuritySelectionViewers.createTable(shell, style, client, service, false);
                detail.setContentProvider(ArrayContentProvider.getInstance());
                detail.setInput(rows);
                detail.getTable().notifyListeners(SWT.Show, new Event());
                detail.getTable().notifyListeners(SWT.FocusIn, new Event());
                detail.refresh();
                drain(display);
                assertThat(detail.getTable().getItemCount(), is(2));
                assertThat(detail.getSelection().isEmpty(), is(true));

                detail.setSelection(new StructuredSelection(secondTrade));
                detail.getTable().notifyListeners(SWT.Selection, new Event());
                assertThat(detail.getStructuredSelection().toList(), is(List.of(secondTrade)));
                detail.getTable().dispose();
            }

            var report = SecuritySelectionViewers.createTable(shell, SWT.MULTI | SWT.VIRTUAL, client, service);
            report.setContentProvider(ArrayContentProvider.getInstance());
            report.setInput(rows);
            drain(display);
            assertThat(report.getStructuredSelection().toList(), is(rows));
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void revealsRememberedInstrumentInCollapsedTree()
    {
        var client = new Client();
        var service = new SelectionService();
        var instrument = new Security("Selected", "EUR");
        service.rememberSelection(client, instrument);
        var display = Display.getDefault();
        var shell = new Shell(display);
        shell.setLocation(-2000, -2000);
        shell.setVisible(true);
        try
        {
            var tree = SecuritySelectionViewers.createTree(shell, SWT.SINGLE, client, service);
            var group = "Group";
            tree.setContentProvider(new ITreeContentProvider()
            {
                @Override
                public Object[] getElements(Object inputElement)
                {
                    return new Object[] { group };
                }

                @Override
                public Object[] getChildren(Object parentElement)
                {
                    return parentElement == group ? new Object[] { instrument } : new Object[0];
                }

                @Override
                public Object getParent(Object element)
                {
                    return element == instrument ? group : null;
                }

                @Override
                public boolean hasChildren(Object element)
                {
                    return element == group;
                }
            });
            tree.setInput(client);
            drain(display);
            assertThat(tree.getStructuredSelection().getFirstElement(), is(instrument));
            assertThat(tree.getExpandedState(group), is(true));
        }
        finally
        {
            shell.dispose();
        }
    }

    private static void drain(Display display)
    {
        while (display.readAndDispatch())
        {
            // Complete deferred viewer selection updates.
        }
    }
}
