package name.abuchen.portfolio.money.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.junit.Test;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.CurrencyConverterImpl;
import name.abuchen.portfolio.money.ExchangeRateProviderFactory;
import name.abuchen.portfolio.money.ExchangeRateTimeSeries;
import name.abuchen.portfolio.money.Values;

@SuppressWarnings("nls")
public class SecurityBasedExchangeRateProviderTest
{
    private static final LocalDate DATE = LocalDate.of(2024, 12, 31);
    private final Client client = new Client();

    @Test
    public void noCustomRateUsesTheStandardProvider()
    {
        var factory = new ExchangeRateProviderFactory(client);
        assertTrue(factory.getTimeSeries("EUR", "CHF").getProvider().orElseThrow() instanceof ECBExchangeRateProvider);
        assertTrue(factory.getTimeSeries("EUR", "CHF").lookupRate(DATE).isPresent());
    }

    @Test
    public void oneActiveCustomRateOverridesTheStandardProvider()
    {
        addRate("Custom", "EUR", "CHF", 2, false);
        var factory = new ExchangeRateProviderFactory(client);
        assertRate(2, factory.getTimeSeries("EUR", "CHF"));
    }

    @Test
    public void oneInactiveRateIsExcludedFromConversionsAndTheProviderList()
    {
        addRate("Inactive", "EUR", "CHF", 2, true);
        var factory = new ExchangeRateProviderFactory(client);

        assertTrue(new SecurityBasedExchangeRateProvider().getAvailableTimeSeries(client).isEmpty());
        assertStandardRate(factory, "EUR", "CHF");
        assertStandardRate(factory, "CHF", "EUR");
    }

    @Test
    public void onlyTheActiveRateIsEligibleAndRetiringItRestoresTheStandardRate()
    {
        addRate("Inactive first", "EUR", "CHF", 8, true);
        var active = addRate("Active", "EUR", "CHF", 2, false);
        addRate("Inactive last", "EUR", "CHF", 6, true);
        var factory = new ExchangeRateProviderFactory(client);

        assertRate(2, factory.getTimeSeries("EUR", "CHF"));
        active.setRetired(true);
        assertStandardRate(factory, "EUR", "CHF");
    }

    @Test
    public void duplicateActiveRatesWarnOnceWithoutChangingSelection()
    {
        addRate("First custom test series", "EUR", "CHF", 2, false);
        addRate("Second custom test series", "EUR", "CHF", 4, false);
        addRate("Reverse custom test series", "CHF", "EUR", 3, false);
        var factory = new ExchangeRateProviderFactory(client);

        List<String> warnings = new ArrayList<>();
        ILogListener listener = (status, plugin) -> {
            if (status.getSeverity() == IStatus.WARNING && status.getMessage().contains("First custom test series"))
                warnings.add(status.getMessage());
        };

        Platform.addLogListener(listener);
        try
        {
            assertRate(2, factory.getTimeSeries("EUR", "CHF"));
            assertRate(3, factory.getTimeSeries("CHF", "EUR"));
            factory.getAvailableTimeSeries();
            factory.clearCache();
            assertRate(2, factory.getTimeSeries("EUR", "CHF"));
            assertEquals(1, warnings.size());
            assertTrue(warnings.getFirst().contains("Second custom test series"));
            assertTrue(warnings.getFirst().contains("Reverse custom test series"));
        }
        finally
        {
            Platform.removeLogListener(listener);
        }
    }

    @Test
    public void validatesNewAndEditedPairsAgainstOtherActiveSourcesInEitherDirection()
    {
        var active = addRate("Existing", "USD", "CZK", 22, false);
        var inactive = addRate("Retired", "CHF", "CZK", 24, true);
        var proposed = new Security("Proposed", "USD");

        assertSame(active, findActiveConflict(proposed, "USD", "CZK"));
        assertSame(active, findActiveConflict(proposed, "CZK", "USD"));
        assertEquals(null, findActiveConflict(active, "USD", "CZK"));
        assertEquals(null, findActiveConflict(proposed, "CHF", "CZK"));
        assertEquals(null, findActiveConflict(proposed, "EUR", "USD"));

        assertSame(inactive, ExchangeRateProviderFactory.findCustomRateConflict(List.of(inactive).stream(),
                        proposed, "CZK", "CHF").orElseThrow());
    }

    private Security findActiveConflict(Security source, String base, String term)
    {
        return ExchangeRateProviderFactory.findCustomRateConflict(
                        client.getSecurities().stream().filter(s -> !s.isRetired()), source, base, term).orElse(null);
    }

