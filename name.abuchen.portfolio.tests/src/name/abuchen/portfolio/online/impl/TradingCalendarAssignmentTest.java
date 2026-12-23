package name.abuchen.portfolio.online.impl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Map;

import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import org.junit.Test;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.online.QuoteFeedData;
import name.abuchen.portfolio.online.SecuritySearchProvider.ResultItem;
import name.abuchen.portfolio.online.impl.TradingCalendarAssignment.Reason;
import name.abuchen.portfolio.util.TradeCalendarManager;

@SuppressWarnings("nls")
public class TradingCalendarAssignmentTest
{
    @Test
    public void testExchangeMappings()
    {
        Map.ofEntries(Map.entry("NMS", "nyse"), Map.entry("NGM", "nyse"), Map.entry("NCM", "nyse"),
                        Map.entry("NYQ", "nyse"), Map.entry("PCX", "nyse"), Map.entry("GER", "de"),
                        Map.entry("FRA", "de"), Map.entry("LSE", "lse"), Map.entry("AMS", "euronext"),
                        Map.entry("PAR", "euronext"), Map.entry("BRU", "euronext"), Map.entry("EBS", "six"),
                        Map.entry("MIL", "ise"), Map.entry("VIE", "vse"), Map.entry("TOR", "tsx"))
                        .forEach((exchange, code) -> {
                            assertEquals(code, TradingCalendarAssignment.yahooCalendar(exchange));
                            assertNotNull(TradeCalendarManager.getInstance(code));
                        });
        Map.ofEntries(Map.entry("XNAS", "nyse"), Map.entry("XNYS", "nyse"), Map.entry("ARCX", "nyse"),
                        Map.entry("XETR", "de"), Map.entry("XFRA", "de"), Map.entry("XLON", "lse"),
                        Map.entry("XAMS", "euronext"), Map.entry("XPAR", "euronext"), Map.entry("XBRU", "euronext"),
                        Map.entry("XSWX", "six"), Map.entry("XMIL", "ise"), Map.entry("XWBO", "vse"),
                        Map.entry("XTSE", "tsx")).forEach((exchange, code) -> {
                            assertEquals(code, TradingCalendarAssignment.micCalendar(exchange));
                            assertNotNull(TradeCalendarManager.getInstance(code));
                        });
        assertNull(TradingCalendarAssignment.micCalendar("XSHG"));
        assertNull(TradingCalendarAssignment.yahooCalendar("SHH"));
    }

    @Test
    public void testYahooAndAdjustedHistoricalMetadata()
    {
        String response = """
                        {"chart":{"result":[{"meta":{"exchangeName":"NMS","exchangeTimezoneName":"America/New_York","currency":"USD"},
                        "timestamp":[1700000000],"indicators":{"quote":[{"close":[100.0]}],"adjclose":[{"adjclose":[99.0]}]}}]}}
                        """;
        for (var feed : List.of(new YahooFinanceQuoteFeed(), new YahooFinanceAdjustedCloseQuoteFeed()))
        {
            QuoteFeedData data = feed.extractQuotes(response);
            assertTrue(data.getErrors().toString(), data.getErrors().isEmpty());
            assertEquals("nyse", TradingCalendarAssignment.fromYahoo(data).calendarCode());
            assertEquals(1, data.getPrices().size());
        }
        assertEquals(Reason.UNKNOWN_EXCHANGE, TradingCalendarAssignment.fromYahoo(new QuoteFeedData()).reason());
        assertEquals(Reason.API_ERROR, TradingCalendarAssignment.fromYahoo(QuoteFeedData.withError(new java.io.IOException())).reason());
    }

    @Test
    public void testExactMarketAndAmbiguity()
    {
        Security security = new Security("Test", "EUR");
        security.setTickerSymbol("ABC");
        security.setIsin("DE0000000001");
        var german = market("DE0000000001", "ABC", "EUR", "XETR");
        var frankfurt = market("DE0000000001", "ABC", "EUR", "XFRA");
        var paris = market("DE0000000001", "ABC", "EUR", "XPAR");
        assertEquals("de", TradingCalendarAssignment.fromMarkets(security, List.of(german, frankfurt,
                        market("DE0000000002", "ABC", "EUR", "XPAR"),
                        market("DE0000000001", "ABC", "USD", "XNYS"),
                        market("DE0000000001", "ABC1", "EUR", "XPAR"))).calendarCode());
        assertEquals(Reason.AMBIGUOUS, TradingCalendarAssignment.fromMarkets(security, List.of(german, paris)).reason());
        assertEquals(Reason.NO_MATCH, TradingCalendarAssignment.fromMarkets(security, List.of()).reason());
        assertEquals(Reason.UNKNOWN_EXCHANGE, TradingCalendarAssignment.fromMarkets(security,
                        List.of(german, market("DE0000000001", "ABC", "EUR", "XXXX"))).reason());
        assertNull(security.getCalendar());
    }

    private static ResultItem market(String isin, String symbol, String currency, String exchange)
    {
        String json = """
                        {"provider":"PP","description":"Test","isin":"%s","type":"stock",
                        "markets":[{"symbol":"%s","currency":"%s","exchange":"%s"}]}
                        """.formatted(isin, symbol, currency, exchange);
        return PortfolioPerformanceSearchProvider.Result.from((JSONObject) JSONValue.parse(json)).orElseThrow();
    }
}
