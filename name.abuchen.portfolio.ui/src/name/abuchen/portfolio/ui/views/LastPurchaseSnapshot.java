package name.abuchen.portfolio.ui.views;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.PortfolioTransaction;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.CurrencyConverter;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.snapshot.filter.ReadOnlyPortfolio;
import name.abuchen.portfolio.util.LazyValue;

final class LastPurchaseSnapshot
{
    private final LazyValue<Map<Security, PortfolioTransaction>> purchases;
    private final Map<Security, Optional<Quote>> prices = new HashMap<>();
    private final CurrencyConverter converter;

    LastPurchaseSnapshot(Client filteredClient, CurrencyConverter converter, LocalDate date)
    {
        this.converter = converter;
        this.purchases = new LazyValue<>(() -> findPurchases(filteredClient, date));
    }

    private static Map<Security, PortfolioTransaction> findPurchases(Client filteredClient, LocalDate date)
    {
        Map<Security, PortfolioTransaction> result = new HashMap<>();

        // A portfolio-only filter turns purchases into deliveries. Use the
        // original transactions of the selected portfolios to retain the
        // actual purchase type and unscaled execution price.
        filteredClient.getPortfolios().stream().map(ReadOnlyPortfolio::unwrap)
                        .flatMap(p -> p.getTransactions().stream())
                        .filter(t -> t.getType() == PortfolioTransaction.Type.BUY)
                        .filter(t -> t.getSecurity() != null && !t.getDateTime().toLocalDate().isAfter(date))
                        .forEach(t -> result.merge(t.getSecurity(), t,
                                        (a, b) -> a.getDateTime().isBefore(b.getDateTime()) ? b : a));
        return result;
    }

    LocalDate getDate(Security security)
    {
        var purchase = purchases.get().get(security);
        return purchase != null ? purchase.getDateTime().toLocalDate() : null;
    }

    Quote getPrice(Security security)
    {
        return prices.computeIfAbsent(security, this::calculatePrice).orElse(null);
    }

    private Optional<Quote> calculatePrice(Security security)
    {
        var purchase = purchases.get().get(security);
        if (purchase == null || purchase.getShares() <= 0 || security.getCurrencyCode() == null)
            return Optional.empty();

        return Optional.of(purchase.getGrossPricePerShare(converter.with(security.getCurrencyCode())));
    }

    Double getChange(Security security, SecurityPrice currentPrice)
    {
        var purchasePrice = getPrice(security);
        if (purchasePrice == null || purchasePrice.getAmount() <= 0 || currentPrice == null
                        || currentPrice.getValue() <= 0)
            return null;

        return (double) currentPrice.getValue() / purchasePrice.getAmount() - 1;
    }
}
