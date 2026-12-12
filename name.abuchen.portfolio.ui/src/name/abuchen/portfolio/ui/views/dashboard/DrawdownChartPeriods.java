package name.abuchen.portfolio.ui.views.dashboard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.TreeMap;

import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.util.Interval;

/** Date ranges used only to present the existing drawdown series. */
public final class DrawdownChartPeriods
{
    public enum Kind
    {
        CURRENT, DECLINE, DRAWDOWN, RECOVERY
    }

    private record Highlight(Interval interval, boolean ongoing)
    {
    }

    private final Map<Kind, Highlight> highlights = new EnumMap<>(Kind.class);

    public static DrawdownChartPeriods of(PerformanceIndex index)
    {
        var periods = new DrawdownChartPeriods();
        var dates = index.getDates();
        if (dates.length < 2 || index.getFirstDataPoint().filter(d -> d.isBefore(dates[dates.length - 1])).isEmpty())
            return periods;

        var risk = index.getDrawdown();
        if (risk.getMaxDrawdown() > 0)
        {
            periods.add(Kind.DECLINE, risk.getMaxDeclineDuration(), risk.isMaxDeclineOngoing());
            periods.add(Kind.DRAWDOWN, risk.getMaxDrawdownDuration(), risk.isMaxDrawdownOngoing());
            periods.add(Kind.RECOVERY, risk.getLongestRecoveryTime(), risk.isRecoveryOngoing());
        }

        var peakDay = peakIndex(index);
        double[] returns = index.getAccumulatedPercentage();
        if (peakDay.isPresent() && returns[peakDay.getAsInt()] > 0
                        && returns[returns.length - 1] < returns[peakDay.getAsInt()])
            periods.add(Kind.CURRENT, Interval.of(dates[peakDay.getAsInt()], dates[dates.length - 1]), true);
        return periods;
    }

    public static OptionalInt peakIndex(PerformanceIndex index)
    {
        if (index.getDates().length == 0 || index.getFirstDataPoint().isEmpty())
            return OptionalInt.empty();

        // Match the overview and current drawdown: use the first occurrence
        // of a tied high in the cumulative TTWROR of the full period.
        double[] returns = index.getAccumulatedPercentage();
        double peak = Double.NEGATIVE_INFINITY;
        int peakDay = -1;
        for (int day = 0; day < returns.length; day++)
        {
            if (returns[day] > peak)
            {
                peak = returns[day];
                peakDay = day;
            }
        }
        return peakDay >= 0 ? OptionalInt.of(peakDay) : OptionalInt.empty();
    }

    private void add(Kind kind, Interval interval, boolean ongoing)
    {
        if (interval.getDays() > 0)
            highlights.put(kind, new Highlight(interval, ongoing));
    }

    public Optional<Interval> range(Kind kind)
    {
        return Optional.ofNullable(highlights.get(kind)).map(Highlight::interval);
    }

    public Map<LocalDate, List<Kind>> boundaries()
    {
        Map<LocalDate, List<Kind>> boundaries = new TreeMap<>();
        highlights.forEach((kind, highlight) -> {
            var interval = highlight.interval();
            boundaries.computeIfAbsent(interval.getStart(), date -> new ArrayList<>()).add(kind);
            if (kind != Kind.CURRENT && !highlight.ongoing())
                boundaries.computeIfAbsent(interval.getEnd(), date -> new ArrayList<>()).add(kind);
        });
        return boundaries;
    }

    public List<String> tooltip(LocalDate date)
    {
        var lines = new ArrayList<String>();
        highlights.forEach((kind, highlight) -> {
            var interval = highlight.interval();
            if (!date.isBefore(interval.getStart()) && !date.isAfter(interval.getEnd()))
            {
                String label = switch (kind)
                {
                    case CURRENT -> Messages.LabelCurrentDrawdown;
                    case DECLINE -> Messages.LabelMaximumDeclineDuration;
                    case DRAWDOWN -> Messages.LabelMaximumDrawdownDuration;
                    case RECOVERY -> Messages.LabelMaximumRecoveryDuration;
                };
                lines.add(label);
                lines.add(DrawdownTooltip.range(interval));
                if (highlight.ongoing())
                    lines.add(Messages.TooltipDrawdownOverviewOngoing);
            }
        });
        return lines;
    }
}
