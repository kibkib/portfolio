package name.abuchen.portfolio.online.impl;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import name.abuchen.portfolio.PortfolioLog;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.online.Factory;
import name.abuchen.portfolio.online.QuoteFeedData;
import name.abuchen.portfolio.online.SecuritySearchProvider.ResultItem;
import name.abuchen.portfolio.online.impl.PortfolioPerformanceSearchProvider.Parameter;

public final class TradingCalendarAssignment
{
    public enum Reason
    {
        UNSUPPORTED_PROVIDER, MISSING_SYMBOL, NO_MATCH, UNKNOWN_EXCHANGE, AMBIGUOUS, API_ERROR
    }

    public record Result(String calendarCode, Reason reason) { }

    public Result resolve(Security security)
    {
        var feed = Factory.getQuoteFeedProvider(security.getFeed());
        if (!(feed instanceof YahooFinanceQuoteFeed) && !PortfolioPerformanceFeed.ID.equals(security.getFeed()))
            return new Result(null, Reason.UNSUPPORTED_PROVIDER);
        if (security.getTickerSymbol() == null || security.getTickerSymbol().isBlank())
            return new Result(null, Reason.MISSING_SYMBOL);

        try
        {
            if (feed instanceof YahooFinanceQuoteFeed yahoo)
                return fromYahoo(yahoo.previewHistoricalQuotes(security));
            return fromMarkets(security, new PortfolioPerformanceSearchProvider().searchStrict(Parameter.SYMBOL,
                            security.getTickerSymbol()));
        }
        catch (IOException | RuntimeException e)
        {
            PortfolioLog.error(e);
            return new Result(null, Reason.API_ERROR);
        }
    }

    static Result fromYahoo(QuoteFeedData data)
    {
        if (!data.getErrors().isEmpty())
            return new Result(null, Reason.API_ERROR);
        String code = yahooCalendar(data.getExchangeName());
        return new Result(code, code == null ? Reason.UNKNOWN_EXCHANGE : null);
    }

    static Result fromMarkets(Security security, List<ResultItem> results)
    {
        var matches = results.stream().flatMap(item -> item.getMarkets().isEmpty() ? Stream.of(item)
                        : item.getMarkets().stream())
                        .filter(item -> PortfolioPerformanceFeed.ID.equals(item.getFeedId()))
                        .filter(item -> Objects.equals(security.getTickerSymbol(), item.getSymbol()))
                        .filter(item -> matchesKnown(security.getCurrencyCode(), item.getCurrencyCode()))
                        .filter(item -> matchesKnown(security.getIsin(), item.getIsin())).toList();
        if (matches.isEmpty())
            return new Result(null, Reason.NO_MATCH);

        var calendars = new HashSet<String>();
        matches.forEach(item -> calendars.add(micCalendar(item.getExchange())));
        if (calendars.remove(null))
            return new Result(null, Reason.UNKNOWN_EXCHANGE);
        if (calendars.size() != 1)
            return new Result(null, Reason.AMBIGUOUS);
        return new Result(calendars.iterator().next(), null);
    }

    private static boolean matchesKnown(String expected, String actual)
    {
        return expected == null || expected.isBlank() || expected.equals(actual);
    }

    @SuppressWarnings("nls")
    static String yahooCalendar(String exchange)
    {
        if (exchange == null)
            return null;
        return switch (exchange)
        {
            case "NMS", "NGM", "NCM", "NYQ", "PCX", "ASE" -> "nyse";
            case "GER", "FRA", "BER", "DUS", "HAM", "HAN", "MUN", "STU" -> "de";
            case "LSE" -> "lse";
            case "AMS", "PAR", "BRU", "LIS" -> "euronext";
            case "EBS" -> "six";
            case "MIL" -> "ise";
            case "VIE" -> "vse";
            case "TOR" -> "tsx";
            case "ASX" -> "asx";
            case "IST" -> "bist";
            case "SAO" -> "ibov";
            case "SGO" -> "sse";
            default -> null;
        };
    }

    @SuppressWarnings("nls")
    static String micCalendar(String exchange)
    {
        if (exchange == null)
            return null;
        return switch (exchange)
        {
            case "XNAS", "XNMS", "XNGM", "XNCM", "XNYS", "ARCX", "XASE" -> "nyse";
            case "XETR", "XFRA", "XBER", "XDUS", "XHAM", "XHAN", "XMUN", "XSTU" -> "de";
            case "XLON" -> "lse";
            case "XAMS", "XPAR", "XBRU", "XLIS" -> "euronext";
            case "XSWX" -> "six";
            case "XMIL", "MTAA" -> "ise";
            case "XWBO", "XVIE", "WBAH", "WBDM" -> "vse";
            case "XTSE" -> "tsx";
            case "XASX" -> "asx";
            case "XIST" -> "bist";
            case "BVMF" -> "ibov";
            case "XSGO" -> "sse";
            default -> null;
        };
    }
}
