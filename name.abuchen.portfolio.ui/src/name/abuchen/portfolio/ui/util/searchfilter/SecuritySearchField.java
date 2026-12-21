package name.abuchen.portfolio.ui.util.searchfilter;

import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.eclipse.jface.action.ControlContribution;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;

import name.abuchen.portfolio.model.Security;
import name.abuchen.portfolio.ui.Messages;

public final class SecuritySearchField extends ControlContribution
{
    private final Consumer<Pattern> onChange;

    public SecuritySearchField(Consumer<Pattern> onChange)
    {
        super("searchbox"); //$NON-NLS-1$
        this.onChange = onChange;
    }

    @Override
    protected Control createControl(Composite parent)
    {
        final Text search = new Text(parent, SWT.SEARCH | SWT.ICON_CANCEL);
        search.setMessage(Messages.LabelSearch);
        search.setSize(300, SWT.DEFAULT);
        search.addModifyListener(e -> onChange.accept(pattern(search.getText())));
        return search;
    }

    @Override
    protected int computeWidth(Control control)
    {
        return control.computeSize(100, SWT.DEFAULT, true).x;
    }

    public static Pattern pattern(String text)
    {
        String filterText = text.trim();
        return filterText.isEmpty() ? null : Pattern.compile(Pattern.quote(filterText),
                        Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    }

    public static boolean matches(Pattern pattern, Security security)
    {
        return matches(pattern, security.getName(), security.getIsin(), security.getTickerSymbol(), security.getWkn(),
                        security.getNote());
    }

    public static boolean matches(Pattern pattern, String... properties)
    {
        if (pattern == null)
            return true;

        for (String property : properties)
        {
            if (property != null && pattern.matcher(property).find())
                return true;
        }
        return false;
    }
}
