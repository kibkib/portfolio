package name.abuchen.portfolio.ui.views.columns;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.swt.SWT;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.viewers.Column;
import name.abuchen.portfolio.ui.util.viewers.ColumnViewerSorter;
import name.abuchen.portfolio.util.TradeCalendarManager;

public class CalendarColumn extends Column
{
    public CalendarColumn()
    {
        super("calendar", Messages.LabelSecurityCalendar, SWT.LEFT, 130); //$NON-NLS-1$
        setGroupLabel(Messages.GroupLabelDataQuality);
        setVisible(false);
        setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object element)
            {
                return label((Security) element);
            }
        });
        setSorter(ColumnViewerSorter.createIgnoreCase(element -> label((Security) element)));
    }

    static String label(Security security)
    {
        var calendar = TradeCalendarManager.getInstance(security.getCalendar());
        return (calendar == null ? TradeCalendarManager.createInheritDefaultOption() : calendar).getDescription();
    }
}
