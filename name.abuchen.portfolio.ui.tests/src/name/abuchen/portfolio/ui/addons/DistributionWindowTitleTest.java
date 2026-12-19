package name.abuchen.portfolio.ui.addons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.eclipse.e4.ui.model.application.MApplicationFactory;
import org.eclipse.e4.ui.model.application.ui.basic.MBasicFactory;
import org.junit.Test;

import name.abuchen.portfolio.ui.util.DistributionInfo;

@SuppressWarnings("nls")
public class DistributionWindowTitleTest
{
    @Test
    public void restoredReleaseTitleFollowsTheCurrentProductWithoutResettingTheModel()
    {
        String key = "name.kibkib.portfolio.release";
        String previous = System.getProperty(key);
        try
        {
            var application = MApplicationFactory.INSTANCE.createApplication();
            var window = MBasicFactory.INSTANCE.createTrimmedWindow();
            window.setElementId("name.abuchen.portfolio.ui.window.mainwindow");
            window.setLabel("Portfolio Performance Custom | kibkib-v0.90.0-r1");
            window.setWidth(1234);
            window.getPersistedState().put("user.preference", "keep-me");
            var part = MBasicFactory.INSTANCE.createPart();
            part.getPersistedState().put("test.portfolio", "synthetic.xml");
            window.getSharedElements().add(part);
            application.getChildren().add(window);

            for (String release : new String[] { "kibkib-v0.90.0-r2", "kibkib-v0.90.0-r3", "kibkib-v0.90.0-r3-dev9" })
            {
                System.setProperty(key, release);
                new StartupAddon().updateDistributionWindowTitle(application);
                assertEquals("Portfolio Performance Custom | " + release.substring("kibkib-v".length()), window.getLabel());
                assertEquals(DistributionInfo.getWindowTitle(), window.getLabel());
                assertEquals(release + " (PP 0.90.0)", DistributionInfo.getVersionLabel("0.90.0"));
                assertEquals(1234, window.getWidth());
                assertEquals("keep-me", window.getPersistedState().get("user.preference"));
                assertSame(part, window.getSharedElements().get(0));
                assertEquals("synthetic.xml", part.getPersistedState().get("test.portfolio"));
            }
        }
        finally
        {
            restore(key, previous);
        }
    }

    @Test
    public void officialProductAndDocumentWindowLabelsArePreserved()
    {
        String key = "name.kibkib.portfolio.release";
        String previous = System.getProperty(key);
        try
        {
            var application = MApplicationFactory.INSTANCE.createApplication();
            var window = MBasicFactory.INSTANCE.createTrimmedWindow();
            window.setElementId("name.abuchen.portfolio.ui.window.mainwindow");
            window.setLabel("Official product title");
            var document = MBasicFactory.INSTANCE.createTrimmedWindow();
            document.setElementId("document-window");
            document.setLabel("Document title");
            application.getChildren().add(window);
            application.getChildren().add(document);
            System.clearProperty(key);
            new StartupAddon().updateDistributionWindowTitle(application);
            assertEquals("Official product title", window.getLabel());
            System.setProperty(key, "kibkib-v0.90.0-r3");
            new StartupAddon().updateDistributionWindowTitle(application);
            assertEquals("Document title", document.getLabel());
        }
        finally
        {
            restore(key, previous);
        }
    }

    private static void restore(String key, String previous)
    {
        if (previous == null)
            System.clearProperty(key);
        else
            System.setProperty(key, previous);
    }
}
