package name.abuchen.portfolio.math;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.util.stream.IntStream;

import org.junit.Test;

import name.abuchen.portfolio.math.Risk.Drawdown;
import name.abuchen.portfolio.util.Interval;

public class DrawdownRecoveryTest
{
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final double TOLERANCE = 1e-10;

    @Test
    public void newTroughOnTheLastDayDoesNotReplaceAnEarlierRecovery()
    {
        var risk = drawdown(0, -.10, .20, .10, .15, 0);

        assertEquals(interval(1, 2), risk.getLongestRecoveryTime());
    }

    @Test
    public void newTroughBeforeTheLastDayStartsANewRecoveryInterval()
    {
        var risk = drawdown(0, -.10, .20, .10, .15, 0, .05, .10, .15);

        assertEquals(interval(5, 8), risk.getLongestRecoveryTime());
    }

    @Test
    public void equalTroughKeepsTheFirstDate()
    {
        var risk = drawdown(0, -.10, .20, .10, .15, .10);

        assertEquals(interval(3, 5), risk.getLongestRecoveryTime());
    }

    @Test
    public void aNewHighEndsRecoveryFromThePreviousTrough()
    {
        var risk = drawdown(0, -.10, .20, .10, .15, .21);

        assertEquals(interval(3, 5), risk.getLongestRecoveryTime());
    }

    @Test
    public void anOpenRecoveryCountsThroughTheLastDay()
    {
        var risk = drawdown(0, -.10, .20, 0, .05, .10);

        assertEquals(interval(3, 5), risk.getLongestRecoveryTime());
    }

    @Test
    public void aSeriesThatFallsUntilTheEndHasNoRecovery()
    {
        var risk = drawdown(0, -.10, -.20, -.30);

        assertEquals(0L, risk.getLongestRecoveryTime().getDays());
    }

    @Test
    public void aLongerCompletedRecoveryRemainsTheMaximum()
    {
        var risk = drawdown(0, -.10, -.05, -.02, .20, .10, .15, 0);

        assertEquals(interval(1, 4), risk.getLongestRecoveryTime());
    }

    @Test
    public void changingRecoveryDoesNotChangeTheOtherDrawdownResults()
    {
        var risk = drawdown(0, -.10, .20, .10, .15, 0);

        assertEquals(1d / 6, risk.getMaxDrawdown(), TOLERANCE);
        assertEquals(interval(2, 5), risk.getIntervalOfMaxDrawdown());
        assertEquals(interval(2, 5), risk.getMaxDrawdownDuration());
        assertArrayEquals(new double[] { 0, -.10, 0, -1d / 12, -1d / 24, -1d / 6 },
                        risk.getMaxDrawdownSerie(), TOLERANCE);
    }

    private static Drawdown drawdown(double... values)
    {
        LocalDate[] dates = IntStream.range(0, values.length).mapToObj(START::plusDays).toArray(LocalDate[]::new);
        return new Drawdown(values, dates, 0);
    }

    private static Interval interval(int start, int end)
    {
        return Interval.of(START.plusDays(start), START.plusDays(end));
    }
}
