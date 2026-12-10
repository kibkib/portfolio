package name.abuchen.portfolio.ui.views.dashboard;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.swt.widgets.Display;

import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.PortfolioPlugin;
import name.abuchen.portfolio.ui.dialogs.ReportingPeriodDialog;
import name.abuchen.portfolio.ui.util.LabelOnly;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.util.action.MenuContribution;
import name.abuchen.portfolio.util.TextUtil;
import name.abuchen.portfolio.util.Interval;

public class ReportingPeriodConfig implements WidgetConfig
{
    private final WidgetDelegate<?> delegate;

    /**
     * If true, the special 'in the past' and 'in the future' periods are added
     * to the selection menu. Those periods cover the last 100 or next 100
     * years.
     */
    private final boolean withPastAndFuturePeriods;
    private DateTimeFormatter formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG);

    private ReportingPeriod reportingPeriod;

    public ReportingPeriodConfig(WidgetDelegate<?> delegate)
    {
        this(delegate, false);
    }

    public ReportingPeriodConfig(WidgetDelegate<?> delegate, boolean withPastAndFuturePeriods)
    {
        this.delegate = delegate;
        this.withPastAndFuturePeriods = withPastAndFuturePeriods;

        reportingPeriod = readOwnReportingPeriod(delegate.getWidget());
    }

    static ReportingPeriod readOwnReportingPeriod(Dashboard.Widget widget)
    {
        String code = widget.getConfiguration().get(Dashboard.Config.REPORTING_PERIOD.name());
        try
        {
            if (code != null && !code.isEmpty())
                return ReportingPeriod.from(code);
        }
        catch (IOException ignore)
        {
            PortfolioPlugin.log(ignore);
        }
        return null;
    }

    public ReportingPeriod getReportingPeriod()
    {
        return reportingPeriod != null ? reportingPeriod : delegate.getDashboardData().getDefaultReportingPeriod();
    }

    public void setReportingPeriod(ReportingPeriod reportingPeriod)
    {
        delegate.updateLabelAndRefresh(() -> {
            this.reportingPeriod = reportingPeriod;
            if (reportingPeriod != null)
                delegate.getWidget().getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(),
                                reportingPeriod.getCode());
            else
                delegate.getWidget().getConfiguration().remove(Dashboard.Config.REPORTING_PERIOD.name());
        });
    }

    String getOwnPeriodLabel(ReportingPeriod dashboardPeriod)
    {
        return reportingPeriod != null && !reportingPeriod.equals(dashboardPeriod) ? reportingPeriod.toString()
                        : ""; //$NON-NLS-1$
    }

    @Override
    public void menuAboutToShow(IMenuManager manager)
    {
        manager.appendToGroup(DashboardView.INFO_MENU_GROUP_NAME, new LabelOnly(getDisplayLabel()));

        MenuManager subMenu = new MenuManager(Messages.LabelReportingPeriod);

        subMenu.add(new LabelOnly(reportingPeriod != null ? getDisplayLabel()
                        : Messages.LabelUsingDashboardDefaultReportingPeriod));
        subMenu.add(new Separator());

        subMenu.add(new SimpleAction(Messages.MenuUseDashboardDefaultReportingPeriod, a -> setReportingPeriod(null)));

        if (withPastAndFuturePeriods)
        {
            subMenu.add(new SimpleAction(name.abuchen.portfolio.Messages.LabelReportingPeriodInThePast,
                            a -> setReportingPeriod(new ReportingPeriod.Past())));
            subMenu.add(new SimpleAction(name.abuchen.portfolio.Messages.LabelReportingPeriodInTheFuture,
                            a -> setReportingPeriod(new ReportingPeriod.Future())));
            subMenu.add(new Separator());
        }

        delegate.getDashboardData().getDefaultReportingPeriods().stream()
                        .forEach(p -> subMenu.add(new MenuContribution(TextUtil.limit(delegate.getDashboardData().getDefaultReportingPeriods().getLabel(p), 100),
                                        () -> setReportingPeriod(p))));
        subMenu.add(new Separator());

        subMenu.add(new SimpleAction(Messages.LabelReportingAddPeriod, a -> {
            ReportingPeriodDialog dialog = new ReportingPeriodDialog(Display.getDefault().getActiveShell(),
                            getReportingPeriod());
            if (dialog.open() == ReportingPeriodDialog.OK)
            {
                ReportingPeriod rp = dialog.getReportingPeriod();
                delegate.getDashboardData().getDefaultReportingPeriods().add(rp, dialog.getNote());

                setReportingPeriod(rp);
            }
        }));

        manager.add(subMenu);
    }

    private String getDisplayLabel()
    {
        var periods = delegate.getDashboardData().getDefaultReportingPeriods();
        return periods == null ? getReportingPeriod().toString() : periods.getLabel(getReportingPeriod());
    }

    @Override
    public String getLabel()
    {
        StringBuilder label = new StringBuilder();
        label.append(Messages.LabelReportingPeriod).append(": "); //$NON-NLS-1$
        label.append(getDisplayLabel());

        Interval interval = getReportingPeriod().toInterval(LocalDate.now());
        label.append(" (").append(formatter.format(interval.getStart())) //$NON-NLS-1$
                        .append(" - ") //$NON-NLS-1$
                        .append(formatter.format(interval.getEnd())).append(")"); //$NON-NLS-1$
        if (reportingPeriod == null)
            label.append(" | ").append(Messages.LabelUsingDashboardDefaultReportingPeriod); //$NON-NLS-1$
        return label.toString();
    }
}
