package name.abuchen.portfolio.util;

import java.text.DecimalFormat;
import java.text.NumberFormat;

import com.google.common.base.Strings;

public class FormatHelper
{
    private static final NumberFormat sharesFormat = new DecimalFormat("#,##0.###"); //$NON-NLS-1$
    private static String sharesDecimalPlaceholder = "000"; //$NON-NLS-1$

    /** Default threshold in the same minor units as a monetary amount. */
    public static final long DEFAULT_SMALL_MONEY_THRESHOLD = 10_000;

    private static volatile int moneyDisplayPrecision = 2;
    private static volatile long smallMoneyThreshold;

    private static int calculatedQuotePrecision = 2;

    private static boolean alwaysDisplayCurrencyCode = false;
    private static boolean displayPerAnnum = false;

    private FormatHelper()
    {
    }

    public static void setSharesDisplayPrecision(int precision)
    {
        // only maximum, hiding trailing zeroes
        sharesFormat.setMaximumFractionDigits(precision);
        sharesDecimalPlaceholder = Strings.repeat("0", precision); //$NON-NLS-1$
    }

    public static NumberFormat getSharesFormat()
    {
        return sharesFormat;
    }

    public static String getSharesDecimalPartPlaceholder()
    {
        return sharesDecimalPlaceholder;
    }

    public static void setMoneyDisplayPrecision(int precision)
    {
        moneyDisplayPrecision = precision >= 0 && precision <= 2 ? precision : 2;
    }

    public static void setSmallMoneyDisplayPrecision(boolean enabled, long threshold)
    {
        long validThreshold = threshold > 0 ? threshold : DEFAULT_SMALL_MONEY_THRESHOLD;
        smallMoneyThreshold = enabled ? validThreshold : 0;
    }

    public static String getMoneyDisplayFormat(long amount)
    {
        long threshold = smallMoneyThreshold;
        int precision = amount != 0 && amount > -threshold && amount < threshold ? 2 : moneyDisplayPrecision;
        return switch (precision)
        {
            case 0 -> "%,.0f"; //$NON-NLS-1$
            case 1 -> "%,.1f"; //$NON-NLS-1$
            default -> "%,.2f"; //$NON-NLS-1$
        };
    }

    public static void setCalculatedQuoteDisplayPrecision(int precision)
    {
        calculatedQuotePrecision = precision;
    }

    public static int getCalculatedQuoteDisplayPrecision()
    {
        return calculatedQuotePrecision;
    }

    public static boolean alwaysDisplayCurrencyCode()
    {
        return alwaysDisplayCurrencyCode;
    }

    public static void setAlwaysDisplayCurrencyCode(boolean alwaysDisplayCurrencyCode)
    {
        FormatHelper.alwaysDisplayCurrencyCode = alwaysDisplayCurrencyCode;
    }

    public static boolean isDisplayPerAnnum()
    {
        return displayPerAnnum;
    }

    public static void setDisplayPerAnnum(boolean displayPerAnnum)
    {
        FormatHelper.displayPerAnnum = displayPerAnnum;
    }
}
