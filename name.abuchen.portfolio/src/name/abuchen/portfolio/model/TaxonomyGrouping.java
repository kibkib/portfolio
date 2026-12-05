package name.abuchen.portfolio.model;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import name.abuchen.portfolio.model.Classification.Assignment;

public final class TaxonomyGrouping
{
    public static final int FIRST_LEVEL = 1;
    public static final int DEEPEST = Integer.MAX_VALUE;

    private record Group(Classification target, int depth)
    {
    }

    private TaxonomyGrouping()
    {
    }

    /** Visits each non-root assignment once, with its category at the requested level. */
    public static void forEachAssignment(Taxonomy taxonomy, int level,
                    BiConsumer<Classification, Assignment> consumer)
    {
        Map<Classification, Group> groups = new HashMap<>();
        taxonomy.foreach(new Taxonomy.Visitor()
        {
            @Override
            public void visit(Classification classification)
            {
                Group parent = groups.get(classification.getParent());
                if (parent == null)
                    groups.put(classification, new Group(classification, 0));
                else if (parent.depth() < level)
                    groups.put(classification, new Group(classification, parent.depth() + 1));
                else
                    groups.put(classification, parent);
            }

            @Override
            public void visit(Classification classification, Assignment assignment)
            {
                if (classification.getParent() != null)
                    consumer.accept(groups.get(classification).target(), assignment);
            }
        });
    }

    /** Supplies the same assignments that contributed to this group's rows. */
    public static Classification forPerformance(Classification group, int level)
    {
        if (group.getChildren().isEmpty() || group.getPathToRoot().size() - 1 >= level)
            return group;

        // A group above the cutoff contains only its direct assignments.
        // Leave the original classification intact for identity and display.
        Classification direct = new Classification(null, group.getId(), group.getName());
        direct.getAssignments().addAll(group.getAssignments());
        return direct;
    }
}
