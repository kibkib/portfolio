package name.abuchen.portfolio.ui.editor;

import java.util.HashMap;
import java.util.Map;

import name.abuchen.portfolio.model.ClientSettings;
import name.abuchen.portfolio.model.ConfigurationSet.Configuration;
import name.abuchen.portfolio.snapshot.ReportingPeriod;

/** Portfolio-local display metadata keyed by the existing period code. */
public final class ReportingPeriodNotes
{
    private static final String SETTINGS_KEY = "pp-custom.reporting-period-notes"; //$NON-NLS-1$

    private ReportingPeriodNotes()
    {
    }

    public static String normalize(String text)
    {
        return text == null ? "" : text.replaceAll("\\R", " ").strip(); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
    }

    public static String format(ReportingPeriod period, String note)
    {
        return note == null || note.isEmpty() ? period.toString() : period + " \u2013 " + note; //$NON-NLS-1$
    }

    static Map<String, String> load(ClientSettings settings)
    {
        var notes = new HashMap<String, String>();
        if (settings.hasConfigurationSet(SETTINGS_KEY))
            settings.getConfigurationSet(SETTINGS_KEY).getConfigurations().forEach(entry -> {
                String note = normalize(entry.getData());
                if (!note.isEmpty())
                    notes.put(entry.getName(), note);
            });
        return notes;
    }

    static void store(ClientSettings settings, Map<String, String> notes)
    {
        var set = settings.getConfigurationSet(SETTINGS_KEY);
        set.clear();
        notes.entrySet().stream().sorted(Map.Entry.comparingByKey())
                        .forEach(entry -> set.add(new Configuration(entry.getKey(), entry.getValue())));
    }
}
