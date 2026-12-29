package name.abuchen.portfolio.ui.views;

import static name.abuchen.portfolio.util.CollectorsUtil.toMutableList;

import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import org.eclipse.e4.core.di.extensions.Preference;
import org.eclipse.e4.ui.services.IStylingEngine;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.layout.TableColumnLayout;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.resource.FontDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.jface.resource.LocalResourceManager;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.ColumnViewerToolTipSupport;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.jface.window.ToolTip;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.events.KeyListener;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Shell;

import name.abuchen.portfolio.model.Account;
import name.abuchen.portfolio.model.Adaptable;
import name.abuchen.portfolio.model.Annotated;
import name.abuchen.portfolio.model.Attributable;
import name.abuchen.portfolio.model.Classification;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.CostMethod;
import name.abuchen.portfolio.model.InvestmentVehicle;
import name.abuchen.portfolio.model.Named;
import name.abuchen.portfolio.model.Portfolio;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.TaxesAndFees;
import name.abuchen.portfolio.model.Taxonomy;
import name.abuchen.portfolio.model.TaxonomyGrouping;
import name.abuchen.portfolio.model.TransactionOwner;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.money.Money;
import name.abuchen.portfolio.money.MoneyCollectors;
import name.abuchen.portfolio.money.MutableMoney;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.snapshot.AssetCategory;
import name.abuchen.portfolio.snapshot.AssetPosition;
import name.abuchen.portfolio.snapshot.ClientSnapshot;
import name.abuchen.portfolio.snapshot.CurrencyNeutralIndex;
import name.abuchen.portfolio.snapshot.GroupByTaxonomy;
import name.abuchen.portfolio.snapshot.PerformanceIndex;
import name.abuchen.portfolio.snapshot.ReportingPeriod;
import name.abuchen.portfolio.snapshot.SecurityPosition;
import name.abuchen.portfolio.snapshot.filter.ClientFilter;
import name.abuchen.portfolio.snapshot.filter.NativeCurrencyPerformance;
import name.abuchen.portfolio.snapshot.filter.ReadOnlyAccount;
import name.abuchen.portfolio.snapshot.filter.ReadOnlyPortfolio;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceRecord;
import name.abuchen.portfolio.snapshot.security.LazySecurityPerformanceSnapshot;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.UIConstants;
import name.abuchen.portfolio.ui.dnd.ImportFromFileDropAdapter;
import name.abuchen.portfolio.ui.dnd.SecurityDragListener;
import name.abuchen.portfolio.ui.dnd.SecurityTransfer;
import name.abuchen.portfolio.ui.editor.AbstractFinanceView;
import name.abuchen.portfolio.ui.selection.SecuritySelection;
import name.abuchen.portfolio.ui.selection.SecuritySelectionViewers;
import name.abuchen.portfolio.ui.selection.SelectionService;
import name.abuchen.portfolio.ui.util.AttributeComparator;
import name.abuchen.portfolio.ui.util.TaxonomyGroupingMenu;
import name.abuchen.portfolio.ui.util.CacheKey;
import name.abuchen.portfolio.ui.util.Colors;
import name.abuchen.portfolio.ui.util.LabelOnly;
import name.abuchen.portfolio.ui.util.SimpleAction;
import name.abuchen.portfolio.ui.util.ValueColorScheme;
import name.abuchen.portfolio.ui.util.action.MenuContribution;
import name.abuchen.portfolio.ui.util.searchfilter.SecuritySearchField;
import name.abuchen.portfolio.ui.util.viewers.Column;
import name.abuchen.portfolio.ui.util.viewers.ColumnEditingSupport;
import name.abuchen.portfolio.ui.util.viewers.ColumnEditingSupport.MarkDirtyClientListener;
import name.abuchen.portfolio.ui.util.viewers.ColumnEditingSupport.TouchClientListener;
import name.abuchen.portfolio.ui.util.viewers.ColumnViewerSorter;
import name.abuchen.portfolio.ui.util.viewers.CopyPasteSupport;
import name.abuchen.portfolio.ui.util.viewers.DateLabelProvider;
import name.abuchen.portfolio.ui.util.viewers.OptionLabelProvider;
import name.abuchen.portfolio.ui.util.viewers.ReportingPeriodColumnOptions;
import name.abuchen.portfolio.ui.util.viewers.SafeTableColumnLayout;
import name.abuchen.portfolio.ui.util.viewers.SharesLabelProvider;
import name.abuchen.portfolio.ui.util.viewers.ShowHideColumnHelper;
import name.abuchen.portfolio.ui.util.viewers.StringEditingSupport;
import name.abuchen.portfolio.ui.views.columns.AttributeColumn;
import name.abuchen.portfolio.ui.views.columns.DistanceFromAllTimeHighColumn;
import name.abuchen.portfolio.ui.views.columns.DistanceFromMovingAverageColumn;
import name.abuchen.portfolio.ui.views.columns.DividendPaymentColumns;
import name.abuchen.portfolio.ui.views.columns.IsinColumn;
import name.abuchen.portfolio.ui.views.columns.NameColumn;
import name.abuchen.portfolio.ui.views.columns.NameColumn.NameColumnLabelProvider;
import name.abuchen.portfolio.ui.views.columns.NoteColumn;
import name.abuchen.portfolio.ui.views.columns.QuoteRangeColumn;
import name.abuchen.portfolio.ui.views.columns.SymbolColumn;
import name.abuchen.portfolio.ui.views.columns.TaxonomyColumn;
import name.abuchen.portfolio.ui.views.columns.WknColumn;
import name.abuchen.portfolio.util.Interval;
import name.abuchen.portfolio.util.LazyValue;
import name.abuchen.portfolio.util.TextUtil;

public class StatementOfAssetsViewer
{
    private static final String PREFERENCE_NONE = "@none"; //$NON-NLS-1$

    public static final class Model
    {
        private static final String TOP = Model.class.getSimpleName() + "@top"; //$NON-NLS-1$
        private static final String BOTTOM = Model.class.getSimpleName() + "@bottom"; //$NON-NLS-1$

        private final IPreferenceStore preferences;

        private final Taxonomy taxonomy;
        private final boolean useTaxonomyWeights;
        private final ClientFilter clientFilter;
        private final Client filteredClient;
        private final LastPurchaseSnapshot lastPurchases;
        private CurrencyConverter converter;

        private ClientSnapshot clientSnapshot;
        private List<Element> elements = new ArrayList<>();
        private GroupByTaxonomy groupByTaxonomy;

        private final Interval globalInterval;
        private final Map<Interval, Map<Security, java.util.Optional<LazySecurityPerformanceRecord>>> nativePerformance = new HashMap<>();
        private final Map<PerformanceIndex, Double> neutralIndexes = new HashMap<>();
        private final Map<PerformanceIndex, Double> neutralIrr = new HashMap<>();
        private Set<CacheKey> calculated = new HashSet<>();
        private final Map<PercentageKey, OptionalDouble> percentageTotals = new HashMap<>();

        // A null category identifies the common top and bottom total.
        private record PercentageKey(CacheKey period, AssetCategory category, PercentageMetric metric)
        {
        }

        private boolean hideTotalsAtTheTop;
        private boolean hideTotalsAtTheBottom;

        private LazySecurityPerformanceRecord nativeRecord(Security security, Interval interval)
        {
            return nativePerformance.computeIfAbsent(interval, key -> new HashMap<>())
                            .computeIfAbsent(security, key -> java.util.Optional.ofNullable(
                                            NativeCurrencyPerformance.calculate(filteredClient, key, converter, interval)))
                            .orElse(null);
        }

        /* package */ Object currencyValue(Element element, String currency, Interval interval, CurrencyMetric metric)
        {
            calculatePerformanceAndInjectIntoElements(currency, interval);
            var sum = (Function<Stream<Object>, Object>) values -> values.map(Money.class::cast)
                            .collect(MoneyCollectors.sum(currency));
            if (metric == CurrencyMetric.ABSOLUTE || metric == CurrencyMetric.ABSOLUTE_EFFECT)
            {
                var neutral = (Money) new ElementValueProvider(record -> {
                    var nativeRecord = nativeRecord(record.getSecurity(), interval);
                    return nativeRecord == null ? null : converter.with(currency)
                                    .convert(interval.capEnd(LocalDate.now()).getEnd(), nativeRecord.getDelta());
                }, sum).getValue(element, currency, interval);
                if (metric == CurrencyMetric.ABSOLUTE || neutral == null)
                    return neutral;
                var actual = (Money) new ElementValueProvider(LazySecurityPerformanceRecord::getDelta, sum)
                                .getValue(element, currency, interval);
                return actual == null ? null : actual.subtract(neutral);
            }

            if (metric == CurrencyMetric.IRR)
                return new ElementValueProvider(record -> {
                    var nativeRecord = nativeRecord(record.getSecurity(), interval);
                    return nativeRecord == null ? null : nativeRecord.getIrr();
                }, null, index -> neutralIrr.computeIfAbsent(index, CurrencyNeutralIndex::calculateIrr))
                                .getValue(element, currency, interval);

            var neutral = (Double) new ElementValueProvider(record -> {
                var nativeRecord = nativeRecord(record.getSecurity(), interval);
                return nativeRecord == null ? null : nativeRecord.getTrueTimeWeightedRateOfReturn();
            }, null, index -> neutralIndexes.computeIfAbsent(index, CurrencyNeutralIndex::calculate))
                            .getValue(element, currency, interval);
            if (metric == CurrencyMetric.TTWROR || neutral == null)
                return neutral;
            var actual = (Double) new ElementValueProvider(LazySecurityPerformanceRecord::getTrueTimeWeightedRateOfReturn,
                            null, PerformanceIndex::getFinalAccumulatedPercentage).getValue(element, currency, interval);
            return actual == null ? null : actual - neutral;
        }