    @Test
    public void conflictIsAvailableForTheWarningDialogImmediatelyAfterActivation()
    {
        addRate("First USD rate", "USD", "CZK", 22, false);
        var second = addRate("Second USD rate", "USD", "CZK", 23, true);
        var factory = new ExchangeRateProviderFactory(client);
        assertTrue(factory.getCustomRateConflictWarnings().isEmpty());

        second.setRetired(false);
        var warnings = factory.getCustomRateConflictWarnings();
        assertEquals(1, warnings.size());
        assertTrue(warnings.iterator().next().contains("CZK/USD"));
        assertTrue(warnings.iterator().next().contains("Second USD rate"));

        second.setRetired(true);
        assertTrue(factory.getCustomRateConflictWarnings().isEmpty());
    }

    @Test
    public void activityChangesReplaceCachedDirectInverseAndChainedRoutes()
    {
        var first = addRate("First leg", "VND", "EUR", 2, false);
        addRate("Second leg", "EUR", "CHF", 4, false);
        var factory = new ExchangeRateProviderFactory(client);
        var converter = new CurrencyConverterImpl(factory, "CHF");
        var oldDirect = factory.getTimeSeries("VND", "EUR");
        var oldInverse = factory.getTimeSeries("EUR", "VND");
        var oldChain = factory.getTimeSeries("VND", "CHF");

        assertRate(2, oldDirect);
        assertRate(0.5, oldInverse);
        assertRate(8, oldChain);
        assertEquals(8, converter.getRate(DATE, "VND").getValue().doubleValue(), 0);

        first.setRetired(true);
        assertTrue(oldDirect.lookupRate(DATE).isEmpty());
        assertTrue(oldInverse.lookupRate(DATE).isEmpty());
        assertTrue(oldChain.lookupRate(DATE).isEmpty());
        assertTrue(factory.getTimeSeries("VND", "EUR") instanceof EmptyExchangeRateTimeSeries);
        assertTrue(factory.getTimeSeries("EUR", "VND") instanceof EmptyExchangeRateTimeSeries);
        assertTrue(factory.getTimeSeries("VND", "CHF") instanceof EmptyExchangeRateTimeSeries);
        assertEquals(1, converter.getRate(DATE, "VND").getValue().doubleValue(), 0);

        first.setRetired(false);
        assertRate(2, factory.getTimeSeries("VND", "EUR"));
        assertRate(0.5, factory.getTimeSeries("EUR", "VND"));
        assertRate(8, factory.getTimeSeries("VND", "CHF"));
        assertEquals(8, converter.getRate(DATE, "VND").getValue().doubleValue(), 0);
    }

    @Test
    public void ordinaryActivityAndAnUnchangedFlagKeepTheCache()
    {
        var rate = addRate("Custom", "EUR", "CHF", 2, false);
        var factory = new ExchangeRateProviderFactory(client);
        var cached = factory.getTimeSeries("EUR", "CHF");
        long revision = factory.getCacheRevision();
        var ordinary = new Security("Ordinary security", "EUR");
        client.addSecurity(ordinary);

        ordinary.setRetired(true);
        ordinary.setRetired(false);
        rate.setRetired(false);
        assertEquals(revision, factory.getCacheRevision());
        assertSame(cached, factory.getTimeSeries("EUR", "CHF"));
    }

    @Test
    public void observesRatesAddedAfterFactoryCreationAndStopsObservingRemovedRates()
    {
        var factory = new ExchangeRateProviderFactory(client);
        assertStandardRate(factory, "EUR", "CHF");
        var rate = addRate("Custom", "EUR", "CHF", 2, true);
        assertStandardRate(factory, "EUR", "CHF");

        rate.setRetired(false);
        assertRate(2, factory.getTimeSeries("EUR", "CHF"));
        client.removeSecurity(rate);
        assertStandardRate(factory, "EUR", "CHF");
        long revision = factory.getCacheRevision();
        rate.setRetired(true);
        assertEquals(revision, factory.getCacheRevision());
    }

    private Security addRate(String name, String base, String term, double quote, boolean retired)
    {
        var security = new Security(name, base);
        security.setTargetCurrencyCode(term);
        security.addPrice(new SecurityPrice(DATE, Values.Quote.factorize(quote)));
        security.setRetired(retired);
        client.addSecurity(security);
        return security;
    }

    private static void assertStandardRate(ExchangeRateProviderFactory factory, String base, String term)
    {
        var standard = new ExchangeRateProviderFactory(new Client()).getTimeSeries(base, term);
        assertEquals(standard.lookupRate(DATE), factory.getTimeSeries(base, term).lookupRate(DATE));
    }

    private static void assertRate(double expected, ExchangeRateTimeSeries series)
    {
        assertEquals(expected, series.lookupRate(DATE).orElseThrow().getValue().doubleValue(), 0);
    }
}
