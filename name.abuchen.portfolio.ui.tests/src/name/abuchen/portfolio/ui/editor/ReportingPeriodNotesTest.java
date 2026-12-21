package name.abuchen.portfolio.ui.editor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.ClientFactory;
import name.abuchen.portfolio.model.ConfigurationSet.Configuration;
import name.abuchen.portfolio.model.ConfigurationSet.WellKnownConfigurationSets;
import name.abuchen.portfolio.model.Dashboard;
import name.abuchen.portfolio.model.ClientFileType;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.ui.dialogs.EditReportingPeriodsDialog;

@SuppressWarnings("nls")
public class ReportingPeriodNotesTest
{
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private static ReportingPeriods periods(Client client)
    {
        return new ReportingPeriods(client.getSettings(), () -> "", () -> {});
    }

    @Test
    public void notesAreOptionalAndCanBeAddedChangedAndCleared()
    {
        var client = new Client();
        var periods = periods(client);
        var year = new ReportingPeriod.YearX(2026);
        periods.add(year, "   ");
        assertEquals(year.toString(), periods.getLabel(year));
        assertFalse(client.getSettings().hasConfigurationSet("pp-custom.reporting-period-notes"));

        AtomicInteger updates = new AtomicInteger();
        periods.addNoteListener(updates::incrementAndGet);
        int count = periods.size();
        periods.add(year, "  First   note  ");
        assertEquals("First   note", periods.getNote(year));
        assertEquals(year + " \u2013 First   note", periods.getLabel(year));
        assertEquals(count, periods.size());

        var ordered = periods.stream().toList();
        periods.replaceAll(ordered, Map.of(year, "Edited"));
        assertEquals("Edited", periods.getNote(year));
        assertEquals(ordered, periods.stream().toList());
        periods.replaceAll(ordered, Map.of(year, "  "));
        assertEquals(year.toString(), periods.getLabel(year));
        assertEquals(3, updates.get());
    }

    @Test
    public void managingPeriodsUsesADraftUntilTheParentCommits()
    {
        var periods = periods(new Client());
        var first = periods.stream().findFirst().orElseThrow();
        periods.add(first, "Existing note");
        var shell = new Shell(Display.getDefault());
        try
        {
            var dialog = new EditReportingPeriodsDialog(shell, periods);
            dialog.create();
            var draft = new HashMap<>(dialog.getNotes());
            draft.put(first, "Edited note");
            dialog.close();
            assertEquals("Existing note", periods.getNote(first));
            periods.replaceAll(dialog.getReportingPeriods(), draft);
            assertEquals("Edited note", periods.getNote(first));
        }
        finally
        {
            shell.dispose();
        }
    }

    @Test
    public void notesPersistInXmlAndBinaryWithTheOriginalPeriodCodes() throws Exception
    {
        for (ClientFileType format : List.of(ClientFileType.XML, ClientFileType.BINARY))
        {
            var client = new Client();
            var original = periods(client);
            var dynamic = new ReportingPeriod.LastX(2, 0);
            var year = new ReportingPeriod.YearX(2025);
            String code = dynamic.getCode();
            var day = LocalDate.of(2026, 12, 10);
            var interval = dynamic.toInterval(day);
            int hash = dynamic.hashCode();
            original.replaceAll(List.of(year, dynamic), Map.of(dynamic, "Second strategy \u2013 review & <ok>"));

            var widget = new Dashboard.Widget();
            widget.setType("CHART");
            widget.setLabel("My title");
            widget.getConfiguration().put(Dashboard.Config.REPORTING_PERIOD.name(), code);
            var board = new Dashboard("test-dashboard");
            board.setName("Test dashboard");
            var column = new Dashboard.Column();
            column.getWidgets().add(widget);
            board.getColumns().add(column);
            client.addDashboard(board);

            Path file = folder.getRoot().toPath().resolve("roundtrip." + format.getExtension());
            ClientFactory.saveAs(client, file.toFile(), null,
                            format.getFlags());
            var loaded = ClientFactory.load(file.toFile(), null, new NullProgressMonitor());
            var periods = periods(loaded);
            assertEquals(List.of(year, dynamic), periods.stream().toList());
            assertEquals("Second strategy \u2013 review & <ok>", periods.getNote(ReportingPeriod.from(code)));
            assertEquals(interval, ReportingPeriod.from(code).toInterval(day));
            assertEquals(hash, ReportingPeriod.from(code).hashCode());
            assertFalse(dynamic.toInterval(day.plusDays(1)).equals(interval));
            assertEquals("Second strategy \u2013 review & <ok>", periods.getNote(dynamic));
            var loadedWidget = loaded.getDashboards().findFirst().orElseThrow().getColumns().getFirst().getWidgets().getFirst();
            assertEquals(code, loadedWidget.getConfiguration().get(Dashboard.Config.REPORTING_PERIOD.name()));
            assertEquals("My title", loadedWidget.getLabel());

            // Model the upstream Manage action, which rewrites only the known period history set.
            var standardSet = loaded.getSettings().getConfigurationSet(WellKnownConfigurationSets.REPORTING_PERIODS);
            standardSet.clear();
            standardSet.add(new Configuration("", "", code));
            standardSet.add(new Configuration("", "", year.getCode()));
            ClientFactory.save(loaded, file.toFile());
            var reordered = periods(ClientFactory.load(file.toFile(), null, new NullProgressMonitor()));
            assertEquals(List.of(dynamic, year), reordered.stream().toList());
            assertEquals("Second strategy \u2013 review & <ok>", reordered.getNote(dynamic));
            reordered.replaceAll(List.of(year), Map.of(dynamic, "Unused"));
            assertEquals("", reordered.getNote(dynamic));
        }
    }

    @Test
    public void existingSettingsCanLoadWithoutNotesOrMigration()
    {
        var client = new Client();
        var year = new ReportingPeriod.YearX(2025);
        client.getSettings().getConfigurationSet(WellKnownConfigurationSets.REPORTING_PERIODS)
                        .add(new Configuration("", "", year.getCode()));
        var periods = new ReportingPeriods(client.getSettings(), () -> "", () -> { throw new AssertionError(); });
        assertTrue(periods.contains(year));
        assertEquals(year.toString(), periods.getLabel(year));
        assertEquals("one line", ReportingPeriodNotes.normalize("  one\nline   "));
    }
}
