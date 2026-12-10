package name.abuchen.portfolio.ui.util.viewers;

import java.io.IOException;
import java.text.MessageFormat;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Widget;

import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.dialogs.ReportingPeriodDialog;
import name.abuchen.portfolio.ui.editor.ReportingPeriods;
import name.abuchen.portfolio.util.TextUtil;

public class ReportingPeriodColumnOptions implements Column.Options<ReportingPeriod>
{
    private String columnLabel;
    private List<ReportingPeriod> defaultOptions;

    private ReportingPeriods periods;

    public ReportingPeriodColumnOptions(String columnLabel, List<ReportingPeriod> defaultOptions)
    {
        this.columnLabel = columnLabel;
        this.defaultOptions = defaultOptions;
    }

    void setReportingPeriods(ReportingPeriods periods)
    {
        this.periods = periods;
    }

    @Override
    public List<ReportingPeriod> getOptions()
    {
        return defaultOptions;
    }

    @Override
    public ReportingPeriod valueOf(String s)
    {
        try
        {
            return ReportingPeriod.from(s);
        }
        catch (IOException e)
        {
            throw new IllegalArgumentException(e);
        }
    }

    @Override
    public String toString(ReportingPeriod option)
    {
        return option.getCode();
    }

    @Override
    public String getColumnLabel(ReportingPeriod option)
    {
        return MessageFormat.format(columnLabel, getMenuLabel(option));
    }

    @Override
    public String getMenuLabel(ReportingPeriod option)
    {
        return periods == null || periods.getNote(option).isEmpty() ? option.toString()
                        : TextUtil.limit(periods.getLabel(option), 100);
    }

    @Override
    public String getDescription(ReportingPeriod option)
    {
        return periods == null || periods.getNote(option).isEmpty() ? null : periods.getLabel(option);
    }

    void refreshOnNoteChange(ReportingPeriod period, Widget header, Supplier<String> readTitle,
                    Consumer<String> writeTitle, Runnable refreshTooltip)
    {
        if (periods == null)
            return;

        Runnable listener = new Runnable()
        {
            private String previous = getColumnLabel(period);

            @Override
            public void run()
            {
                String current = getColumnLabel(period);
                if (previous.equals(readTitle.get()) && !current.equals(previous))
                    writeTitle.accept(current);
                previous = current;
                refreshTooltip.run();
            }
        };
        periods.addNoteListener(listener);
        header.addListener(SWT.Dispose, event -> periods.removeNoteListener(listener));
    }

    @Override
    public boolean canCreateNewOptions()
    {
        return true;
    }

    @Override
    public ReportingPeriod createNewOption(Shell shell)
    {
        ReportingPeriodDialog dialog = new ReportingPeriodDialog(shell, null);
        if (dialog.open() == ReportingPeriodDialog.OK)
        {
            ReportingPeriod p = dialog.getReportingPeriod();
            defaultOptions.add(p);
            if (periods != null && !dialog.getNote().isEmpty())
                periods.add(p, dialog.getNote());
            return p;
        }
        return null;
    }
}