package name.abuchen.portfolio.money;

import static org.junit.Assert.assertEquals;

import java.util.Locale;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import name.abuchen.portfolio.util.FormatHelper;

@SuppressWarnings("nls")
public class MoneyDisplayPrecisionTest
{
    private Locale locale;
    private boolean discreet;
    private boolean currency;

    @Before
    public void setup()
    {
        locale = Locale.getDefault();
        discreet = DiscreetMode.isActive();
        currency = FormatHelper.alwaysDisplayCurrencyCode();
        Locale.setDefault(Locale.US);
        DiscreetMode.setActive(false);
        FormatHelper.setAlwaysDisplayCurrencyCode(false);
        FormatHelper.setMoneyDisplayPrecision(2);
    }

    @After
    public void reset()
    {
        FormatHelper.setMoneyDisplayPrecision(2);
        FormatHelper.setAlwaysDisplayCurrencyCode(currency);
        DiscreetMode.setActive(discreet);
        Locale.setDefault(locale);
    }

    @Test
    public void defaultsAndInvalidPreferencesPreserveCents()
    {
        assertEquals("1,234.56", Values.Amount.format(123456L));
        for (int invalid : new int[] { -1, 3, Integer.MAX_VALUE })
        {
            FormatHelper.setMoneyDisplayPrecision(invalid);
            assertEquals("1,234.56", Values.Amount.format(123456L));
        }
    }

    @Test
    public void roundingIsSymmetricIncludingHalfAndZero()
    {
        FormatHelper.setMoneyDisplayPrecision(0);
        assertEquals("2", Values.Amount.format(150L));
        assertEquals("-2", Values.Amount.format(-150L));
        assertEquals("0", Values.Amount.format(0L));
        FormatHelper.setMoneyDisplayPrecision(1);
        assertEquals("1.3", Values.Amount.format(125L));
        assertEquals("-1.3", Values.Amount.format(-125L));
        assertEquals("0.0", Values.Amount.format(0L));
        FormatHelper.setMoneyDisplayPrecision(2);
        assertEquals("-1.25", Values.Amount.format(-125L));
    }

    @Test
    public void currenciesAndCurrencyVisibilityUseTheSamePrecision()
    {
        FormatHelper.setMoneyDisplayPrecision(1);
        for (String code : new String[] { "EUR", "USD", "CZK", "JPY" })
        {
            var value = Money.of(code, 123456);
            assertEquals(code + " 1,234.6", Values.Money.format(value));
            assertEquals("1,234.6", Values.Money.format(value, code));
            assertEquals(code + " 1,234.6", Values.Money.format(value, "XXX"));
        }
        FormatHelper.setAlwaysDisplayCurrencyCode(true);
        assertEquals("EUR 1,234.6", Values.Money.format(Money.of("EUR", 123456), "EUR"));
    }

    @Test
    public void czechLocaleAndPrecisionSwitchingAreImmediate()
    {
        Locale.setDefault(Locale.forLanguageTag("cs-CZ"));
        FormatHelper.setMoneyDisplayPrecision(1);
        assertEquals("12,6", Values.Amount.format(1256L));
        assertEquals("CZK 12,6", Values.Money.format(Money.of("CZK", 1256)));
        FormatHelper.setMoneyDisplayPrecision(0);
        assertEquals("13", Values.Amount.format(1256L));
        FormatHelper.setMoneyDisplayPrecision(2);
        assertEquals("12,56", Values.Amount.format(1256L));
    }

    @Test
    public void totalsRoundOnlyAfterExactAddition()
    {
        var first = Money.of("EUR", 149);
        var second = Money.of("EUR", 149);
        FormatHelper.setMoneyDisplayPrecision(0);
        assertEquals("EUR 1", Values.Money.format(first));
        assertEquals("EUR 3", Values.Money.format(first.add(second)));
        assertEquals(298L, first.add(second).getAmount());
        assertEquals(149L, first.getAmount());
    }

    @Test
    public void editPatternsAndOtherValueTypesKeepTheirPrecision()
    {
        var share = Values.Share.format(1234567L);
        var percent = Values.Percent.format(0.123456);
        var quote = Values.Quote.format(123456789L);
        var calculated = Values.CalculatedQuote.format(123456789L);
        var fraction = Values.AmountFraction.format(1234567L);
        for (int digits = 0; digits <= 2; digits++)
        {
            FormatHelper.setMoneyDisplayPrecision(digits);
            assertEquals(share, Values.Share.format(1234567L));
            assertEquals(percent, Values.Percent.format(0.123456));
            assertEquals(quote, Values.Quote.format(123456789L));
            assertEquals(calculated, Values.CalculatedQuote.format(123456789L));
            assertEquals(fraction, Values.AmountFraction.format(1234567L));
            assertEquals("#,##0.00", Values.Amount.pattern());
            assertEquals(2, Values.Amount.precision());
            assertEquals(100, Values.Amount.factor());
            assertEquals(123456L, Values.Amount.factorize(1234.56));
            assertEquals("1,234.56", Values.AmountFullPrecision.format(123456L));
            assertEquals("EUR 1,234.56", Money.of("EUR", 123456).toString());
            assertEquals("EUR 1,234.56", Values.MoneyFullPrecision.format(Money.of("EUR", 123456)));
        }
    }

    @Test
    public void discreetModeAndAlwaysVisibleRemainEffective()
    {
        FormatHelper.setMoneyDisplayPrecision(0);
        DiscreetMode.setActive(true);
        assertEquals("***", Values.Amount.format(123456L));
        assertEquals("EUR ***", Values.Money.format(Money.of("EUR", 123456)));
        assertEquals("***", Values.Money.format(Money.of("EUR", 123456), "EUR"));
        assertEquals("1,235", Values.Money.formatAlwaysVisible(Money.of("EUR", 123456), "EUR"));
    }

    @Test
    public void explicitShortFormatsAndZeroSuppressionStayUnchanged()
    {
        for (int digits = 0; digits <= 2; digits++)
        {
            FormatHelper.setMoneyDisplayPrecision(digits);
            assertEquals("EUR 1,235", Values.MoneyShort.format(Money.of("EUR", 123456)));
            assertEquals(null, Values.Money.formatNonZero(Money.of("EUR", 0)));
            assertEquals(null, Values.Amount.formatNonZero(0L));
        }
    }
}
