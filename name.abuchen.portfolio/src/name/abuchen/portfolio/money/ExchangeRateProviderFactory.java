package name.abuchen.portfolio.money;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.inject.Inject;

import org.eclipse.e4.core.di.annotations.Optional;
import org.eclipse.e4.core.di.extensions.EventTopic;

import name.abuchen.portfolio.Messages;
import name.abuchen.portfolio.PortfolioLog;
import name.abuchen.portfolio.events.ChangeEventConstants;
import name.abuchen.portfolio.events.SecurityChangeEvent;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.money.impl.ChainedExchangeRateTimeSeries;
import name.abuchen.portfolio.money.impl.EmptyExchangeRateTimeSeries;
import name.abuchen.portfolio.money.impl.InverseExchangeRateTimeSeries;
import name.abuchen.portfolio.money.impl.SecurityBasedExchangeRateProvider;

/**
 * A factory for {@link ExchangeRateProvider}s linked to a client.
 */
public class ExchangeRateProviderFactory
{
    private static class Dijkstra
    {
        private List<ExchangeRateTimeSeries> timeSeries = new ArrayList<>();

        private Set<String> visited = new HashSet<>();
        private Set<String> unvisited = new HashSet<>();
        private Map<String, ExchangeRateTimeSeries> predecessors = new HashMap<>();
        private Map<String, Integer> distance = new HashMap<>();

        public Dijkstra(List<ExchangeRateTimeSeries> availableTimeSeries, String baseCurrency)
        {
            availableTimeSeries.stream().forEach(ts -> {
                timeSeries.add(ts);
                timeSeries.add(new InverseExchangeRateTimeSeries(ts));
            });

            distance.put(baseCurrency, 0);

            unvisited = CurrencyUnit.getAvailableCurrencyUnits().stream().map(CurrencyUnit::getCurrencyCode)
                            .collect(Collectors.toSet());

            if (!unvisited.contains(baseCurrency))
                return;

            while (!unvisited.isEmpty())
            {
                String node = getNodeWithMinimumDistance(unvisited);
                unvisited.remove(node);
                visited.add(node);

                if (getDistance(node) == Integer.MAX_VALUE)
                    continue;

                for (ExchangeRateTimeSeries neighbor : getNeighbors(node))
                {
                    String neighborNode = neighbor.getTermCurrency();
                    int alternativeDistance = getDistance(node) + neighbor.getWeight();

                    if (alternativeDistance < getDistance(neighborNode))
                    {
                        distance.put(neighborNode, alternativeDistance);
                        predecessors.put(neighborNode, neighbor);
                    }
                }
            }
        }

        public List<ExchangeRateTimeSeries> findShortestPath(String termCurrency)
        {
            ExchangeRateTimeSeries current = predecessors.get(termCurrency);
            if (current == null)
                return Collections.emptyList();

            LinkedList<ExchangeRateTimeSeries> answer = new LinkedList<>();
            while (current != null)
            {
                answer.addFirst(current);
                current = predecessors.get(current.getBaseCurrency());
            }

            return answer;
        }

        private List<ExchangeRateTimeSeries> getNeighbors(String node)
        {
            return timeSeries.stream()
                            .filter(ts -> ts.getBaseCurrency().equals(node) && !visited.contains(ts.getTermCurrency()))
                            .collect(Collectors.toList());
        }

        private String getNodeWithMinimumDistance(Set<String> currencies)
        {
            return currencies.stream().min(Comparator.comparingInt(this::getDistance))
                            .orElse(currencies.iterator().next());
        }

        private int getDistance(String currency)
        {
            Integer d = distance.get(currency);
            return d == null ? Integer.MAX_VALUE : d;
        }
    }

    private static class CurrencyPair
    {
        private final String base;
        private final String term;

        public CurrencyPair(String base, String term)
        {
            this.base = base;
            this.term = term;
        }

        @Override
        public int hashCode()
        {
            return Objects.hash(base, term);
        }

        @Override
        public boolean equals(Object obj)
        {
            if (this == obj)
                return true;
            if (obj == null)
                return false;
            if (getClass() != obj.getClass())
                return false;

            CurrencyPair other = (CurrencyPair) obj;

            if (!Objects.equals(base, other.base))
                return false;

            return Objects.equals(term, other.term);
        }

    }

    private static final List<ExchangeRateProvider> PROVIDERS = new ArrayList<>();

    static
    {
        // load all available providers
        Iterator<ExchangeRateProvider> registeredProvider = ServiceLoader.load(ExchangeRateProvider.class).iterator();
        while (registeredProvider.hasNext())
            PROVIDERS.add(registeredProvider.next());
    }

    private final Client client;
    private final List<ExchangeRateProvider> providers;
    private final Runnable exchangeRateSourceChanged = this::clearCache;
    private final AtomicLong cacheRevision = new AtomicLong();
    private volatile ConcurrentMap<CurrencyPair, ExchangeRateTimeSeries> cache = new ConcurrentHashMap<>();

