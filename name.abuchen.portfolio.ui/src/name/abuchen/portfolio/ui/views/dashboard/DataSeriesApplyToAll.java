package name.abuchen.portfolio.ui.views.dashboard;

import java.util.List;
import java.util.function.Consumer;

import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.window.Window;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.views.dataseries.DataSeries;
import name.abuchen.portfolio.ui.views.dataseries.DataSeriesSelectionDialog;

public class DataSeriesApplyToAll
{
    private final DashboardData dashboardData;

    public DataSeriesApplyToAll(DashboardData dashboardData)
    {
        this.dashboardData = dashboardData;
    }

    public void menuAboutToShow(MenuManager manager, Composite columnControl)
    {
        MenuManager subMenu = new MenuManager(Messages.LabelDataSeries);

        subMenu.add(new SimpleAction(Messages.MenuSelectDataSeries,
                        a -> select(series -> apply(series, columnControl))));
        manager.add(subMenu);
    }

    void select(Consumer<DataSeries> applySelection)
    {
        List<DataSeries> series = dashboardData.getDataSeriesSet().getAvailableSeries().stream()
                        .filter(ds -> !ds.isBenchmark()).toList();

        var dialog = new DataSeriesSelectionDialog(Display.getDefault().getActiveShell(), dashboardData.getClient());
        dialog.setElements(series);
        dialog.setMultiSelection(false);

        if (dialog.open() == Window.OK && !dialog.getResult().isEmpty())
            applySelection.accept(dialog.getResult().get(0));
    }

    static void applyToDashboard(DataSeries dataSeries, Composite dashboardControl)
    {
        for (Control child : dashboardControl.getChildren())
        {
            if (child instanceof Composite columnControl)
                apply(dataSeries, columnControl);
        }
    }

    private static void apply(DataSeries dataSeries, Composite columnControl)
    {
        for (Control child : columnControl.getChildren())
        {
            if (child.getData(DashboardView.DELEGATE_KEY) instanceof WidgetDelegate<?> delegate)
                delegate.optionallyGet(DataSeriesConfig.class).ifPresent(config -> config.setDataSeries(dataSeries));
        }

        columnControl.update();
    }
}
