package name.abuchen.portfolio.ui.util;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

import org.junit.Test;

public class DistributionInfoTest
{
    @Test
    public void testCustomReleaseIsVisibleWithoutChangingTheUpstreamVersion()
    {
        String key = "name.kibkib.portfolio.release"; //$NON-NLS-1$
        String previous = System.getProperty(key);
        try
        {
            System.setProperty(key, "kibkib-v0.90.0-r1"); //$NON-NLS-1$
            assertThat(DistributionInfo.getApplicationName(), is("Portfolio Performance Custom")); //$NON-NLS-1$
            assertThat(DistributionInfo.getVersionLabel("0.90.0"), is("kibkib-v0.90.0-r1 (PP 0.90.0)")); //$NON-NLS-1$ //$NON-NLS-2$
            assertThat(DistributionInfo.getWindowTitle(), is("Portfolio Performance Custom | 0.90.0-r1")); //$NON-NLS-1$
            System.setProperty(key, "kibkib-v0.91.0-r3-dev9"); //$NON-NLS-1$
            assertThat(DistributionInfo.getWindowTitle(), is("Portfolio Performance Custom | 0.91.0-r3-dev9")); //$NON-NLS-1$
            System.clearProperty(key);
            assertThat(DistributionInfo.getVersionLabel("0.90.0"), is("0.90.0")); //$NON-NLS-1$ //$NON-NLS-2$
        }
        finally
        {
            if (previous == null)
                System.clearProperty(key);
            else
                System.setProperty(key, previous);
        }
    }
}
