package name.abuchen.portfolio.ui.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.preference.PreferenceStore;
import org.junit.Test;

import name.abuchen.portfolio.junit.TaxonomyBuilder;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.model.TaxonomyGrouping;

@SuppressWarnings("nls")
public class TaxonomyGroupingMenuTest
{
    @Test
    public void testLevelsAreIndependentAndAdaptToTheTree() throws IOException
    {
        var client = new Client();
        var a = new TaxonomyBuilder().addClassification("parent").addClassification("parent", "child").addTo(client);
        var b = new TaxonomyBuilder().addClassification("other").addTo(client);
        var preferences = new PreferenceStore();
        var first = menu(preferences, "assets", a);

        assertEquals(3, first.getItems().length);
        assertTrue(action(first, 0).isChecked());
        action(first, 1).setChecked(true);
        action(first, 1).run();
        assertEquals(2, TaxonomyGroupingMenu.readLevel(preferences, "assets", a));
        assertEquals(1, TaxonomyGroupingMenu.readLevel(preferences, "assets", b));
        assertEquals(1, TaxonomyGroupingMenu.readLevel(preferences, "trades", a));
        assertEquals(2, menu(preferences, "assets", b).getItems().length);

        var children = a.getClassificationById("parent").getChildren();
        var child = children.removeFirst();
        assertTrue(action(menu(preferences, "assets", a), 0).isChecked());
        children.add(child);
        assertTrue(action(menu(preferences, "assets", a), 1).isChecked());

        action(first, 2).setChecked(true);
        action(first, 2).run();
        child.addChild(new Classification(child, "new", "new"));
        var grown = menu(preferences, "assets", a);
        assertEquals(4, grown.getItems().length);
        assertFalse(action(grown, 2).isChecked());
        assertTrue(action(grown, 3).isChecked());
        assertEquals(TaxonomyGrouping.DEEPEST, TaxonomyGroupingMenu.readLevel(preferences, "assets", a));
        assertSame(b, TaxonomyGroupingMenu.resolve(List.of(b), a));

        var serialized = new ByteArrayOutputStream();
        preferences.save(serialized, null);
        var reopened = new PreferenceStore();
        reopened.load(new ByteArrayInputStream(serialized.toByteArray()));
        assertEquals(TaxonomyGrouping.DEEPEST, TaxonomyGroupingMenu.readLevel(reopened, "assets", a));
        assertEquals(1, TaxonomyGroupingMenu.readLevel(reopened, "trades", a));
    }

    @Test
    public void testPathsAppearOnlyForGroupsWithTheSameDisplayedName()
    {
        var taxonomy = new TaxonomyBuilder().addClassification("one").addClassification("one", "a")
                        .addClassification("two").addClassification("two", "b").addTo(new Client());
        var a = taxonomy.getClassificationById("a");
        var b = taxonomy.getClassificationById("b");
        var one = taxonomy.getClassificationById("one");
        a.setName("Same");
        b.setName("Same");

        var labels = TaxonomyGroupingMenu.disambiguate(List.of(a, b, one), Function.identity(), Classification::getName);
        assertEquals(2, labels.size());
        assertEquals(a.getPathName(false), labels.get(a));
        assertEquals(b.getPathName(false), labels.get(b));
        assertTrue(TaxonomyGroupingMenu.disambiguate(List.of(a, one), Function.identity(), Classification::getName)
                        .isEmpty());
    }

    private MenuManager menu(PreferenceStore preferences, String report, Taxonomy taxonomy)
    {
        var root = new MenuManager();
        TaxonomyGroupingMenu.add(root, preferences, report, taxonomy, () -> {});
        return (MenuManager) root.getItems()[0];
    }

    private org.eclipse.jface.action.IAction action(MenuManager menu, int index)
    {
        return ((ActionContributionItem) menu.getItems()[index]).getAction();
    }
}