    @Inject
    public ExchangeRateProviderFactory(Client client)
    {
        this(client, PROVIDERS);
    }

    /**
     * A factory that works with the given providers rather than with the ones a
     * {@code ServiceLoader} finds.
     * <p/>
     * The service registration sits in {@code META-INF/services} and so belongs
     * to the bundle, not to the classes: a launch that runs the tests against
     * the output folders - any plain JUnit launch, Infinitest among them - has
     * no way to find it, and every pair of currencies then looks unconverted.
     * Only through this seam can a test tell an empty portfolio apart from an
     * environment without providers.
     */
    /* testing */ ExchangeRateProviderFactory(Client client, List<ExchangeRateProvider> providers)
    {
        this.client = client;
        this.providers = List.copyOf(providers);

        this.client.addPropertyChangeListener("securities", event -> { //$NON-NLS-1$
            var removed = (Security) event.getOldValue();
            var added = (Security) event.getNewValue();

            if (removed != null)
                removed.getEphemeralData().removeExchangeRateSourceListener(exchangeRateSourceChanged);
            if (added != null)
                observeExchangeRateSource(added);

            if ((removed != null && removed.isExchangeRate()) || (added != null && added.isExchangeRate()))
                clearCache();
        });
        this.client.getSecurities().forEach(this::observeExchangeRateSource);
    }

    private void observeExchangeRateSource(Security security)
    {
        security.getEphemeralData().addExchangeRateSourceListener(exchangeRateSourceChanged);
    }

    @Inject
    @Optional
    public void onSecurityEdited(@EventTopic(ChangeEventConstants.Security.EDITED) SecurityChangeEvent event)
    {
        // if the currency pair - base or term currency - is edited, we must
        // clear the cache of resolved time series
        if (event.appliesTo(client) && event.getSecurity().isExchangeRate())
            clearCache();
    }

    /**
     * Gets all available {@link ExchangeRateProvider}s.
     * 
     * @return {@link ExchangeRateProvider}s
     */
    public static List<ExchangeRateProvider> getProviders()
    {
        return new ArrayList<>(PROVIDERS);
    }

    /**
     * Returns the available exchange rates provided by this provider.
     * 
     * @return available time series
     */
    public List<ExchangeRateTimeSeries> getAvailableTimeSeries()
    {
        List<ExchangeRateTimeSeries> series = new ArrayList<>();
        for (ExchangeRateProvider p : providers)
            series.addAll(p.getAvailableTimeSeries(client));

        return series;
    }

    public void clearCache()
    {
        // An in-flight lookup can only populate the previous cache.
        cache = new ConcurrentHashMap<>();
        cacheRevision.incrementAndGet();
    }

    public long getCacheRevision()
    {
        return cacheRevision.get();
    }

    /** Checks a proposed pair against the sources that would be active after the change. */
    public static java.util.Optional<Security> findCustomRateConflict(Stream<Security> activeSources, Security source,
                    String base, String term)
    {
        return SecurityBasedExchangeRateProvider.findConflict(activeSources, source, base, term);
    }

    public Set<String> getCustomRateConflictWarnings()
    {
        return SecurityBasedExchangeRateProvider.getConflictWarnings(client);
    }

    public ExchangeRateTimeSeries getTimeSeries(String baseCurrency, String termCurrency)
    {
        return cache.computeIfAbsent(new CurrencyPair(baseCurrency, termCurrency),
                        pair -> computeTimeSeries(baseCurrency, termCurrency));
    }

    /**
     * Whether an exchange rate time series connects the two currencies, directly,
     * inverted or chained. If not, {@link #getTimeSeries} answers with a
     * placeholder that converts at 1:1.
     */
    public boolean hasTimeSeries(String baseCurrency, String termCurrency)
    {
        return !(getTimeSeries(baseCurrency, termCurrency) instanceof EmptyExchangeRateTimeSeries);
    }

    private ExchangeRateTimeSeries computeTimeSeries(String baseCurrency, String termCurrency)
    {
        Dijkstra dijkstra = new Dijkstra(getAvailableTimeSeries(), baseCurrency);
        List<ExchangeRateTimeSeries> answer = dijkstra.findShortestPath(termCurrency);

        if (answer.isEmpty())
        {
            // log warning when creating an "empty" exchange rate time series so
            // that the user can create an exchange rate for this currency pair

            PortfolioLog.warning(MessageFormat.format(Messages.MsgNoExchangeRateAvailableForConversion, baseCurrency,
                            termCurrency));

            return new EmptyExchangeRateTimeSeries(baseCurrency, termCurrency);
        }
        else if (answer.size() == 1)
        {
            return answer.get(0);
        }
        else
        {
            return new ChainedExchangeRateTimeSeries(answer.toArray(new ExchangeRateTimeSeries[0]));
        }
    }

}
