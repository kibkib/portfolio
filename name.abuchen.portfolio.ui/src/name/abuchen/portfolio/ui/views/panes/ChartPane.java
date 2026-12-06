package name.abuchen.portfolio.ui.views.panes;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import org.eclipse.e4.core.di.annotations.Optional;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

import name.abuchen.portfolio.model.Adaptor;
import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.UIConstants;
import name.abuchen.portfolio.ui.editor.AbstractFinanceView;
import name.abuchen.portfolio.ui.selection.SecuritySelection;

public class ChartPane implements InformationPanePage
{
    @Inject
    @Named(UIConstants.Context.ACTIVE_CLIENT)
    private Client client;

    @Inject
    private AbstractFinanceView view;

    private Client filteredClient;
    private SecurityPriceChartPane securityChartPane;
    private AccountBalancePane accountBalancePane;

    private Control securityChartControl;
    private Control accountBalanceControl;

    private Composite stack;
    private StackLayout layout;

    @Override
    public String getLabel()
    {
        return Messages.SecurityTabChart;
    }

    @Override
    public Control createViewControl(Composite parent)
    {
        stack = new Composite(parent, SWT.NONE);
        layout = new StackLayout();
        stack.setLayout(layout);

        securityChartPane = view.make(SecurityPriceChartPane.class);
        securityChartControl = securityChartPane.createViewControl(stack);
        securityChartPane.setFilteredClient(filteredClient);

        accountBalancePane = view.make(AccountBalancePane.class);
        accountBalanceControl = accountBalancePane.createViewControl(stack);

        layout.topControl = securityChartControl;
        stack.layout();

        return stack;
    }

    @Inject
    @Optional
    void setFilteredClient(@Named(UIConstants.Context.FILTERED_CLIENT) Client filteredClient)
    {
        this.filteredClient = filteredClient;
        if (securityChartPane != null)
            securityChartPane.setFilteredClient(filteredClient);
    }

    @Override
    public void addButtons(ToolBarManager toolBar)
    {
        securityChartPane.addButtons(toolBar);
    }

    @Override
    public void setInput(Object input)
    {
        var security = Adaptor.adapt(Security.class, input);

        if (security != null || input instanceof SecuritySelection)
        {
            securityChartPane.setSecurityVisible(true);
            securityChartPane.setInput(input);
            layout.topControl = securityChartControl;
        }
        else
        {
            securityChartPane.setSecurityVisible(false);
            accountBalancePane.setInput(input);
            layout.topControl = accountBalanceControl;
        }

        stack.layout();
    }

    @Override
    public void onRecalculationNeeded()
    {
        if (layout.topControl == securityChartControl)
        {
            securityChartPane.onRecalculationNeeded();
        }
        else
        {
            accountBalancePane.onRecalculationNeeded();
        }
    }
}
