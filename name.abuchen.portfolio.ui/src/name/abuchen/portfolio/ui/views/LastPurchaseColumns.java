package name.abuchen.portfolio.ui.views;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.model.SecurityPrice;
import name.abuchen.portfolio.money.Quote;
import name.abuchen.portfolio.money.Values;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.util.AttributeComparator;
import name.abuchen.portfolio.ui.util.ValueColorScheme;
import name.abuchen.portfolio.ui.util.viewers.Column;
import name.abuchen.portfolio.ui.util.viewers.DateLabelProvider;

final class LastPurchaseColumns
{
    private LastPurchaseColumns()
    {
    }

    static List<Column> createFor(String baseCurrency, Supplier<LastPurchaseSnapshot> snapshot,
                    Function<Object, Security> security, Function<Object, SecurityPrice> quote)
    {
        return createFor(baseCurrency,
                        e -> e == null || snapshot.get() == null ? null : snapshot.get().getDate(security.apply(e)),
                        e -> e == null || snapshot.get() == null ? null : snapshot.get().getPrice(security.apply(e)),
                        e -> e == null || snapshot.get() == null ? null
                                        : snapshot.get().getChange(security.apply(e), quote.apply(e)));
    }

    static List<Column> createFor(String baseCurrency, Function<Object, LocalDate> date,
                    Function<Object, Quote> price, Function<Object, Double> change)
    {
        Column dateColumn = new Column("lastPurchaseDate", Messages.ColumnLastPurchaseDate, SWT.LEFT, 100); //$NON-NLS-1$
        dateColumn.setLabelProvider(new DateLabelProvider(date));
        dateColumn.setComparator(new AttributeComparator(date::apply));
        dateColumn.setGroupLabel(Messages.GroupLabelLastPurchase);
        dateColumn.setVisible(false);

        Column priceColumn = new Column("lastPurchasePrice", Messages.ColumnLastPurchasePrice, SWT.RIGHT, 100); //$NON-NLS-1$
        priceColumn.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                var value = price.apply(e);
                return value != null ? Values.CalculatedQuote.format(value, baseCurrency) : null;
            }
        });
        priceColumn.setComparator(new AttributeComparator(price::apply));
        priceColumn.setGroupLabel(Messages.GroupLabelLastPurchase);
        priceColumn.setVisible(false);

        Column changeColumn = new Column("changeSinceLastPurchase", Messages.ColumnLastPurchaseChange, SWT.RIGHT, 120); //$NON-NLS-1$
        changeColumn.setDescription(Messages.ColumnLastPurchaseChange_Description);
        changeColumn.setLabelProvider(new ColumnLabelProvider()
        {
            @Override
            public String getText(Object e)
            {
                var value = change.apply(e);
                return value != null ? Values.Percent2.format(value) : null;
            }

            @Override
            public Color getForeground(Object e)
            {
                var value = change.apply(e);
                if (value == null || value == 0)
                    return null;

                return value > 0 ? ValueColorScheme.current().positiveForeground()
                                : ValueColorScheme.current().negativeForeground();
            }

            @Override
            public String getToolTipText(Object e)
            {
                var value = price.apply(e);
                if (value == null)
                    return null;

                return Values.Date.format(date.apply(e)) + " | " //$NON-NLS-1$
                                + Values.CalculatedQuote.format(value, baseCurrency);
            }
        });
        changeColumn.setComparator(new AttributeComparator(change::apply));
        changeColumn.setGroupLabel(Messages.GroupLabelLastPurchase);
        changeColumn.setVisible(false);
        return List.of(dateColumn, priceColumn, changeColumn);
    }
}
