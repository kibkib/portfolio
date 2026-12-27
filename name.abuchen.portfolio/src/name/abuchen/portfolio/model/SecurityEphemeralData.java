package name.abuchen.portfolio.model;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

public class SecurityEphemeralData
{

    private Instant feedConfigurationChanged;
    private Instant feedLastUpdate;
    private boolean hasPermanentError = false;

    // Filtered clients may share a security with the original client.
    private final Set<Runnable> exchangeRateSourceListeners = Collections.newSetFromMap(new WeakHashMap<>());

    public synchronized void addExchangeRateSourceListener(Runnable listener)
    {
        exchangeRateSourceListeners.add(listener);
    }

    public synchronized void removeExchangeRateSourceListener(Runnable listener)
    {
        exchangeRateSourceListeners.remove(listener);
    }

    void notifyExchangeRateSourceChanged()
    {
        List<Runnable> listeners;
        synchronized (this)
        {
            listeners = List.copyOf(exchangeRateSourceListeners);
        }
        listeners.forEach(Runnable::run);
    }

    /**
     * Returns the last time the feed configuration was changed by the user.
     * This can be used by feed implementations to determine caching behavior.
     * For example, some feeds return the latest price as part of the historical
     * prices, some do not. There there is a price for today, the latter can
     * assume no update is needed anymore.
     * 
     * @return the last time the feed configuration was changed or empty if the
     *         feed was never edited in this session
     */
    public Optional<Instant> getFeedConfigurationChanged()
    {
        return Optional.ofNullable(feedConfigurationChanged);
    }

    public void touchFeedConfigurationChanged()
    {
        this.feedConfigurationChanged = Instant.now();
        this.hasPermanentError = false;
    }

    /**
     * Returns the last time the feed updated the historical prices.
     */
    public Optional<Instant> getFeedLastUpdate()
    {
        return Optional.ofNullable(feedLastUpdate);
    }

    public void touchFeedLastUpdate()
    {
        this.feedLastUpdate = Instant.now();
    }

    public void setHasPermanentError()
    {
        this.hasPermanentError = true;
    }

    /**
     * Returns true if the feed returned a permanent error previously. In such a
     * case, the online request can be skipped. The flag is reset if the user
     * changes the feed configuration. See
     * ({@link name.abuchen.portfolio.online.FeedConfigurationException}).
     */
    public boolean hasPermanentError()
    {
        return hasPermanentError;
    }
}
