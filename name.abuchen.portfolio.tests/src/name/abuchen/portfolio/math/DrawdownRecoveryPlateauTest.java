package name.abuchen.portfolio.math;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.stream.IntStream;

import org.junit.Test;

import name.abuchen.portfolio.math.Risk.Drawdown;
import name.abuchen.portfolio.util.Interval;

public class DrawdownRecoveryPlateauTest
{
    private static final LocalDate START = LocalDate.of(2026, 12, 14);

    @Test
    public void exactReturnToHighClosesRecoveryBeforeFollowingZeroDays()
    {
        var risk = drawdown(0, -0.02, -0.04, 0, 0, 0, 0, 0);

        assertEquals(interval(2, 3), risk.getLongestRecoveryTime());
        assertFalse(risk.isRecoveryOngoing());
        assertArrayEquals(new double[] { 0, -0.02, -0.04, 0, 0, 0, 0, 0 },
                        risk.getMaxDrawdownSerie(), 1e-10);
        assertEquals(interval(0, 2), risk.getIntervalOfMaxDrawdown());
    }

    @Test
    public void newHighAndFlatDaysDoNotCreateAnotherRecovery()
    {
        var risk = drawdown(0, -0.02, -0.04, 0.01, 0.01, 0.01, 0.01, 0.01);

        assertEquals(interval(2, 3), risk.getLongestRecoveryTime());
        assertFalse(risk.isRecoveryOngoing());
    }

    @Test
    public void newDeclineAtSameHighStartsAnIndependentRecovery()
    {
        var risk = drawdown(0, -0.1, 0, 0, -0.02, -0.01, -0.005, -0.003);

        assertEquals(interval(4, 7), risk.getLongestRecoveryTime());
        assertTrue(risk.isRecoveryOngoing());
    }

    @Test
    public void zeroOnlySeriesHasNoRecovery()
    {
        var risk = drawdown(0, 0, 0, 0, 0);

        assertEquals(0L, risk.getLongestRecoveryTime().getDays());
        assertFalse(risk.isRecoveryOngoing());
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
