package name.abuchen.portfolio.ui.addons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.e4.core.services.log.Logger;
import org.eclipse.e4.ui.workbench.IWorkbench;
import org.junit.Test;
import org.osgi.framework.FrameworkUtil;

import name.abuchen.portfolio.bootstrap.LifeCycleManager;

@SuppressWarnings({ "nls", "restriction" })
public class CustomApplicationModelTest
{
    @Test
    public void testRefreshOnCustomReleaseChangeAndKeepLayout() throws Exception
    {
        var manager = new LifeCycleManager();
        var preferences = mock(IEclipsePreferences.class);
        setField(manager, "preferences", preferences);
        setField(manager, "logger", mock(Logger.class));
        String bundleVersion = FrameworkUtil.getBundle(LifeCycleManager.class).getVersion().toString();
        when(preferences.get("model.version", null)).thenReturn(bundleVersion);
        when(preferences.get("model.version", "0.0.0")).thenReturn(bundleVersion);
        String releaseKey = "name.kibkib.portfolio.release";
        String oldRelease = System.getProperty(releaseKey);
        String oldClear = System.getProperty(IWorkbench.CLEAR_PERSISTED_STATE);
        String forceKey = "model.forceClearPersistedState";
        String oldForce = System.getProperty(forceKey);
        try
        {
            System.setProperty(releaseKey, "kibkib-v0.91.0-r3-dev25");
            System.clearProperty(IWorkbench.CLEAR_PERSISTED_STATE);
            System.clearProperty(forceKey);
            when(preferences.get("model.customRelease", "")).thenReturn("");
            invoke(manager, "checkForModelChanges");
            assertEquals("true", System.getProperty(IWorkbench.CLEAR_PERSISTED_STATE));
            assertNull(System.getProperty(forceKey));
            invoke(manager, "saveModelVersion");
            verify(preferences).put("model.customRelease", "kibkib-v0.91.0-r3-dev25");

            when(preferences.get("model.customRelease", "")).thenReturn("kibkib-v0.91.0-r3-dev25");
            System.clearProperty(IWorkbench.CLEAR_PERSISTED_STATE);
            invoke(manager, "checkForModelChanges");
            assertNull(System.getProperty(IWorkbench.CLEAR_PERSISTED_STATE));

            System.setProperty(releaseKey, "kibkib-v0.91.0-r3");
            invoke(manager, "checkForModelChanges");
            assertEquals("true", System.getProperty(IWorkbench.CLEAR_PERSISTED_STATE));
        }
        finally
        {
            restore(releaseKey, oldRelease);
            restore(IWorkbench.CLEAR_PERSISTED_STATE, oldClear);
            restore(forceKey, oldForce);
        }
    }

    private static void setField(LifeCycleManager manager, String name, Object value) throws Exception
    {
        var field = LifeCycleManager.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(manager, value);
    }

    private static void invoke(LifeCycleManager manager, String name) throws Exception
    {
        var method = LifeCycleManager.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(manager);
    }

    private static void restore(String key, String value)
    {
        if (value == null)
            System.clearProperty(key);
        else
            System.setProperty(key, value);
    }
}
