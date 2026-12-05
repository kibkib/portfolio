package name.abuchen.portfolio.snapshot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;

import name.abuchen.portfolio.Messages;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.InvestmentVehicle;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.model.TaxonomyGrouping;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Money;

public final class GroupByTaxonomy
{
    private static final class Item
    {
        private SecurityPosition position;
        private int weight;

        private Item(SecurityPosition position)
        {
            this.position = position;
        }
    }

    private final Taxonomy taxonomy;
    private final int level;
    private final CurrencyConverter converter;
    private final LocalDate date;
    private final Money valuation;
    private final List<AssetCategory> categories = new ArrayList<>();

    private GroupByTaxonomy(Taxonomy taxonomy, CurrencyConverter converter, LocalDate date, Money valuation,
                    int level)
    {
        this.taxonomy = taxonomy;
        this.level = level;
        this.converter = converter;
        this.date = date;
        this.valuation = valuation;
    }

    /* package */ GroupByTaxonomy(Taxonomy taxonomy, ClientSnapshot snapshot, int level)
    {
        this(taxonomy, snapshot.getCurrencyConverter(), snapshot.getTime(), snapshot.getMonetaryAssets(), level);

        Map<InvestmentVehicle, Item> vehicle2position = new HashMap<>();

        // cash
        for (AccountSnapshot account : snapshot.getAccounts())
        {
            if (account.getFunds().isZero())
                continue;

            vehicle2position.put(account.unwrapAccount(), new Item(new SecurityPosition(account)));
        }

        // portfolio
        if (snapshot.getJointPortfolio() != null)
        {
            for (SecurityPosition pos : snapshot.getJointPortfolio().getPositions())
                vehicle2position.put(pos.getSecurity(), new Item(pos));
        }

        doGrouping(vehicle2position);
    }

    /* package */public GroupByTaxonomy(Taxonomy taxonomy, PortfolioSnapshot snapshot)
    {
        this(taxonomy, snapshot.getCurrencyConverter(), snapshot.getTime(), snapshot.getValue(), TaxonomyGrouping.FIRST_LEVEL);

        Map<InvestmentVehicle, Item> vehicle2position = new HashMap<>();

        for (SecurityPosition pos : snapshot.getPositions())
            vehicle2position.put(pos.getSecurity(), new Item(pos));

        doGrouping(vehicle2position);
    }

    private void doGrouping(final Map<InvestmentVehicle, Item> vehicle2position)
    {
        if (taxonomy != null)
        {
            createCategoriesAndAllocate(vehicle2position);

            Collections.sort(categories, (r, l) -> Integer.compare(r.getClassification().getRank(),
                            l.getClassification().getRank()));
        }

        allocateLeftOvers(vehicle2position);
    }

    private void createCategoriesAndAllocate(final Map<InvestmentVehicle, Item> vehicle2position)
    {
        Map<Classification, Map<InvestmentVehicle, Item>> allocations = new LinkedHashMap<>();
        TaxonomyGrouping.forEachAssignment(taxonomy, level, (classification, assignment) -> {
            InvestmentVehicle vehicle = assignment.getInvestmentVehicle();
            Item item = vehicle2position.get(vehicle);
            if (item != null)
            {
                item.weight += assignment.getWeight();
                allocations.computeIfAbsent(classification, c -> new HashMap<>())
                                .computeIfAbsent(vehicle, v -> new Item(item.position)).weight += assignment.getWeight();
            }
        });

        allocations.forEach((classification, items) -> {
            AssetCategory category = new AssetCategory(classification, converter, date, valuation);
            categories.add(category);
            for (Item item : items.values())
            {
                SecurityPosition position = item.position;
                if (item.weight != Classification.ONE_HUNDRED_PERCENT)
                    position = SecurityPosition.split(position, item.weight);

                category.addPosition(new AssetPosition(position, converter, date, getValuation(), item.weight));
            }
            Collections.sort(category.getPositions(), new AssetPosition.ByDescription());
        });
    }

    public Classification getPerformanceClassification(AssetCategory category)
    {
        return TaxonomyGrouping.forPerformance(category.getClassification(), level);
    }

    private void allocateLeftOvers(final Map<InvestmentVehicle, Item> vehicle2position)
    {
        Classification classification = new Classification(null, Classification.UNASSIGNED_ID,
                        Messages.LabelWithoutClassification);
        AssetCategory unassigned = new AssetCategory(classification, converter, date, getValuation());

        for (Entry<InvestmentVehicle, Item> entry : vehicle2position.entrySet())
        {
            Item item = entry.getValue();

            if (item.weight < Classification.ONE_HUNDRED_PERCENT)
            {
                int remainingWeight = Classification.ONE_HUNDRED_PERCENT - item.weight;
                SecurityPosition position = item.position;
                if (item.weight != 0)
                    position = SecurityPosition.split(position, remainingWeight);

                unassigned.addPosition(new AssetPosition(position, converter, date, getValuation(), remainingWeight));
            }
        }

        if (!unassigned.getPositions().isEmpty())
            categories.add(unassigned);
    }

    public LocalDate getDate()
    {
        return date;
    }

    public Money getValuation()
    {
        return valuation;
    }

    public CurrencyConverter getCurrencyConverter()
    {
        return converter;
    }

    public List<AssetCategory> asList()
    {
        return categories;
    }

    public Stream<AssetCategory> getCategories()
    {
        return categories.stream();
    }

    /* package */AssetCategory byClassification(Classification classification)
    {
        for (AssetCategory category : categories)
        {
            if (category.getClassification().equals(classification))
                return category;
        }

        return null;
    }
}
