package name.abuchen.portfolio.ui.util.viewers;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.Arrays;
import java.util.List;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableColumn;
import org.junit.Test;

import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.action.MenuContribution;

@SuppressWarnings("nls")
public class ShowHideColumnHelperTest
{
    @Test
    public void nestedAttributeMenuKeepsItsColumnsAndBulkActionsSeparate()
    {
        Shell shell = new Shell(Display.getDefault());
        try
        {
            var parent = new Composite(shell, SWT.NONE);
            var layout = new TableColumnLayout();
            parent.setLayout(layout);
            var viewer = new TableViewer(parent);
            viewer.setContentProvider(ArrayContentProvider.getInstance());
            viewer.setInput(List.of());
            var helper = new ShowHideColumnHelper("nested-columns", new PreferenceStore(), viewer, layout);

            var isin = new Column("instrument-id", "ISIN", SWT.LEFT, 80);
            isin.setGroupLabel(Messages.ColumnSecurity);
            isin.setLabelProvider(new ColumnLabelProvider());
            isin.setVisible(false);
            helper.addColumn(isin);

            for (String label : List.of("Strategy", "Region"))
            {
                var attribute = new Column(label, label, SWT.LEFT, 80);
                attribute.setGroupLabel(Messages.ColumnSecurity);
                attribute.setSubgroupLabel(Messages.GroupLabelAttributes);
                attribute.setLabelProvider(new ColumnLabelProvider());
                attribute.setVisible(false);
                helper.addColumn(attribute);
            }

            var root = new MenuManager();
            helper.menuAboutToShow(root);
            MenuManager security = submenu(root, Messages.ColumnSecurity);
            MenuManager attributes = submenu(security, Messages.GroupLabelAttributes);
            assertThat(Arrays.stream(security.getItems()).filter(MenuContribution.class::isInstance).count(), is(1L));
            assertThat(Arrays.stream(attributes.getItems()).filter(MenuContribution.class::isInstance).count(), is(2L));

            runAction(attributes, Messages.MenuAddAll);
            assertThat(columnLabels(viewer), is(List.of("Strategy", "Region")));
            runAction(attributes, Messages.MenuRemoveAll);
            assertThat(columnLabels(viewer), is(List.of()));

            runAction(security, Messages.MenuAddAll);
            assertThat(columnLabels(viewer), is(List.of("ISIN", "Strategy", "Region")));
        }
        finally
        {
            shell.dispose();
        }
    }

    private static MenuManager submenu(MenuManager parent, String label)
    {
        return Arrays.stream(parent.getItems()).filter(MenuManager.class::isInstance).map(MenuManager.class::cast)
                        .filter(menu -> label.equals(menu.getMenuText())).findFirst().orElseThrow();
    }

    private static void runAction(MenuManager menu, String label)
    {
        Arrays.stream(menu.getItems()).filter(ActionContributionItem.class::isInstance)
                        .map(ActionContributionItem.class::cast).map(ActionContributionItem::getAction)
                        .filter(action -> label.equals(action.getText())).findFirst().orElseThrow().run();
    }

    private static List<String> columnLabels(TableViewer viewer)
    {
        return Arrays.stream(viewer.getTable().getColumns()).map(TableColumn::getText).filter(label -> !label.isEmpty())
                        .toList();
    }
}
