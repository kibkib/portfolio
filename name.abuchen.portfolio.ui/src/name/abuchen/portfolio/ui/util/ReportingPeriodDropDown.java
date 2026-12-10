package name.abuchen.portfolio.ui.util;

import java.time.LocalDate;
import java.util.Objects;

import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.ToolBar;

import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.dialogs.EditReportingPeriodsDialog;
import name.abuchen.portfolio.ui.dialogs.ReportingPeriodDialog;
import name.abuchen.portfolio.ui.editor.PortfolioPart;
import name.abuchen.portfolio.ui.editor.ReportingPeriods;
import name.abuchen.portfolio.ui.util.action.MenuContribution;
import name.abuchen.portfolio.util.TextUtil;

public final class ReportingPeriodDropDown extends DropDown implements IMenuListener
{
    @FunctionalInterface
    public interface ReportingPeriodListener
    {
        void reportingPeriodUpdated();
    }

    private final PortfolioPart part;
    private final ReportingPeriodListener listener;

    private ReportingPeriod selected;
    private final ReportingPeriods periods;
    private final Runnable refreshLabel = this::refreshLabel;
    private boolean listening;

    public ReportingPeriodDropDown(final PortfolioPart part, ReportingPeriodListener listener)
    {
        super("x", null, SWT.DROP_DOWN, null); //$NON-NLS-1$
        this.part = part;
        this.listener = Objects.requireNonNull(listener);

        this.selected = part.getSelectedPeriod();
        this.periods = part.getReportingPeriods();

        setMenuListener(this);
        refreshLabel();
        addDisposeListener(event -> {
            periods.removeNoteListener(refreshLabel);
            listening = false;
        });
    }

    @Override
    public void menuAboutToShow(IMenuManager manager)
    {
        periods.stream().forEach(period -> manager.add(new MenuContribution(
                        TextUtil.limit(periods.getLabel(period), 100), () -> {
                            doSelect(period);
                            listener.reportingPeriodUpdated();
                        }, period.equals(selected))));

        manager.add(new Separator());
        manager.add(new SimpleAction(Messages.LabelReportingAddPeriod, a -> {
            ReportingPeriodDialog dialog = new ReportingPeriodDialog(Display.getDefault().getActiveShell(), selected);

            if (dialog.open() == Window.OK)
            {
                ReportingPeriod period = dialog.getReportingPeriod();

                periods.add(period, dialog.getNote());
                doSelect(period);

                if (listener != null)
                    listener.reportingPeriodUpdated();
            }
        }));

        manager.add(new SimpleAction(Messages.MenuReportingPeriodManage, a -> {
            EditReportingPeriodsDialog dialog = new EditReportingPeriodsDialog(Display.getDefault().getActiveShell(), periods);

            if (dialog.open() == Window.OK)
            {
                periods.replaceAll(dialog.getReportingPeriods(), dialog.getNotes());

                // make sure at least one entry exists
                if (periods.stream().findAny().isEmpty())
                    periods.add(selected, null);

                if (!periods.contains(selected))
                {
                    doSelect(periods.stream().findFirst().get());
                    listener.reportingPeriodUpdated();
                }

            }
        }));
    }

    public void doSelect(ReportingPeriod period)
    {
        selected = period;
        part.setSelectedPeriod(period);
        refreshLabel();
    }

    @Override
    public void fill(ToolBar parent, int index)
    {
        super.fill(parent, index);
        if (parent != null && !listening)
        {
            periods.addNoteListener(refreshLabel);
            listening = true;
            refreshLabel();
        }
    }

    private void refreshLabel()
    {
        String label = periods.getLabel(selected);
        setLabel(TextUtil.limit(label, 60));
        String interval = selected.toInterval(LocalDate.now()).toString();
        setToolTip(periods.getNote(selected).isEmpty() ? interval : label + "\n" + interval); //$NON-NLS-1$
    }

    public ReportingPeriod getSelectedPeriod()
    {
        return selected;
    }
}
