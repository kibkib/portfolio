package name.abuchen.portfolio.ui.handlers;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;

import jakarta.inject.Named;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.e4.core.di.annotations.CanExecute;
import org.eclipse.e4.core.di.annotations.Execute;
import org.eclipse.e4.ui.model.application.ui.basic.MPart;
import org.eclipse.e4.ui.services.IServiceConstants;
import org.eclipse.swt.widgets.Shell;

import name.abuchen.portfolio.model.Client;
import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.online.impl.TradingCalendarAssignment;
import name.abuchen.portfolio.online.impl.TradingCalendarAssignment.Result;
import name.abuchen.portfolio.ui.Messages;
import name.abuchen.portfolio.ui.dialogs.DisplayTextDialog;
import name.abuchen.portfolio.ui.jobs.AbstractClientJob;
import name.abuchen.portfolio.util.TradeCalendarManager;

public class AssignTradingCalendarHandler
{
    private record Assignment(Security security, Security configuration, Result result) { }

    @CanExecute
    boolean canExecute(@Named(IServiceConstants.ACTIVE_PART) MPart part)
    {
        return MenuHelper.getActiveClientInput(part, false).isPresent();
    }

    @Execute
    public void execute(@Named(IServiceConstants.ACTIVE_PART) MPart part,
                    @Named(IServiceConstants.ACTIVE_SHELL) Shell shell)
    {
        MenuHelper.getActiveClientInput(part, false).ifPresent(input -> {
            Client client = input.getClient();
            var securities = List.copyOf(client.getSecurities());
            var display = shell.getDisplay();
            var job = new AbstractClientJob(client, Messages.TradingCalendarAssignmentTitle)
            {
                @Override
                protected IStatus run(IProgressMonitor monitor)
                {
                    var resolver = new TradingCalendarAssignment();
                    List<Assignment> assignments = new ArrayList<>();
                    monitor.beginTask(Messages.TradingCalendarAssignmentTitle, securities.size());
                    try
                    {
                        for (Security security : securities)
                        {
                            if (monitor.isCanceled())
                                return Status.CANCEL_STATUS;
                            monitor.subTask(security.getName());
                            var configuration = new Security();
                            configuration.setTickerSymbol(security.getTickerSymbol());
                            configuration.setFeed(security.getFeed());
                            configuration.setCurrencyCode(security.getCurrencyCode());
                            configuration.setIsin(security.getIsin());
                            configuration.setCalendar(security.getCalendar());
                            assignments.add(new Assignment(security, configuration, resolver.resolve(configuration)));
                            monitor.worked(1);
                        }
                    }
                    finally
                    {
                        monitor.done();
                    }
                    if (!monitor.isCanceled())
                        display.asyncExec(() -> apply(client, shell, assignments));
                    return Status.OK_STATUS;
                }
            };
            job.setUser(true);
            job.schedule();
        });
    }

    private static void apply(Client client, Shell shell, List<Assignment> assignments)
    {
        if (shell.isDisposed())
            return;
        int changed = 0;
        int unchanged = 0;
        int unassigned = 0;
        var details = new StringBuilder();
        for (var assignment : assignments)
        {
            Security security = assignment.security();
            Security configuration = assignment.configuration();
            Result result = assignment.result();
            String description;
            if (!client.getSecurities().contains(security) || !sameConfiguration(security, configuration))
            {
                unassigned++;
                description = Messages.TradingCalendarAssignmentConfigurationChanged;
            }
            else if (result.calendarCode() == null)
            {
                unassigned++;
                description = switch (result.reason())
                {
                    case UNSUPPORTED_PROVIDER -> Messages.TradingCalendarAssignmentUnsupportedProvider;
                    case MISSING_SYMBOL -> Messages.TradingCalendarAssignmentMissingSymbol;
                    case NO_MATCH -> Messages.TradingCalendarAssignmentNoMatch;
                    case UNKNOWN_EXCHANGE -> Messages.TradingCalendarAssignmentUnknownExchange;
                    case AMBIGUOUS -> Messages.TradingCalendarAssignmentAmbiguous;
                    case API_ERROR -> Messages.TradingCalendarAssignmentApiError;
                };
            }
            else if (result.calendarCode().equals(security.getCalendar()))
            {
                unchanged++;
                description = Messages.TradingCalendarAssignmentUnchanged;
            }
            else
            {
                changed++;
                security.setCalendar(result.calendarCode());
                description = TradeCalendarManager.getInstance(result.calendarCode()).getDescription();
            }
            details.append(security.getName()).append(": ").append(description).append(System.lineSeparator()); //$NON-NLS-1$
        }
        if (changed > 0)
            client.markDirty();
        String summary = MessageFormat.format(Messages.TradingCalendarAssignmentSummary, changed, unchanged, unassigned);
        var dialog = new DisplayTextDialog(shell, summary + System.lineSeparator() + System.lineSeparator() + details);
        dialog.setDialogTitle(Messages.TradingCalendarAssignmentTitle);
        dialog.open();
    }

    private static boolean sameConfiguration(Security a, Security b)
    {
        return java.util.Objects.equals(a.getFeed(), b.getFeed())
                        && java.util.Objects.equals(a.getTickerSymbol(), b.getTickerSymbol())
                        && java.util.Objects.equals(a.getIsin(), b.getIsin())
                        && java.util.Objects.equals(a.getCurrencyCode(), b.getCurrencyCode())
                        && java.util.Objects.equals(a.getCalendar(), b.getCalendar());
    }
}
