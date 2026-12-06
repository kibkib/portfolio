package name.abuchen.portfolio.ui.util.chart;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;

import org.junit.Test;

public class TimelineChartToolTipTest
{
    @Test
    public void usesTheSameObservationForTheValueAndItsDetailsBetweenQuoteDates()
    {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        LocalDate monday = friday.plusDays(3);
        LocalDate[] dates = { friday, monday };

        assertEquals(0, TimelineChartToolTip.findPointIndex(dates, friday));
        assertEquals(0, TimelineChartToolTip.findPointIndex(dates, friday.plusDays(1)));
        assertEquals(1, TimelineChartToolTip.findPointIndex(dates, monday));
        assertEquals(-1, TimelineChartToolTip.findPointIndex(dates, friday.minusDays(1)));
        assertEquals(-1, TimelineChartToolTip.findPointIndex(dates, monday.plusDays(1)));
    }
}
