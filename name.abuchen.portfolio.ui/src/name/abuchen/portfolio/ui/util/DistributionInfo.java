package name.abuchen.portfolio.ui.util;

import name.abuchen.portfolio.ui.Messages;

/** Distribution labels only; portfolio persistence and calculations are unchanged. */
public final class DistributionInfo
{
    private DistributionInfo()
    {
    }

    public static String getRelease()
    {
        return System.getProperty("name.kibkib.portfolio.release", ""); //$NON-NLS-1$ //$NON-NLS-2$
    }

    public static String getApplicationName()
    {
        return getRelease().isBlank() ? Messages.LabelPortfolioPerformance : "Portfolio Performance Custom"; //$NON-NLS-1$
    }

    public static String getVersionLabel(String upstreamVersion)
    {
        return getRelease().isBlank() ? upstreamVersion : getRelease() + " (PP " + upstreamVersion + ")"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    public static String getWindowTitle()
    {
        String release = getRelease();
        return release.isBlank() ? getApplicationName()
                        : getApplicationName() + " | " + (release.startsWith("kibkib-v") ? release.substring("kibkib-v".length()) : release); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }
}
