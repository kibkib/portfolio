package name.abuchen.portfolio.ui.views.columns;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.util.TradeCalendarManager;

public class CalendarColumnTest
{
    @Test
    public void testCalendarColumnIsReadOnly()
    {
        assertNull(new CalendarColumn().getEditingSupport());
    }

    @Test
    public void testInheritedAndExplicitCalendarLabels()
    {
        Security security = new Security();
        String inherited = CalendarColumn.label(security);
        assertEquals(TradeCalendarManager.createInheritDefaultOption().getDescription(), inherited);
        security.setCalendar(TradeCalendarManager.getDefaultInstance().getCode());
        assertEquals(TradeCalendarManager.getDefaultInstance().getDescription(), CalendarColumn.label(security));
        assertNotEquals(inherited, CalendarColumn.label(security));
        security.setCalendar(null);
        assertEquals(inherited, CalendarColumn.label(security));
    }
}
