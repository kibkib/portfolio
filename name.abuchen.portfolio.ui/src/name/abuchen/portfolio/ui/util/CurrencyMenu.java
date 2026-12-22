package name.abuchen.portfolio.ui.util;

import java.util.Set;
import java.util.function.Consumer;

import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.money.CurrencyUnit;

public final class CurrencyMenu
{
    private CurrencyMenu()
    {
    }

    public static void addCurrencies(IMenuManager menu, Client client, String selected, Consumer<CurrencyUnit> select)
    {
        addCurrencies(menu, client, selected == null ? Set.of() : Set.of(selected), select);
    }

    public static void addCurrencies(IMenuManager menu, Client client, Set<String> selected, Consumer<CurrencyUnit> select)
    {
        for (var unit : client.getUsedCurrencies())
            addCurrency(menu, unit, selected, select);

        menu.add(new Separator());
        for (var group : CurrencyUnit.getAvailableCurrencyUnitsGrouped())
        {
            var submenu = new MenuManager(group.getLeft());
            menu.add(submenu);
            for (var unit : group.getRight())
                addCurrency(submenu, unit, selected, select);
        }
    }

    private static void addCurrency(IMenuManager menu, CurrencyUnit unit, Set<String> selected,
                    Consumer<CurrencyUnit> select)
    {
        var action = new SimpleAction(unit.getLabel(), IAction.AS_CHECK_BOX, event -> select.accept(unit));
        action.setChecked(selected.contains(unit.getCurrencyCode()));
        menu.add(action);
    }
}