        public Model(IPreferenceStore preferences, Client client, ClientFilter filter, CurrencyConverter converter,
                        LocalDate date, Taxonomy taxonomy)
        {
            this(preferences, client, filter, converter, date, taxonomy, TaxonomyGrouping.FIRST_LEVEL, false);
        }

        public Model(IPreferenceStore preferences, Client client, ClientFilter filter, CurrencyConverter converter,
                        LocalDate date, Taxonomy taxonomy, int level)
        {
            this(preferences, client, filter, converter, date, taxonomy, level, true);
        }

        private Model(IPreferenceStore preferences, Client client, ClientFilter filter, CurrencyConverter converter,
                        LocalDate date, Taxonomy taxonomy, int level, boolean useTaxonomyWeights)
        {
            this.useTaxonomyWeights = useTaxonomyWeights;
            this.preferences = preferences;

            this.clientFilter = filter;
            this.filteredClient = filter.filter(client);
            this.converter = converter;

            this.taxonomy = taxonomy;

            this.globalInterval = Interval.of(LocalDate.MIN, date);

            this.lastPurchases = new LastPurchaseSnapshot(filteredClient, converter, date);

            this.clientSnapshot = ClientSnapshot.create(filteredClient, converter, date);

            this.groupByTaxonomy = clientSnapshot.groupByTaxonomy(taxonomy, level);

            this.hideTotalsAtTheTop = preferences.getBoolean(TOP);
            this.hideTotalsAtTheBottom = preferences.getBoolean(BOTTOM);

            this.elements.addAll(flatten(groupByTaxonomy));
        }

        public List<Element> getElements()
        {
            return elements.stream().filter(e -> e.getSortOrder() != 0 || !hideTotalsAtTheTop)
                            .filter(e -> e.getSortOrder() != Integer.MAX_VALUE || !hideTotalsAtTheBottom)
                            .collect(Collectors.toList());
        }

        public LocalDate getDate()
        {
            return clientSnapshot.getTime();
        }

        public CurrencyConverter getCurrencyConverter()
        {
            return converter;
        }

        /* package */ LocalDate getLastPurchaseDate(Element element)
        {
            return element.isSecurity() ? lastPurchases.getDate(element.getSecurity()) : null;
        }

        /* package */ Quote getLastPurchasePrice(Element element)
        {
            return element.isSecurity() ? lastPurchases.getPrice(element.getSecurity()) : null;
        }

        /* package */ Double getChangeSinceLastPurchase(Element element)
        {
            return element.isSecurity()
                            ? lastPurchases.getChange(element.getSecurity(), element.getSecurityPosition().getPrice())
                            : null;
        }

        public Interval getGlobalInterval()
        {
            return globalInterval;
        }

        public boolean isHideTotalsAtTheTop()
        {
            return hideTotalsAtTheTop;
        }

        public void setHideTotalsAtTheTop(boolean hideTotalsAtTheTop)
        {
            this.hideTotalsAtTheTop = hideTotalsAtTheTop;
            preferences.setValue(TOP, hideTotalsAtTheTop);
        }

        public boolean isHideTotalsAtTheBottom()
        {
            return hideTotalsAtTheBottom;
        }

        public void setHideTotalsAtTheBottom(boolean hideTotalsAtTheBottom)
        {
            this.hideTotalsAtTheBottom = hideTotalsAtTheBottom;
            preferences.setValue(BOTTOM, hideTotalsAtTheBottom);
        }

        private final List<Element> flatten(GroupByTaxonomy groupByTaxonomy)
        {
            // when flattening, assign sortOrder to keep the tree structure for
            // sorting (only positions within a category are sorted)
            int sortOrder = 1;
            List<Element> answer = new ArrayList<>();

            // totals elements
            Element totalTop = new Element(groupByTaxonomy, 0);
            Element totalBottom = new Element(groupByTaxonomy, Integer.MAX_VALUE);
            totalTop.useTaxonomyWeights = useTaxonomyWeights;
            totalBottom.useTaxonomyWeights = useTaxonomyWeights;

            answer.add(totalTop);

            for (AssetCategory cat : groupByTaxonomy.asList())
            {
                var isUnassignedCategory = Objects.equals(Classification.UNASSIGNED_ID,
                                cat.getClassification().getId());
                var hideCategory = taxonomy == null && isUnassignedCategory;

                Element category = new Element(groupByTaxonomy, cat, sortOrder);
                if (!hideCategory)
                    answer.add(category);
                totalTop.addChild(category);
                totalBottom.addChild(category);
                sortOrder++;

                for (AssetPosition p : cat.getPositions())
                {
                    Element child = new Element(groupByTaxonomy, p, sortOrder);
                    child.useTaxonomyWeights = useTaxonomyWeights;
                    answer.add(child);
                    category.addChild(child);

                    // hidden categories cannot fold their positions
                    if (!hideCategory)
                        child.setParent(category);
                }
                sortOrder++;
            }

            answer.add(totalBottom);

            return answer;
        }

        /* package */ Double getPercentageTotal(Element element, String currency, Interval interval,
                        PercentageMetric metric)
        {
            if (!element.isCategory() && !element.isGroupByTaxonomy())
                return null;

            calculatePerformanceAndInjectIntoElements(currency, interval);
            var key = new PercentageKey(new CacheKey(currency, interval), element.getCategory(), metric);
            var value = percentageTotals.computeIfAbsent(key, k -> {
                var numerator = MutableMoney.of(currency);
                var denominator = MutableMoney.of(currency);

                contributions(element, currency, interval).forEach(contribution -> {
                    numerator.add(contribution.weight(metric.numerator.apply(contribution.record())));
                    denominator.add(contribution.weight(metric.denominator.apply(contribution.record())));
                });

                long divisor = denominator.getAmount();
                return divisor == 0 ? OptionalDouble.empty()
                                : OptionalDouble.of(numerator.getAmount() / (double) divisor);
            });
            return value.isPresent() ? value.getAsDouble() : null;
        }

        /* package */ final void calculatePerformanceAndInjectIntoElements(String currencyCode, Interval interval)
        {
            CacheKey key = new CacheKey(currencyCode, interval);

            // already calculated?
            if (calculated.contains(key))
                return;

            // performance for securities
            var snapshot = LazySecurityPerformanceSnapshot.create(filteredClient, converter.with(currencyCode),
                            interval);

            Map<Security, LazySecurityPerformanceRecord> map = snapshot.getRecords().stream()
                            .collect(Collectors.toMap(LazySecurityPerformanceRecord::getSecurity, r -> r));

            elements.stream().filter(Element::isSecurity)
                            .forEach(e -> e.setPerformance(currencyCode, interval, map.get(e.getSecurity())));

            // create (lazily!) the performance index for categories

            elements.stream() //
                            .filter(Element::isCategory) //
                            .filter(e -> !Objects.equals(Classification.UNASSIGNED_ID,
                                            e.getCategory().getClassification().getId()))
                            .forEach(e -> {
                                var index = new LazyValue<PerformanceIndex>(() -> PerformanceIndex.forClassification(
                                                filteredClient, converter.with(currencyCode),
                                                groupByTaxonomy.getPerformanceClassification(e.getCategory()), interval,
                                                new ArrayList<>()));
                                e.setPerformanceForCategoryTotals(currencyCode, interval, index);
                            });

            // create (lazily!) the performance index for the total lines
            var index = new LazyValue<PerformanceIndex>(() -> PerformanceIndex.forClient(filteredClient,
                            converter.with(currencyCode), interval, new ArrayList<>()));
            elements.stream().filter(Element::isGroupByTaxonomy)
                            .forEach(e -> e.setPerformanceForCategoryTotals(currencyCode, interval, index));

            calculated.add(key);
        }
    }

    @Inject
    private IPreferenceStore preference;

    @Inject
    private SelectionService selectionService;

    @Inject
    private IStylingEngine stylingEngine;

    private boolean useIndirectQuotation = false;

    private TableViewer assets;

    private Font boldFont;
    private Menu contextMenu;

    private AbstractFinanceView owner;
    private ShowHideColumnHelper support;

    private Column nameColumn;

    private final Client client;
    private Taxonomy taxonomy;
    private boolean groupingLevelsEnabled;
    private boolean percentageTotalsEnabled;
    private Map<AssetCategory, String> groupLabels = Map.of();
    private Model model;

