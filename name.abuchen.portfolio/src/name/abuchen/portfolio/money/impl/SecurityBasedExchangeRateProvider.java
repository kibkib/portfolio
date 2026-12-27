package name.abuchen.portfolio.money.impl;

import java.math.BigDecimal;
import java.text.MessageFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Stream;

import name.abuchen.portfolio.Messages;
import name.abuchen.portfolio.PortfolioLog;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.ExchangeRate;
import name.abuchen.portfolio.money.ExchangeRateProvider;
import name.abuchen.portfolio.money.ExchangeRateTimeSeries;
import name.abuchen.portfolio.money.Values;

/**
 * An exchange rate provider based on securities tagged with two currencies.
 */
public class SecurityBasedExchangeRateProvider implements ExchangeRateProvider
{
    private record CurrencyPair(String base, String term)
    {
        static CurrencyPair of(String base, String term)
        {
            return base.compareTo(term) <= 0 ? new CurrencyPair(base, term) : new CurrencyPair(term, base);
        }
    }

    private final Map<Client, Set<String>> reportedConflicts = new WeakHashMap<>();

    private class SecurityBasedExchangeRate implements ExchangeRateTimeSeries
    {
        private final Security security;
        private boolean hasWarningLogged = false;

        public SecurityBasedExchangeRate(Security security)
        {
            this.security = security;
        }

        @Override
        public String getBaseCurrency()
        {
            return security.getCurrencyCode();
        }

        @Override
        public Optional<ExchangeRateProvider> getProvider()
        {
            return Optional.of(SecurityBasedExchangeRateProvider.this);
        }

        @Override
        public List<ExchangeRate> getRates()
        {
            if (security.isRetired())
                return List.of();

            List<ExchangeRate> answer = new ArrayList<>();
            // turn all security prices into exchange rate
            for (SecurityPrice price : security.getPricesIncludingLatest())
            {
                answer.add(toExchangeRate(price));
            }
            return answer;
        }

        @Override
        public String getTermCurrency()
        {
            return security.getTargetCurrencyCode();
        }

        @Override
        public int getWeight()
        {
            return 1;
        }

        @Override
        public Optional<ExchangeRate> lookupRate(LocalDate requestedTime)
        {
            if (security.isRetired())
                return Optional.empty();

            SecurityPrice price = security.getSecurityPrice(requestedTime);

            // if neither latest nor historic prices exist, then
            // #getSecurityPrice returns a price with the value of zero
            if (price != null && price.getValue() != 0)
                return Optional.of(toExchangeRate(price));

            // log warning about missing exchange rates. This message will be
            // printed only if there are no rates at all. To avoid overflow the
            // log, this message is logged only once.
            if (!hasWarningLogged)
            {
                PortfolioLog.warning(MessageFormat.format(Messages.MsgNoExchangeRatesAvailableForCustomSeries,
                                security.getName(), security.getCurrencyCode(), security.getTargetCurrencyCode()));
                hasWarningLogged = true;
            }

            return Optional.empty();
        }

        /**
         * Converts a price of a security to an {@link ExchangeRate}.
         *
         * @param price
         *            {@link SecurityPrice}
         * @return {@link ExchangeRate}
         */
        private ExchangeRate toExchangeRate(SecurityPrice price)
        {
            return new ExchangeRate(price.getDate(), BigDecimal.valueOf(price.getValue() / Values.Quote.divider()));
        }

        @Override
        public String getLabel()
        {
            return MessageFormat.format(Messages.LabelExchangeRateSeriesBasedOnSecurity,
                            ExchangeRateTimeSeries.super.getLabel(), security.getName());
        }

    }

    @Override
    public List<ExchangeRateTimeSeries> getAvailableTimeSeries(Client client)
    {
        if (client == null)
            return List.of();

        var sources = activeSources(client);
        warnAboutConflicts(client, conflictWarnings(sources));
        return sources.stream().<ExchangeRateTimeSeries>map(SecurityBasedExchangeRate::new).toList();
    }

    private static List<Security> activeSources(Client client)
    {
        return client.getSecurities().stream()
                        .filter(s -> !s.isRetired() && s.isExchangeRate() && s.getCurrencyCode() != null).toList();
    }

    public static Optional<Security> findConflict(Stream<Security> activeSources, Security source,
                    String base, String term)
    {
        if (base == null || term == null)
            return Optional.empty();

        var pair = CurrencyPair.of(base, term);
        return activeSources.filter(s -> !s.getUUID().equals(source.getUUID()) && s.isExchangeRate()
                        && s.getCurrencyCode() != null
                        && pair.equals(CurrencyPair.of(s.getCurrencyCode(), s.getTargetCurrencyCode()))).findFirst();
    }

    public static Set<String> getConflictWarnings(Client client)
    {
        return conflictWarnings(activeSources(client));
    }

    private static Set<String> conflictWarnings(List<Security> sources)
    {
        Map<CurrencyPair, List<String>> sourcesByPair = new HashMap<>();
        for (Security security : sources)
            sourcesByPair.computeIfAbsent(CurrencyPair.of(security.getCurrencyCode(), security.getTargetCurrencyCode()),
                            pair -> new ArrayList<>()).add(security.getName());

        Set<String> conflicts = new HashSet<>();
        sourcesByPair.forEach((pair, names) -> {
            if (names.size() > 1)
                conflicts.add(MessageFormat.format(Messages.MsgMultipleActiveExchangeRateSources, pair.base(),
                                pair.term(), String.join(", ", names))); //$NON-NLS-1$
        });
        return conflicts;
    }

    private void warnAboutConflicts(Client client, Set<String> conflicts)
    {
        Set<String> previous;
        synchronized (reportedConflicts)
        {
            previous = conflicts.isEmpty() ? reportedConflicts.remove(client) : reportedConflicts.put(client, conflicts);
        }
        conflicts.stream().filter(message -> previous == null || !previous.contains(message))
                        .forEach(PortfolioLog::warning);
    }

    @Override
    public String getName()
    {
        return Messages.SecurityBasedExchangeRateProvider;
    }
}
