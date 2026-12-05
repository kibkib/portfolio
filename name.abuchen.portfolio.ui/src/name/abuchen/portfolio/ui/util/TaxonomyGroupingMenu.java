package name.abuchen.portfolio.ui.util;

import java.text.MessageFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.preference.IPreferenceStore;

import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.model.TaxonomyGrouping;
import name.abuchen.portfolio.ui.Messages;

public final class TaxonomyGroupingMenu
{
    private TaxonomyGroupingMenu()
    {
    }

    private static String key(String report, Taxonomy taxonomy)
    {
        return report + "@groupingLevel@" + taxonomy.getId(); //$NON-NLS-1$
    }

    public static int readLevel(IPreferenceStore preferences, String report, Taxonomy taxonomy)
    {
        return taxonomy == null ? TaxonomyGrouping.FIRST_LEVEL
                        : Math.max(TaxonomyGrouping.FIRST_LEVEL, preferences.getInt(key(report, taxonomy)));
    }

    public static void add(IMenuManager manager, IPreferenceStore preferences, String report, Taxonomy taxonomy,
                    Runnable refresh)
    {
        if (taxonomy == null || taxonomy.getRoot().getChildren().isEmpty())
            return;

        int height = taxonomy.getHeigth() - 1;
        int saved = readLevel(preferences, report, taxonomy);
        MenuManager submenu = new MenuManager(Messages.LabelGroupingLevel);
        manager.add(submenu);

        IntConsumer select = level -> {
            preferences.setValue(key(report, taxonomy), level);
            refresh.run();
        };

        for (int level = 1; level <= height; level++)
        {
            int value = level;
            addLevel(submenu, MessageFormat.format(Messages.LabelGroupingLevelNumber, level), value,
                            saved != TaxonomyGrouping.DEEPEST && Math.min(saved, height) == value, select);
        }
        addLevel(submenu, Messages.LabelGroupingLevelDeepest, TaxonomyGrouping.DEEPEST,
                        saved == TaxonomyGrouping.DEEPEST, select);
    }

    private static void addLevel(MenuManager submenu, String label, int value, boolean selected, IntConsumer select)
    {
        Action action = new SimpleAction(label, Action.AS_RADIO_BUTTON, a -> {
            if (a.isChecked())
                select.accept(value);
        });
        action.setChecked(selected);
        submenu.add(action);
    }

    public static Taxonomy resolve(List<Taxonomy> taxonomies, Taxonomy selected)
    {
        if (selected == null)
            return null;

        return taxonomies.stream().filter(t -> t.getId().equals(selected.getId())).findFirst()
                        .orElse(taxonomies.isEmpty() ? null : taxonomies.getFirst());
    }

    /** Returns labels only for groups whose displayed names collide. */
    public static <T> Map<T, String> disambiguate(List<T> groups, Function<T, Classification> classification,
                    Function<T, String> name)
    {
        var counts = groups.stream().collect(Collectors.groupingBy(name, Collectors.counting()));
        Map<T, String> labels = new HashMap<>();
        for (T group : groups)
        {
            Classification category = classification.apply(group);
            if (counts.get(name.apply(group)) > 1 && category.getParent() != null)
            {
                String suffix = name.apply(group).substring(category.getName().length());
                labels.put(group, category.getPathName(false) + suffix);
            }
        }
        return labels;
    }
}