    /** Identifies this viewer instance for folding state. */
    private String viewId;

    /** Classification ids of folded categories. */
    private final Set<String> collapsedCategories = new HashSet<>();
    private final SearchFilter searchFilter = new SearchFilter();

    @Inject
    public StatementOfAssetsViewer(AbstractFinanceView owner, Client client)
    {
        this.owner = owner;
        this.client = client;
        this.viewId = owner.getClass().getSimpleName();
    }

    /** Distinguishes multiple viewers in one owning view. */
    public void setInstanceId(String instanceId)
    {
        this.viewId = owner.getClass().getSimpleName() + "@" + instanceId; //$NON-NLS-1$
    }

    @Inject
    public void setUseIndirectQuotation(
                    @Preference(value = UIConstants.Preferences.USE_INDIRECT_QUOTATION) boolean useIndirectQuotation)
    {
        this.useIndirectQuotation = useIndirectQuotation;

        if (assets != null)
            assets.refresh();
    }

    void enablePercentageTotals()
    {
        percentageTotalsEnabled = true;
    }

    void enableGroupingLevels()
    {
        groupingLevelsEnabled = true;
    }

    public Control createControl(Composite parent, boolean isConfigurable)
    {
        Control control = createColumns(parent, isConfigurable);

        this.assets.getTable().addDisposeListener(e -> StatementOfAssetsViewer.this.widgetDisposed());

        return control;
    }

    @PostConstruct
    private void loadTaxonomy() // NOSONAR
    {
        String taxonomyId = preference.getString(this.getClass().getSimpleName());

        if (PREFERENCE_NONE.equals(taxonomyId))
            return;

        if (taxonomyId != null && !taxonomyId.isBlank())
        {
            for (Taxonomy t : client.getTaxonomies())
            {
                if (taxonomyId.equals(t.getId()))
                {
                    this.taxonomy = t;
                    break;
                }
            }
        }

        if (this.taxonomy == null && !client.getTaxonomies().isEmpty())
            this.taxonomy = client.getTaxonomies().get(0);
    }

    private Control createColumns(Composite parent, boolean isConfigurable) // NOSONAR
    {
        Composite container = new Composite(parent, SWT.NONE);
        TableColumnLayout layout = new SafeTableColumnLayout();
        container.setLayout(layout);

        assets = SecuritySelectionViewers.createTable(container, SWT.FULL_SELECTION | SWT.MULTI, client,
                        selectionService);
        ColumnViewerToolTipSupport.enableFor(assets, ToolTip.NO_RECREATE);
        // do not edit the name when clicking the collapse indicator
        ColumnEditingSupport.prepare(owner.getEditorActivationState(), assets,
                        event -> event.sourceEvent instanceof MouseEvent mouseEvent
                                        && getCollapseIndicatorAt(mouseEvent.x, mouseEvent.y) != null);
        CopyPasteSupport.enableFor(assets);

        ImportFromFileDropAdapter.attach(this.assets.getControl(), owner.getPart());

        assets.addSelectionChangedListener(event -> {
            List<Security> securities = event.getStructuredSelection().stream().filter(e -> ((Element) e).isSecurity())
                            .map(e -> ((Element) e).getSecurity()).toList();
            if (!securities.isEmpty())
                selectionService.setSelection(new SecuritySelection(client, securities));
            else
                selectionService.setSelection(null);
        });

        // toggle folding from the collapse indicator
        assets.getTable().addListener(SWT.MouseDown, event -> {
            if (event.button != 1)
                return;

            var element = getCollapseIndicatorAt(event.x, event.y);
            if (element != null)
                toggleCollapsed(element);
        });

        // tree-like arrow key folding
        assets.getTable().addListener(SWT.KeyDown, event -> {
            if (event.stateMask != 0)
                return;

            var isForward = event.keyCode == SWT.ARROW_RIGHT;
            if (!isForward && event.keyCode != SWT.ARROW_LEFT)
                return;

            if (!(assets.getStructuredSelection().getFirstElement() instanceof Element element))
                return;

            if (element.isCategory())
            {
                if (isForward && isCollapsed(element))
                    setCollapsed(element, false);
                else if (!isCollapsed(element))
                    setCollapsed(element, true);
                else
                    return; // category has no parent row

                event.doit = false;
            }
            else if (!isForward && element.getParent() != null)
            {
                assets.setSelection(new StructuredSelection(element.getParent()), true);
                event.doit = false;
            }
        });

        support = new ShowHideColumnHelper(StatementOfAssetsViewer.class.getName(), client, preference, assets, layout);
        support.setReportingPeriods(owner.getPart().getReportingPeriods());

        Column column = new Column("0", Messages.ColumnSharesOwned, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setLabelProvider(new SharesLabelProvider() // NOSONAR
        {
            @Override
            public Long getValue(Object e)
            {
                Element element = (Element) e;
                return element.isSecurity() ? element.getSecurityPosition().getShares() : null;
            }
        });
        column.setComparator(new ElementComparator(new AttributeComparator(
                        e -> ((Element) e).isSecurity() ? ((Element) e).getSecurityPosition().getShares() : null)));
        support.addColumn(column);

        column = new NameColumn(client, "1"); //$NON-NLS-1$
        this.nameColumn = column;
        column.setLabelProvider(new NameColumnLabelProvider(client) // NOSONAR
        {
            @Override
            public String getText(Object e)
            {
                Element el = (Element) e;
                if (((Element) e).isGroupByTaxonomy())
                    return Messages.ColumnSum;
                if (el.isCategory())
                    return groupLabels.getOrDefault(el.getCategory(), super.getText(el)) + " (" //$NON-NLS-1$
                                    + el.getChildren().count() + ")"; //$NON-NLS-1$
                return super.getText(e);
            }

            @Override
            public Font getFont(Object e)
            {
                return ((Element) e).isGroupByTaxonomy() || ((Element) e).isCategory() ? boldFont : null;
            }

            @Override
            public Image getImage(Object e)
            {
                var element = (Element) e;
                if (element.isCategory())
                    return isCollapsed(element) ? Colors.theme().arrowRight() : Colors.theme().arrowDown();
                return super.getImage(e);
            }
        });
        column.setEditingSupport(new StringEditingSupport(Named.class, "name") //$NON-NLS-1$
        {
            @Override
            public boolean canEdit(Object element)
            {
                boolean isCategory = ((Element) element).isCategory();
                boolean isUnassignedCategory = isCategory && Classification.UNASSIGNED_ID
                                .equals(((Element) element).getCategory().getClassification().getId());

                return !isUnassignedCategory ? super.canEdit(element) : false;
            }

        }.setMandatory(true).addListener(new TouchClientListener(client)));
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        column = new IsinColumn("3"); //$NON-NLS-1$
        column.getEditingSupport().addListener(new TouchClientListener(client));
        column.getSorter().wrap(ElementComparator::new);
        column.setVisible(false);
        support.addColumn(column);

        column = new SymbolColumn("2"); //$NON-NLS-1$
        column.getEditingSupport().addListener(new TouchClientListener(client));
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        column = new WknColumn("12"); //$NON-NLS-1$
        column.getEditingSupport().addListener(new TouchClientListener(client));
        column.getSorter().wrap(ElementComparator::new);
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("4", Messages.ColumnQuote, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (!element.isSecurity())
                    return null;

                Security security = element.getSecurity();
                return Values.Quote.format(security.getCurrencyCode(),
                                element.getSecurityPosition().getPrice().getValue(), client.getBaseCurrency());
            }
        });
        column.setComparator(new ElementComparator(new AttributeComparator(e -> {
            Element element = (Element) e;
            if (!element.isSecurity())
                return null;

            return Money.of(element.getSecurity().getCurrencyCode(),
                            element.getSecurityPosition().getPrice().getValue());
        })));
        support.addColumn(column);

        column = new Column("qdate", Messages.ColumnDateOfQuote, SWT.LEFT, 80); //$NON-NLS-1$
        column.setLabelProvider(new DateLabelProvider(e -> {
            Element element = (Element) e;
            return element.isSecurity() ? element.getSecurityPosition().getPrice().getDate() : null;
        }));
        column.setComparator(new ElementComparator(new AttributeComparator(
                        e -> ((Element) e).isSecurity() ? ((Element) e).getSecurityPosition().getPrice().getDate()
                                        : null)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("5", Messages.ColumnMarketValue, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                return Values.Money.format(element.getValuation(), client.getBaseCurrency());
            }

            @Override
            public Font getFont(Object e)
            {
                return ((Element) e).isGroupByTaxonomy() || ((Element) e).isCategory() ? boldFont : null;
            }
        });
        column.setSorter(ColumnViewerSorter.create(Element.class, "valuation").wrap(ElementComparator::new)); //$NON-NLS-1$
        support.addColumn(column);

        column = new Column("6", Messages.ColumnShareInPercent, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (element.isGroupByTaxonomy())
                    return Values.Percent.format(1d);
                if (element.isCategory())
                    return Values.Percent.format(element.getCategory().getShare());
                else
                    return Values.Percent.format(element.getPosition().getShare());
            }

