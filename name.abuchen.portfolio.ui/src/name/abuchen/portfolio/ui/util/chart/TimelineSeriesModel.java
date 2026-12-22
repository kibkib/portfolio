package name.abuchen.portfolio.ui.util.chart;

import java.time.LocalDate;
import java.util.List;

import org.eclipse.swtchart.model.DoubleArraySeriesModel;

public class TimelineSeriesModel extends DoubleArraySeriesModel
{
    public record TooltipDetail(String label, String value)
    {
    }

    private final LocalDate[] xdata;

    public TimelineSeriesModel(LocalDate[] xSeries, double[] ySeries)
    {
        super(toEpochDay(xSeries), ySeries);

        xdata = xSeries;
    }

    public LocalDate[] getXDateSeries()
    {
        return xdata;
    }

    public double getTooltipValue(int pointIndex, double plottedValue)
    {
        return plottedValue;
    }

    public List<TooltipDetail> getTooltipDetails(int pointIndex)
    {
        return List.of();
    }

    public static double[] toEpochDay(LocalDate[] dates)
    {
        double[] answer = new double[dates.length];
        for (int ii = 0; ii < answer.length; ii++)
            answer[ii] = dates[ii].toEpochDay();
        return answer;
    }
}
