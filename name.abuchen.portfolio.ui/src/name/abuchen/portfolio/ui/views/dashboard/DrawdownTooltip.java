package name.abuchen.portfolio.ui.views.dashboard;

import java.text.MessageFormat;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.util.Interval;

final class DrawdownTooltip
{
    private DrawdownTooltip()
    {
    }

    static DateTimeFormatter dates()
    {
        return DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG);
    }

    static String days(long days)
    {
        return MessageFormat.format(Messages.LabelDrawdownDays, days);
    }

    static String withDays(String range, Interval interval)
    {
        return MessageFormat.format(Messages.LabelDrawdownRangeWithDays, range, days(interval.getDays()));
    }

    static String range(Interval interval)
    {
        var dates = dates();
        return withDays(MessageFormat.format(Messages.LabelDateXToY, dates.format(interval.getStart()),
                        dates.format(interval.getEnd())), interval);
    }
}
