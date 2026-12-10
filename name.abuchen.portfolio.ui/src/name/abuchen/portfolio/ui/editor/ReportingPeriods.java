package name.abuchen.portfolio.ui.editor;

import static name.abuchen.portfolio.util.CollectorsUtil.toMutableList;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import name.abuchen.portfolio.model.ClientSettings;
import name.abuchen.portfolio.model.ConfigurationSet.Configuration;
import name.abuchen.portfolio.model.ConfigurationSet.WellKnownConfigurationSets;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.PortfolioPlugin;

public class ReportingPeriods
{
    private final ClientSettings settings;
    private final Runnable touch;
    private final List<Runnable> noteListeners = new ArrayList<>();
    private Map<String, String> notes;
    private ArrayList<ReportingPeriod> periods;

    ReportingPeriods(ClientInput clientInput)
    {
        this(clientInput.getClient().getSettings(),
                        () -> clientInput.getPreferenceStore().getString("AbstractHistoricView"), clientInput::touch); //$NON-NLS-1$
    }

    ReportingPeriods(ClientSettings settings, Supplier<String> legacy, Runnable touch)
    {
        this.settings = settings;
        this.touch = touch;
        this.notes = ReportingPeriodNotes.load(settings);
        loadReportingPeriods(legacy);
    }

    public Stream<ReportingPeriod> stream()
    {
        return periods.stream();
    }

    public void add(ReportingPeriod period, String note)
    {
        if (!periods.contains(period))
        {
            periods.add(period);
            storeReportingPeriods();
        }

        String normalized = ReportingPeriodNotes.normalize(note);
        if (!normalized.isEmpty())
        {
            var updated = new HashMap<>(notes);
            updated.put(period.getCode(), normalized);
            storeNotes(updated);
        }
    }

    public void replaceAll(List<ReportingPeriod> reportingPeriods, Map<ReportingPeriod, String> editedNotes)
    {
        if (!periods.equals(reportingPeriods))
        {
            periods.clear();
            periods.addAll(reportingPeriods);
            storeReportingPeriods();
        }

        var updated = new HashMap<String, String>();
        for (ReportingPeriod period : reportingPeriods)
        {
            String note = ReportingPeriodNotes.normalize(editedNotes.get(period));
            if (!note.isEmpty())
                updated.put(period.getCode(), note);
        }
        storeNotes(updated);
    }

    public String getNote(ReportingPeriod period)
    {
        return notes.getOrDefault(period.getCode(), ""); //$NON-NLS-1$
    }

    public String getLabel(ReportingPeriod period)
    {
        return ReportingPeriodNotes.format(period, getNote(period));
    }

    public void addNoteListener(Runnable listener)
    {
        noteListeners.add(listener);
    }

    public void removeNoteListener(Runnable listener)
    {
        noteListeners.remove(listener);
    }

    private void storeNotes(Map<String, String> updated)
    {
        if (notes.equals(updated))
            return;

        notes = updated;
        ReportingPeriodNotes.store(settings, notes);
        touch.run();
        List.copyOf(noteListeners).forEach(Runnable::run);
    }

    public boolean contains(ReportingPeriod p)
    {
        return periods.contains(p);
    }

    public int size()
    {
        return periods.size();
    }

    private void loadReportingPeriods(Supplier<String> legacy)
    {
        periods = (ArrayList<ReportingPeriod>) settings
                        .getConfigurationSet(WellKnownConfigurationSets.REPORTING_PERIODS) //
                        .getConfigurations().map(c -> reportingPeriodStringToReportingPeriod(c.getData())) //
                        .filter(java.util.Optional::isPresent) //
                        .map(java.util.Optional::get).collect(toMutableList());

        // if periods not in client file, load them from settings file
        // (legacy)
        if (periods.isEmpty())
        {
            periods = legacyStringToReportingPeriods(legacy.get());

            // immediately store periods in case they were loaded from legacy
            if (!periods.isEmpty())
                storeReportingPeriods();
        }

        if (periods.isEmpty())
        {
            periods = defaultReportingPeriods();
        }
    }

    private static ArrayList<ReportingPeriod> defaultReportingPeriods()
    {
        var answer = new ArrayList<ReportingPeriod>();
        for (int ii = 1; ii <= 3; ii++)
            answer.add(new ReportingPeriod.LastX(ii, 0));
        return answer;
    }

    private static Optional<ReportingPeriod> reportingPeriodStringToReportingPeriod(String code)
    {
        try
        {
            return Optional.of(ReportingPeriod.from(code));
        }
        catch (IOException | RuntimeException ignore)
        {
            PortfolioPlugin.log(ignore);
        }
        return Optional.empty();
    }

    private ArrayList<ReportingPeriod> legacyStringToReportingPeriods(String string)
    {
        if (string == null || string.trim().length() <= 0)
            return new ArrayList<>();

        return (ArrayList<ReportingPeriod>) Arrays.stream(string.split(";")) //$NON-NLS-1$
                        .map(c -> reportingPeriodStringToReportingPeriod(c)) //
                        .filter(java.util.Optional::isPresent) //
                        .map(java.util.Optional::get).collect(toMutableList());
    }

    private void storeReportingPeriods()
    {
        var set = settings
                        .getConfigurationSet(WellKnownConfigurationSets.REPORTING_PERIODS);
        set.clear();
        periods.forEach(rp -> set.add(new Configuration("", "", rp.getCode()))); //$NON-NLS-1$ //$NON-NLS-2$
        touch.run();
    }
}