            @Override
            public Font getFont(Object e)
            {
                return ((Element) e).isGroupByTaxonomy() || ((Element) e).isCategory() ? boldFont : null;
            }
        });
        column.setSorter(ColumnViewerSorter.create(Element.class, "valuation").wrap(ElementComparator::new)); //$NON-NLS-1$
        support.addColumn(column);

        addPurchaseCostColumns();
        addLastPurchaseColumns();

        ReportingPeriodLabelProvider labelProvider;

        // cost value - FIFO
        column = new Column("8", Messages.ColumnPurchaseValue, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnPurchaseValue);
        column.setHeading(Messages.LabelTaxesAndFeesIncluded);
        column.setMenuLabel(Messages.ColumnPurchaseValue_MenuLabel);
        column.setDescription(Messages.ColumnPurchaseValue_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCost(CostMethod.FIFO, TaxesAndFees.INCLUDED), withSum()), false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        // cost value - moving average
        column = new Column("pvmvavg", Messages.ColumnPurchaseValueMovingAverage, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnPurchaseValue);
        column.setMenuLabel(Messages.ColumnPurchaseValueMovingAverage_MenuLabel);
        column.setDescription(Messages.ColumnPurchaseValueMovingAverage_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCost(CostMethod.MOVING_AVERAGE, TaxesAndFees.INCLUDED), withSum()), false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("9", Messages.ColumnProfitLoss, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnProfitLoss);
        column.setMenuLabel(MessageFormat.format(Messages.LabelWithQualifier, Messages.ColumnProfitLoss,
                        CostMethod.FIFO.getLabel()));
        column.setDescription(Messages.ColumnProfitLossFIFO_Description + TextUtil.PARAGRAPH_BREAK
                        + Messages.ColumnProfitLossGeneric_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCapitalGainsOnHoldings(CostMethod.FIFO), withSum()), true);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("pl_moving_average", //$NON-NLS-1$
                        MessageFormat.format(Messages.LabelWithQualifier, Messages.ColumnProfitLoss,
                                        CostMethod.MOVING_AVERAGE.getAbbreviation()),
                        SWT.RIGHT, 80);
        column.setGroupLabel(Messages.ColumnProfitLoss);
        column.setMenuLabel(MessageFormat.format(Messages.LabelWithQualifier, Messages.ColumnProfitLoss,
                        CostMethod.MOVING_AVERAGE.getLabel()));
        column.setDescription(Messages.ColumnProfitLossMovingAverage_Description + TextUtil.PARAGRAPH_BREAK
                        + Messages.ColumnProfitLossGeneric_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCapitalGainsOnHoldings(CostMethod.MOVING_AVERAGE), withSum()), true);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new NoteColumn();
        column.getEditingSupport().addListener(new TouchClientListener(client));
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        // create a modifiable copy as all menus share the same list of
        // reporting periods
        List<ReportingPeriod> options = owner.getPart().getReportingPeriods().stream().collect(toMutableList());

        addPerformanceColumns(options);
        addCurrencyColumns(options);
        addDividendColumns(options);
        addTaxonomyColumns();
        addAttributeColumns();
        addCurrencyColumns();

        column = new DistanceFromMovingAverageColumn(() -> model.getDate());
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        column = new DistanceFromAllTimeHighColumn(() -> model.getDate(), options);
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        column = new QuoteRangeColumn(LocalDate::now,
                        owner.getPart().getReportingPeriods().stream().collect(toMutableList()));
        column.getSorter().wrap(ElementComparator::new);
        support.addColumn(column);

        support.createColumns(isConfigurable);

        assets.getTable().setHeaderVisible(true);
        assets.getTable().setLinesVisible(true);

        assets.setContentProvider(ArrayContentProvider.getInstance());
        assets.addFilter(searchFilter);

        // hide positions in folded categories
        assets.addFilter(new ViewerFilter()
        {
            @Override
            public boolean select(Viewer viewer, Object parentElement, Object element)
            {
                return !isFoldedAway((Element) element);
            }
        });

        assets.addDragSupport(DND.DROP_MOVE, //
                        new Transfer[] { SecurityTransfer.getTransfer() }, //
                        new SecurityDragListener(assets));

        // make sure to apply the styles (including font information to the
        // table) before creating the bold font. Otherwise the font does not
        // match the styles in CSS
        stylingEngine.style(assets.getTable());

        LocalResourceManager resources = new LocalResourceManager(JFaceResources.getResources(), assets.getTable());
        boldFont = resources.create(FontDescriptor.createFrom(assets.getTable().getFont()).setStyle(SWT.BOLD));

        return container;
    }

    /** Returns the category indicator at the given table position. */
    private Element getCollapseIndicatorAt(int x, int y)
    {
        var item = assets.getTable().getItem(new Point(x, y));
        if (item == null || !(item.getData() instanceof Element element) || !element.isCategory())
            return null;

        int columnIndex = getIndexOfNameColumn();
        if (columnIndex < 0 || !item.getImageBounds(columnIndex).contains(x, y))
            return null;

        return element;
    }

    private int getIndexOfNameColumn()
    {
        var table = assets.getTable();
        for (int index = 0; index < table.getColumnCount(); index++)
        {
            if (table.getColumn(index).getData(Column.class.getName()) == nameColumn)
                return index;
        }
        return -1;
    }

    private boolean isCollapsed(Element element)
    {
        return !searchFilter.isActive() && element.isCategory()
                        && collapsedCategories.contains(element.getCategory().getClassification().getId());
    }

    private boolean isFoldedAway(Element element)
    {
        var parent = element.getParent();
        return parent != null && isCollapsed(parent);
    }

    private void toggleCollapsed(Element category)
    {
        setCollapsed(category, !isCollapsed(category));
    }

    private void setCollapsed(Element category, boolean collapsed)
    {
        // Search temporarily reveals matching positions without changing folding preferences.
        if (searchFilter.isActive())
            return;

        var id = category.getCategory().getClassification().getId();

        var hasChanged = collapsed ? collapsedCategories.add(id) : collapsedCategories.remove(id);
        if (!hasChanged)
            return;

        // stable preference value
        preference.setValue(getCollapsedCategoriesKey(),
                        collapsedCategories.stream().sorted().collect(Collectors.joining(","))); //$NON-NLS-1$

        assets.refresh();
    }

    private void loadCollapsedCategories()
    {
        collapsedCategories.clear();

        for (String id : preference.getString(getCollapsedCategoriesKey()).split(",")) //$NON-NLS-1$
        {
            if (!id.isEmpty())
                collapsedCategories.add(id);
        }
    }

    /** Returns the per-viewer, per-taxonomy folding preference key. */
    private String getCollapsedCategoriesKey()
    {
        return Model.class.getSimpleName() + "@collapsed@" + viewId + "@" //$NON-NLS-1$ //$NON-NLS-2$
                        + (taxonomy != null ? taxonomy.getId() : PREFERENCE_NONE);
    }

    private void addLastPurchaseColumns()
    {
        LastPurchaseColumns.createFor(client.getBaseCurrency(),
                        e -> model == null ? null : model.getLastPurchaseDate((Element) e),
                        e -> model == null ? null : model.getLastPurchasePrice((Element) e),
                        e -> model == null ? null : model.getChangeSinceLastPurchase((Element) e)).forEach(column -> {
                            column.getSorter().wrap(ElementComparator::new);
                            support.addColumn(column);
                        });
    }

    private void addPurchaseCostColumns()
    {
        ReportingPeriodLabelProvider labelProvider;

        // cost value per share - FIFO
        Column column = new Column("7", Messages.ColumnPurchasePrice, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setHeading(Messages.LabelTaxesAndFeesNotIncluded);
        column.setGroupLabel(Messages.LabelPurchasePrice);
        column.setMenuLabel(Messages.ColumnPurchasePrice_MenuLabel);
        column.setDescription(Messages.ColumnPurchasePrice_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCostPerSharesHeld(CostMethod.FIFO, TaxesAndFees.NOT_INCLUDED), null),
                        false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        // cost value per share - moving average
        column = new Column("ppmvavg", Messages.ColumnPurchasePriceMovingAverage, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setGroupLabel(Messages.LabelPurchasePrice);
        column.setMenuLabel(Messages.ColumnPurchasePriceMovingAverage_MenuLabel);
        column.setDescription(Messages.ColumnPurchasePriceMovingAverage_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCostPerSharesHeld(CostMethod.MOVING_AVERAGE, TaxesAndFees.NOT_INCLUDED),
                        null), false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        // cost value per share including fees and taxes - FIFO
        column = new Column("grossPurchasePriceFIFO", Messages.ColumnGrossPurchasePriceFIFO, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setHeading(Messages.LabelTaxesAndFeesIncluded);
        column.setGroupLabel(Messages.LabelPurchasePrice);
        column.setMenuLabel(Messages.ColumnPurchasePrice_MenuLabel);
        column.setDescription(Messages.ColumnGrossPurchasePriceFIFO_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCostPerSharesHeld(CostMethod.FIFO, TaxesAndFees.INCLUDED), null), false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        // cost value per share including fees and taxes - moving average
        column = new Column("grossPurchasePriceMA", Messages.ColumnGrossPurchasePriceMovingAverage, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setGroupLabel(Messages.LabelPurchasePrice);
        column.setMenuLabel(Messages.ColumnPurchasePriceMovingAverage_MenuLabel);
        column.setDescription(Messages.ColumnGrossPurchasePriceMovingAverage_Description);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCostPerSharesHeld(CostMethod.MOVING_AVERAGE, TaxesAndFees.INCLUDED), null),
                        false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);
    }

    private void addPerformanceColumns(List<ReportingPeriod> options)
    {
        ReportingPeriodLabelProvider labelProvider;

        Column column = new Column("ttwror", Messages.ColumnTTWROR, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(LazySecurityPerformanceRecord::getTrueTimeWeightedRateOfReturn,
                        true, PerformanceIndex::getFinalAccumulatedPercentage);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnTTWROR_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.LabelTTWROR);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("ttwror_pa", Messages.ColumnTTWRORpa, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(
                        LazySecurityPerformanceRecord::getTrueTimeWeightedRateOfReturnAnnualized, true,
                        PerformanceIndex::getFinalAccumulatedAnnualizedPercentage);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnTTWRORpa_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.LabelTTWROR_Annualized);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("irr", Messages.ColumnIRR, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(LazySecurityPerformanceRecord::getIrr, true,
                        PerformanceIndex::getPerformanceIRR);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnIRRPerformanceOption, options));
        column.setMenuLabel(Messages.ColumnIRR_MenuLabel);
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("capitalgains", Messages.ColumnCapitalGains, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.FIFO.numerator, withSum(), true);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnCapitalGains_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnCapitalGains_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("capitalgains%", Messages.ColumnCapitalGainsPercent, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.FIFO);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnCapitalGainsPercent_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnCapitalGainsPercent_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("capitalgainsmvavg", Messages.ColumnCapitalGainsMovingAverage, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.MOVING_AVERAGE.numerator, withSum(), true);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnCapitalGainsMovingAverage_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnCapitalGainsMovingAverage_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("capitalgainsmvavg%", Messages.ColumnCapitalGainsMovingAveragePercent, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.MOVING_AVERAGE);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnCapitalGainsMovingAveragePercent_Option,
                        options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnCapitalGainsMovingAveragePercent_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("delta", Messages.ColumnAbsolutePerformance_MenuLabel, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.ABSOLUTE_PERFORMANCE.numerator, withSum(), true);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnAbsolutePerformance_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnAbsolutePerformance_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("delta%", Messages.ColumnAbsolutePerformancePercent_MenuLabel, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(PercentageMetric.ABSOLUTE_PERFORMANCE);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnAbsolutePerformancePercent_Option, options));
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setDescription(Messages.ColumnAbsolutePerformancePercent_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);
    }

    /* package */ enum CurrencyMetric
    {
        ABSOLUTE, TTWROR, IRR, ABSOLUTE_EFFECT, POINTS_EFFECT
    }

    private void addCurrencyColumns(List<ReportingPeriod> options)
    {
        addCurrencyColumn("neutralAbsolute", Messages.ColumnCurrencyNeutralAbsolute, CurrencyMetric.ABSOLUTE, options); //$NON-NLS-1$
        addCurrencyColumn("neutralTtwror", Messages.ColumnCurrencyNeutralTTWROR, CurrencyMetric.TTWROR, options); //$NON-NLS-1$
        addCurrencyColumn("neutralIrr", Messages.ColumnCurrencyNeutralIRR, CurrencyMetric.IRR, options); //$NON-NLS-1$
        addCurrencyColumn("currencyEffectAbsolute", Messages.ColumnCurrencyEffectAbsolute, CurrencyMetric.ABSOLUTE_EFFECT, options); //$NON-NLS-1$
        addCurrencyColumn("currencyEffectPoints", Messages.ColumnCurrencyEffectPoints, CurrencyMetric.POINTS_EFFECT, options); //$NON-NLS-1$
    }

    private void addCurrencyColumn(String id, String label, CurrencyMetric metric, List<ReportingPeriod> options)
    {
        var column = new Column(id, label, SWT.RIGHT, 100);
        var provider = new ReportingPeriodLabelProvider((ElementValueProvider) null, true);
        provider.currencyMetric = metric;
        column.setOptions(new ReportingPeriodColumnOptions(label + " {0}", options)); //$NON-NLS-1$
        column.setGroupLabel(Messages.GroupLabelPerformance);
        column.setLabelProvider(provider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(provider)));
        column.setVisible(false);
        support.addColumn(column);
    }

    private void addDividendColumns(List<ReportingPeriod> options)
    {
        ReportingPeriodLabelProvider labelProvider;

        Column column = new Column("sumdiv", Messages.ColumnDividendSum, SWT.RIGHT, 80); //$NON-NLS-1$

        labelProvider = new ReportingPeriodLabelProvider(LazySecurityPerformanceRecord::getSumOfDividends, withSum(),
                        false);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnDividendSum + " {0}", options)); //$NON-NLS-1$
        column.setGroupLabel(Messages.GroupLabelDividends);
        column.setMenuLabel(Messages.ColumnDividendSum_MenuLabel);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("d%", Messages.ColumnDividendTotalRateOfReturn, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(record -> record.getTotalRateOfReturnDiv(CostMethod.FIFO),
                        null, false);
        column.setOptions(new ReportingPeriodColumnOptions(Messages.ColumnDividendTotalRateOfReturn + " {0}", options)); //$NON-NLS-1$
        column.setGroupLabel(Messages.GroupLabelDividends);
        column.setDescription(Messages.ColumnDividendTotalRateOfReturn_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("d%mvavg", Messages.ColumnDividendMovingAverageTotalRateOfReturn, SWT.RIGHT, 80); //$NON-NLS-1$
        labelProvider = new ReportingPeriodLabelProvider(
                        record -> record.getTotalRateOfReturnDiv(CostMethod.MOVING_AVERAGE), null, false);
        column.setOptions(new ReportingPeriodColumnOptions(
                        Messages.ColumnDividendMovingAverageTotalRateOfReturn + " {0}", options)); //$NON-NLS-1$
        column.setGroupLabel(Messages.GroupLabelDividends);
        column.setDescription(Messages.ColumnDividendMovingAverageTotalRateOfReturn_Description);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        addDividendPaymentColumns();
    }

    private void addDividendPaymentColumns()
    {
        DividendPaymentColumns.createFor(client) //
                        .forEach(column -> {
                            if (column.getSorter() != null)
                                column.getSorter().wrap(ElementComparator::new);
                            support.addColumn(column);
                        });
    }

    private void addAttributeColumns()
    {
        AttributeColumn.createForSecuritiesAndAccounts(client) //
                        .forEach(column -> {
                            if (column.getSorter() != null)
                                column.getSorter().wrap(ElementComparator::new);
                            column.getEditingSupport().addListener(new MarkDirtyClientListener(client));
                            support.addColumn(column);
                        });
    }

    private void addTaxonomyColumns()
    {
        for (Taxonomy t : client.getTaxonomies())
        {
            Column column = new TaxonomyColumn(t);
            column.setVisible(false);
            if (column.getSorter() != null)
                column.getSorter().wrap(ElementComparator::new);
            support.addColumn(column);
        }
    }

    private void addCurrencyColumns() // NOSONAR
    {
        Column column = new Column("baseCurrency", Messages.ColumnCurrency, SWT.LEFT, 80); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (!element.isPosition())
                    return null;

                return element.getPosition().getInvestmentVehicle().getCurrencyCode();
            }
        });
        column.setComparator(new ElementComparator(new AttributeComparator(e -> ((Element) e).isPosition()
                        ? ((Element) e).getPosition().getInvestmentVehicle().getCurrencyCode()
                        : null)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("exchangeRate", Messages.ColumnExchangeRate, SWT.RIGHT, 80); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        column.setLabelProvider(new ColumnLabelProvider() // NOSONAR
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (!element.isPosition())
                    return null;

                String baseCurrency = element.getPosition().getInvestmentVehicle().getCurrencyCode();
                CurrencyConverter converter = model.getCurrencyConverter();
                ExchangeRate rate = converter.getRate(model.getDate(), baseCurrency);

                if (useIndirectQuotation)
                    rate = rate.inverse();

                return Values.ExchangeRate.format(rate.getValue());
            }

            @Override
            public String getToolTipText(Object e)
            {
                String text = getText(e);
                if (text == null)
                    return null;

                String term = model.getCurrencyConverter().getTermCurrency();
                String base = ((Element) e).getPosition().getInvestmentVehicle().getCurrencyCode();

                return text + ' ' + (useIndirectQuotation ? base + '/' + term : term + '/' + base);
            }
        });
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("quoteReportingCurrency", Messages.ColumnQuote + Messages.BaseCurrencyCue, SWT.RIGHT, 60); //$NON-NLS-1$
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (!element.isSecurity())
                    return null;

                Security security = element.getSecurity();
                var price = element.getSecurityPosition().getPrice();
                var converter = model.getCurrencyConverter();

                if (converter.getTermCurrency().equals(security.getCurrencyCode()))
                {
                    return Values.Quote.format(security.getCurrencyCode(), price.getValue(), client.getBaseCurrency());
                }
                else
                {
                    var converted = converter.convert(price.getDate(),
                                    Quote.of(security.getCurrencyCode(), price.getValue()));
                    return Values.CalculatedQuote.format(converted.getCurrencyCode(), converted.getAmount(),
                                    client.getBaseCurrency());
                }
            }
        });
        column.setComparator(new ElementComparator(new AttributeComparator(e -> {
            Element element = (Element) e;
            if (!element.isSecurity())
                return null;

            Security security = element.getSecurity();
            var price = element.getSecurityPosition().getPrice();
            var converter = model.getCurrencyConverter();

            if (converter.getTermCurrency().equals(security.getCurrencyCode()))
            {
                return Money.of(element.getSecurity().getCurrencyCode(), price.getValue());
            }
            else
            {
                var converted = converter.convert(price.getDate(),
                                Quote.of(security.getCurrencyCode(), price.getValue()));
                return Money.of(converted.getCurrencyCode(), converted.getAmount());
            }
        })));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("marketValueBaseCurrency", //$NON-NLS-1$
                        Messages.ColumnMarketValue + Messages.BaseCurrencyCue, SWT.RIGHT, 80);
        column.setDescription(Messages.ColumnMarketValueBaseCurrency);
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        column.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                Element element = (Element) e;
                if (!element.isPosition())
                    return null;

                return Values.Money.format(element.getPosition().getPosition().calculateValue(),
                                client.getBaseCurrency());
            }
        });
        column.setComparator(new ElementComparator(new AttributeComparator(
                        e -> ((Element) e).isPosition() ? ((Element) e).getPosition().getPosition().calculateValue()
                                        : null)));
        column.setVisible(false);
        support.addColumn(column);

        ReportingPeriodLabelProvider labelProvider;

        column = new Column("purchaseValueBaseCurrency", //$NON-NLS-1$
                        Messages.ColumnPurchaseValue + Messages.BaseCurrencyCue, SWT.RIGHT, 80);
        column.setDescription(Messages.ColumnPurchaseValueBaseCurrency);
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        labelProvider = new ReportingPeriodLabelProvider(
                        new ElementValueProvider(record -> record.getCost(CostMethod.FIFO, TaxesAndFees.INCLUDED),
                                        null),
                        e -> e.isSecurity() ? e.getSecurity().getCurrencyCode()
                                        : model.getCurrencyConverter().getTermCurrency(),
                        false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("purchasePriceBaseCurrency", //$NON-NLS-1$
                        Messages.ColumnPurchasePrice + Messages.BaseCurrencyCue, SWT.RIGHT, 80);
        column.setDescription(Messages.ColumnPurchasePriceBaseCurrency);
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        labelProvider = new ReportingPeriodLabelProvider(new ElementValueProvider(
                        record -> record.getCostPerSharesHeld(CostMethod.FIFO, TaxesAndFees.NOT_INCLUDED), null),
                        e -> e.isSecurity() ? e.getSecurity().getCurrencyCode()
                                        : model.getCurrencyConverter().getTermCurrency(),
                        false);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        support.addColumn(column);

        column = new Column("profitLossBaseCurrency", //$NON-NLS-1$
                        Messages.ColumnProfitLoss + Messages.BaseCurrencyCue, SWT.RIGHT, 80);
        column.setDescription(Messages.ColumnProfitLossBaseCurrency);
        column.setGroupLabel(Messages.ColumnForeignCurrencies);
        labelProvider = new ReportingPeriodLabelProvider(
                        new ElementValueProvider(record -> record.getCapitalGainsOnHoldings(CostMethod.FIFO), null),
                        e -> e.isSecurity() ? e.getSecurity().getCurrencyCode()
                                        : model.getCurrencyConverter().getTermCurrency(),
                        true);
        column.setLabelProvider(labelProvider);
        column.setSorter(ColumnViewerSorter.create(new ElementComparator(labelProvider)));
        column.setVisible(false);
        column.setVisible(false);
        support.addColumn(column);
    }

    public void setToolBarManager(ToolBarManager toolBar)
    {
        if (support == null)
            throw new NullPointerException("support"); //$NON-NLS-1$

        support.setToolBarManager(toolBar);
    }

    public void hookMenuListener(IMenuManager manager, final AbstractFinanceView view)
    {
        Element element = (Element) ((IStructuredSelection) assets.getSelection()).getFirstElement();
        if (element == null)
            return;

        if (element.isAccount())
        {
            new AccountContextMenu(view).menuAboutToShow(manager, ReadOnlyAccount.unwrap(element.getAccount()), null);
        }
        else if (element.isSecurity())
        {
            Portfolio reference = null;
            if (model.filteredClient.getPortfolios().size() == 1)
                reference = ReadOnlyPortfolio.unwrap(model.filteredClient.getPortfolios().get(0));

            new SecurityContextMenu(view).menuAboutToShow(manager, element.getSecurity(), reference);
        }
    }

    public void hookKeyListener()
    {
        assets.getControl().addKeyListener(KeyListener.keyPressedAdapter(e -> {
            var element = (Element) assets.getStructuredSelection().getFirstElement();
            if (element != null && element.isSecurity())
                new SecurityContextMenu(owner).handleEditKey(e, element.getSecurity());
        }));
    }

    public TableViewer getTableViewer()
    {
        return assets;
    }

    public boolean hasModel()
    {
        return model != null;
    }

    public void showConfigMenu(Shell shell)
    {
        if (contextMenu == null)
        {
            MenuManager menuMgr = new MenuManager("#PopupMenu"); //$NON-NLS-1$
            menuMgr.setRemoveAllWhenShown(true);
            menuMgr.addMenuListener(StatementOfAssetsViewer.this::menuAboutToShow);

            contextMenu = menuMgr.createContextMenu(shell);
        }

        contextMenu.setVisible(true);
    }

    public void menuAboutToShow(IMenuManager manager)
    {
        manager.add(new LabelOnly(Messages.LabelTaxonomies));

        var noneAction = new SimpleAction(Messages.LabelUseNoTaxonomy, a -> {
            taxonomy = null;
            setInput(model.clientFilter, model.getDate(), model.getCurrencyConverter());
        });
        noneAction.setChecked(taxonomy == null);
        manager.add(noneAction);

        for (final Taxonomy t : client.getTaxonomies())
        {
            manager.add(new MenuContribution(t.getName(), () -> {
                taxonomy = t;
                setInput(model.clientFilter, model.getDate(), model.getCurrencyConverter());
            }, t.equals(taxonomy)));
        }

        if (groupingLevelsEnabled)
            TaxonomyGroupingMenu.add(manager, preference, viewId, taxonomy,
                            () -> setInput(model.clientFilter, model.getDate(), model.getCurrencyConverter()));

        manager.add(new Separator());
        manager.add(new LabelOnly(Messages.LabelColumns));
        support.menuAboutToShow(manager);

        manager.add(new Separator());

        MenuManager submenu = new MenuManager(Messages.PrefTitlePresentation);
        manager.add(submenu);

        Action action = new SimpleAction(Messages.LabelTotalsAtTheTop, a -> {
            model.setHideTotalsAtTheTop(!model.isHideTotalsAtTheTop());
            assets.setInput(model.getElements());
            assets.refresh();
        });
        action.setChecked(!model.isHideTotalsAtTheTop());
        submenu.add(action);

        action = new SimpleAction(Messages.LabelTotalsAtTheBottom, a -> {
            model.setHideTotalsAtTheBottom(!model.isHideTotalsAtTheBottom());
            assets.setInput(model.getElements());
            assets.refresh();
        });
        action.setChecked(!model.isHideTotalsAtTheBottom());
        submenu.add(action);

    }

    public void setInput(ClientFilter filter, LocalDate date, CurrencyConverter converter)
    {
        assets.getTable().setRedraw(false);
        try
        {
            if (groupingLevelsEnabled)
                taxonomy = TaxonomyGroupingMenu.resolve(client.getTaxonomies(), taxonomy);

            int level = groupingLevelsEnabled ? TaxonomyGroupingMenu.readLevel(preference, viewId, taxonomy)
                            : TaxonomyGrouping.FIRST_LEVEL;
            this.model = groupingLevelsEnabled ? new Model(preference, client, filter, converter, date, taxonomy, level)
                            : new Model(preference, client, filter, converter, date, taxonomy);

            if (groupingLevelsEnabled)
                groupLabels = TaxonomyGroupingMenu.disambiguate(model.groupByTaxonomy.asList(),
                                AssetCategory::getClassification, c -> c.getClassification().getName());

            // the taxonomy might have changed since the last call
            loadCollapsedCategories();

            support.invalidateCache();
            assets.setInput(model.getElements());
            assets.refresh();
        }
        finally
        {
            assets.getTable().setRedraw(true);
        }
    }

    public void setSearchPattern(Pattern pattern)
    {
        searchFilter.setPattern(pattern);
        assets.refresh();
    }

    /* package */ static final class SearchFilter extends ViewerFilter
    {
        private Pattern pattern;

        void setPattern(Pattern pattern)
        {
            this.pattern = pattern;
        }

        boolean isActive()
        {
            return pattern != null;
        }

        @Override
        public boolean select(Viewer viewer, Object parentElement, Object value)
        {
            var element = (Element) value;
            if (!isActive() || element.isGroupByTaxonomy())
                return true;
            if (element.isCategory())
                return element.getChildren().anyMatch(child -> select(viewer, parentElement, child));
            if (element.isSecurity())
                return SecuritySearchField.matches(pattern, element.getSecurity());
            if (element.isAccount())
                return SecuritySearchField.matches(pattern, element.getAccount().getName(), element.getAccount().getNote());
            return false;
        }
    }

    public void selectSubject(Object subject)
    {
        model.getElements().stream().filter(e -> Objects.equals(e.getSubject(), subject)).findAny().ifPresent(e -> {
            // expand first so the element has a row
            if (isFoldedAway(e))
                setCollapsed(e.getParent(), false);

            assets.setSelection(new StructuredSelection(e));
        });
    }

    public Function<Stream<Object>, Object> withSum()
    {
        return elements -> elements.map(e -> (Money) e)
                        .collect(MoneyCollectors.sum(model.getCurrencyConverter().getTermCurrency()));
    }

    public ShowHideColumnHelper getColumnHelper()
    {
        return support;
    }

    private void widgetDisposed()
    {
        var preferenceKey = this.getClass().getSimpleName();

        if (taxonomy != null)
            preference.setValue(preferenceKey, taxonomy.getId());
        else
            preference.setValue(preferenceKey, PREFERENCE_NONE);

        if (contextMenu != null)
            contextMenu.dispose();
    }

    public static class Element implements Adaptable
    {
        private boolean useTaxonomyWeights;
        /**
         * The sortOrder is used to separate asset categories and asset
         * positions and thereby sort positions only within a category even
         * though there is a flat list of elements. See
         * {@link ElementComparator}.
         */
        private final int sortOrder;

        private GroupByTaxonomy groupByTaxonomy;
        private AssetCategory category;
        private AssetPosition position;

        /** Visible category row owning this position. */
        private Element parent;

        private List<Element> children = new ArrayList<>();

        private Map<CacheKey, LazySecurityPerformanceRecord> performance = new HashMap<>();
        private Map<CacheKey, LazyValue<PerformanceIndex>> performanceForCategoryTotals = new HashMap<>();

        private Element(GroupByTaxonomy groupByTaxonomy, AssetCategory category, int sortOrder)
        {
            this.groupByTaxonomy = groupByTaxonomy;
            this.category = category;
            this.sortOrder = sortOrder;
        }

        private Element(GroupByTaxonomy groupByTaxonomy, AssetPosition position, int sortOrder)
        {
            this.groupByTaxonomy = groupByTaxonomy;
            this.position = position;
            this.sortOrder = sortOrder;
        }

        private Element(GroupByTaxonomy groupByTaxonomy, int sortOrder)
        {
            this.groupByTaxonomy = groupByTaxonomy;
            this.sortOrder = sortOrder;
        }

        /**
         * Returns the primary object which identifies this element: the
         * investment vehicle, the classification or the grouping.
         */
        public Object getSubject()
        {
            if (position != null)
                return position.getInvestmentVehicle();
            else if (category != null)
                return category.getClassification();
            else
                return groupByTaxonomy;
        }

        public GroupByTaxonomy getGroupByTaxonomy()
        {
            return groupByTaxonomy;
        }

        public void addChild(Element child)
        {
            children.add(child);
        }

        public Stream<Element> getChildren()
        {
            return children.stream();
        }

        private void setParent(Element parent)
        {
            this.parent = parent;
        }

        public Element getParent()
        {
            return parent;
        }

        public int getSortOrder()
        {
            return sortOrder;
        }

        public void setPerformance(String currencyCode, Interval period, LazySecurityPerformanceRecord record)
        {
            performance.put(new CacheKey(currencyCode, period), record);
        }

        public LazySecurityPerformanceRecord getPerformance(String currencyCode, Interval period)
        {
            return performance.get(new CacheKey(currencyCode, period));
        }

        public void setPerformanceForCategoryTotals(String currencyCode, Interval period,
                        LazyValue<PerformanceIndex> index)
        {
            performanceForCategoryTotals.put(new CacheKey(currencyCode, period), index);
        }

        public PerformanceIndex getPerformanceForCategoryTotals(String currencyCode, Interval period)
        {
            return performanceForCategoryTotals.get(new CacheKey(currencyCode, period)).get();
        }

        public boolean isGroupByTaxonomy()
        {
            return groupByTaxonomy != null && category == null && position == null;
        }

        public boolean isCategory()
        {
            return category != null;
        }

        public boolean isPosition()
        {
            return position != null;
        }

        public boolean isSecurity()
        {
            return position != null && position.getSecurity() != null;
        }

        public boolean isAccount()
        {
            return position != null && position.getInvestmentVehicle() instanceof Account;
        }

        public AssetCategory getCategory()
        {
            return category;
        }

        public AssetPosition getPosition()
        {
            return position;
        }

        public SecurityPosition getSecurityPosition()
        {
            return position != null ? position.getPosition() : null;
        }

        public Security getSecurity()
        {
            return position != null ? position.getSecurity() : null;
        }

        public Account getAccount()
        {
            return isAccount() ? (Account) position.getInvestmentVehicle() : null;
        }

        public Money getValuation()
        {
            if (position != null)
                return position.getValuation();
            else if (category != null)
                return category.getValuation();
            else
                return groupByTaxonomy.getValuation();
        }

        @Override
        public <T> T adapt(Class<T> type) // NOSONAR
        {
            if (type == Security.class)
            {
                return type.cast(getSecurity());
            }
            else if (type == Attributable.class)
            {
                return type.cast(isAccount() ? getAccount() : getSecurity());
            }
            else if (type == Named.class || type == Annotated.class)
            {
                if (isSecurity())
                    return type.cast(getSecurity());
                else if (isAccount())
                    return type.cast(getAccount());
                else if (isCategory())
                    return type.cast(getCategory().getClassification());
                else
                    return null;
            }
            else if (type == InvestmentVehicle.class)
            {
                if (isSecurity())
                    return type.cast(getSecurity());
                else if (isAccount())
                    return type.cast(getAccount());
                else
                    return null;
            }
            else if (type == Account.class || type == TransactionOwner.class)
            {
                return isAccount() ? type.cast(getAccount()) : null;
            }
            else
            {
                return null;
            }
        }
    }

    public static class ElementComparator implements Comparator<Object>
    {
        private Comparator<Object> comparator;

        public ElementComparator(Comparator<Object> wrapped)
        {
            this.comparator = wrapped;
        }

        @Override
        public int compare(Object o1, Object o2)
        {
            int a = ((Element) o1).getSortOrder();
            int b = ((Element) o2).getSortOrder();

            if (a != b)
            {
                int direction = ColumnViewerSorter.SortingContext.getSortDirection();
                return direction == SWT.UP ? a - b : b - a;
            }

            return comparator.compare(o1, o2);
        }
    }

    /* package */ enum PercentageMetric
    {
        FIFO(CostMethod.FIFO), MOVING_AVERAGE(CostMethod.MOVING_AVERAGE), ABSOLUTE_PERFORMANCE(
                        LazySecurityPerformanceRecord::getDeltaPercent, LazySecurityPerformanceRecord::getDelta,
                        LazySecurityPerformanceRecord::getDeltaCost);

        private final Function<LazySecurityPerformanceRecord, Double> securityValue;
        private final Function<LazySecurityPerformanceRecord, Money> numerator;
        private final Function<LazySecurityPerformanceRecord, Money> denominator;

        PercentageMetric(CostMethod method)
        {
            this(record -> record.getCapitalGainsOnHoldingsPercent(method),
                            record -> record.getCapitalGainsOnHoldings(method),
                            record -> record.getCost(method, TaxesAndFees.INCLUDED));
        }

        PercentageMetric(Function<LazySecurityPerformanceRecord, Double> securityValue,
                        Function<LazySecurityPerformanceRecord, Money> numerator,
                        Function<LazySecurityPerformanceRecord, Money> denominator)
        {
            this.securityValue = securityValue;
            this.numerator = numerator;
            this.denominator = denominator;
        }
    }

    // A null position means the original, unsplit record contributes to a report total.
    private record Contribution(LazySecurityPerformanceRecord record, Element position)
    {
        private Money weight(Money value)
        {
            if (position == null)
                return value;

            if (position.useTaxonomyWeights)
                return value.multiplyAndRound(position.getPosition().getTaxonomyWeight()
                                / (double) Classification.ONE_HUNDRED_PERCENT);

            // The record may use a different end date from the holdings snapshot.
            // Legacy viewers allocate by the shares in the holdings snapshot.
            long positionShares = position.getPosition().getPosition().getShares();
            long totalShares = position.getGroupByTaxonomy().getCategories().flatMap(c -> c.getPositions().stream())
                            .filter(p -> position.getSecurity().equals(p.getSecurity()))
                            .mapToLong(p -> p.getPosition().getShares()).sum();

            return positionShares == totalShares ? value : Money.of(value.getCurrencyCode(),
                            Math.round(value.getAmount() * positionShares / (double) totalShares));
        }
    }

    private static Stream<Contribution> contributions(Element aggregate, String currency, Interval interval)
    {
        boolean isTotal = aggregate.isGroupByTaxonomy();
        boolean unsplitTotal = isTotal && aggregate.useTaxonomyWeights;
        Stream<Element> positions = isTotal ? aggregate.getChildren().flatMap(Element::getChildren)
                        : aggregate.getChildren();
        positions = positions.filter(Element::isSecurity);

        if (unsplitTotal)
        {
            var securities = new HashSet<Security>();
            positions = positions.filter(position -> securities.add(position.getSecurity()));
        }

        return positions.map(position -> new Contribution(position.getPerformance(currency, interval),
                        unsplitTotal ? null : position)).filter(contribution -> contribution.record() != null);
    }

    /* testing */ static class ElementValueProvider
    {
        private final Function<LazySecurityPerformanceRecord, ?> valueProvider;
        private final Function<Stream<Object>, Object> collector;
        private final Function<PerformanceIndex, ?> valueProviderTotal;

        public ElementValueProvider(Function<LazySecurityPerformanceRecord, ?> valueProvider,
                        Function<Stream<Object>, Object> collector)
        {
            this.valueProvider = valueProvider;
            this.collector = collector;
            this.valueProviderTotal = null;
        }

        public ElementValueProvider(Function<LazySecurityPerformanceRecord, ?> valueProvider,
                        Function<Stream<Object>, Object> collector, Function<PerformanceIndex, ?> valueProviderTotal)
        {
            this.valueProvider = valueProvider;
            this.collector = collector;
            this.valueProviderTotal = valueProviderTotal;
        }

        public Object getValue(Element element, String currencyCode, Interval interval)
        {
            if (element.isSecurity())
            {
                var record = element.getPerformance(currencyCode, interval);
                return record != null ? getValue(new Contribution(record, element)) : null;
            }

            if (element.isCategory() || element.isGroupByTaxonomy())
            {
                if (collector != null)
                    return collector.apply(contributions(element, currencyCode, interval)
                                    .map(this::getValue).filter(Objects::nonNull));

                if (valueProviderTotal != null && (element.isGroupByTaxonomy() || !Objects.equals(
                                Classification.UNASSIGNED_ID, element.getCategory().getClassification().getId())))
                    return valueProviderTotal.apply(element.getPerformanceForCategoryTotals(currencyCode, interval));
            }
            return null;
        }

        private Object getValue(Contribution contribution)
        {
            Object value = valueProvider.apply(contribution.record());
            return value instanceof Money money ? contribution.weight(money) : value;
        }
    }

    private final class ReportingPeriodLabelProvider extends OptionLabelProvider<ReportingPeriod>
                    implements Comparator<Object>
    {
        private boolean showColorAndArrows;
        private ElementValueProvider valueProvider;
        private PercentageMetric percentageMetric;
        private Function<Element, String> currencyProvider;
        private CurrencyMetric currencyMetric;

        public ReportingPeriodLabelProvider(PercentageMetric metric)
        {
            this(metric.securityValue);
            this.percentageMetric = metric;
        }

        public ReportingPeriodLabelProvider(Function<LazySecurityPerformanceRecord, ?> valueProvider)
        {
            this(new ElementValueProvider(valueProvider, null), null, true);
        }

        public ReportingPeriodLabelProvider(Function<LazySecurityPerformanceRecord, ?> valueProvider,
                        Function<Stream<Object>, Object> collector, boolean showUpAndDownArrows)
        {
            this(new ElementValueProvider(valueProvider, collector), null, showUpAndDownArrows);
        }

        public ReportingPeriodLabelProvider(Function<LazySecurityPerformanceRecord, ?> valueProvider,
                        boolean showUpAndDownArrows, Function<PerformanceIndex, ?> valueProviderTotal)
        {
            this(new ElementValueProvider(valueProvider, null, valueProviderTotal), null, showUpAndDownArrows);
        }

        public ReportingPeriodLabelProvider(ElementValueProvider valueProvider, boolean showUpAndDownArrows)
        {
            this(valueProvider, null, showUpAndDownArrows);
        }

        public ReportingPeriodLabelProvider(ElementValueProvider valueProvider,
                        Function<Element, String> currencyProvider, boolean showUpAndDownArrows)
        {
            this.valueProvider = valueProvider;
            this.currencyProvider = currencyProvider;
            this.showColorAndArrows = showUpAndDownArrows;
        }

        private Object getValue(Object e, ReportingPeriod option)
        {
            // every value is retrieved from a LazySecurityPerformanceRecord
            // (the logic for that is inside the ElementValueProvider class)

            // the LazySecurityPerformanceRecord are determined based on this
            // logic:
            // - if given as an option to column (i.e. the user chooses an
            // interval explicitly), then this interval is used
            // - if no option is present, then the "global interval" is used,
            // i.e. an interval that includes all transaction until the chosen
            // date

            // the currency is either determined by the currencyProvider
            // (retrieves it from the security) or the default baseCurrency is
            // used

            Element element = (Element) e;

            // the period is calculated relative to the date of the snapshot
            Interval interval = option != null ? option.toInterval(model.getDate()) : model.getGlobalInterval();

            if (currencyMetric != null)
                return model.currencyValue(element, model.getCurrencyConverter().getTermCurrency(), interval, currencyMetric);

            String currencyCode = currencyProvider != null ? currencyProvider.apply(element)
                            : model.getCurrencyConverter().getTermCurrency();

            if (percentageTotalsEnabled && percentageMetric != null && !element.isSecurity())
                return model.getPercentageTotal(element, currencyCode, interval, percentageMetric);

            model.calculatePerformanceAndInjectIntoElements(currencyCode, interval);

            return valueProvider.getValue(element, currencyCode, interval);
        }

        @Override
        public String getText(Object e, ReportingPeriod option)
        {
            Object value = getValue(e, option);
            if (value == null)
                return null;

            if (value instanceof Money money)
                return Values.Money.format(money, client.getBaseCurrency());
            else if (value instanceof Quote quote)
                return Values.CalculatedQuote.format(quote, client.getBaseCurrency());
            else if (value instanceof Double d)
                return currencyMetric == CurrencyMetric.POINTS_EFFECT
                                ? new java.text.DecimalFormat("0.00").format(d * 100) : Values.Percent2.format(d); //$NON-NLS-1$

            return null;
        }

        @Override
        public Color getForeground(Object e, ReportingPeriod option)
        {
            if (!showColorAndArrows)
                return null;

            Object value = getValue(e, option);
            if (value == null)
                return null;

            double doubleValue = 0;
            if (value instanceof Money money)
                doubleValue = money.getAmount();
            else if (value instanceof Quote quote)
                doubleValue = quote.getAmount();
            else if (value instanceof Double d)
                doubleValue = d;

            if (doubleValue < 0)
                return ValueColorScheme.current().negativeForeground();
            else if (doubleValue > 0)
                return ValueColorScheme.current().positiveForeground();
            else
                return null;
        }

        @Override
        public Image getImage(Object element, ReportingPeriod option)
        {
            if (!showColorAndArrows)
                return null;

            Object value = getValue(element, option);
            if (value == null)
                return null;

            double doubleValue = 0;
            if (value instanceof Money money)
                doubleValue = money.getAmount();
            else if (value instanceof Quote quote)
                doubleValue = quote.getAmount();
            else if (value instanceof Double d)
                doubleValue = d;

            if (doubleValue > 0)
                return ValueColorScheme.current().upArrow();
            if (doubleValue < 0)
                return ValueColorScheme.current().downArrow();
            return null;
        }

        @Override
        public Font getFont(Object e, ReportingPeriod option)
        {
            return ((Element) e).isGroupByTaxonomy() || ((Element) e).isCategory() ? boldFont : null;
        }

        @SuppressWarnings("unchecked")
        @Override
        public int compare(Object o1, Object o2)
        {
            ReportingPeriod option = (ReportingPeriod) ColumnViewerSorter.SortingContext.getColumnOption();

            Comparable<Object> v1 = (Comparable<Object>) getValue(o1, option);
            Comparable<Object> v2 = (Comparable<Object>) getValue(o2, option);

            if (v1 == null && v2 == null)
                return 0;
            else if (v1 == null)
                return -1;
            else if (v2 == null)
                return 1;

            return v1.compareTo(v2);
        }
    }
}
